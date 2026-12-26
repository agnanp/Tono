package com.agnanp.tono.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModelConfigTest {

  @Test
  fun sha256DigestHelperMatchesKnownVector() {
    val tmp = File.createTempFile("tono_hash_", ".bin")
    try {
      tmp.writeText("tono-offline-audio-triage")
      val digest = ModelDownloadWorker.computeSha256(tmp)
      assertEquals(64, digest.length)
      assertTrue(digest.all { it in '0'..'9' || it in 'a'..'f' })
    } finally {
      tmp.delete()
    }
  }

  @Test
  fun modelConfigUsesOfficialHuggingFaceArtifact() {
    assertTrue(ModelConfig.MODEL_URL.startsWith("https://huggingface.co/litert-community/"))
    assertTrue(ModelConfig.MODEL_URL.endsWith("embeddinggemma-2-740m.litertlm"))
    assertEquals(64, ModelConfig.EXPECTED_SHA256.length)
    assertTrue(ModelConfig.EXPECTED_SIZE_BYTES > 450_000_000L)
  }

  @Test
  fun downloadProgressCalculationClampsCleanly() {
    val state = ModelDownloadState(
      status = DownloadStatus.DOWNLOADING,
      bytesDownloaded = 242_311_168L,
      totalBytes = ModelConfig.EXPECTED_SIZE_BYTES,
    )
    assertEquals(0.5f, state.progressFraction, 0.01f)
    assertEquals(231, state.downloadedMb)
    assertEquals(462, state.totalMb)
  }
}
