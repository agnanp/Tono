package com.agnanp.tono.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.math.abs

/**
 * Parses serialized DecisionResult JSON payloads returned by `DecisionMaker.evaluateJson(...)`
 * across proto3 camelCase, snake_case Jev JSON, and map/array `results` wrappers, and pools
 * multi-chunk evaluations for recordings longer than 30 seconds.
 */
object DecisionJsonParser {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  fun parseEvaluateJson(
    rawJson: String,
    inferenceLatencyMs: Long,
    chunkCount: Int = 1,
    engineName: String = "MediaPipe DecisionMaker",
  ): TriageResult {
    val root = json.parseToJsonElement(rawJson).jsonObject
    val questionMap = extractQuestionObjects(root)

    val categoryNode = unwrapVariant(
      questionMap[TriageSchema.KEY_MEMO_CATEGORY],
      "choice", "choice_result", "choiceResult",
    )
    val urgencyNode = unwrapVariant(
      questionMap[TriageSchema.KEY_URGENCY_TONE],
      "score", "score_result", "scoreResult",
    )
    val deadlineNode = unwrapVariant(
      questionMap[TriageSchema.KEY_HAS_DEADLINE],
      "boolean", "noul", "boolean_result", "booleanResult",
    )

    // 1. Parse memo_category (ChoiceResult)
    val rawProbs = parseCategoryProbabilities(categoryNode)
    val normalizedProbs = normalizeCategoryProbabilities(rawProbs)
    val selectedKey = categoryNode?.stringField("selected_key", "selectedKey", "value")
    val winningCategory = if (selectedKey != null) {
      MemoCategory.fromKey(selectedKey)
    } else {
      normalizedProbs.maxByOrNull { it.value }?.key ?: MemoCategory.IDEA_NOTE
    }
    val categoryConfidence = categoryNode?.floatField("confidence")
      ?: computeFallbackChoiceConfidence(normalizedProbs)

    // 2. Parse urgency_tone (ScoreResult: 0.0..3.0 across 4 rubric levels)
    val urgencyProbs = parseUrgencyProbabilities(urgencyNode)
    val expectedScore = (urgencyNode?.floatField("expected_score", "expectedScore", "score")
      ?: computeExpectedScore(urgencyProbs)).coerceIn(0f, 3f)

    // 3. Parse has_deadline (BooleanResult / noul with threshold 0.55)
    val deadlineProb = (deadlineNode?.floatField("probability_true", "probabilityTrue", "probability")
      ?: if (deadlineNode?.boolField("value", "is_satisfied", "isSatisfied") == true) 0.75f else 0.25f)
      .coerceIn(0f, 1f)
    val hasDeadline = deadlineNode?.boolField("value", "is_satisfied", "isSatisfied")
      ?: (deadlineProb >= TriageResult.DEADLINE_THRESHOLD)
    val deadlineConfidence = (deadlineNode?.floatField("confidence")
      ?: abs(deadlineProb - 0.5f) * 2f).coerceIn(0f, 1f)

    val overallConfidence = minOf(categoryConfidence, deadlineConfidence).coerceIn(0f, 1f)
    val needsReview = categoryConfidence < TriageResult.REVIEW_CONFIDENCE_THRESHOLD ||
      deadlineConfidence < TriageResult.REVIEW_CONFIDENCE_THRESHOLD

    return TriageResult(
      category = winningCategory,
      categoryProbabilities = normalizedProbs,
      expectedScore = expectedScore,
      urgencyProbabilities = urgencyProbs,
      hasDeadline = hasDeadline,
      deadlineProbability = deadlineProb,
      categoryConfidence = categoryConfidence.coerceIn(0f, 1f),
      deadlineConfidence = deadlineConfidence.coerceIn(0f, 1f),
      confidence = overallConfidence,
      needsReview = needsReview,
      inferenceLatencyMs = inferenceLatencyMs,
      chunkCount = chunkCount,
      engineName = engineName,
    )
  }

