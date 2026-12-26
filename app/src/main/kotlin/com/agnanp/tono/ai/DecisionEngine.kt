package com.agnanp.tono.ai

import com.agnanp.tono.audio.AudioConfig
import kotlinx.coroutines.flow.StateFlow
import java.io.Closeable

/**
 * Abstract ML inference contract decoupling app business logic from the underlying
 * MediaPipe DecisionMaker / LiteRT runtime (enabling deterministic [FakeDecisionEngine]
 * execution in apksim.dev and tests).
 */
interface DecisionEngine : Closeable {
  val state: StateFlow<DecisionEngineState>
  val isSimulated: Boolean

  suspend fun initialize(
    modelPath: String,
    delegate: HardwareDelegate = HardwareDelegate.CPU,
  ): Result<Unit>

  suspend fun evaluateAudio(
    samples: FloatArray,
    sampleRateHz: Int = AudioConfig.SAMPLE_RATE_HZ,
    hintKey: String? = null,
  ): Result<TriageResult>

  fun isReady(): Boolean

  override fun close()
}
