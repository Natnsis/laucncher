package dev.nati.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import dev.nati.launcher.system.MediaListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaState(
    val hasAccess: Boolean = false,
    val active: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val art: Bitmap? = null,
    val isPlaying: Boolean = false,
    val packageName: String = "",
    val positionMs: Long = 0,
    val durationMs: Long = 0,
) {
    /** True when showing the remembered last track rather than a live session. */
    val isStale: Boolean get() = !active && title.isNotEmpty()
}

/** Wraps MediaSessionManager; requires notification access granted to [MediaListenerService]. */
class MediaRepository(private val context: Context, @Suppress("unused") private val scope: CoroutineScope) {
    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(context, MediaListenerService::class.java)
    private val prefs = context.getSharedPreferences("media_last", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(lastPlayed())
    val state: StateFlow<MediaState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var listening = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = refresh()
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        bind(list.orEmpty())
    }

    fun hasAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun refresh() {
        main.post {
            if (!hasAccess()) {
                if (listening) runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
                listening = false
                bind(emptyList())
                return@post
            }
            val sessions = runCatching { sessionManager.getActiveSessions(listenerComponent) }.getOrNull().orEmpty()
            if (!listening) {
                runCatching { sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, main) }
                    .onSuccess { listening = true }
            }
            bind(sessions)
        }
    }

    private fun bind(sessions: List<MediaController>) {
        val pick = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
        if (pick?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(controllerCallback)
            controller = pick
            pick?.registerCallback(controllerCallback, main)
        }
        publish()
    }

    private fun publish() {
        val c = controller
        val access = hasAccess()
        if (c == null) {
            _state.value = lastPlayed().copy(hasAccess = access)
            return
        }
        val md = c.metadata
        val pb = c.playbackState
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        _state.value = MediaState(
            hasAccess = access,
            active = true,
            title = title,
            artist = artist,
            art = art,
            isPlaying = pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING,
            packageName = c.packageName,
            positionMs = pb?.position ?: 0,
            durationMs = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0,
        )
        if (title.isNotEmpty()) prefs.edit { putString("title", title); putString("artist", artist); putString("pkg", c.packageName) }
    }

    private fun lastPlayed() = MediaState(
        hasAccess = hasAccess(),
        title = prefs.getString("title", "").orEmpty(),
        artist = prefs.getString("artist", "").orEmpty(),
        packageName = prefs.getString("pkg", "").orEmpty(),
    )

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun next() { controller?.transportControls?.skipToNext() }
    fun previous() { controller?.transportControls?.skipToPrevious() }

    fun openPlayer() {
        val pkg = _state.value.packageName.ifEmpty { return }
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return
        runCatching { context.startActivity(intent) }
    }
}
