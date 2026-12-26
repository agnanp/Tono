package com.agnanp.tono.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.agnanp.tono.ui.theme.TonoIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.agnanp.tono.audio.RecordingLiveState
import com.agnanp.tono.ui.screens.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingSheet(
  recordingState: RecordingLiveState,
  isEvaluating: Boolean,
  onStartRecording: () -> Unit,
  onStopAndTriage: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var hasMicPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasMicPermission = granted
    if (granted) {
      onStartRecording()
    }
  }

  LaunchedEffect(hasMicPermission) {
    if (hasMicPermission && !recordingState.isRecording && !isEvaluating && recordingState.errorMessage == null) {
      onStartRecording()
    }
  }

  ModalBottomSheet(
    onDismissRequest = { if (!isEvaluating) onDismiss() },
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 12.dp)
        .testTag("recording_sheet"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .background(
                if (recordingState.isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                CircleShape,
              ),
          )
          Text(
            text = when {
              isEvaluating -> "Triaging Audio On-Device…"
              recordingState.isRecording -> "Recording 16 kHz Mono PCM"
              else -> "Voice Memo Recorder"
            },
            style = MaterialTheme.typography.titleMedium,
          )
        }

        if (recordingState.isRecording) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = CircleShape,
          ) {
            Text(
              text = "Chunk #${recordingState.activeChunkIndex}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      // Live Timer
      Text(
        text = formatDuration(recordingState.elapsedMs),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      // Real-Time Amplitude Waveform Canvas
      LiveWaveformCanvas(
        bars = recordingState.waveformBars,
        isRecording = recordingState.isRecording,
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp),
      )

      if (recordingState.errorMessage != null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text = recordingState.errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
          )
        }
      } else {
        Text(
          text = "Clips longer than 30s auto-chunk on silence valleys for sharper urgency & tone scoring.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (isEvaluating) {
        Row(
          modifier = Modifier.padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
          Text(
            text = "Running single-pass DecisionMaker.evaluateJson()…",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      } else if (!hasMicPermission) {
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(TonoIcons.Mic, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Grant Microphone Permission")
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              if (recordingState.isRecording) onStopAndTriage() else onStartRecording()
            },
            modifier = Modifier
              .weight(1.4f)
              .testTag("btn_stop_and_triage"),
            shape = RoundedCornerShape(14.dp),
            colors = if (recordingState.isRecording) {
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              )
            } else {
              ButtonDefaults.buttonColors()
            },
          ) {
            Icon(
              imageVector = if (recordingState.isRecording) TonoIcons.Stop else TonoIcons.Mic,
              contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(if (recordingState.isRecording) "Stop & Triage" else "Start Recording")
          }
        }
      }

      Spacer(Modifier.height(8.dp))
    }
  }
}

@Composable
private fun LiveWaveformCanvas(
  bars: List<Float>,
  isRecording: Boolean,
  modifier: Modifier = Modifier,
) {
  val activeColor = MaterialTheme.colorScheme.primary
  val idleColor = MaterialTheme.colorScheme.outlineVariant
  val surfaceBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = surfaceBg,
  ) {
    Canvas(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
      if (bars.isEmpty()) return@Canvas
      val count = bars.size
      val spacing = size.width / count
      val barWidth = (spacing * 0.56f).coerceAtLeast(3f)
      val centerY = size.height / 2f

      bars.forEachIndexed { idx, amp ->
        val barHeight = (amp.coerceIn(0.06f, 1.0f) * size.height).coerceAtLeast(6f)
        val x = idx * spacing + (spacing - barWidth) / 2f
        val y = centerY - barHeight / 2f
        drawRoundRect(
          color = if (isRecording) activeColor else idleColor,
          topLeft = Offset(x, y),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
      }
    }
  }
}
