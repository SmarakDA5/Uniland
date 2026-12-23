package com.smarak.uniland.feature.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.smarak.core.common.IslandActivityItem
import com.smarak.core.common.IslandActivityType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Integrates with Android's public [MediaSessionManager] API.
 * Strictly requires the user to grant Notification Access to the listener component.
 */
class MediaSessionBridge(
    private val context: Context,
    private val listenerComponent: ComponentName,
) {
    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val handler = Handler(Looper.getMainLooper())
    private var activeController: MediaController? = null
    private var isListenerRegistered = false

    private val _mediaActivity = MutableStateFlow<IslandActivityItem?>(null)
    val mediaActivity: StateFlow<IslandActivityItem?> = _mediaActivity.asStateFlow()

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectBestController(controllers.orEmpty())
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrentState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrentState()
        }

        override fun onSessionDestroyed() {
            activeController?.unregisterCallback(this)
            activeController = null
            _mediaActivity.value = null
        }
    }

    fun start() {
        if (isListenerRegistered) return
        val sm = sessionManager ?: return
        runCatching {
            sm.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent, handler)
            isListenerRegistered = true
            selectBestController(sm.getActiveSessions(listenerComponent))
        }
    }

    fun stop() {
        if (isListenerRegistered) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
            isListenerRegistered = false
        }
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        _mediaActivity.value = null
    }

    fun refresh() {
        val sm = sessionManager ?: return
        runCatching { selectBestController(sm.getActiveSessions(listenerComponent)) }
    }

    private fun selectBestController(controllers: List<MediaController>) {
        if (controllers.isEmpty()) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = null
            _mediaActivity.value = null
            return
        }
        val preferred = controllers.firstOrNull {
            val s = it.playbackState?.state
            s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        } ?: controllers.first()

        if (activeController?.sessionToken != preferred.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = preferred
            preferred.registerCallback(controllerCallback, handler)
        }
        publishCurrentState()
    }

    private fun publishCurrentState() {
        val controller = activeController ?: run {
            _mediaActivity.value = null
            return
        }
        val meta = controller.metadata
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING ||
            state?.state == PlaybackState.STATE_BUFFERING
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Playing Media"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: controller.packageName
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val artwork = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = state?.position?.coerceAtLeast(0L) ?: 0L
        val canSeek = ((state?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L

        _mediaActivity.value = IslandActivityItem(
            id = "media_${controller.packageName}",
            type = IslandActivityType.MEDIA,
            sourcePackage = controller.packageName,
            title = title,
            subtitle = artist,
            detail = album,
            isUrgent = isPlaying,
            isPlaying = isPlaying,
            durationMs = durationMs,
            positionMs = positionMs,
            progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else null,
            artwork = artwork,
            contentIntent = controller.sessionActivity,
            canSeek = canSeek,
            timestampMs = System.currentTimeMillis(),
        )
    }

    fun togglePlayPause() {
        val c = activeController ?: return
        val state = c.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun openSourceApp() {
        val c = activeController ?: return
        val pi = c.sessionActivity
        if (pi != null) {
            runCatching { pi.send() }.onFailure { launchPackage(c.packageName) }
        } else {
            launchPackage(c.packageName)
        }
    }

    fun openAudioOutputSwitcher() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                putExtra("com.android.settings.panel.extra.PACKAGE_NAME", activeController?.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }
    }

    private fun launchPackage(pkg: String) {
        context.packageManager.getLaunchIntentForPackage(pkg)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(it) }
        }
    }
}
