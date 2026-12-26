package com.agnanp.tono.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

data class RecordingLiveState(
  val isRecording: Boolean = false,
  val elapsedMs: Long = 0L,
  val waveformBars: List<Float> = List(WAVEFORM_BAR_COUNT) { 0.06f },
  val activeChunkIndex: Int = 1,
  val errorMessage: String? = null,
) {
  companion object {
    const val WAVEFORM_BAR_COUNT = 48
  }
}

data class CapturedAudio(
  val samples: FloatArray,
  val durationMs: Long,
  val sampleRateHz: Int = AudioConfig.SAMPLE_RATE_HZ,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is CapturedAudio) return false
    return durationMs == other.durationMs &&
      sampleRateHz == other.sampleRateHz &&
      samples.contentEquals(other.samples)
  }

  override fun hashCode(): Int {
    var result = samples.contentHashCode()
    result = 31 * result + durationMs.hashCode()
    result = 31 * result + sampleRateHz
    return result
  }
}

/**
 * Captures 16 kHz mono PCM_16BIT audio via Android's [AudioRecord], streaming normalized
 * amplitude bars for the live waveform UI and returning normalized [-1.0, 1.0] FloatArray samples.
 */
class AudioCaptureManager {

  private val _liveState = MutableStateFlow(RecordingLiveState())
  val liveState: StateFlow<RecordingLiveState> = _liveState.asStateFlow()

  private var audioRecord: AudioRecord? = null
  private var captureJob: Job? = null
  private val sampleChunks = mutableListOf<FloatArray>()
  private var totalSampleCount: Int = 0
  private var startTimeMs: Long = 0L

  @SuppressLint("MissingPermission")
  fun startRecording(scope: CoroutineScope): Boolean {
    if (_liveState.value.isRecording) return true

    val minBufferBytes = AudioRecord.getMinBufferSize(
      AudioConfig.SAMPLE_RATE_HZ,
      AudioFormat.CHANNEL_IN_MONO,
      AudioFormat.ENCODING_PCM_16BIT,
    )
    if (minBufferBytes == AudioRecord.ERROR || minBufferBytes == AudioRecord.ERROR_BAD_VALUE) {
      _liveState.update {
        it.copy(
          isRecording = false,
          errorMessage = "16 kHz mono AudioRecord is unavailable on this device/simulator. Use the Debug QA Fixture Drawer to inject WAV clips.",
        )
      }
      return false
    }

    val bufferBytes = maxOf(minBufferBytes * 2, AudioConfig.SAMPLE_RATE_HZ / 5 * 2) // >= 200 ms buffer
    val recorder = try {
      AudioRecord(
        MediaRecorder.AudioSource.VOICE_RECOGNITION,
        AudioConfig.SAMPLE_RATE_HZ,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
        bufferBytes,
      )
    } catch (t: Throwable) {
      _liveState.update {
        it.copy(
          isRecording = false,
          errorMessage = "Could not initialize microphone: ${t.message}",
        )
      }
      return false
    }

    if (recorder.state != AudioRecord.STATE_INITIALIZED) {
      recorder.release()
      _liveState.update {
        it.copy(
          isRecording = false,
          errorMessage = "Microphone hardware failed to initialize. In apksim, use the QA Fixture Drawer.",
        )
      }
      return false
    }

    synchronized(sampleChunks) {
      sampleChunks.clear()
      totalSampleCount = 0
    }
    startTimeMs = System.currentTimeMillis()
    audioRecord = recorder

    try {
      recorder.startRecording()
    } catch (t: Throwable) {
      recorder.release()
      audioRecord = null
      _liveState.update {
        it.copy(isRecording = false, errorMessage = "Unable to start recording: ${t.message}")
      }
      return false
    }

    _liveState.value = RecordingLiveState(
      isRecording = true,
      elapsedMs = 0L,
      waveformBars = List(RecordingLiveState.WAVEFORM_BAR_COUNT) { 0.06f },
      activeChunkIndex = 1,
      errorMessage = null,
    )

    captureJob = scope.launch(Dispatchers.IO) {
      val readChunk = ShortArray(1600) // 100 ms frames at 16 kHz
      val maxSamples = AudioConfig.MAX_SINGLE_CALL_SECONDS * AudioConfig.SAMPLE_RATE_HZ
      while (isActive && _liveState.value.isRecording) {
        val read = recorder.read(readChunk, 0, readChunk.size)
        if (read > 0) {
          val normalized = WavFileWriter.pcm16ToNormalizedFloats(readChunk, read)
          val rms = AudioChunker.computeRms(normalized)
          val visualAmp = (rms * 4.2f).coerceIn(0.06f, 1.0f)

          val accumulatedSamples = synchronized(sampleChunks) {
            val roomLeft = (maxSamples - totalSampleCount).coerceAtLeast(0)
            if (roomLeft > 0) {
              val slice = if (normalized.size <= roomLeft) normalized else normalized.copyOf(roomLeft)
              sampleChunks += slice
              totalSampleCount += slice.size
            }
            totalSampleCount
          }

          val elapsedMs = (accumulatedSamples.toLong() * 1000L) / AudioConfig.SAMPLE_RATE_HZ
          val chunkIdx = ((elapsedMs / (AudioConfig.MAX_CHUNK_SECONDS * 1000L)).toInt() + 1)

          _liveState.update { current ->
            val shifted = current.waveformBars.drop(1) + visualAmp
            current.copy(
              elapsedMs = elapsedMs,
              waveformBars = shifted,
              activeChunkIndex = chunkIdx,
            )
          }

          if (accumulatedSamples >= maxSamples) {
            break
          }
        } else if (read < 0) {
          _liveState.update {
            it.copy(errorMessage = "AudioRecord read error ($read)")
          }
          break
        }
      }
    }

    return true
  }

  suspend fun stopAndCollect(): CapturedAudio? {
    _liveState.update { it.copy(isRecording = false) }
    val recorder = audioRecord
    audioRecord = null
    try {
      recorder?.stop()
    } catch (_: Throwable) {
      // Ignore if AudioRecord was already stopped
    }
    captureJob?.join()
    captureJob = null
    try {
      recorder?.release()
    } catch (_: Throwable) {
      // Ignore release errors
    }

    val merged = synchronized(sampleChunks) {
      if (totalSampleCount <= 0) {
        null
      } else {
        val out = FloatArray(totalSampleCount)
        var offset = 0
        for (chunk in sampleChunks) {
          val copyLen = min(chunk.size, out.size - offset)
          chunk.copyInto(out, destinationOffset = offset, startIndex = 0, endIndex = copyLen)
          offset += copyLen
        }
        sampleChunks.clear()
        totalSampleCount = 0
        out
      }
    }

    _liveState.value = RecordingLiveState()
    if (merged == null || merged.size < AudioConfig.SAMPLE_RATE_HZ / 10) {
      return null
    }
    val durationMs = (merged.size.toLong() * 1000L) / AudioConfig.SAMPLE_RATE_HZ
    return CapturedAudio(samples = merged, durationMs = durationMs)
  }

  fun cancelRecording() {
    _liveState.update { it.copy(isRecording = false) }
    captureJob?.cancel()
    captureJob = null
    val recorder = audioRecord
    audioRecord = null
    try {
      recorder?.stop()
    } catch (_: Throwable) {
    }
    try {
      recorder?.release()
    } catch (_: Throwable) {
    }
    synchronized(sampleChunks) {
      sampleChunks.clear()
      totalSampleCount = 0
    }
    _liveState.value = RecordingLiveState()
  }
}
