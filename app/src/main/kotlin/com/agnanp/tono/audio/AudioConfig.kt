package com.agnanp.tono.audio

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Audio capture and chunking configuration aligned with EmbeddingGemma 2 (740M):
 * - 16,000 Hz mono PCM normalized to [-1.0, 1.0]
 * - 15-30s silence-aware chunking for sharper vocal tone & urgency scoring
 */
object AudioConfig {
  const val SAMPLE_RATE_HZ: Int = 16_000
  const val CHANNEL_COUNT: Int = 1
  const val BITS_PER_SAMPLE: Int = 16
  const val MIN_CHUNK_SECONDS: Int = 15
  const val MAX_CHUNK_SECONDS: Int = 30
  const val MAX_SINGLE_CALL_SECONDS: Int = 320 // < 8,192 tokens @ 25 tokens/sec (~327s)
  const val SILENCE_RMS_THRESHOLD: Float = 0.018f
  const val SILENCE_WINDOW_MS: Int = 250
}

/**
 * Splits normalized 16 kHz mono PCM audio into 15-30 second segments when a clip exceeds 30 seconds,
 * preferring low-energy silence valleys between [AudioConfig.MIN_CHUNK_SECONDS] and
 * [AudioConfig.MAX_CHUNK_SECONDS] for clean tone boundaries.
 */
object AudioChunker {

  fun chunkForInference(
    samples: FloatArray,
    sampleRateHz: Int = AudioConfig.SAMPLE_RATE_HZ,
    minChunkSeconds: Int = AudioConfig.MIN_CHUNK_SECONDS,
    maxChunkSeconds: Int = AudioConfig.MAX_CHUNK_SECONDS,
  ): List<FloatArray> {
    if (samples.isEmpty()) return emptyList()

    val maxChunkSamples = maxChunkSeconds * sampleRateHz
    if (samples.size <= maxChunkSamples) {
      return listOf(samples)
    }

    val minChunkSamples = minChunkSeconds * sampleRateHz
    val windowSamples = (sampleRateHz * AudioConfig.SILENCE_WINDOW_MS) / 1000
    val stepSamples = (windowSamples / 2).coerceAtLeast(1)

    val chunks = mutableListOf<FloatArray>()
    var start = 0

    while (start < samples.size) {
      val remaining = samples.size - start
      if (remaining <= maxChunkSamples) {
        chunks += samples.copyOfRange(start, samples.size)
        break
      }

      val searchStart = start + minChunkSamples
      val searchEnd = min(start + maxChunkSamples, samples.size - windowSamples)
      val splitIndex = findBestSilenceSplit(samples, searchStart, searchEnd, windowSamples, stepSamples)
        ?: (start + maxChunkSamples)

      chunks += samples.copyOfRange(start, splitIndex)
      start = splitIndex
    }

    return chunks
  }

  private fun findBestSilenceSplit(
    samples: FloatArray,
    searchStart: Int,
    searchEnd: Int,
    windowSamples: Int,
    stepSamples: Int,
  ): Int? {
    if (searchStart >= searchEnd || windowSamples <= 0) return null

    var bestRms = Float.MAX_VALUE
    var bestCenter = -1
    var cursor = searchStart

    while (cursor <= searchEnd) {
      val end = min(cursor + windowSamples, samples.size)
      val rms = computeRms(samples, cursor, end)
      if (rms < bestRms) {
        bestRms = rms
        bestCenter = cursor + (end - cursor) / 2
      }
      cursor += stepSamples
    }

    return if (bestCenter > searchStart && bestRms <= AudioConfig.SILENCE_RMS_THRESHOLD * 2.5f) {
      bestCenter
    } else if (bestCenter > searchStart) {
      bestCenter
    } else {
      null
    }
  }

  fun computeRms(samples: FloatArray, start: Int = 0, end: Int = samples.size): Float {
    val count = (end - start).coerceAtLeast(0)
    if (count == 0) return 0f
    var sumSquares = 0.0
    for (i in start until end) {
      val s = samples[i].toDouble()
      sumSquares += s * s
    }
    return sqrt(sumSquares / count).toFloat()
  }

  fun computePeakAmplitude(samples: FloatArray, start: Int = 0, end: Int = samples.size): Float {
    var peak = 0f
    for (i in start until end) {
      val v = abs(samples[i])
      if (v > peak) peak = v
    }
    return peak
  }
}
