package com.agnanp.tono.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import com.agnanp.tono.ui.theme.TonoIcons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agnanp.tono.ai.MemoCategory
import com.agnanp.tono.ai.UrgencyBand
import com.agnanp.tono.audio.PlaybackState
import com.agnanp.tono.data.MemoItem
import com.agnanp.tono.ui.screens.CategoryBadge
import com.agnanp.tono.ui.screens.categoryIcon
import com.agnanp.tono.ui.screens.formatDuration
import com.agnanp.tono.ui.screens.formatTimestamp
import com.agnanp.tono.ui.theme.LocalIsDarkTheme
import com.agnanp.tono.ui.theme.TonoSemanticColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemoDetailSheet(
  memo: MemoItem,
  playbackState: PlaybackState,
  onTogglePlay: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onOverrideCategory: (MemoCategory) -> Unit,
  onConfirmCategory: () -> Unit,
  onToggleCompleted: () -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isDark = LocalIsDarkTheme.current
  val isActivePlayback = playbackState.activeMemoId == memo.id
  val isPlaying = isActivePlayback && playbackState.isPlaying
  val currentPos = if (isActivePlayback) playbackState.positionMs else 0L
  val totalDur = (if (isActivePlayback && playbackState.durationMs > 0L) playbackState.durationMs else memo.durationMs)
    .coerceAtLeast(1L)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .testTag("memo_detail_sheet"),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CategoryBadge(
            category = memo.category,
            accent = TonoSemanticColors.categoryAccent(memo.category, isDark),
            container = TonoSemanticColors.categoryContainer(memo.category, isDark),
            userOverridden = memo.userOverridden,
          )
          if (memo.hasDeadline) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = CircleShape,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = TonoIcons.Alarm,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = "Deadline ${(memo.deadlineProbability * 100).toInt()}%",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }
        }

        Text(
          text = memo.title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${formatTimestamp(memo.createdAt)} · ${memo.inferenceLatencyMs} ms · ${memo.chunkCount} segment(s) · ${memo.engineName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Audio Playback Card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            onClick = onTogglePlay,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .size(44.dp)
              .testTag("detail_btn_play"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isPlaying) TonoIcons.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = MaterialTheme.colorScheme.onPrimary,
              )
            }
          }

          Column(modifier = Modifier.weight(1f)) {
            Slider(
              value = (currentPos.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f),
              onValueChange = { frac -> onSeekTo((frac * totalDur).toLong()) },
              enabled = isActivePlayback,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = formatDuration(currentPos),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = formatDuration(totalDur),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // 1-Tap Category Override Section
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "1-Tap Category Override",
            style = MaterialTheme.typography.titleSmall,
          )
          if (memo.needsReview) {
            TextButton(onClick = onConfirmCategory) {
              Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Confirm AI Pick")
            }
          } else if (memo.userOverridden) {
            Text(
              text = "Manually tagged",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          MemoCategory.entries.forEach { cat ->
            val selected = memo.category == cat
            FilterChip(
              selected = selected,
              onClick = { onOverrideCategory(cat) },
              modifier = Modifier.testTag("override_${cat.schemaKey}"),
              leadingIcon = {
                Icon(
                  imageVector = categoryIcon(cat),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(cat.displayName) },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Category Probability Distribution Bars
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Category Probability Distribution",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Conf ${(memo.confidence * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        val sortedCats = memo.categoryProbabilities.entries.sortedByDescending { it.value }
        sortedCats.forEach { (cat, prob) ->
          val accent = TonoSemanticColors.categoryAccent(cat, isDark)
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = cat.displayName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (cat == memo.category) FontWeight.SemiBold else FontWeight.Normal,
              )
              Text(
                text = "${(prob * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
              )
            }
            LinearProgressIndicator(
              progress = { prob.coerceIn(0.01f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
              color = accent,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Continuous Urgency / Tone Rubric Distribution (0.0 - 3.0)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val urgencyColor = TonoSemanticColors.urgencyColor(memo.expectedScore, isDark)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Urgency & Vocal Tone Rubric",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "${"%.2f".format(memo.expectedScore)} / 3.0 (${memo.urgencyBand.label})",
            style = MaterialTheme.typography.labelSmall,
            color = urgencyColor,
            fontWeight = FontWeight.Bold,
          )
        }

        UrgencyBand.entries.forEachIndexed { idx, band ->
          val prob = memo.urgencyProbabilities.getOrElse(idx) { 0f }
          val barColor = TonoSemanticColors.urgencyColor(idx.toFloat(), isDark)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${band.rubricIndex}. ${band.label}",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.width(92.dp),
            )
            LinearProgressIndicator(
              progress = { prob.coerceIn(0.01f, 1f) },
              modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape),
              color = barColor,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round,
            )
            Text(
              text = "${(prob * 100).toInt()}%",
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.width(34.dp),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Bottom Actions: Complete + Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onToggleCompleted,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (memo.isCompleted) "Reopen" else "Mark Complete")
        }
        OutlinedButton(
          onClick = onDelete,
          modifier = Modifier
            .weight(0.7f)
            .testTag("detail_btn_delete"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      }

      Spacer(Modifier.height(10.dp))
    }
  }
}
