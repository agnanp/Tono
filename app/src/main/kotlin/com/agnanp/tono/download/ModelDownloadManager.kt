package com.agnanp.tono.download

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class DownloadStatus {
  NOT_STARTED,
  QUEUED,
  DOWNLOADING,
  PAUSED,
  VERIFYING,
  READY,
  FAILED,
}

data class ModelDownloadState(
  val status: DownloadStatus = DownloadStatus.NOT_STARTED,
  val bytesDownloaded: Long = 0L,
  val totalBytes: Long = ModelConfig.EXPECTED_SIZE_BYTES,
  val errorMessage: String? = null,
) {
  val progressFraction: Float
    get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

  val downloadedMb: Int
    get() = (bytesDownloaded / (1024L * 1024L)).toInt()

  val totalMb: Int
    get() = (totalBytes / (1024L * 1024L)).toInt()
}

/**
 * Coordinates resumable background model downloads via WorkManager.
 */
class ModelDownloadManager(private val appContext: Context) {

  private val workManager: WorkManager by lazy { WorkManager.getInstance(appContext) }

  fun isModelReady(): Boolean {
    val file = ModelConfig.modelFile(appContext)
    return file.exists() && file.length() > 0L
  }

  fun modelFilePath(): String = ModelConfig.modelFile(appContext).absolutePath

  fun startOrResume() {
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .setRequiresStorageNotLow(true)
      .build()

    val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
      .setConstraints(constraints)
      .setInputData(
        workDataOf(
          ModelDownloadWorker.KEY_URL to ModelConfig.MODEL_URL,
          ModelDownloadWorker.KEY_EXPECTED_SHA256 to ModelConfig.EXPECTED_SHA256,
          ModelDownloadWorker.KEY_EXPECTED_SIZE to ModelConfig.EXPECTED_SIZE_BYTES,
          ModelDownloadWorker.KEY_VERIFY_SHA256 to true,
        ),
      )
      .build()

    workManager.enqueueUniqueWork(
      ModelConfig.UNIQUE_DOWNLOAD_WORK_NAME,
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  fun pause() {
    workManager.cancelUniqueWork(ModelConfig.UNIQUE_DOWNLOAD_WORK_NAME)
  }

  fun deleteModel() {
    workManager.cancelUniqueWork(ModelConfig.UNIQUE_DOWNLOAD_WORK_NAME)
    ModelConfig.modelFile(appContext).delete()
    ModelConfig.partFile(appContext).delete()
  }

  fun observeDownloadState(): Flow<ModelDownloadState> {
    return workManager
      .getWorkInfosForUniqueWorkFlow(ModelConfig.UNIQUE_DOWNLOAD_WORK_NAME)
      .map { infos -> mapWorkInfosToState(infos) }
  }

  private fun mapWorkInfosToState(infos: List<WorkInfo>): ModelDownloadState {
    val finalFile = ModelConfig.modelFile(appContext)
    if (finalFile.exists() && finalFile.length() > 0L) {
      return ModelDownloadState(
        status = DownloadStatus.READY,
        bytesDownloaded = finalFile.length(),
        totalBytes = finalFile.length(),
      )
    }

    val partBytes = ModelConfig.partFile(appContext).takeIf { it.exists() }?.length() ?: 0L
    val info = infos.firstOrNull()
      ?: return if (partBytes > 0L) {
        ModelDownloadState(
          status = DownloadStatus.PAUSED,
          bytesDownloaded = partBytes,
          totalBytes = ModelConfig.EXPECTED_SIZE_BYTES,
        )
      } else {
        ModelDownloadState(status = DownloadStatus.NOT_STARTED)
      }

    val progressBytes = info.progress.getLong(ModelDownloadWorker.KEY_BYTES_DOWNLOADED, partBytes)
    val totalBytes = info.progress.getLong(ModelDownloadWorker.KEY_TOTAL_BYTES, ModelConfig.EXPECTED_SIZE_BYTES)
    val workerStatus = info.progress.getString(ModelDownloadWorker.KEY_STATUS)

    return when (info.state) {
      WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> ModelDownloadState(
        status = DownloadStatus.QUEUED,
        bytesDownloaded = maxOf(progressBytes, partBytes),
        totalBytes = totalBytes,
      )

      WorkInfo.State.RUNNING -> ModelDownloadState(
        status = if (workerStatus == ModelDownloadWorker.STATUS_VERIFYING) {
          DownloadStatus.VERIFYING
        } else {
          DownloadStatus.DOWNLOADING
        },
        bytesDownloaded = maxOf(progressBytes, partBytes),
        totalBytes = totalBytes,
      )

      WorkInfo.State.SUCCEEDED -> ModelDownloadState(
        status = DownloadStatus.READY,
        bytesDownloaded = totalBytes,
        totalBytes = totalBytes,
      )

      WorkInfo.State.CANCELLED -> ModelDownloadState(
        status = if (partBytes > 0L) DownloadStatus.PAUSED else DownloadStatus.NOT_STARTED,
        bytesDownloaded = partBytes,
        totalBytes = ModelConfig.EXPECTED_SIZE_BYTES,
      )

      WorkInfo.State.FAILED -> ModelDownloadState(
        status = DownloadStatus.FAILED,
        bytesDownloaded = partBytes,
        totalBytes = ModelConfig.EXPECTED_SIZE_BYTES,
        errorMessage = info.outputData.getString(ModelDownloadWorker.KEY_ERROR)
          ?: "Model download failed. Tap Retry to resume from ${partBytes / (1024 * 1024)} MB.",
      )
    }
  }
}
