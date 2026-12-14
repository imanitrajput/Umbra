package com.samsara.umbra.system

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowPlayingState(
    val hasNotificationAccess: Boolean = false,
    val isActiveSession: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val sourcePackage: String = ""
)

class MediaBridge(context: Context) {

    private val appContext = context.applicationContext
    private val listenerComponent =
        ComponentName(appContext, UmbraNotificationListenerService::class.java)
    private val sessionManager =
        appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager

    private val _state = MutableStateFlow(NowPlayingState())
    val state: StateFlow<NowPlayingState> = _state.asStateFlow()

    private var activeController: MediaController? = null
    private var sessionsListenerRegistered = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFromController(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFromController(activeController)
        }
    }

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindBestController(controllers.orEmpty())
        }

    fun hasNotificationListenerAccess(): Boolean {
        val flat = Settings.Secure.getString(
            appContext.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return flat.split(":").any {
            ComponentName.unflattenFromString(it) == listenerComponent
        }
    }

    fun start() {
        val granted = hasNotificationListenerAccess()
        if (!granted) {
            _state.value = NowPlayingState(hasNotificationAccess = false)
            return
        }

        val manager = sessionManager ?: return
        runCatching {
            val sessions = manager.getActiveSessions(listenerComponent)
            bindBestController(sessions)
            if (!sessionsListenerRegistered) {
                manager.addOnActiveSessionsChangedListener(activeSessionsListener, listenerComponent)
                sessionsListenerRegistered = true
            }
        }.onFailure {
            _state.value = NowPlayingState(hasNotificationAccess = false)
        }
    }

    fun stop() {
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        if (sessionsListenerRegistered) {
            runCatching {
                sessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
            }
            sessionsListenerRegistered = false
        }
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    private fun bindBestController(controllers: List<MediaController>) {
        activeController?.unregisterCallback(controllerCallback)
        val chosen = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        activeController = chosen
        chosen?.registerCallback(controllerCallback)
        publishFromController(chosen)
    }

    private fun publishFromController(controller: MediaController?) {
        if (controller == null) {
            _state.value = NowPlayingState(hasNotificationAccess = true, isActiveSession = false)
            return
        }
        val meta = controller.metadata
        val pbState = controller.playbackState?.state
        val playing = pbState == PlaybackState.STATE_PLAYING || pbState == PlaybackState.STATE_BUFFERING
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()

        _state.value = NowPlayingState(
            hasNotificationAccess = true,
            isActiveSession = title.isNotBlank() || playing,
            isPlaying = playing,
            title = title.ifBlank { "ACTIVE MEDIA" },
            artist = artist,
            sourcePackage = controller.packageName.orEmpty()
        )
    }
}
