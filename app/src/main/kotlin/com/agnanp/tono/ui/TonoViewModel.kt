package com.agnanp.tono.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.agnanp.tono.BuildConfig
import com.agnanp.tono.TonoApplication
import com.agnanp.tono.ai.DecisionEngine
import com.agnanp.tono.ai.DecisionEngineState
import com.agnanp.tono.ai.FakeDecisionEngine
import com.agnanp.tono.ai.HardwareDelegate
import com.agnanp.tono.ai.MediaPipeDecisionEngine
import com.agnanp.tono.ai.MemoCategory
import com.agnanp.tono.audio.AudioCaptureManager
import com.agnanp.tono.audio.AudioConfig
import com.agnanp.tono.audio.AudioFixtureSpec
import com.agnanp.tono.audio.AudioPlayer
import com.agnanp.tono.audio.PlaybackState
import com.agnanp.tono.audio.RecordingLiveState
import com.agnanp.tono.audio.WavFileWriter
import com.agnanp.tono.audio.WavFixtureLoader
import com.agnanp.tono.data.MemoItem
import com.agnanp.tono.data.MemoRepository
import com.agnanp.tono.download.DeviceCompatibility
import com.agnanp.tono.download.DeviceCompatibilityReport
import com.agnanp.tono.download.DownloadStatus
import com.agnanp.tono.download.ModelDownloadManager
import com.agnanp.tono.download.ModelDownloadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MemoFilter(val label: String) {
  ALL("All"),
  NEEDS_REVIEW("Needs Review"),
  ACTION_ITEM("Action Item"),
  REMINDER("Reminder"),
  IDEA_NOTE("Idea Note"),
  ISSUE_ALERT("Issue Alert"),
}

enum class MemoSortOrder(val label: String) {
  URGENCY_DESC("Most Urgent"),
  NEWEST_FIRST("Newest"),
}

data class TonoUiState(
  val showOnboarding: Boolean = true,
  val useSimulatedEngine: Boolean = false,
  val selectedDelegate: HardwareDelegate = HardwareDelegate.CPU,
  val deviceReport: DeviceCompatibilityReport? = null,
  val downloadState: ModelDownloadState = ModelDownloadState(),
  val engineState: DecisionEngineState = DecisionEngineState.Uninitialized,
  val allMemos: List<MemoItem> = emptyList(),
  val filteredMemos: List<MemoItem> = emptyList(),
  val selectedFilter: MemoFilter = MemoFilter.ALL,
  val sortOrder: MemoSortOrder = MemoSortOrder.URGENCY_DESC,
  val recordingState: RecordingLiveState = RecordingLiveState(),
  val isRecordingSheetOpen: Boolean = false,
  val isEvaluatingAudio: Boolean = false,
  val selectedMemo: MemoItem? = null,
  val playbackState: PlaybackState = PlaybackState(),
  val isQaDrawerOpen: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val statusBannerMessage: String? = null,
  val isDebugBuild: Boolean = BuildConfig.DEBUG,
  val availableFixtures: List<AudioFixtureSpec> = emptyList(),
) {
  val needsReviewCount: Int
    get() = allMemos.count { it.needsReview }

  val urgentCount: Int
    get() = allMemos.count { it.expectedScore >= 2.0f && !it.isCompleted }

  val deadlineCount: Int
    get() = allMemos.count { it.hasDeadline && !it.isCompleted }
}