  /**
   * Pools multiple 15-30s segment evaluations into a single memo-level triage decision:
   * - Category probabilities are averaged across segments.
   * - Urgency expectedScore uses a peak-biased blend (65% max chunk + 35% mean) so an urgent
   *   moment inside a longer voice memo isn't diluted away.
   * - Deadline triggers if any segment crosses the 0.55 threshold.
   */
  fun aggregateChunkResults(
    chunkResults: List<TriageResult>,
    totalLatencyMs: Long,
  ): TriageResult {
    require(chunkResults.isNotEmpty()) { "Cannot aggregate empty chunk results" }
    if (chunkResults.size == 1) {
      return chunkResults.first().copy(inferenceLatencyMs = totalLatencyMs, chunkCount = 1)
    }

    val pooledCategoryProbs = MemoCategory.entries.associateWith { cat ->
      chunkResults.map { it.categoryProbabilities[cat] ?: 0f }.average().toFloat()
    }
    val normalizedCategoryProbs = normalizeCategoryProbabilities(pooledCategoryProbs)
    val winningCategory = normalizedCategoryProbs.maxByOrNull { it.value }?.key ?: MemoCategory.IDEA_NOTE
    val categoryConfidence = chunkResults.map { it.categoryConfidence }.average().toFloat().coerceIn(0f, 1f)

    val maxUrgency = chunkResults.maxOf { it.expectedScore }
    val avgUrgency = chunkResults.map { it.expectedScore }.average().toFloat()
    val pooledUrgency = (0.65f * maxUrgency + 0.35f * avgUrgency).coerceIn(0f, 3f)

    val pooledUrgencyProbs = (0 until 4).map { idx ->
      chunkResults.map { it.urgencyProbabilities.getOrElse(idx) { 0f } }.average().toFloat()
    }

    val maxDeadlineChunk = chunkResults.maxBy { it.deadlineProbability }
    val hasDeadline = chunkResults.any { it.hasDeadline } ||
      maxDeadlineChunk.deadlineProbability >= TriageResult.DEADLINE_THRESHOLD
    val deadlineConfidence = maxDeadlineChunk.deadlineConfidence

    val overallConfidence = minOf(categoryConfidence, deadlineConfidence).coerceIn(0f, 1f)
    val needsReview = categoryConfidence < TriageResult.REVIEW_CONFIDENCE_THRESHOLD ||
      deadlineConfidence < TriageResult.REVIEW_CONFIDENCE_THRESHOLD

    return TriageResult(
      category = winningCategory,
      categoryProbabilities = normalizedCategoryProbs,
      expectedScore = pooledUrgency,
      urgencyProbabilities = normalizeList(pooledUrgencyProbs),
      hasDeadline = hasDeadline,
      deadlineProbability = maxDeadlineChunk.deadlineProbability,
      categoryConfidence = categoryConfidence,
      deadlineConfidence = deadlineConfidence,
      confidence = overallConfidence,
      needsReview = needsReview,
      inferenceLatencyMs = totalLatencyMs,
      chunkCount = chunkResults.size,
      engineName = chunkResults.first().engineName,
    )
  }

  private fun extractQuestionObjects(root: JsonObject): Map<String, JsonObject> {
    val resultsElement = root["results"] ?: root["answers"] ?: return root.mapNotNull { (k, v) ->
      (v as? JsonObject)?.let { k to it }
    }.toMap()

    return when (resultsElement) {
      is JsonObject -> resultsElement.mapNotNull { (k, v) ->
        (v as? JsonObject)?.let { k to it }
      }.toMap()

      is JsonArray -> resultsElement.mapNotNull { elem ->
        val obj = elem as? JsonObject ?: return@mapNotNull null
        val id = obj.stringField("id", "question_id", "questionId", "name") ?: return@mapNotNull null
        id to obj
      }.toMap()

      else -> emptyMap()
    }
  }

