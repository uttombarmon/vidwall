package com.example.wallpaper

import android.content.Context
import android.net.Uri
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.WallpaperPreferences
import kotlinx.coroutines.*
import java.io.File

class VideoLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return VideoEngine()
    }

    inner class VideoEngine : Engine() {
        private var player: ExoPlayer? = null
        private val preferences by lazy { WallpaperPreferences(applicationContext) }
        private val job = SupervisorJob()
        private val scope = CoroutineScope(Dispatchers.Main + job)

        private var currentVideoPath: String? = null
        private var isMuted = true
        private var playbackSpeed = 1.0f
        private var pauseOnTouchEnabled = false
        private var isUserTouching = false
        private var isEngineVisible = false

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            initPlayer()
            observeSettings()
        }

        private fun initPlayer() {
            if (player == null) {
                player = ExoPlayer.Builder(applicationContext).build().apply {
                    repeatMode = Player.REPEAT_MODE_ALL
                    volume = if (isMuted) 0f else 1f
                    playbackParameters = PlaybackParameters(playbackSpeed)
                    videoScalingMode = androidx.media3.common.C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                }
            }
        }

        private fun observeSettings() {
            scope.launch {
                preferences.videoPathFlow.collect { path ->
                    if (path != currentVideoPath) {
                        currentVideoPath = path
                        loadVideo(path)
                    }
                }
            }

            scope.launch {
                preferences.muteAudioFlow.collect { mute ->
                    isMuted = mute
                    player?.volume = if (mute) 0f else 1f
                }
            }

            scope.launch {
                preferences.playbackSpeedFlow.collect { speed ->
                    playbackSpeed = speed
                    player?.playbackParameters = PlaybackParameters(speed)
                }
            }

            scope.launch {
                preferences.pauseOnTouchFlow.collect { pause ->
                    pauseOnTouchEnabled = pause
                    // If disabled, resume if we were paused only due to touch
                    if (!pause && isUserTouching) {
                        isUserTouching = false
                        updatePlaybackState()
                    }
                }
            }
        }

        private fun loadVideo(path: String?) {
            val exoPlayer = player ?: return
            if (path.isNullOrEmpty()) {
                exoPlayer.stop()
                return
            }

            val file = File(path)
            if (!file.exists()) {
                // If it doesn't exist, we can't play it
                exoPlayer.stop()
                return
            }

            try {
                val mediaItem = MediaItem.fromUri(Uri.fromFile(file))
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                updatePlaybackState()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        private fun updatePlaybackState() {
            val exoPlayer = player ?: return
            val shouldPlay = isEngineVisible && (!pauseOnTouchEnabled || !isUserTouching) && !currentVideoPath.isNullOrEmpty()
            if (shouldPlay) {
                if (!exoPlayer.isPlaying) {
                    exoPlayer.play()
                }
            } else {
                if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isEngineVisible = visible
            updatePlaybackState()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            player?.setVideoSurface(holder.surface)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            // ExoPlayer adjusts to surface changes automatically
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            player?.clearVideoSurface()
            super.onSurfaceDestroyed(holder)
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            if (!pauseOnTouchEnabled || event == null) return

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isUserTouching = true
                    updatePlaybackState()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isUserTouching = false
                    updatePlaybackState()
                }
            }
        }

        override fun onDestroy() {
            scope.cancel()
            player?.release()
            player = null
            super.onDestroy()
        }
    }
}
