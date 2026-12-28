package io.github.bonfiglioalessio.openlauncher.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.SystemClock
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
    /** Track length in ms; 0 when unknown (for example live streams). */
    val durationMs: Long = 0L,
    /** Playback position in ms at [positionUpdateTimeMs]. */
    val positionMs: Long = 0L,
    /** [SystemClock.elapsedRealtime] when [positionMs] was reported. */
    val positionUpdateTimeMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val canSeek: Boolean = false,
    /** Custom actions published by the media app (for example Symfonium's Favorite, Repeat, Shuffle). */
    val customActions: List<MediaCustomAction> = emptyList(),
)

@Immutable
data class MediaCustomAction(
    val action: String,
    val name: String,
    val icon: ImageBitmap? = null,
    val extras: Bundle? = null,
)

const val MAX_EXPANDED_CUSTOM_ACTIONS = 3

/** Custom actions worth showing on the expanded card: named, de-duplicated, capped at [max]. */
fun selectMediaCustomActions(
    actions: List<MediaCustomAction>,
    max: Int = MAX_EXPANDED_CUSTOM_ACTIONS,
): List<MediaCustomAction> =
    actions.filter { it.action.isNotBlank() }
        .distinctBy { it.action }
        .take(max.coerceAtLeast(0))

/**
 * Estimated playback position in ms at [nowMs] ([SystemClock.elapsedRealtime]). While playing, the
 * position reported at [positionUpdateTimeMs] is advanced by the elapsed time times [playbackSpeed].
 */
fun interpolatedMediaPositionMs(
    positionMs: Long,
    positionUpdateTimeMs: Long,
    playbackSpeed: Float,
    isPlaying: Boolean,
    durationMs: Long,
    nowMs: Long,
): Long {
    val base = positionMs.coerceAtLeast(0L)
    val estimated = if (isPlaying && positionUpdateTimeMs > 0L && playbackSpeed != 0f) {
        val elapsed = (nowMs - positionUpdateTimeMs).coerceAtLeast(0L)
        base + (elapsed * playbackSpeed).toLong()
    } else {
        base
    }
    return if (durationMs > 0L) estimated.coerceIn(0L, durationMs) else estimated.coerceAtLeast(0L)
}

/** The expanded card shows a seek bar only for tracks with a known length that allow seeking. */
fun shouldShowMediaSeekBar(durationMs: Long, canSeek: Boolean): Boolean =
    durationMs > 0L && canSeek

fun seekPositionForFraction(fraction: Float, durationMs: Long): Long {
    if (durationMs <= 0L) return 0L
    return (fraction.coerceIn(0f, 1f) * durationMs).toLong().coerceIn(0L, durationMs)
}

internal fun drawableToBitmap(drawable: Drawable, fallbackSizePx: Int = 96): Bitmap? {
    if (drawable is BitmapDrawable) {
        drawable.bitmap?.let { return it }
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: fallbackSizePx
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: fallbackSizePx
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, width, height)
    drawable.draw(Canvas(bitmap))
    return bitmap
}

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
    private var activeController: MediaController? = null
    private var isListening = false
    private var cachedArtworkKey: ArtworkCacheKey? = null
    private var cachedArtwork: ImageBitmap? = null
    private var cachedArtworkMaxSizePx = 0
    private val customActionIconCache = HashMap<String, ImageBitmap?>()

    /**
     * Largest artwork edge kept in memory. The compact pill only needs a thumbnail; the expanded
     * card uses the artwork as a full-bleed background, so it asks for a larger copy.
     */
    @Volatile
    private var artworkMaxSizePx = COMPACT_ARTWORK_MAX_PX

    fun setExpandedArtwork(expanded: Boolean) {
        val target = if (expanded) EXPANDED_ARTWORK_MAX_PX else COMPACT_ARTWORK_MAX_PX
        if (target == artworkMaxSizePx) return
        artworkMaxSizePx = target
        if (isListening) {
            trackedControllers.map { it.first }.let { refreshFromControllers(it, forceArtworkRefresh = true) }
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindControllers(controllers.orEmpty())
    }

    fun start() {
        if (!MediaNotificationListener.isEnabled(context)) {
            stop()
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
            stop()
        }
    }

    fun stop() {
        clearControllerCallbacks()
        if (isListening) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
            isListening = false
        }
        activeController = null
        cachedArtworkKey = null
        cachedArtwork = null
        customActionIconCache.clear()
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

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun sendCustomAction(action: String, extras: Bundle?) {
        if (action.isBlank()) return
        runCatching { activeController?.transportControls?.sendCustomAction(action, extras) }
    }

    /** Loads a custom action icon from the media app's own resources; null when unavailable. */
    private fun loadCustomActionIcon(packageName: String, iconRes: Int): ImageBitmap? {
        if (iconRes == 0) return null
        val key = "$packageName#$iconRes"
        if (customActionIconCache.containsKey(key)) return customActionIconCache[key]
        val icon = runCatching {
            val resources = context.packageManager.getResourcesForApplication(packageName)
            val drawable = resources.getDrawable(iconRes, null)
            drawable?.let(::drawableToBitmap)?.asImageBitmap()
        }.getOrNull()
        if (customActionIconCache.size > 32) customActionIconCache.clear()
        customActionIconCache[key] = icon
        return icon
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
            customActionIconCache.clear()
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
            cachedArtworkMaxSizePx == artworkMaxSizePx &&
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
            val scaled = rawArt?.let { downscaleArtwork(it, maxSizePx = artworkMaxSizePx).asImageBitmap() }
            cachedArtworkKey = artKey
            cachedArtworkMaxSizePx = artworkMaxSizePx
            cachedArtwork = scaled
            scaled
        }

        val playback = chosen.playbackState
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val actions = playback?.actions ?: 0L
        _playbackState.value = MediaPlaybackState(
            packageName = chosen.packageName,
            title = title,
            artist = artist,
            isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING,
            artwork = artwork,
            durationMs = duration.coerceAtLeast(0L),
            positionMs = playback?.position ?: 0L,
            positionUpdateTimeMs = playback?.lastPositionUpdateTime ?: 0L,
            playbackSpeed = playback?.playbackSpeed ?: 1f,
            canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L,
            customActions = playback?.customActions.orEmpty().map { custom ->
                MediaCustomAction(
                    action = custom.action.orEmpty(),
                    name = custom.name?.toString().orEmpty(),
                    icon = loadCustomActionIcon(chosen.packageName, custom.icon),
                    extras = custom.extras,
                )
            },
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

internal const val COMPACT_ARTWORK_MAX_PX = 160
internal const val EXPANDED_ARTWORK_MAX_PX = 720
