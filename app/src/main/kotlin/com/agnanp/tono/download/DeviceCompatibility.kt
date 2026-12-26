package com.agnanp.tono.download

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import java.io.File

enum class RamTier {
  LOW_MEMORY_WARNING, // < 6 GB total RAM or ActivityManager.isLowRamDevice
  ADEQUATE,           // 6 GB - 8 GB total RAM
  RECOMMENDED,        // >= 8 GB total RAM
}

data class DeviceCompatibilityReport(
  val isArm64: Boolean,
  val supportedAbis: List<String>,
  val freeStorageBytes: Long,
  val hasEnoughStorage: Boolean,
  val totalRamBytes: Long,
  val availableRamBytes: Long,
  val isLowRamDevice: Boolean,
  val ramTier: RamTier,
) {
  val isHardCompatible: Boolean
    get() = isArm64 && hasEnoughStorage

  val showLowMemoryBanner: Boolean
    get() = ramTier == RamTier.LOW_MEMORY_WARNING || availableRamBytes < ModelConfig.MIN_AVAILABLE_RAM_TO_LOAD_BYTES

  val totalRamGb: Double
    get() = totalRamBytes / (1024.0 * 1024.0 * 1024.0)

  val availableRamMb: Long
    get() = availableRamBytes / (1024L * 1024L)

  val freeStorageGb: Double
    get() = freeStorageBytes / (1024.0 * 1024.0 * 1024.0)
}

/**
 * Evaluates device hardware compatibility and live memory headroom prior to model download
 * or MediaPipe DecisionMaker instantiation.
 */
object DeviceCompatibility {

  fun inspect(context: Context): DeviceCompatibilityReport {
    val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
    val abis64 = Build.SUPPORTED_64_BIT_ABIS?.toList().orEmpty()
    val isArm64 = abis64.any { it.equals("arm64-v8a", ignoreCase = true) } ||
      abis.any { it.equals("arm64-v8a", ignoreCase = true) }

    val freeStorage = queryFreeStorageBytes(context.filesDir)
    val alreadyUsedByModel = ModelConfig.modelFile(context).length() + ModelConfig.partFile(context).length()
    val hasEnoughStorage = (freeStorage + alreadyUsedByModel) >= ModelConfig.MIN_FREE_STORAGE_BYTES

    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    val totalRam = memInfo.totalMem.coerceAtLeast(0L)
    val availRam = memInfo.availMem.coerceAtLeast(0L)
    val isLowRam = am?.isLowRamDevice ?: false

    val tier = when {
      isLowRam || totalRam < ModelConfig.RAM_WARNING_BYTES -> RamTier.LOW_MEMORY_WARNING
      totalRam < ModelConfig.RAM_RECOMMENDED_BYTES -> RamTier.ADEQUATE
      else -> RamTier.RECOMMENDED
    }

    return DeviceCompatibilityReport(
      isArm64 = isArm64,
      supportedAbis = abis,
      freeStorageBytes = freeStorage,
      hasEnoughStorage = hasEnoughStorage,
      totalRamBytes = totalRam,
      availableRamBytes = availRam,
      isLowRamDevice = isLowRam,
      ramTier = tier,
    )
  }

  fun queryFreeStorageBytes(directory: File): Long = runCatching {
    if (!directory.exists()) directory.mkdirs()
    StatFs(directory.absolutePath).availableBytes
  }.getOrDefault(0L)

  /**
   * Checks free RAM right before instantiating EmbeddingGemma 2 (~567 MB peak multimodal RAM).
   */
  fun canSafelyLoadModel(context: Context): Boolean {
    val report = inspect(context)
    return !report.isLowRamDevice && report.availableRamBytes >= ModelConfig.MIN_AVAILABLE_RAM_TO_LOAD_BYTES
  }
}
