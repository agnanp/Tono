package com.agnanp.tono.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agnanp.tono.ai.HardwareDelegate
import com.agnanp.tono.download.DeviceCompatibilityReport
import com.agnanp.tono.download.DownloadStatus
import com.agnanp.tono.download.ModelDownloadState

@Composable
fun SettingsDialog(
  selectedDelegate: HardwareDelegate,
  deviceReport: DeviceCompatibilityReport?,
  downloadState: ModelDownloadState,
  onSelectDelegate: (HardwareDelegate) -> Unit,
  onOpenDownloader: () -> Unit,
  onDeleteModel: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Engine & Privacy Settings") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Hardware Delegate (MediaPipe DecisionMaker)",
          style = MaterialTheme.typography.titleSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HardwareDelegate.entries.forEach { delegate ->
            FilterChip(
              selected = selectedDelegate == delegate,
              onClick = { onSelectDelegate(delegate) },
              label = {
                Text(
                  if (delegate == HardwareDelegate.CPU) "CPU (Default)" else "GPU (Optional)",
                )
              },
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        deviceReport?.let { report ->
          Text(
            text = "Memory & Storage Safeguards",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Total RAM: ${"%.1f".format(report.totalRamGb)} GB · Available: ${report.availableRamMb} MB\nPeak multimodal footprint: ~567 MB (auto-released on backgrounding)\nFree storage: ${"%.2f".format(report.freeStorageGb)} GB",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = "Zero-Egress Guarantee: No Google Play Services, no accounts, and no audio uploads. All triage runs locally on-device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onOpenDownloader,
            modifier = Modifier.weight(1f),
          ) {
            Text("Model Setup")
          }
          if (downloadState.status == DownloadStatus.READY) {
            OutlinedButton(
              onClick = onDeleteModel,
              modifier = Modifier.weight(1f),
            ) {
              Text("Delete 485 MB", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done")
      }
    },
  )
}
