package com.agnanp.tono.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import com.agnanp.tono.ui.theme.TonoIcons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agnanp.tono.ai.DecisionEngineState
import com.agnanp.tono.ai.HardwareDelegate
import com.agnanp.tono.ai.MemoCategory
import com.agnanp.tono.audio.PlaybackState
import com.agnanp.tono.data.MemoItem
import com.agnanp.tono.ui.MemoFilter
import com.agnanp.tono.ui.MemoSortOrder
import com.agnanp.tono.ui.TonoUiState
import com.agnanp.tono.ui.theme.LocalIsDarkTheme
import com.agnanp.tono.ui.theme.TonoSemanticColors
import com.agnanp.tono.ui.theme.TonoTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
  uiState: TonoUiState,
  onSelectFilter: (MemoFilter) -> Unit,
  onToggleSort: () -> Unit,
  onOpenRecord: () -> Unit,
  onOpenMemoDetail: (Long) -> Unit,
  onTogglePlay: (MemoItem) -> Unit,
  onToggleCompleted: (MemoItem) -> Unit,
  onQuickOverrideCategory: (Long, MemoCategory) -> Unit,
  onQuickConfirmCategory: (Long) -> Unit,
  onOpenQaDrawer: () -> Unit,
  onOpenSettings: () -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Tono",
              style = MaterialTheme.typography.headlineSmall,
            )
            EngineStatusPill(
              engineState = uiState.engineState,
              isSimulated = uiState.useSimulatedEngine,
            )
          }
        },
        actions = {
          if (uiState.isDebugBuild || uiState.useSimulatedEngine) {
            IconButton(
              onClick = onOpenQaDrawer,
              modifier = Modifier.testTag("btn_open_qa_drawer"),
            ) {
              Icon(
                imageVector = TonoIcons.Science,
                contentDescription = "QA Fixture Drawer",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("btn_open_settings"),
          ) {
            Icon(
              imageVector = TonoIcons.Tune,
              contentDescription = "Engine & Device Settings",
            )
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onOpenRecord,
        modifier = Modifier.testTag("fab_record_memo"),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(TonoIcons.Mic, contentDescription = null) },
        text = { Text("Record", fontWeight = FontWeight.SemiBold) },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      // Low-RAM Safeguard Warning Banner
      if (uiState.deviceReport?.showLowMemoryBanner == true && !uiState.useSimulatedEngine) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(12.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Low RAM (${"%.1f".format(uiState.deviceReport.totalRamGb)} GB). Model releases automatically when backgrounded.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }

      // Transient Status Banner
      AnimatedVisibility(visible = uiState.statusBannerMessage != null) {
        uiState.statusBannerMessage?.let { msg ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp),
          ) {
            Row(
              modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onDismissBanner,
                modifier = Modifier.size(28.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Dismiss",
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      // Evaluating Progress Bar
      if (uiState.isEvaluatingAudio) {
        LinearProgressIndicator(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(CircleShape),
        )
      }

      // Triage Summary Metrics Strip
      if (uiState.allMemos.isNotEmpty()) {
        TriageSummaryStrip(
          totalCount = uiState.allMemos.size,
          urgentCount = uiState.urgentCount,
          needsReviewCount = uiState.needsReviewCount,
          deadlineCount = uiState.deadlineCount,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }

      // Category Filter Chips + Sort Control
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LazyRow(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(MemoFilter.entries) { filter ->
            val count = when (filter) {
              MemoFilter.ALL -> uiState.allMemos.size
              MemoFilter.NEEDS_REVIEW -> uiState.needsReviewCount
              MemoFilter.ACTION_ITEM -> uiState.allMemos.count { it.category == MemoCategory.ACTION_ITEM }
              MemoFilter.REMINDER -> uiState.allMemos.count { it.category == MemoCategory.REMINDER }
              MemoFilter.IDEA_NOTE -> uiState.allMemos.count { it.category == MemoCategory.IDEA_NOTE }
              MemoFilter.ISSUE_ALERT -> uiState.allMemos.count { it.category == MemoCategory.ISSUE_ALERT }
            }
            val labelText = if (count > 0 && filter != MemoFilter.ALL) {
              "${filter.label} ($count)"
            } else {
              filter.label
            }
            FilterChip(
              selected = uiState.selectedFilter == filter,
              onClick = { onSelectFilter(filter) },
              label = { Text(labelText, style = MaterialTheme.typography.labelLarge) },
              modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
            )
          }
        }

        Surface(
          onClick = onToggleSort,
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .padding(end = 12.dp)
            .testTag("btn_toggle_sort"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = TonoIcons.SwapVert,
              contentDescription = "Sort memos",
              modifier = Modifier.size(16.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = if (uiState.sortOrder == MemoSortOrder.URGENCY_DESC) "Urgency" else "Newest",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Memo List or Empty State
      if (uiState.filteredMemos.isEmpty()) {
        EmptyInboxState(
          hasAnyMemos = uiState.allMemos.isNotEmpty(),
          isDebugOrSimulated = uiState.isDebugBuild || uiState.useSimulatedEngine,
          onOpenQaDrawer = onOpenQaDrawer,
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .testTag("memo_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(uiState.filteredMemos, key = { it.id }) { memo ->
            MemoTriageCard(
              memo = memo,
              playbackState = uiState.playbackState,
              isDark = isDark,
              onClick = { onOpenMemoDetail(memo.id) },
              onTogglePlay = { onTogglePlay(memo) },
              onToggleCompleted = { onToggleCompleted(memo) },
              onQuickOverride = { cat -> onQuickOverrideCategory(memo.id, cat) },
              onQuickConfirm = { onQuickConfirmCategory(memo.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EngineStatusPill(
  engineState: DecisionEngineState,
  isSimulated: Boolean,
) {
  val (label, container, content) = when {
    isSimulated -> Triple(
      "SIM",
      MaterialTheme.colorScheme.tertiaryContainer,
      MaterialTheme.colorScheme.onTertiaryContainer,
    )
    engineState is DecisionEngineState.Ready -> Triple(
      "OFFLINE · ${engineState.delegate.label}",
      MaterialTheme.colorScheme.secondaryContainer,
      MaterialTheme.colorScheme.onSecondaryContainer,
    )
    engineState is DecisionEngineState.Loading -> Triple(
      "WARMING…",
      MaterialTheme.colorScheme.primaryContainer,
      MaterialTheme.colorScheme.onPrimaryContainer,
    )
    else -> Triple(
      "STANDBY",
      MaterialTheme.colorScheme.surfaceVariant,
      MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }

  Surface(
    color = container,
    shape = CircleShape,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = content,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun TriageSummaryStrip(
  totalCount: Int,
  urgentCount: Int,
  needsReviewCount: Int,
  deadlineCount: Int,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    SummaryMetricPill(label = "Memos", value = totalCount.toString(), modifier = Modifier.weight(1f))
    SummaryMetricPill(
      label = "Urgent",
      value = urgentCount.toString(),
      highlight = urgentCount > 0,
      modifier = Modifier.weight(1f),
    )
    SummaryMetricPill(
      label = "Review",
      value = needsReviewCount.toString(),
      highlight = needsReviewCount > 0,
      modifier = Modifier.weight(1f),
    )
    SummaryMetricPill(label = "Deadlines", value = deadlineCount.toString(), modifier = Modifier.weight(1f))
  }
}

@Composable
private fun SummaryMetricPill(
  label: String,
  value: String,
  highlight: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = if (highlight) {
      MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MemoTriageCard(
  memo: MemoItem,
  playbackState: PlaybackState,
  isDark: Boolean,
  onClick: () -> Unit,
  onTogglePlay: () -> Unit,
  onToggleCompleted: () -> Unit,
  onQuickOverride: (MemoCategory) -> Unit,
  onQuickConfirm: () -> Unit,
) {
  val catAccent = TonoSemanticColors.categoryAccent(memo.category, isDark)
  val catContainer = TonoSemanticColors.categoryContainer(memo.category, isDark)
  val urgencyColor = TonoSemanticColors.urgencyColor(memo.expectedScore, isDark)
  val isPlayingThis = playbackState.activeMemoId == memo.id && playbackState.isPlaying

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (memo.isCompleted) 0.65f else 1f)
      .testTag("memo_card_${memo.id}")
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (memo.needsReview) 1.5.dp else 1.dp,
      color = if (memo.needsReview) {
        TonoSemanticColors.needsReviewAccent(isDark).copy(alpha = 0.7f)
      } else {
        MaterialTheme.colorScheme.outlineVariant
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Top Badges Row: Category + Deadline + Needs Review + Completion Checkbox
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CategoryBadge(
          category = memo.category,
          accent = catAccent,
          container = catContainer,
          userOverridden = memo.userOverridden,
        )

        if (memo.hasDeadline) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
            shape = CircleShape,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = TonoIcons.Alarm,
                contentDescription = "Deadline detected",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Deadline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }

        if (memo.needsReview) {
          Surface(
            color = TonoSemanticColors.needsReviewContainer(isDark),
            shape = CircleShape,
            modifier = Modifier.testTag("needs_review_pill_${memo.id}"),
          ) {
            Text(
              text = "Needs Review",
              style = MaterialTheme.typography.labelMedium,
              color = TonoSemanticColors.needsReviewAccent(isDark),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(Modifier.weight(1f))

        IconButton(
          onClick = onToggleCompleted,
          modifier = Modifier
            .size(30.dp)
            .testTag("btn_complete_${memo.id}"),
        ) {
          Icon(
            imageVector = if (memo.isCompleted) {
              Icons.Rounded.CheckCircle
            } else {
              TonoIcons.RadioUnchecked
            },
            contentDescription = if (memo.isCompleted) "Mark incomplete" else "Mark complete",
            tint = if (memo.isCompleted) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp),
          )
        }
      }

      // Title + Quick Play Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          onClick = onTogglePlay,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier
            .size(40.dp)
            .testTag("btn_play_${memo.id}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isPlayingThis) TonoIcons.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (isPlayingThis) "Pause audio" else "Play audio",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = memo.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (memo.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
          )
          Text(
            text = "${formatDuration(memo.durationMs)} · ${formatTimestamp(memo.createdAt)} · ${memo.inferenceLatencyMs} ms",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Urgency / Tone Continuous Meter (0.0 - 3.0)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Urgency & Tone · ${memo.urgencyBand.label}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${"%.2f".format(memo.expectedScore)} / 3.0",
            style = MaterialTheme.typography.labelSmall,
            color = urgencyColor,
            fontWeight = FontWeight.Bold,
          )
        }
        LinearProgressIndicator(
          progress = { (memo.expectedScore / 3.0f).coerceIn(0.03f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape),
          color = urgencyColor,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
          strokeCap = StrokeCap.Round,
        )
      }

      // Confidence-Gated 1-Tap Review Strip (Top-2 candidate probabilities)
      if (memo.needsReview) {
        val topTwo = memo.topTwoCandidates()
        Surface(
          color = TonoSemanticColors.needsReviewContainer(isDark).copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Low confidence (${(memo.confidence * 100).toInt()}%) — tap to confirm or re-tag:",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              topTwo.forEachIndexed { idx, (candidate, prob) ->
                val isPrimary = candidate == memo.category
                Surface(
                  onClick = {
                    if (isPrimary) onQuickConfirm() else onQuickOverride(candidate)
                  },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("quick_candidate_${memo.id}_$idx"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = candidate.displayName,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${(prob * 100).toInt()}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CategoryBadge(
  category: MemoCategory,
  accent: androidx.compose.ui.graphics.Color,
  container: androidx.compose.ui.graphics.Color,
  userOverridden: Boolean = false,
) {
  Surface(
    color = container,
    shape = CircleShape,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = categoryIcon(category),
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = category.displayName,
        style = MaterialTheme.typography.labelMedium,
        color = accent,
      )
      if (userOverridden) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = "User verified",
          tint = accent,
          modifier = Modifier.size(12.dp),
        )
      }
    }
  }
}

fun categoryIcon(category: MemoCategory): ImageVector = when (category) {
  MemoCategory.ACTION_ITEM -> Icons.Rounded.CheckCircle
  MemoCategory.REMINDER -> TonoIcons.Event
  MemoCategory.IDEA_NOTE -> TonoIcons.Lightbulb
  MemoCategory.ISSUE_ALERT -> TonoIcons.ErrorOutline
}

@Composable
private fun EmptyInboxState(
  hasAnyMemos: Boolean,
  isDebugOrSimulated: Boolean,
  onOpenQaDrawer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(68.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = TonoIcons.GraphicEq,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(34.dp),
      )
    }
    Spacer(Modifier.height(16.dp))
    Text(
      text = if (hasAnyMemos) "No memos match this filter" else "Your Triage Inbox is Clear",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = if (hasAnyMemos) {
        "Switch filters above to view other voice memos."
      } else {
        "Tap Record to capture a 16 kHz voice memo. Tono grades urgency, category, and deadlines in a single offline pass."
      },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!hasAnyMemos && isDebugOrSimulated) {
      Spacer(Modifier.height(18.dp))
      Surface(
        onClick = onOpenQaDrawer,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.testTag("btn_empty_open_qa"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = TonoIcons.Science,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Inject QA WAV Fixtures",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }
  }
}

fun formatDuration(durationMs: Long): String {
  val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
  val minutes = totalSeconds / 60L
  val seconds = totalSeconds % 60L
  return "%d:%02d".format(minutes, seconds)
}

fun formatTimestamp(timestampMs: Long): String {
  val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
  return fmt.format(Date(timestampMs))
}

@Preview(showBackground = true)
@Composable
private fun InboxPreviewLight() {
  TonoTheme(darkTheme = false) {
    InboxScreen(
      uiState = samplePreviewUiState(),
      onSelectFilter = {},
      onToggleSort = {},
      onOpenRecord = {},
      onOpenMemoDetail = {},
      onTogglePlay = {},
      onToggleCompleted = {},
      onQuickOverrideCategory = { _, _ -> },
      onQuickConfirmCategory = {},
      onOpenQaDrawer = {},
      onOpenSettings = {},
      onDismissBanner = {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun InboxPreviewDark() {
  TonoTheme(darkTheme = true) {
    InboxScreen(
      uiState = samplePreviewUiState(),
      onSelectFilter = {},
      onToggleSort = {},
      onOpenRecord = {},
      onOpenMemoDetail = {},
      onTogglePlay = {},
      onToggleCompleted = {},
      onQuickOverrideCategory = { _, _ -> },
      onQuickConfirmCategory = {},
      onOpenQaDrawer = {},
      onOpenSettings = {},
      onDismissBanner = {},
    )
  }
}

private fun samplePreviewUiState(): TonoUiState {
  val sampleMemos = listOf(
    MemoItem(
      id = 1L,
      title = "Checkout API outage before 5 PM",
      audioFilePath = "/tmp/1.wav",
      durationMs = 14_200L,
      category = MemoCategory.ISSUE_ALERT,
      categoryProbabilities = mapOf(
        MemoCategory.ISSUE_ALERT to 0.84f,
        MemoCategory.ACTION_ITEM to 0.10f,
        MemoCategory.REMINDER to 0.04f,
        MemoCategory.IDEA_NOTE to 0.02f,
      ),
      expectedScore = 2.74f,
      urgencyProbabilities = listOf(0.02f, 0.06f, 0.18f, 0.74f),
      hasDeadline = true,
      deadlineProbability = 0.89f,
      confidence = 0.82f,
      needsReview = false,
      userOverridden = false,
      isCompleted = false,
      createdAt = 1_766_700_000_000L,
      inferenceLatencyMs = 410L,
      chunkCount = 1,
      engineName = "EmbeddingGemma 2 (CPU)",
      sourceType = "MIC",
    ),
    MemoItem(
      id = 2L,
      title = "Mumbled note in noisy cafe",
      audioFilePath = "/tmp/2.wav",
      durationMs = 9_400L,
      category = MemoCategory.ACTION_ITEM,
      categoryProbabilities = mapOf(
        MemoCategory.ACTION_ITEM to 0.41f,
        MemoCategory.REMINDER to 0.36f,
        MemoCategory.IDEA_NOTE to 0.15f,
        MemoCategory.ISSUE_ALERT to 0.08f,
      ),
      expectedScore = 1.48f,
      urgencyProbabilities = listOf(0.18f, 0.34f, 0.30f, 0.18f),
      hasDeadline = false,
      deadlineProbability = 0.51f,
      confidence = 0.34f,
      needsReview = true,
      userOverridden = false,
      isCompleted = false,
      createdAt = 1_766_690_000_000L,
      inferenceLatencyMs = 390L,
      chunkCount = 1,
      engineName = "EmbeddingGemma 2 (CPU)",
      sourceType = "FIXTURE",
    ),
  )
  return TonoUiState(
    showOnboarding = false,
    useSimulatedEngine = false,
    engineState = DecisionEngineState.Ready("EmbeddingGemma 2 (740M)", HardwareDelegate.CPU, 620L, false),
    allMemos = sampleMemos,
    filteredMemos = sampleMemos,
    isDebugBuild = true,
  )
}
