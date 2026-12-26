package com.agnanp.tono.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class WavAndChunkerTest {

  @Test
  fun wavRoundTripPreservesSamplesAndDuration() {
    val sampleRate = AudioConfig.SAMPLE_RATE_HZ
    val original = FloatArray(sampleRate) { i ->
      (0.5 * sin(2.0 * PI * 440.0 * i / sampleRate)).toFloat()
    }
    val tempFile = File.createTempFile("tono_test_", ".wav")
    try {
      WavFileWriter.writeFloatSamples(tempFile, original, sampleRate)
      assertTrue(tempFile.length() == 44L + sampleRate * 2L)

      val decoded = WavFileWriter.readWavFile(tempFile)
      assertEquals(sampleRate, decoded.sampleRateHz)
      assertEquals(1_000L, decoded.durationMs)
      assertEquals(original.size, decoded.samples.size)

      for (i in 0 until original.size step 100) {
        assertTrue(
          "Sample $i drifted beyond 16-bit quantization tolerance",
          abs(original[i] - decoded.samples[i]) < 0.001f,
        )
      }
    } finally {
      tempFile.delete()
    }
  }

  @Test
  fun chunkerSplitsLongAudioAtSilenceValleyBetween15And30Seconds() {
    val sr = AudioConfig.SAMPLE_RATE_HZ
    val totalSeconds = 45
    val samples = FloatArray(totalSeconds * sr) { i ->
      val sec = i / sr
      // Place a 1-second silence valley at t = 22s (between 15s and 30s)
      if (sec == 22) 0.001f else 0.45f * sin(2.0 * PI * 300.0 * i / sr).toFloat()
    }

    val chunks = AudioChunker.chunkForInference(samples, sr)
    assertEquals(2, chunks.size)

    val firstDurationSec = chunks[0].size.toFloat() / sr
    assertTrue("Expected split near 22s silence valley, got ${firstDurationSec}s", firstDurationSec in 21.5f..23.5f)
    assertEquals(samples.size, chunks.sumOf { it.size })
  }

  @Test
  fun chunkerLeavesShortClipsIntact() {
    val samples = FloatArray(10 * AudioConfig.SAMPLE_RATE_HZ) { 0.2f }
    val chunks = AudioChunker.chunkForInference(samples)
    assertEquals(1, chunks.size)
    assertEquals(samples.size, chunks[0].size)
  }
}
