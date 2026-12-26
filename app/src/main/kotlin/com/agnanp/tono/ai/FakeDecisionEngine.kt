package com.agnanp.tono.ai

import com.agnanp.tono.audio.AudioChunker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Deterministic test double for [DecisionEngine] used in `apksim.dev`, unit tests,
 * Compose instrumented tests, and debug QA mode when the 485 MB model weights are not loaded.
 */
class FakeDecisionEngine(
  private val simulatedLatencyMs: Long = 120L,
) : DecisionEngine {

  private val _state = MutableStateFlow<DecisionEngineState>(DecisionEngineState.Uninitialized)
  override val state: StateFlow<DecisionEngineState> = _state.asStateFlow()
  override val isSimulated: Boolean = true

  private var ready = false

  override suspend fun initialize(
    modelPath: String,
    delegate: HardwareDelegate,
  ): Result<Unit> {
    _state.value = DecisionEngineState.Loading
    if (simulatedLatencyMs > 0L) delay(simulatedLatencyMs / 2)
    ready = true
    _state.value = DecisionEngineState.Ready(
      engineName = "FakeDecisionEngine (Simulator)",
      delegate = delegate,
      prewarmMs = 42L,
      isSimulated = true,
    )
    return Result.success(Unit)
  }

  override suspend fun evaluateAudio(
    samples: FloatArray,
    sampleRateHz: Int,
    hintKey: String?,
  ): Result<TriageResult> {
    if (!ready) {
      initialize(modelPath = "simulator://fake", delegate = HardwareDelegate.CPU)
    }
    if (samples.isEmpty()) {
      return Result.failure(IllegalArgumentException("Audio buffer is empty"))
    }
    if (simulatedLatencyMs > 0L) delay(simulatedLatencyMs)

    val chunks = AudioChunker.chunkForInference(samples, sampleRateHz)
    val rms = AudioChunker.computeRms(samples)
    val zcr = computeZeroCrossingRate(samples)

    val result = when {
      hintKey == "issue_urgent" || rms >= 0.40f -> buildResult(
        category = MemoCategory.ISSUE_ALERT,
        probs = mapOf(
          MemoCategory.ISSUE_ALERT to 0.84f,
          MemoCategory.ACTION_ITEM to 0.10f,
          MemoCategory.REMINDER to 0.04f,
          MemoCategory.IDEA_NOTE to 0.02f,
        ),
        expectedScore = 2.74f,
        urgencyProbs = listOf(0.02f, 0.06f, 0.18f, 0.74f),
        hasDeadline = true,
        deadlineProb = 0.89f,
        categoryConf = 0.86f,
        deadlineConf = 0.78f,
        chunks = chunks.size,
      )

      hintKey == "reminder" || (rms in 0.28f..0.40f && zcr > 0.028f) -> buildResult(
        category = MemoCategory.REMINDER,
        probs = mapOf(
          MemoCategory.REMINDER to 0.78f,
          MemoCategory.ACTION_ITEM to 0.14f,
          MemoCategory.ISSUE_ALERT to 0.05f,
          MemoCategory.IDEA_NOTE to 0.03f,
        ),
        expectedScore = 1.92f,
        urgencyProbs = listOf(0.05f, 0.24f, 0.45f, 0.26f),
        hasDeadline = true,
        deadlineProb = 0.83f,
        categoryConf = 0.76f,
        deadlineConf = 0.66f,
        chunks = chunks.size,
      )

      hintKey == "action_item" || rms in 0.20f..0.40f -> buildResult(
        category = MemoCategory.ACTION_ITEM,
        probs = mapOf(
          MemoCategory.ACTION_ITEM to 0.81f,
          MemoCategory.REMINDER to 0.11f,
          MemoCategory.IDEA_NOTE to 0.05f,
          MemoCategory.ISSUE_ALERT to 0.03f,
        ),
        expectedScore = 1.38f,
        urgencyProbs = listOf(0.14f, 0.44f, 0.32f, 0.10f),
        hasDeadline = false,
        deadlineProb = 0.22f,
        categoryConf = 0.79f,
        deadlineConf = 0.64f,
        chunks = chunks.size,
      )

      hintKey == "ambiguous_review" || rms < 0.11f -> buildResult(
        category = MemoCategory.ACTION_ITEM,
        probs = mapOf(
          MemoCategory.ACTION_ITEM to 0.41f,
          MemoCategory.REMINDER to 0.36f,
          MemoCategory.IDEA_NOTE to 0.15f,
          MemoCategory.ISSUE_ALERT to 0.08f,
        ),
        expectedScore = 1.48f,
        urgencyProbs = listOf(0.18f, 0.34f, 0.30f, 0.18f),
        hasDeadline = false,
        deadlineProb = 0.51f,
        categoryConf = 0.34f,
        deadlineConf = 0.38f,
        chunks = chunks.size,
      )

      else -> buildResult(
        category = MemoCategory.IDEA_NOTE,
        probs = mapOf(
          MemoCategory.IDEA_NOTE to 0.85f,
          MemoCategory.ACTION_ITEM to 0.09f,
          MemoCategory.REMINDER to 0.04f,
          MemoCategory.ISSUE_ALERT to 0.02f,
        ),
        expectedScore = 0.42f,
        urgencyProbs = listOf(0.66f, 0.27f, 0.06f, 0.01f),
        hasDeadline = false,
        deadlineProb = 0.09f,
        categoryConf = 0.84f,
        deadlineConf = 0.82f,
        chunks = chunks.size,
      )
    }

    return Result.success(result)
  }

  override fun isReady(): Boolean = ready

  override fun close() {
    ready = false
    _state.value = DecisionEngineState.Uninitialized
  }

  private fun buildResult(
    category: MemoCategory,
    probs: Map<MemoCategory, Float>,
    expectedScore: Float,
    urgencyProbs: List<Float>,
    hasDeadline: Boolean,
    deadlineProb: Float,
    categoryConf: Float,
    deadlineConf: Float,
    chunks: Int,
  ): TriageResult {
    val confidence = minOf(categoryConf, deadlineConf)
    val needsReview = categoryConf < TriageResult.REVIEW_CONFIDENCE_THRESHOLD ||
      deadlineConf < TriageResult.REVIEW_CONFIDENCE_THRESHOLD
    return TriageResult(
      category = category,
      categoryProbabilities = probs,
      expectedScore = expectedScore,
      urgencyProbabilities = urgencyProbs,
      hasDeadline = hasDeadline,
      deadlineProbability = deadlineProb,
      categoryConfidence = categoryConf,
      deadlineConfidence = deadlineConf,
      confidence = confidence,
      needsReview = needsReview,
      inferenceLatencyMs = simulatedLatencyMs.coerceAtLeast(18L),
      chunkCount = chunks,
      engineName = "FakeDecisionEngine (Simulator)",
    )
  }

  private fun computeZeroCrossingRate(samples: FloatArray): Float {
    if (samples.size < 2) return 0f
    var crossings = 0
    for (i in 1 until samples.size) {
      if ((samples[i - 1] >= 0f && samples[i] < 0f) || (samples[i - 1] < 0f && samples[i] >= 0f)) {
        crossings++
      }
    }
    return abs(crossings.toFloat() / samples.size.toFloat())
  }
}
