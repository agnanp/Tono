package com.agnanp.tono.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import com.agnanp.tono.ui.theme.TonoIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agnanp.tono.ai.DecisionEngineState
import com.agnanp.tono.download.DeviceCompatibilityReport
import com.agnanp.tono.download.DownloadStatus
import com.agnanp.tono.download.ModelConfig
import com.agnanp.tono.download.ModelDownloadState
import com.agnanp.tono.download.RamTier
import com.agnanp.tono.ui.theme.TonoTheme

@Composable
fun OnboardingDownloadScreen(
  deviceReport: DeviceCompatibilityReport?,
  downloadState: ModelDownloadState,
  engineState: DecisionEngineState,
  isDebugBuild: Boolean,
  onStartOrResume: () -> Unit,
  onPause: () -> Unit,
  onEnterSimulatorMode: () -> Unit,
  onContinueToInbox: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .verticalScroll(scrollState)
      .padding(horizontal = 20.dp, vertical = 24.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // Hero Header
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(54.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = TonoIcons.GraphicEq,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(30.dp),
        )
      }
      Column {
        Text(
          text = "Tono",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Offline Audio Memo & Tone Triage",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Zero-Egress Privacy Badge
    Surface(
      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
      shape = RoundedCornerShape(14.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "100% on-device triage via EmbeddingGemma 2 (740M, Apache 2.0). Audio never leaves your phone — the only network request is this one-time model download.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }

    // Device Compatibility Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Device Readiness",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        val report = deviceReport
        if (report != null) {
          CompatibilityRow(
            icon = TonoIcons.Memory,
            title = "64-bit ARM Architecture",
            subtitle = if (report.isArm64) {
              "arm64-v8a supported (16 KB ELF aligned)"
            } else {
              "Detected ${report.supportedAbis.joinToString().ifEmpty { "unknown" }} — Simulator mode recommended"
            },
            status = if (report.isArm64) CheckStatus.PASS else CheckStatus.WARN,
          )

          CompatibilityRow(
            icon = TonoIcons.Storage,
            title = "Free Internal Storage",
            subtitle = "${"%.2f".format(report.freeStorageGb)} GB available (1.0 GB minimum)",
            status = if (report.hasEnoughStorage) CheckStatus.PASS else CheckStatus.FAIL,
          )

          CompatibilityRow(
            icon = TonoIcons.Memory,
            title = "Device Memory (RAM)",
            subtitle = when (report.ramTier) {
              RamTier.RECOMMENDED -> "${"%.1f".format(report.totalRamGb)} GB total · 8 GB+ recommended"
              RamTier.ADEQUATE -> "${"%.1f".format(report.totalRamGb)} GB total · Meets 6 GB floor (8 GB recommended)"
              RamTier.LOW_MEMORY_WARNING -> "${"%.1f".format(report.totalRamGb)} GB total · Low-RAM warning (~567 MB peak model usage)"
            },
            status = when (report.ramTier) {
              RamTier.RECOMMENDED, RamTier.ADEQUATE -> CheckStatus.PASS
              RamTier.LOW_MEMORY_WARNING -> CheckStatus.WARN
            },
          )
        }
      }
    }

    // Model Download & Prewarm Card
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("model_download_card"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = ModelConfig.MODEL_DISPLAY_NAME,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${ModelConfig.MODEL_FILENAME} · 485 MB · Hugging Face",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "Apache 2.0",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        val animatedProgress by animateFloatAsState(
          targetValue = downloadState.progressFraction,
          label = "model_download_progress",
        )

        if (downloadState.status in setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED,
            DownloadStatus.VERIFYING,
            DownloadStatus.READY,
          )
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LinearProgressIndicator(
              progress = { animatedProgress },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
              strokeCap = StrokeCap.Round,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = when (downloadState.status) {
                  DownloadStatus.QUEUED -> "Waiting for network…"
                  DownloadStatus.DOWNLOADING -> "Downloading via HTTP Range…"
                  DownloadStatus.PAUSED -> "Paused (partial file preserved)"
                  DownloadStatus.VERIFYING -> "Verifying SHA-256 digest…"
                  DownloadStatus.READY -> "Downloaded & SHA-256 verified"
                  else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${downloadState.downloadedMb} / ${downloadState.totalMb} MB",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        if (downloadState.status == DownloadStatus.FAILED && downloadState.errorMessage != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = TonoIcons.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = downloadState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }

        // Prewarm status when model is downloaded
        if (downloadState.status == DownloadStatus.READY) {
          when (engineState) {
            is DecisionEngineState.Loading -> {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                  text = "Initializing DecisionMaker & prewarming triage schema…",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }

            is DecisionEngineState.Ready -> {
              Text(
                text = "Prewarmed in ${engineState.prewarmMs} ms (${engineState.delegate.label} delegate)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium,
              )
            }

            is DecisionEngineState.Error -> {
              Text(
                text = "Init warning: ${engineState.message}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            DecisionEngineState.Uninitialized -> Unit
          }
        }

        // Action Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (downloadState.status) {
            DownloadStatus.NOT_STARTED -> {
              Button(
                onClick = onStartOrResume,
                enabled = deviceReport?.hasEnoughStorage != false,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_download_model"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(TonoIcons.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Download Model (485 MB)")
              }
            }

            DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
              OutlinedButton(
                onClick = onPause,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_pause_download"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(TonoIcons.Pause, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Pause Download")
              }
            }

            DownloadStatus.PAUSED -> {
              Button(
                onClick = onStartOrResume,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_resume_download"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Resume (${downloadState.downloadedMb} MB)")
              }
            }

            DownloadStatus.VERIFYING -> {
              Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Verifying SHA-256…")
              }
            }

            DownloadStatus.FAILED -> {
              Button(
                onClick = onStartOrResume,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_retry_download"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Retry Download")
              }
            }

            DownloadStatus.READY -> {
              Button(
                onClick = onContinueToInbox,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_open_inbox"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text("Open Triage Inbox")
              }
            }
          }
        }
      }
    }

    // Simulator / QA Mode Entry (always available in debug builds or non-ARM64 simulators like apksim)
    if (isDebugBuild || deviceReport?.isArm64 == false) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = TonoIcons.Science,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Simulator & QA Fixture Mode",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "Run Tono immediately with FakeDecisionEngine and bundled 16 kHz mono .wav fixtures — ideal for apksim.dev previews and CI tests without downloading 485 MB.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FilledTonalButton(
            onClick = onEnterSimulatorMode,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("btn_enter_simulator_mode"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Continue in Simulator Mode")
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))
  }
}

