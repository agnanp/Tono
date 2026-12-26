package com.agnanp.tono.ai

import android.content.Context
import android.os.SystemClock
import com.agnanp.tono.audio.AudioChunker
import com.google.mediapipe.tasks.decision.DecisionContext
import com.google.mediapipe.tasks.decision.DecisionMaker
import com.google.mediapipe.tasks.decision.DecisionMakerDelegate
import com.google.mediapipe.tasks.decision.DecisionMakerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Production on-device [DecisionEngine] wrapping MediaPipe DecisionMaker +
 * EmbeddingGemma 2 (740M) `.litertlm`.
 *
 * Lifecycle:
 * 1. [initialize]: Creates `DecisionMaker` from the downloaded `.litertlm` path with CPU
 *    (default) or optional GPU delegate, then invokes `prewarmJson(TriageSchema.SCHEMA_JSON)`
 *    once to embed and centroid-whiten all candidate descriptions up front.
 * 2. [evaluateAudio]: Chunks recordings > 30s into 15-30s segments, builds a multimodal
 *    `DecisionContext(audioSamples, audioSampleRate = 16_000)` per segment, and invokes
 *    `decisionMaker.evaluateJson(audioContext, TriageSchema.SCHEMA_JSON)`.
 * 3. [close]: Releases native ~567 MB peak multimodal RAM during app background transitions.
 */
class MediaPipeDecisionEngine(
  private val appContext: Context,
) : DecisionEngine {

  private val mutex = Mutex()
  private var decisionMaker: DecisionMaker? = null
  private var loadedModelPath: String? = null
  private var activeDelegate: HardwareDelegate = HardwareDelegate.CPU

  private val _state = MutableStateFlow<DecisionEngineState>(DecisionEngineState.Uninitialized)
  override val state: StateFlow<DecisionEngineState> = _state.asStateFlow()
  override val isSimulated: Boolean = false

  override suspend fun initialize(
    modelPath: String,
    delegate: HardwareDelegate,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    mutex.withLock {
      if (decisionMaker != null && loadedModelPath == modelPath && activeDelegate == delegate) {
        return@withContext Result.success(Unit)
      }

      val modelFile = File(modelPath)
      if (!modelFile.exists() || modelFile.length() <= 0L) {
        val msg = "Model weights not found at $modelPath"
        _state.value = DecisionEngineState.Error(msg)
        return@withContext Result.failure(IllegalStateException(msg))
      }

      _state.value = DecisionEngineState.Loading
      releaseLocked()

      return@withContext runCatching {
        val mpDelegate = when (delegate) {
          HardwareDelegate.CPU -> DecisionMakerDelegate.CPU
          HardwareDelegate.GPU -> DecisionMakerDelegate.GPU
        }
        val options = DecisionMakerOptions.builder()
          .setModelPath(modelFile.absolutePath)
          .setMaxNumTokens(8_192)
          .setDelegate(mpDelegate)
          .build()

        val maker = DecisionMaker.createFromOptions(appContext, options)
        val prewarmStart = SystemClock.elapsedRealtime()
        maker.prewarmJson(TriageSchema.SCHEMA_JSON)
        val prewarmMs = SystemClock.elapsedRealtime() - prewarmStart

        decisionMaker = maker
        loadedModelPath = modelPath
        activeDelegate = delegate
        _state.value = DecisionEngineState.Ready(
          engineName = "EmbeddingGemma 2 (740M)",
          delegate = delegate,
          prewarmMs = prewarmMs,
          isSimulated = false,
        )
      }.onFailure { err ->
        releaseLocked()
        _state.value = DecisionEngineState.Error(
          err.message ?: "Failed to initialize MediaPipe DecisionMaker",
        )
      }
    }
  }

  override suspend fun evaluateAudio(
    samples: FloatArray,
    sampleRateHz: Int,
    hintKey: String?,
  ): Result<TriageResult> = withContext(Dispatchers.Default) {
    mutex.withLock {
      val maker = decisionMaker
        ?: return@withContext Result.failure(IllegalStateException("DecisionMaker is not initialized"))

      if (samples.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("Audio buffer is empty"))
      }

      return@withContext runCatching {
        val startMs = SystemClock.elapsedRealtime()
        val segments = AudioChunker.chunkForInference(samples, sampleRateHz)
        val segmentResults = segments.map { segment ->
          val audioContext = DecisionContext(
            audioSamples = segment,
            audioSampleRate = sampleRateHz,
          )
          val segStart = SystemClock.elapsedRealtime()
          val rawJson = maker.evaluateJson(audioContext, TriageSchema.SCHEMA_JSON)
          val segLatency = SystemClock.elapsedRealtime() - segStart
          DecisionJsonParser.parseEvaluateJson(
            rawJson = rawJson,
            inferenceLatencyMs = segLatency,
            chunkCount = 1,
            engineName = "EmbeddingGemma 2 (${activeDelegate.label})",
          )
        }
        val totalLatency = SystemClock.elapsedRealtime() - startMs
        DecisionJsonParser.aggregateChunkResults(segmentResults, totalLatency)
      }
    }
  }

  override fun isReady(): Boolean = decisionMaker != null && _state.value is DecisionEngineState.Ready

  override fun close() {
    val toClose = decisionMaker
    decisionMaker = null
    loadedModelPath = null
    try {
      toClose?.close()
    } catch (_: Throwable) {
      // Ignore native close issues on teardown
    }
    _state.value = DecisionEngineState.Uninitialized
  }

  private fun releaseLocked() {
    try {
      decisionMaker?.close()
    } catch (_: Throwable) {
    }
    decisionMaker = null
    loadedModelPath = null
  }
}