private data class InternalControls(
  val forceOnboarding: Boolean? = null,
  val useSimulatedEngine: Boolean = false,
  val selectedDelegate: HardwareDelegate = HardwareDelegate.CPU,
  val selectedFilter: MemoFilter = MemoFilter.ALL,
  val sortOrder: MemoSortOrder = MemoSortOrder.URGENCY_DESC,
  val isRecordingSheetOpen: Boolean = false,
  val isEvaluatingAudio: Boolean = false,
  val selectedMemoId: Long? = null,
  val isQaDrawerOpen: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val statusBannerMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TonoViewModel(
  application: Application,
  private val memoRepository: MemoRepository,
  private val downloadManager: ModelDownloadManager,
  private val mediaPipeEngine: MediaPipeDecisionEngine,
  private val fakeEngine: FakeDecisionEngine,
  private val audioCaptureManager: AudioCaptureManager,
  private val audioPlayer: AudioPlayer,
  private val fixtureLoader: WavFixtureLoader,
) : AndroidViewModel(application) {

  private val controls = MutableStateFlow(InternalControls())
  private val deviceReportFlow = MutableStateFlow(DeviceCompatibility.inspect(application))
  private val downloadStateFlow = downloadManager.observeDownloadState()
    .stateIn(viewModelScope, SharingStarted.Eagerly, ModelDownloadState())

  private val memosFlow: StateFlow<List<MemoItem>> = controls
    .flatMapLatest { ctrl -> memoRepository.observeMemos(sortByUrgency = ctrl.sortOrder == MemoSortOrder.URGENCY_DESC) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

  private val activeEngineStateFlow: StateFlow<DecisionEngineState> = controls
    .flatMapLatest { ctrl -> if (ctrl.useSimulatedEngine) fakeEngine.state else mediaPipeEngine.state }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DecisionEngineState.Uninitialized)

  val uiState: StateFlow<TonoUiState> = combine(
    combine(controls, deviceReportFlow, downloadStateFlow, activeEngineStateFlow) { c, dev, dl, eng ->
      Quad(c, dev, dl, eng)
    },
    combine(memosFlow, audioCaptureManager.liveState, audioPlayer.state) { memos, rec, play ->
      Triple(memos, rec, play)
    },
  ) { (ctrl, dev, dl, eng), (memos, rec, play) ->
    val modelReady = dl.status == DownloadStatus.READY
    val showOnboarding = ctrl.forceOnboarding ?: (!modelReady && !ctrl.useSimulatedEngine)
    val filtered = applyFilter(memos, ctrl.selectedFilter)
    val selectedMemo = ctrl.selectedMemoId?.let { id -> memos.firstOrNull { it.id == id } }

    TonoUiState(
      showOnboarding = showOnboarding,
      useSimulatedEngine = ctrl.useSimulatedEngine,
      selectedDelegate = ctrl.selectedDelegate,
      deviceReport = dev,
      downloadState = dl,
      engineState = eng,
      allMemos = memos,
      filteredMemos = filtered,
      selectedFilter = ctrl.selectedFilter,
      sortOrder = ctrl.sortOrder,
      recordingState = rec,
      isRecordingSheetOpen = ctrl.isRecordingSheetOpen,
      isEvaluatingAudio = ctrl.isEvaluatingAudio,
      selectedMemo = selectedMemo,
      playbackState = play,
      isQaDrawerOpen = ctrl.isQaDrawerOpen,
      isSettingsOpen = ctrl.isSettingsOpen,
      statusBannerMessage = ctrl.statusBannerMessage,
      isDebugBuild = BuildConfig.DEBUG,
      availableFixtures = fixtureLoader.availableFixtures,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000L),
    initialValue = TonoUiState(
      deviceReport = deviceReportFlow.value,
      availableFixtures = fixtureLoader.availableFixtures,
    ),
  )

  init {
    viewModelScope.launch {
      downloadStateFlow.collect { dl ->
        if (dl.status == DownloadStatus.READY && !controls.value.useSimulatedEngine) {
          initializeActiveEngine()
        }
      }
    }
  }

  fun refreshDeviceReport() {
    deviceReportFlow.value = DeviceCompatibility.inspect(getApplication())
  }

  fun onAppForegrounded() {
    refreshDeviceReport()
    val ctrl = controls.value
    if (ctrl.useSimulatedEngine || downloadManager.isModelReady()) {
      viewModelScope.launch {
        if (!activeEngine().isReady()) {
          initializeActiveEngine()
        }
      }
    }
  }

  fun startOrResumeModelDownload() {
    refreshDeviceReport()
    downloadManager.startOrResume()
  }

  fun pauseModelDownload() {
    downloadManager.pause()
  }

  fun deleteDownloadedModel() {
    mediaPipeEngine.close()
    downloadManager.deleteModel()
    controls.update { it.copy(forceOnboarding = true, useSimulatedEngine = false, isSettingsOpen = false) }
  }

  fun enterSimulatorMode() {
    controls.update {
      it.copy(
        useSimulatedEngine = true,
        forceOnboarding = false,
        statusBannerMessage = "Simulator mode active (FakeDecisionEngine). Inject WAV fixtures from the QA Drawer.",
      )
    }
    viewModelScope.launch {
      fakeEngine.initialize(modelPath = "simulator://fake", delegate = controls.value.selectedDelegate)
    }
  }

  fun switchEngineMode(simulated: Boolean) {
    if (!simulated && !downloadManager.isModelReady()) {
      controls.update {
        it.copy(
          statusBannerMessage = "Download EmbeddingGemma 2 (485 MB) first to use the production MediaPipe engine.",
        )
      }
      return
    }
    controls.update { it.copy(useSimulatedEngine = simulated) }
    viewModelScope.launch {
      initializeActiveEngine()
    }
  }

  fun selectHardwareDelegate(delegate: HardwareDelegate) {
    if (controls.value.selectedDelegate == delegate) return
    controls.update { it.copy(selectedDelegate = delegate) }
    viewModelScope.launch {
      if (!controls.value.useSimulatedEngine && downloadManager.isModelReady()) {
        mediaPipeEngine.close()
      }
      initializeActiveEngine()
    }
  }

  fun openOnboardingScreen() {
    controls.update { it.copy(forceOnboarding = true, isQaDrawerOpen = false, isSettingsOpen = false) }
  }

  fun closeOnboardingToInbox() {
    controls.update { it.copy(forceOnboarding = false) }
  }

  fun setFilter(filter: MemoFilter) {
    controls.update { it.copy(selectedFilter = filter) }
  }

  fun setSortOrder(order: MemoSortOrder) {
    controls.update { it.copy(sortOrder = order) }
  }

  fun openRecordingSheet() {
    audioPlayer.stop()
    controls.update { it.copy(isRecordingSheetOpen = true, statusBannerMessage = null) }
  }

  fun dismissRecordingSheet() {
    audioCaptureManager.cancelRecording()
    controls.update { it.copy(isRecordingSheetOpen = false) }
  }

  fun startMicRecording() {
    audioCaptureManager.startRecording(viewModelScope)
  }

  fun stopRecordingAndTriage() {
    viewModelScope.launch {
      controls.update { it.copy(isEvaluatingAudio = true) }
      val captured = audioCaptureManager.stopAndCollect()
      if (captured == null) {
        controls.update {
          it.copy(
            isEvaluatingAudio = false,
            isRecordingSheetOpen = false,
            statusBannerMessage = "Recording was too short to triage.",
          )
        }
        return@launch
      }

      val now = System.currentTimeMillis()
      val wavFile = File(memosDirectory(), "memo_$now.wav")
      withContext(Dispatchers.IO) {
        WavFileWriter.writeFloatSamples(wavFile, captured.samples, captured.sampleRateHz)
      }

      ensureEngineReadyForEvaluation()
      val evalResult = activeEngine().evaluateAudio(
        samples = captured.samples,
        sampleRateHz = captured.sampleRateHz,
      )

      evalResult.onSuccess { triage ->
        val title = defaultMemoTitle(now)
        memoRepository.saveTriagedMemo(
          title = title,
          audioFilePath = wavFile.absolutePath,
          durationMs = captured.durationMs,
          triageResult = triage,
          sourceType = "MIC",
          createdAt = now,
        )
        controls.update {
          it.copy(
            isEvaluatingAudio = false,
            isRecordingSheetOpen = false,
            statusBannerMessage = if (triage.needsReview) {
              "Saved with low confidence (${(triage.confidence * 100).toInt()}%) — tap a candidate to confirm."
            } else {
              "Triaged as ${triage.category.displayName} in ${triage.inferenceLatencyMs} ms."
            },
          )
        }
      }.onFailure { err ->
        wavFile.delete()
        controls.update {
          it.copy(
            isEvaluatingAudio = false,
            isRecordingSheetOpen = false,
            statusBannerMessage = "Triage failed: ${err.message}",
          )
        }
      }
    }
  }

  fun injectFixture(spec: AudioFixtureSpec) {
    viewModelScope.launch {
      controls.update { it.copy(isEvaluatingAudio = true, isQaDrawerOpen = false) }
      val now = System.currentTimeMillis()
      val targetFile = File(memosDirectory(), "fixture_${spec.id}_$now.wav")
      val decoded = runCatching {
        withContext(Dispatchers.IO) {
          fixtureLoader.loadFixture(spec, targetFile)
        }
      }.getOrElse { err ->
        controls.update {
          it.copy(
            isEvaluatingAudio = false,
            statusBannerMessage = "Could not load fixture: ${err.message}",
          )
        }
        return@launch
      }

      ensureEngineReadyForEvaluation()
      val evalResult = activeEngine().evaluateAudio(
        samples = decoded.samples,
        sampleRateHz = decoded.sampleRateHz,
        hintKey = spec.id,
      )

      evalResult.onSuccess { triage ->
        memoRepository.saveTriagedMemo(
          title = spec.displayTitle,
          audioFilePath = targetFile.absolutePath,
          durationMs = decoded.durationMs,
          triageResult = triage,
          sourceType = "FIXTURE",
          createdAt = now,
        )
        controls.update {
          it.copy(
            isEvaluatingAudio = false,
            statusBannerMessage = "Injected \"${spec.displayTitle}\" -> ${triage.category.displayName} (${"%.1f".format(triage.expectedScore)}/3.0)",
          )
        }
      }.onFailure { err ->
        targetFile.delete()
        controls.update {
          it.copy(
            isEvaluatingAudio = false,
            statusBannerMessage = "Fixture evaluation failed: ${err.message}",
          )
        }
      }
    }
  }

  fun injectAllFixtures() {
    viewModelScope.launch {
      controls.update { it.copy(isEvaluatingAudio = true, isQaDrawerOpen = false) }
      ensureEngineReadyForEvaluation()
      var count = 0
      for (spec in fixtureLoader.availableFixtures) {
        val now = System.currentTimeMillis() + count
        val targetFile = File(memosDirectory(), "fixture_${spec.id}_$now.wav")
        val decoded = runCatching {
          withContext(Dispatchers.IO) { fixtureLoader.loadFixture(spec, targetFile) }
        }.getOrNull() ?: continue

        activeEngine().evaluateAudio(
          samples = decoded.samples,
          sampleRateHz = decoded.sampleRateHz,
          hintKey = spec.id,
        ).onSuccess { triage ->
          memoRepository.saveTriagedMemo(
            title = spec.displayTitle,
            audioFilePath = targetFile.absolutePath,
            durationMs = decoded.durationMs,
            triageResult = triage,
            sourceType = "FIXTURE",
            createdAt = now,
          )
          count++
        }
      }
      controls.update {
        it.copy(
          isEvaluatingAudio = false,
          statusBannerMessage = "Injected $count QA fixture voice memos.",
        )
      }
    }
  }

  fun overrideMemoCategory(memoId: Long, category: MemoCategory) {
    viewModelScope.launch {
      memoRepository.overrideCategory(memoId, category)
    }
  }

  fun confirmMemoCategory(memoId: Long) {
    viewModelScope.launch {
      memoRepository.confirmCategory(memoId)
    }
  }

  fun toggleMemoCompleted(memo: MemoItem) {
    viewModelScope.launch {
      memoRepository.setCompleted(memo.id, !memo.isCompleted)
    }
  }

  fun renameMemo(memoId: Long, newTitle: String) {
    viewModelScope.launch {
      memoRepository.renameMemo(memoId, newTitle)
    }
  }

  fun deleteMemo(memoId: Long) {
    if (audioPlayer.state.value.activeMemoId == memoId) {
      audioPlayer.stop()
    }
    controls.update { if (it.selectedMemoId == memoId) it.copy(selectedMemoId = null) else it }
    viewModelScope.launch {
      memoRepository.deleteMemo(memoId)
    }
  }

  fun openMemoDetail(memoId: Long) {
    controls.update { it.copy(selectedMemoId = memoId) }
  }

  fun closeMemoDetail() {
    controls.update { it.copy(selectedMemoId = null) }
  }

  fun togglePlayback(memo: MemoItem) {
    audioPlayer.togglePlay(memo.id, memo.audioFilePath, viewModelScope)
  }

  fun seekPlayback(positionMs: Long) {
    audioPlayer.seekTo(positionMs)
  }

  fun setQaDrawerOpen(open: Boolean) {
    controls.update { it.copy(isQaDrawerOpen = open) }
  }

  fun setSettingsOpen(open: Boolean) {
    refreshDeviceReport()
    controls.update { it.copy(isSettingsOpen = open) }
  }

  fun dismissStatusBanner() {
    controls.update { it.copy(statusBannerMessage = null) }
  }

  private fun activeEngine(): DecisionEngine =
    if (controls.value.useSimulatedEngine) fakeEngine else mediaPipeEngine

  private suspend fun ensureEngineReadyForEvaluation() {
    if (!activeEngine().isReady()) {
      initializeActiveEngine()
    }
  }

  private suspend fun initializeActiveEngine() {
    val ctrl = controls.value
    if (ctrl.useSimulatedEngine) {
      fakeEngine.initialize(modelPath = "simulator://fake", delegate = ctrl.selectedDelegate)
      return
    }
    val report = DeviceCompatibility.inspect(getApplication())
    deviceReportFlow.value = report
    if (!DeviceCompatibility.canSafelyLoadModel(getApplication()) && report.isLowRamDevice) {
      controls.update {
        it.copy(
          statusBannerMessage = "Low-RAM device detected (${report.availableRamMb} MB free). EmbeddingGemma 2 needs ~567 MB peak RAM.",
        )
      }
    }
    mediaPipeEngine.initialize(
      modelPath = downloadManager.modelFilePath(),
      delegate = ctrl.selectedDelegate,
    )
  }

  private fun memosDirectory(): File =
    File(getApplication<Application>().filesDir, "memos").apply { mkdirs() }

  private fun applyFilter(memos: List<MemoItem>, filter: MemoFilter): List<MemoItem> = when (filter) {
    MemoFilter.ALL -> memos
    MemoFilter.NEEDS_REVIEW -> memos.filter { it.needsReview }
    MemoFilter.ACTION_ITEM -> memos.filter { it.category == MemoCategory.ACTION_ITEM }
    MemoFilter.REMINDER -> memos.filter { it.category == MemoCategory.REMINDER }
    MemoFilter.IDEA_NOTE -> memos.filter { it.category == MemoCategory.IDEA_NOTE }
    MemoFilter.ISSUE_ALERT -> memos.filter { it.category == MemoCategory.ISSUE_ALERT }
  }

  private fun defaultMemoTitle(timestampMs: Long): String {
    val formatter = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    return "Voice Memo · ${formatter.format(Date(timestampMs))}"
  }

  override fun onCleared() {
    super.onCleared()
    audioCaptureManager.cancelRecording()
    audioPlayer.stop()
  }

  companion object {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TonoApplication
        val c = app.container
        TonoViewModel(
          application = app,
          memoRepository = c.memoRepository,
          downloadManager = c.downloadManager,
          mediaPipeEngine = c.mediaPipeEngine,
          fakeEngine = c.fakeEngine,
          audioCaptureManager = c.audioCaptureManager,
          audioPlayer = c.audioPlayer,
          fixtureLoader = c.fixtureLoader,
        )
      }
    }
  }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