  private fun unwrapVariant(obj: JsonObject?, vararg nestedKeys: String): JsonObject? {
    if (obj == null) return null
    for (key in nestedKeys) {
      val child = obj[key] as? JsonObject
      if (child != null) return child
    }
    return obj
  }

  private fun parseCategoryProbabilities(node: JsonObject?): Map<MemoCategory, Float> {
    val probsElem = node?.get("probabilities")
    val map = mutableMapOf<MemoCategory, Float>()
    if (probsElem is JsonObject) {
      for ((key, value) in probsElem) {
        val f = (value as? JsonPrimitive)?.floatOrNull ?: continue
        map[MemoCategory.fromKey(key)] = f.coerceAtLeast(0f)
      }
    }
    if (map.isEmpty()) {
      for (cat in MemoCategory.entries) {
        map[cat] = 0.25f
      }
    }
    return map
  }

  private fun parseUrgencyProbabilities(node: JsonObject?): List<Float> {
    val probsElem = node?.get("probabilities")
    val raw: List<Float> = when (probsElem) {
      is JsonArray -> probsElem.mapNotNull { (it as? JsonPrimitive)?.floatOrNull }
      is JsonObject -> {
        val byIndex = (0 until 4).mapNotNull { idx ->
          (probsElem[idx.toString()] as? JsonPrimitive)?.floatOrNull
        }
        if (byIndex.size == 4) byIndex else probsElem.values.mapNotNull { (it as? JsonPrimitive)?.floatOrNull }
      }
      else -> emptyList()
    }

    if (raw.size == 4) {
      return normalizeList(raw)
    }
    val score = node?.floatField("expected_score", "expectedScore")?.coerceIn(0f, 3f) ?: 1.0f
    // Synthesize a peaked distribution around expectedScore if raw level array is absent
    val weights = (0 until 4).map { idx ->
      val dist = abs(idx - score)
      (1f / (1f + dist * dist * 2f))
    }
    return normalizeList(weights)
  }

  private fun normalizeCategoryProbabilities(raw: Map<MemoCategory, Float>): Map<MemoCategory, Float> {
    val full = MemoCategory.entries.associateWith { (raw[it] ?: 0f).coerceAtLeast(0f) }
    val sum = full.values.sum()
    return if (sum > 1e-6f) {
      full.mapValues { (_, v) -> v / sum }
    } else {
      MemoCategory.entries.associateWith { 1f / MemoCategory.entries.size }
    }
  }

  private fun normalizeList(values: List<Float>): List<Float> {
    val nonNeg = values.map { it.coerceAtLeast(0f) }
    val sum = nonNeg.sum()
    return if (sum > 1e-6f) nonNeg.map { it / sum } else List(values.size) { 1f / values.size.coerceAtLeast(1) }
  }

  private fun computeExpectedScore(probs: List<Float>): Float {
    var total = 0f
    for (i in probs.indices) {
      total += i * probs[i]
    }
    return total.coerceIn(0f, 3f)
  }

  private fun computeFallbackChoiceConfidence(probs: Map<MemoCategory, Float>): Float {
    val sorted = probs.values.sortedDescending()
    val top1 = sorted.getOrElse(0) { 0.25f }
    val top2 = sorted.getOrElse(1) { 0.25f }
    return (top1 - top2).coerceIn(0f, 1f)
  }

  private fun JsonObject.stringField(vararg keys: String): String? {
    for (k in keys) {
      val elem = this[k] as? JsonPrimitive
      if (elem != null && elem.isString) return elem.content
    }
    return null
  }

  private fun JsonObject.floatField(vararg keys: String): Float? {
    for (k in keys) {
      val elem = this[k] as? JsonPrimitive
      val f = elem?.floatOrNull
      if (f != null && f.isFinite()) return f
    }
    return null
  }

  private fun JsonObject.boolField(vararg keys: String): Boolean? {
    for (k in keys) {
      val elem = this[k] as? JsonPrimitive
      val b = elem?.booleanOrNull
      if (b != null) return b
    }
    return null
  }
}
