package com.agnanp.tono.data

import com.agnanp.tono.ai.MemoCategory
import com.agnanp.tono.ai.TriageResult
import com.agnanp.tono.ai.UrgencyBand
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * UI-ready domain representation of a triaged voice memo.
 */
data class MemoItem(
  val id: Long,
  val title: String,
  val audioFilePath: String,
  val durationMs: Long,
  val category: MemoCategory,
  val categoryProbabilities: Map<MemoCategory, Float>,
  val expectedScore: Float,
  val urgencyProbabilities: List<Float>,
  val hasDeadline: Boolean,
  val deadlineProbability: Float,
  val confidence: Float,
  val needsReview: Boolean,
  val userOverridden: Boolean,
  val isCompleted: Boolean,
  val createdAt: Long,
  val inferenceLatencyMs: Long,
  val chunkCount: Int,
  val engineName: String,
  val sourceType: String,
) {
  val urgencyBand: UrgencyBand
    get() = UrgencyBand.fromExpectedScore(expectedScore)

  /**
   * Returns the top-2 candidate categories with their probabilities for quick 1-tap review.
   */
  fun topTwoCandidates(): List<Pair<MemoCategory, Float>> =
    categoryProbabilities.entries
      .sortedByDescending { it.value }
      .take(2)
      .map { it.key to it.value }
}

class MemoRepository(
  private val memoDao: MemoDao,
) {
  private val json = Json { ignoreUnknownKeys = true }

  fun observeMemos(sortByUrgency: Boolean = true): Flow<List<MemoItem>> {
    val source = if (sortByUrgency) memoDao.observeAllByUrgency() else memoDao.observeAllByNewest()
    return source.map { entities -> entities.map(::toDomain) }
  }

  suspend fun saveTriagedMemo(
    title: String,
    audioFilePath: String,
    durationMs: Long,
    triageResult: TriageResult,
    sourceType: String = "MIC",
    createdAt: Long = System.currentTimeMillis(),
  ): Long {
    val probsPayload = triageResult.categoryProbabilities.mapKeys { it.key.schemaKey }
    val entity = MemoEntity(
      title = title,
      audioFilePath = audioFilePath,
      durationMs = durationMs,
      category = triageResult.category.schemaKey,
      probabilitiesJson = json.encodeToString(probsPayload),
      expectedScore = triageResult.expectedScore,
      urgencyProbabilitiesJson = json.encodeToString(triageResult.urgencyProbabilities),
      hasDeadline = triageResult.hasDeadline,
      deadlineProbability = triageResult.deadlineProbability,
      confidence = triageResult.confidence,
      needsReview = triageResult.needsReview,
      userOverridden = false,
      isCompleted = false,
      createdAt = createdAt,
      inferenceLatencyMs = triageResult.inferenceLatencyMs,
      chunkCount = triageResult.chunkCount,
      engineName = triageResult.engineName,
      sourceType = sourceType,
    )
    return memoDao.insert(entity)
  }

  suspend fun overrideCategory(memoId: Long, newCategory: MemoCategory) {
    memoDao.overrideCategory(memoId, newCategory.schemaKey)
  }

  suspend fun confirmCategory(memoId: Long) {
    memoDao.confirmCategory(memoId)
  }

  suspend fun setCompleted(memoId: Long, completed: Boolean) {
    memoDao.setCompleted(memoId, completed)
  }

  suspend fun renameMemo(memoId: Long, title: String) {
    val trimmed = title.trim()
    if (trimmed.isNotEmpty()) {
      memoDao.updateTitle(memoId, trimmed)
    }
  }

  suspend fun deleteMemo(memoId: Long) {
    val existing = memoDao.getById(memoId)
    memoDao.deleteById(memoId)
    if (existing != null) {
      runCatching { File(existing.audioFilePath).delete() }
    }
  }

  private fun toDomain(entity: MemoEntity): MemoItem {
    val parsedProbs: Map<MemoCategory, Float> = runCatching {
      val raw = json.decodeFromString<Map<String, Float>>(entity.probabilitiesJson)
      MemoCategory.entries.associateWith { cat -> raw[cat.schemaKey] ?: 0f }
    }.getOrElse {
      MemoCategory.entries.associateWith { cat -> if (cat.schemaKey == entity.category) 1f else 0f }
    }

    val parsedUrgency: List<Float> = runCatching {
      json.decodeFromString<List<Float>>(entity.urgencyProbabilitiesJson)
    }.getOrElse {
      listOf(0.25f, 0.25f, 0.25f, 0.25f)
    }

    return MemoItem(
      id = entity.id,
      title = entity.title,
      audioFilePath = entity.audioFilePath,
      durationMs = entity.durationMs,
      category = MemoCategory.fromKey(entity.category),
      categoryProbabilities = parsedProbs,
      expectedScore = entity.expectedScore,
      urgencyProbabilities = parsedUrgency,
      hasDeadline = entity.hasDeadline,
      deadlineProbability = entity.deadlineProbability,
      confidence = entity.confidence,
      needsReview = entity.needsReview,
      userOverridden = entity.userOverridden,
      isCompleted = entity.isCompleted,
      createdAt = entity.createdAt,
      inferenceLatencyMs = entity.inferenceLatencyMs,
      chunkCount = entity.chunkCount,
      engineName = entity.engineName,
      sourceType = entity.sourceType,
    )
  }
}
