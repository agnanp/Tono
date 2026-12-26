package com.agnanp.tono

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.agnanp.tono.ai.FakeDecisionEngine
import com.agnanp.tono.ai.MediaPipeDecisionEngine
import com.agnanp.tono.audio.AudioCaptureManager
import com.agnanp.tono.audio.AudioPlayer
import com.agnanp.tono.audio.WavFixtureLoader
import com.agnanp.tono.data.MemoRepository
import com.agnanp.tono.data.TonoDatabase
import com.agnanp.tono.download.ModelDownloadManager

class TonoContainer(appContext: Application) {
  val database: TonoDatabase by lazy { TonoDatabase.create(appContext) }
  val memoRepository: MemoRepository by lazy { MemoRepository(database.memoDao()) }
  val downloadManager: ModelDownloadManager by lazy { ModelDownloadManager(appContext) }
  val mediaPipeEngine: MediaPipeDecisionEngine by lazy { MediaPipeDecisionEngine(appContext) }
  val fakeEngine: FakeDecisionEngine by lazy { FakeDecisionEngine() }
  val audioCaptureManager: AudioCaptureManager by lazy { AudioCaptureManager() }
  val audioPlayer: AudioPlayer by lazy { AudioPlayer() }
  val fixtureLoader: WavFixtureLoader by lazy { WavFixtureLoader(appContext) }
}

/**
 * Application entry point wiring manual dependencies and releasing native EmbeddingGemma 2
 * (~567 MB peak RAM) automatically when the app transitions to the background.
 */
class TonoApplication : Application() {

  lateinit var container: TonoContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = TonoContainer(this)

    ProcessLifecycleOwner.get().lifecycle.addObserver(
      object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
          // Release ~567 MB peak multimodal RAM cleanly on background transitions
          container.mediaPipeEngine.close()
          container.audioPlayer.stop()
        }
      },
    )
  }
}
