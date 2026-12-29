package io.github.bonfiglioalessio.openlauncher.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.util.AppLauncher
import io.github.bonfiglioalessio.openlauncher.util.sendPendingIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Immutable
data class MediaPlaybackState(
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: ImageBitmap? = null,
)

data class SessionCandidate(
    val state: Int,
    val hasTitle: Boolean,
)

fun isActiveMediaState(state: Int): Boolean =
    state == PlaybackState.STATE_PLAYING ||
        state == PlaybackState.STATE_BUFFERING ||
        state == PlaybackState.STATE_PAUSED

fun selectActiveSessionIndex(candidates: List<SessionCandidate>): Int {
    val playingIdx = candidates.indexOfFirst {
        it.hasTitle && (it.state == PlaybackState.STATE_PLAYING || it.state == PlaybackState.STATE_BUFFERING)
    }
    if (playingIdx >= 0) return playingIdx

    return candidates.indexOfFirst {
        it.hasTitle && it.state == PlaybackState.STATE_PAUSED
    }
}

fun downscaleArtwork(bitmap: Bitmap, maxSizePx: Int = 160): Bitmap {
    val maxDim = maxOf(bitmap.width, bitmap.height)
    if (maxDim <= maxSizePx || maxDim <= 0) return bitmap
    val scale = maxSizePx.toFloat() / maxDim.toFloat()
    val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
}

internal data class ArtworkCacheKey(
    val packageName: String,
    val title: String,
    val artist: String,
)

internal fun shouldReuseCachedArtwork(
    forceRefresh: Boolean,
    previousKey: ArtworkCacheKey?,
    currentKey: ArtworkCacheKey,
    hasCachedArtwork: Boolean,
): Boolean = !forceRefresh && hasCachedArtwork && previousKey == currentKey

@Singleton
class MediaPlaybackMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _playbackState = MutableStateFlow<MediaPlaybackState?>(null)
    val playbackState: StateFlow<MediaPlaybackState?> = _playbackState.asStateFlow()

    private val trackedControllers = mutableListOf<Pair<MediaController, MediaController.Callback>>()
    private val activeOwners = HashSet<Any>()
    private val defaultOwner = Any()
    private var activeController: MediaController? = null
    private var isListening = false
    private var cachedArtworkKey: ArtworkCacheKey? = null
    private var cachedArtwork: ImageBitmap? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindControllers(controllers.orEmpty())
    }

    fun acquire(owner: Any) {
        activeOwners.add(owner)
        if (!MediaNotificationListener.isEnabled(context)) {
            stopInternal()
            return
        }
        val manager = sessionManager ?: return
        val listenerComponent = MediaNotificationListener.componentName(context)
        try {
            if (!isListening) {
                manager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, mainHandler)
                isListening = true
            }
            val current = manager.getActiveSessions(listenerComponent)
            bindControllers(current)
        } catch (_: SecurityException) {
            stopInternal()
        }
    }

    fun release(owner: Any) {
        activeOwners.remove(owner)
        if (activeOwners.isEmpty()) {
            stopInternal()
        }
    }

    fun start() = acquire(defaultOwner)

    fun stop() = release(defaultOwner)

    private fun stopInternal() {
        clearControllerCallbacks()
        if (isListening) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
            isListening = false
        }
        activeController = null
        cachedArtworkKey = null
        cachedArtwork = null
        _playbackState.value = null
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    /** Pauses the active session if it is playing or buffering; does nothing otherwise. */
    fun pause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            controller.transportControls.pause()
        }
    }

    fun skipToNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    /**
     * Opens the app behind the media widget on the screen its session launch intent targets.
     * Sends with [sendPendingIntent] (API 34+ blocks it otherwise) and falls back to launching
     * the package's main activity.
     */
    fun openMediaApp(launchContext: Context) {
        val controller = activeController
        if (launchContext.sendPendingIntent(controller?.sessionActivity)) return
        val pkg = controller?.packageName ?: _playbackState.value?.packageName ?: return
        AppLauncher.launch(launchContext, pkg)
    }

    private fun bindControllers(controllers: List<MediaController>) {
        clearControllerCallbacks()
        for (controller in controllers) {
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    refreshFromControllers(controllers, forceArtworkRefresh = false)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    refreshFromControllers(controllers, forceArtworkRefresh = true)
                }

                override fun onSessionDestroyed() {
                    refreshFromControllers(
                        controllers.filter { it.sessionToken != controller.sessionToken },
                        forceArtworkRefresh = false,
                    )
                }
            }
            controller.registerCallback(cb, mainHandler)
            trackedControllers.add(controller to cb)
        }
        refreshFromControllers(controllers, forceArtworkRefresh = false)
    }

    private fun refreshFromControllers(
        controllers: List<MediaController>,
        forceArtworkRefresh: Boolean = false,
    ) {
        val candidates = controllers.map { controller ->
            val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
            val title = extractTitle(controller.metadata)
            SessionCandidate(state = state, hasTitle = title.isNotBlank())
        }
        val idx = selectActiveSessionIndex(candidates)
        if (idx !in controllers.indices) {
            activeController = null
            cachedArtworkKey = null
            cachedArtwork = null
            _playbackState.value = null
            return
        }

        val chosen = controllers[idx]
        activeController = chosen
        val metadata = chosen.metadata
        val state = chosen.playbackState?.state ?: PlaybackState.STATE_NONE
        val title = extractTitle(metadata)
        val artist = extractArtist(metadata)

        val artKey = ArtworkCacheKey(chosen.packageName, title, artist)
        val artwork = if (
            shouldReuseCachedArtwork(
                forceRefresh = forceArtworkRefresh,
                previousKey = cachedArtworkKey,
                currentKey = artKey,
                hasCachedArtwork = cachedArtwork != null,
            )
        ) {
            cachedArtwork
        } else {
            val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            val scaled = rawArt?.let { downscaleArtwork(it, maxSizePx = 160).asImageBitmap() }
            cachedArtworkKey = artKey
            cachedArtwork = scaled
            scaled
        }

        _playbackState.value = MediaPlaybackState(
            packageName = chosen.packageName,
            title = title,
            artist = artist,
            isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING,
            artwork = artwork,
        )
    }

    private fun extractTitle(metadata: MediaMetadata?): String =
        (metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: metadata?.description?.title?.toString())
            .orEmpty()
            .trim()

    private fun extractArtist(metadata: MediaMetadata?): String =
        (metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: metadata?.description?.subtitle?.toString())
            .orEmpty()
            .trim()

    private fun clearControllerCallbacks() {
        for ((controller, cb) in trackedControllers) {
            runCatching { controller.unregisterCallback(cb) }
        }
        trackedControllers.clear()
    }
}
