package com.agnanp.tono.audio

import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackState(
  val activeMemoId: Long? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val errorMessage: String? = null,
)

/**
 * Local offline WAV audio player for voice memo playback.
 */
class AudioPlayer {

  private val _state = MutableStateFlow(PlaybackState())
  val state: StateFlow<PlaybackState> = _state.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null

  fun togglePlay(memoId: Long, filePath: String, scope: CoroutineScope) {
    val current = _state.value
    if (current.activeMemoId == memoId && mediaPlayer != null) {
      val mp = mediaPlayer!!
      if (mp.isPlaying) {
        mp.pause()
        progressJob?.cancel()
        _state.update { it.copy(isPlaying = false, positionMs = mp.currentPosition.toLong()) }
      } else {
        mp.start()
        _state.update { it.copy(isPlaying = true) }
        startProgressTicker(scope)
      }
      return
    }

    stop()
    val file = File(filePath)
    if (!file.exists()) {
      _state.value = PlaybackState(
        activeMemoId = memoId,
        isPlaying = false,
        errorMessage = "Audio file not found on disk",
      )
      return
    }

    try {
      val mp = MediaPlayer().apply {
        setDataSource(file.absolutePath)
        prepare()
        setOnCompletionListener {
          progressJob?.cancel()
          _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
        }
        start()
      }
      mediaPlayer = mp
      _state.value = PlaybackState(
        activeMemoId = memoId,
        isPlaying = true,
        positionMs = 0L,
        durationMs = mp.duration.toLong().coerceAtLeast(1L),
        errorMessage = null,
      )
      startProgressTicker(scope)
    } catch (t: Throwable) {
      stop()
      _state.value = PlaybackState(
        activeMemoId = memoId,
        isPlaying = false,
        errorMessage = "Playback failed: ${t.message}",
      )
    }
  }

  fun seekTo(positionMs: Long) {
    val mp = mediaPlayer ?: return
    val clamped = positionMs.coerceIn(0L, mp.duration.toLong().coerceAtLeast(0L))
    mp.seekTo(clamped.toInt())
    _state.update { it.copy(positionMs = clamped) }
  }

  fun stop() {
    progressJob?.cancel()
    progressJob = null
    val mp = mediaPlayer
    mediaPlayer = null
    try {
      if (mp?.isPlaying == true) mp.stop()
    } catch (_: Throwable) {
    }
    try {
      mp?.release()
    } catch (_: Throwable) {
    }
    _state.value = PlaybackState()
  }

  private fun startProgressTicker(scope: CoroutineScope) {
    progressJob?.cancel()
    progressJob = scope.launch {
      while (isActive) {
        val mp = mediaPlayer ?: break
        if (!mp.isPlaying) break
        _state.update { it.copy(positionMs = mp.currentPosition.toLong()) }
        delay(80L)
      }
    }
  }
}