private enum class CheckStatus { PASS, WARN, FAIL }

@Composable
private fun CompatibilityRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  status: CheckStatus,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(20.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    val (statusIcon, tint) = when (status) {
      CheckStatus.PASS -> Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.secondary
      CheckStatus.WARN -> Icons.Rounded.Warning to MaterialTheme.colorScheme.tertiary
      CheckStatus.FAIL -> TonoIcons.ErrorOutline to MaterialTheme.colorScheme.error
    }
    Icon(
      imageVector = statusIcon,
      contentDescription = status.name,
      tint = tint,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreviewLight() {
  TonoTheme(darkTheme = false) {
    OnboardingDownloadScreen(
      deviceReport = DeviceCompatibilityReport(
        isArm64 = true,
        supportedAbis = listOf("arm64-v8a"),
        freeStorageBytes = 14L * 1024 * 1024 * 1024,
        hasEnoughStorage = true,
        totalRamBytes = 8L * 1024 * 1024 * 1024,
        availableRamBytes = 3_200L * 1024 * 1024,
        isLowRamDevice = false,
        ramTier = RamTier.RECOMMENDED,
      ),
      downloadState = ModelDownloadState(
        status = DownloadStatus.DOWNLOADING,
        bytesDownloaded = 218L * 1024 * 1024,
        totalBytes = ModelConfig.EXPECTED_SIZE_BYTES,
      ),
      engineState = DecisionEngineState.Uninitialized,
      isDebugBuild = true,
      onStartOrResume = {},
      onPause = {},
      onEnterSimulatorMode = {},
      onContinueToInbox = {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreviewDark() {
  TonoTheme(darkTheme = true) {
    OnboardingDownloadScreen(
      deviceReport = DeviceCompatibilityReport(
        isArm64 = true,
        supportedAbis = listOf("arm64-v8a"),
        freeStorageBytes = 14L * 1024 * 1024 * 1024,
        hasEnoughStorage = true,
        totalRamBytes = 4L * 1024 * 1024 * 1024,
        availableRamBytes = 900L * 1024 * 1024,
        isLowRamDevice = false,
        ramTier = RamTier.LOW_MEMORY_WARNING,
      ),
      downloadState = ModelDownloadState(status = DownloadStatus.NOT_STARTED),
      engineState = DecisionEngineState.Uninitialized,
      isDebugBuild = true,
      onStartOrResume = {},
      onPause = {},
      onEnterSimulatorMode = {},
      onContinueToInbox = {},
    )
  }
}
