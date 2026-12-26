package com.agnanp.tono.download

import android.content.Context
import java.io.File

/**
 * Artifact metadata for EmbeddingGemma 2 (740M) LiteRT-LM (Apache 2.0) hosted on Hugging Face.
 * Zero-egress privacy: this URL is the sole external network endpoint used by Tono.
 */
object ModelConfig {
  const val MODEL_DISPLAY_NAME: String = "EmbeddingGemma 2 (740M)"
  const val MODEL_FILENAME: String = "embeddinggemma-2-740m.litertlm"
  const val MODEL_PART_FILENAME: String = "embeddinggemma-2-740m.litertlm.part"
  const val MODEL_URL: String =
    "https://huggingface.co/litert-community/embeddinggemma-2-740m-litert-lm/resolve/main/embeddinggemma-2-740m.litertlm"

  // Exact byte length & SHA-256 digest from Hugging Face litert-community/embeddinggemma-2-740m-litert-lm
  const val EXPECTED_SIZE_BYTES: Long = 484_622_336L
  const val EXPECTED_SHA256: String =
    "e7a8a2204b91e0f96e92960e84a09a89212e1633dcb7575a9bf3378b4df77f4c"

  const val MIN_FREE_STORAGE_BYTES: Long = 1_073_741_824L // 1 GB
  const val RAM_WARNING_BYTES: Long = 6L * 1024L * 1024L * 1024L // 6 GB
  const val RAM_RECOMMENDED_BYTES: Long = 8L * 1024L * 1024L * 1024L // 8 GB
  const val PEAK_MODEL_RAM_BYTES: Long = 567L * 1024L * 1024L // ~567 MB peak multimodal RAM
  const val MIN_AVAILABLE_RAM_TO_LOAD_BYTES: Long = 640L * 1024L * 1024L

  const val UNIQUE_DOWNLOAD_WORK_NAME: String = "tono_model_download"

  fun modelsDir(context: Context): File = File(context.filesDir, "models")

  fun modelFile(context: Context): File = File(modelsDir(context), MODEL_FILENAME)

  fun partFile(context: Context): File = File(modelsDir(context), MODEL_PART_FILENAME)
}
