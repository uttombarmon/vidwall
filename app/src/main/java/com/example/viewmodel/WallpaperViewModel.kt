package com.example.viewmodel

import android.app.Application
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WallpaperPreferences
import com.example.wallpaper.VideoLiveWallpaperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class WallpaperViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val preferences = WallpaperPreferences(context)

    val videoPath: StateFlow<String?> = preferences.videoPathFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val muteAudio: StateFlow<Boolean> = preferences.muteAudioFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val pauseOnTouch: StateFlow<Boolean> = preferences.pauseOnTouchFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val playbackSpeed: StateFlow<Float> = preferences.playbackSpeedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)

    fun setMuteAudio(mute: Boolean) {
        viewModelScope.launch {
            preferences.saveMuteAudio(mute)
        }
    }

    fun setPauseOnTouch(pause: Boolean) {
        viewModelScope.launch {
            preferences.savePauseOnTouch(pause)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            preferences.savePlaybackSpeed(speed)
        }
    }

    fun handleVideoSelected(uri: Uri, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = copyVideoToInternal(uri)
            if (result != null) {
                preferences.saveVideoPath(result.absolutePath)
                generateThumbnail(result.absolutePath)
                onResult(true, null)
            } else {
                onResult(false, "Failed to copy video to internal storage")
            }
        }
    }

    private suspend fun copyVideoToInternal(uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val inputStream: InputStream = contentResolver.openInputStream(uri)
                ?: return@withContext null

            val dir = File(context.filesDir, "wallpapers")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            dir.listFiles()?.forEach { it.delete() }

            val destFile = File(dir, "live_wallpaper.mp4")
            FileOutputStream(destFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            return@withContext destFile
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }

    private suspend fun generateThumbnail(videoPath: String) = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoPath)
            val bitmap = retriever.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (bitmap != null) {
                val thumbFile = File(context.filesDir, "thumbnail.png")
                FileOutputStream(thumbFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun getThumbnailFile(): File? {
        val file = File(context.filesDir, "thumbnail.png")
        return if (file.exists()) file else null
    }

    fun openWallpaperChooser(onResult: (Boolean) -> Unit) {
        val intentsToTry = listOf(
            // Try 1: Open direct live wallpaper set intent for our active service
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(context, VideoLiveWallpaperService::class.java)
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // Try 2: General Android system live wallpaper chooser
            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // Try 3: Direct Class Target for standard Android Live Wallpaper Activity
            Intent().apply {
                setClassName("com.android.wallpaper.livepicker", "com.android.wallpaper.livepicker.LiveWallpaperActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // Try 4: Direct Class target for Google Wallpaper app
            Intent().apply {
                setClassName("com.google.android.apps.wallpaper", "com.google.android.apps.wallpaper.picker.CategoryPickerActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            // Try 5: Standard media/generic set wallpaper intent chooser
            Intent(Intent.ACTION_SET_WALLPAPER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )

        var launched = false
        for (intent in intentsToTry) {
            try {
                context.startActivity(intent)
                launched = true
                break
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        onResult(launched)
    }
}
