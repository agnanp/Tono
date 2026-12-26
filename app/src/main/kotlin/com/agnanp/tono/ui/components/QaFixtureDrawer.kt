package com.agnanp.tono.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import com.agnanp.tono.ui.theme.TonoIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.agnanp.tono.audio.AudioFixtureSpec

/**
 * Debug / QA Fixture Drawer for `apksim.dev` and automated tests.
 * Lets QA inject bundled 16 kHz mono `.wav` clips straight into the DecisionEngine -> Room
 * pipeline without relying on live microphone hardware.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QaFixtureDrawer(
  fixtures: List<AudioFixtureSpec>,
  useSimulatedEngine: Boolean,
  isModelDownloaded: Boolean,
  onToggleSimulatedEngine: (Boolean) -> Unit,
  onInjectFixture: (AudioFixtureSpec) -> Unit,
  onInjectAllFixtures: () -> Unit,
  onOpenOnboarding: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
        .testTag("qa_fixture_drawer"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = TonoIcons.Science,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column {
          Text(
            text = "QA & apksim.dev Fixture Drawer",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Inject bundled 16 kHz mono .wav clips directly into the triage pipeline",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Engine Switcher
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Use FakeDecisionEngine (Deterministic)",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = if (isModelDownloaded) {
                "Toggle off to run real EmbeddingGemma 2 (740M) weights"
              } else {
                "Active because 485 MB model weights are not downloaded yet"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = useSimulatedEngine,
            onCheckedChange = onToggleSimulatedEngine,
            enabled = isModelDownloaded || !useSimulatedEngine,
          )
        }
      }

      Button(
        onClick = onInjectAllFixtures,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("btn_inject_all_fixtures"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Inject All ${fixtures.size} Fixture Clips")
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      fixtures.forEach { spec ->
        Surface(
          onClick = { onInjectFixture(spec) },
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("fixture_item_${spec.id}"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = TonoIcons.GraphicEq,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = spec.displayTitle,
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = spec.scenarioSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OutlinedButton(
        onClick = onOpenOnboarding,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(TonoIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Open Model Downloader Screen")
      }

      Spacer(Modifier.height(8.dp))
    }
  }
}
