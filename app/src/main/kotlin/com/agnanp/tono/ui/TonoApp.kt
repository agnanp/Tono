package com.agnanp.tono.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agnanp.tono.download.DownloadStatus
import com.agnanp.tono.ui.components.MemoDetailSheet
import com.agnanp.tono.ui.components.QaFixtureDrawer
import com.agnanp.tono.ui.components.RecordingSheet
import com.agnanp.tono.ui.components.SettingsDialog
import com.agnanp.tono.ui.screens.InboxScreen
import com.agnanp.tono.ui.screens.OnboardingDownloadScreen

@Composable
fun TonoApp(
  viewModel: TonoViewModel = viewModel(factory = TonoViewModel.Factory),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_START) {
        viewModel.onAppForegrounded()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  if (uiState.showOnboarding) {
    OnboardingDownloadScreen(
      deviceReport = uiState.deviceReport,
      downloadState = uiState.downloadState,
      engineState = uiState.engineState,
      isDebugBuild = uiState.isDebugBuild,
      onStartOrResume = viewModel::startOrResumeModelDownload,
      onPause = viewModel::pauseModelDownload,
      onEnterSimulatorMode = viewModel::enterSimulatorMode,
      onContinueToInbox = viewModel::closeOnboardingToInbox,
    )
  } else {
    InboxScreen(
      uiState = uiState,
      onSelectFilter = viewModel::setFilter,
      onToggleSort = {
        val next = if (uiState.sortOrder == MemoSortOrder.URGENCY_DESC) {
          MemoSortOrder.NEWEST_FIRST
        } else {
          MemoSortOrder.URGENCY_DESC
        }
        viewModel.setSortOrder(next)
      },
      onOpenRecord = viewModel::openRecordingSheet,
      onOpenMemoDetail = viewModel::openMemoDetail,
      onTogglePlay = viewModel::togglePlayback,
      onToggleCompleted = viewModel::toggleMemoCompleted,
      onQuickOverrideCategory = viewModel::overrideMemoCategory,
      onQuickConfirmCategory = viewModel::confirmMemoCategory,
      onOpenQaDrawer = { viewModel.setQaDrawerOpen(true) },
      onOpenSettings = { viewModel.setSettingsOpen(true) },
      onDismissBanner = viewModel::dismissStatusBanner,
    )
  }

  if (uiState.isRecordingSheetOpen) {
    RecordingSheet(
      recordingState = uiState.recordingState,
      isEvaluating = uiState.isEvaluatingAudio,
      onStartRecording = viewModel::startMicRecording,
      onStopAndTriage = viewModel::stopRecordingAndTriage,
      onDismiss = viewModel::dismissRecordingSheet,
    )
  }

  uiState.selectedMemo?.let { memo ->
    MemoDetailSheet(
      memo = memo,
      playbackState = uiState.playbackState,
      onTogglePlay = { viewModel.togglePlayback(memo) },
      onSeekTo = viewModel::seekPlayback,
      onOverrideCategory = { cat -> viewModel.overrideMemoCategory(memo.id, cat) },
      onConfirmCategory = { viewModel.confirmMemoCategory(memo.id) },
      onToggleCompleted = { viewModel.toggleMemoCompleted(memo) },
      onDelete = { viewModel.deleteMemo(memo.id) },
      onDismiss = viewModel::closeMemoDetail,
    )
  }

  if (uiState.isQaDrawerOpen) {
    QaFixtureDrawer(
      fixtures = uiState.availableFixtures,
      useSimulatedEngine = uiState.useSimulatedEngine,
      isModelDownloaded = uiState.downloadState.status == DownloadStatus.READY,
      onToggleSimulatedEngine = viewModel::switchEngineMode,
      onInjectFixture = viewModel::injectFixture,
      onInjectAllFixtures = viewModel::injectAllFixtures,
      onOpenOnboarding = viewModel::openOnboardingScreen,
      onDismiss = { viewModel.setQaDrawerOpen(false) },
    )
  }

  if (uiState.isSettingsOpen) {
    SettingsDialog(
      selectedDelegate = uiState.selectedDelegate,
      deviceReport = uiState.deviceReport,
      downloadState = uiState.downloadState,
      onSelectDelegate = viewModel::selectHardwareDelegate,
      onOpenDownloader = viewModel::openOnboardingScreen,
      onDeleteModel = viewModel::deleteDownloadedModel,
      onDismiss = { viewModel.setSettingsOpen(false) },
    )
  }
}
