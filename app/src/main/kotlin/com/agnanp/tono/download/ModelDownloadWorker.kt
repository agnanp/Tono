package com.agnanp.tono.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that downloads `embeddinggemma-2-740m.litertlm` (485 MB) from Hugging Face
 * with:
 * - HTTP `Range` request resume on a `.part` file
 * - Low-storage pre-flight and in-flight guards (>= 1 GB required)
 * - Streaming SHA-256 integrity verification before atomic rename
 */
class ModelDownloadWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
    val modelUrl = inputData.getString(KEY_URL) ?: ModelConfig.MODEL_URL
    val expectedSha256 = inputData.getString(KEY_EXPECTED_SHA256) ?: ModelConfig.EXPECTED_SHA256
    val expectedSize = inputData.getLong(KEY_EXPECTED_SIZE, ModelConfig.EXPECTED_SIZE_BYTES)
    val verifySha = inputData.getBoolean(KEY_VERIFY_SHA256, true)

    val finalFile = ModelConfig.modelFile(applicationContext)
    val partFile = ModelConfig.partFile(applicationContext)
    finalFile.parentFile?.mkdirs()

    if (finalFile.exists() && finalFile.length() == expectedSize) {
      if (!verifySha || computeSha256(finalFile).equals(expectedSha256, ignoreCase = true)) {
        setProgress(progressData(expectedSize, expectedSize, STATUS_COMPLETED))
        return@withContext Result.success(workDataOf(KEY_OUTPUT_PATH to finalFile.absolutePath))
      } else {
        finalFile.delete()
      }
    }

    var existingBytes = if (partFile.exists()) partFile.length() else 0L
    val availableBytes = DeviceCompatibility.queryFreeStorageBytes(applicationContext.filesDir)
    val remainingNeeded = (expectedSize - existingBytes).coerceAtLeast(0L)
    if (availableBytes < remainingNeeded + SAFETY_STORAGE_BUFFER_BYTES ||
      (availableBytes + existingBytes) < ModelConfig.MIN_FREE_STORAGE_BYTES
    ) {
      return@withContext Result.failure(
        workDataOf(KEY_ERROR to "Insufficient storage: at least 1 GB free space is required to download EmbeddingGemma 2."),
      )
    }

    val requestBuilder = Request.Builder()
      .url(modelUrl)
      .header("User-Agent", "Tono-Android/1.0")
    if (existingBytes > 0L) {
      requestBuilder.header("Range", "bytes=$existingBytes-")
    }

    val response = try {
      client.newCall(requestBuilder.build()).execute()
    } catch (t: Throwable) {
      return@withContext Result.failure(
        workDataOf(KEY_ERROR to "Network error while contacting Hugging Face: ${t.message ?: "offline"}"),
      )
    }

    response.use { resp ->
      when (resp.code) {
        206 -> {
          // Resumed partial content cleanly
        }
        200 -> {
          // Server ignored Range header; restart partial file from 0
          existingBytes = 0L
          if (partFile.exists()) partFile.delete()
        }
        416 -> {
          // Range not satisfiable: check if file is already complete
          if (partFile.exists() && partFile.length() >= expectedSize) {
            return@withContext verifyAndCommit(partFile, finalFile, expectedSha256, expectedSize, verifySha)
          }
          partFile.delete()
          return@withContext Result.retry()
        }
        else -> {
          return@withContext Result.failure(
            workDataOf(KEY_ERROR to "Download failed with HTTP ${resp.code} (${resp.message})"),
          )
        }
      }

      val body = resp.body ?: return@withContext Result.failure(
        workDataOf(KEY_ERROR to "Empty response body from model host"),
      )

      val contentLength = body.contentLength()
      val totalBytes = when {
        resp.code == 206 && contentLength > 0L -> existingBytes + contentLength
        contentLength > 0L -> contentLength
        else -> expectedSize
      }

      setProgress(progressData(existingBytes, totalBytes, STATUS_DOWNLOADING))

      var downloaded = existingBytes
      var lastEmitTimeMs = 0L
      val buffer = ByteArray(64 * 1024)

      try {
        FileOutputStream(partFile, resp.code == 206).use { out ->
          body.byteStream().use { input ->
            while (true) {
              ensureActive()
              val read = input.read(buffer)
              if (read == -1) break
              out.write(buffer, 0, read)
              downloaded += read

              val now = System.currentTimeMillis()
              if (now - lastEmitTimeMs >= 250L || downloaded >= totalBytes) {
                lastEmitTimeMs = now
                setProgress(progressData(downloaded, totalBytes, STATUS_DOWNLOADING))
              }
            }
            out.fd.sync()
          }
        }
      } catch (t: Throwable) {
        if (isStopped) {
          // Keep .part file on disk for Range resume!
          return@withContext Result.failure(workDataOf(KEY_ERROR to "Download paused"))
        }
        return@withContext Result.failure(
          workDataOf(KEY_ERROR to "Download interrupted: ${t.message ?: "connection lost"}"),
        )
      }

      return@withContext verifyAndCommit(partFile, finalFile, expectedSha256, totalBytes, verifySha)
    }
  }

  private suspend fun verifyAndCommit(
    partFile: File,
    finalFile: File,
    expectedSha256: String,
    totalBytes: Long,
    verifySha: Boolean,
  ): Result {
    setProgress(progressData(partFile.length(), totalBytes, STATUS_VERIFYING))
    if (verifySha && expectedSha256.isNotBlank()) {
      val actualHash = computeSha256(partFile)
      if (!actualHash.equals(expectedSha256, ignoreCase = true)) {
        partFile.delete()
        return Result.failure(
          workDataOf(
            KEY_ERROR to "SHA-256 integrity check failed (expected ${expectedSha256.take(12)}…, got ${actualHash.take(12)}…). Please retry.",
          ),
        )
      }
    }

    if (finalFile.exists()) finalFile.delete()
    val renamed = partFile.renameTo(finalFile)
    if (!renamed) {
      partFile.copyTo(finalFile, overwrite = true)
      partFile.delete()
    }

    setProgress(progressData(finalFile.length(), finalFile.length(), STATUS_COMPLETED))
    return Result.success(workDataOf(KEY_OUTPUT_PATH to finalFile.absolutePath))
  }

  private fun progressData(downloaded: Long, total: Long, status: String) = workDataOf(
    KEY_BYTES_DOWNLOADED to downloaded,
    KEY_TOTAL_BYTES to total,
    KEY_STATUS to status,
  )

  companion object {
    const val KEY_URL = "model_url"
    const val KEY_EXPECTED_SHA256 = "expected_sha256"
    const val KEY_EXPECTED_SIZE = "expected_size"
    const val KEY_VERIFY_SHA256 = "verify_sha256"
    const val KEY_BYTES_DOWNLOADED = "bytes_downloaded"
    const val KEY_TOTAL_BYTES = "total_bytes"
    const val KEY_STATUS = "status"
    const val KEY_ERROR = "error"
    const val KEY_OUTPUT_PATH = "output_path"

    const val STATUS_DOWNLOADING = "downloading"
    const val STATUS_VERIFYING = "verifying"
    const val STATUS_COMPLETED = "completed"

    private const val SAFETY_STORAGE_BUFFER_BYTES = 128L * 1024L * 1024L // 128 MB headroom

    fun computeSha256(file: File): String {
      val digest = MessageDigest.getInstance("SHA-256")
      val buffer = ByteArray(128 * 1024)
      FileInputStream(file).use { fis ->
        while (true) {
          val read = fis.read(buffer)
          if (read <= 0) break
          digest.update(buffer, 0, read)
        }
      }
      return digest.digest().joinToString("") { "%02x".format(it) }
    }
  }
}
