package io.github.bonfiglioalessio.openlauncher.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.SystemClock
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.util.AppLauncher
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.sendPendingIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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

/**
 * Renders any launcher or media-app drawable into an ARGB_8888 bitmap whose largest edge is at
 * most [maxSizePx]. Oversized sources (including [BitmapDrawable] icons/artwork) are scaled down
 * proportionally, and drawables without an intrinsic size fall back to a [maxSizePx] square.
 * The returned bitmap is a copy owned by the caller and is never the drawable's own bitmap.
 */
internal fun drawableToBitmap(
    drawable: Drawable,
    maxSizePx: Int = DEFAULT_DRAWABLE_BITMAP_MAX_PX,
    zoomFactor: Float = 1f,
): Bitmap? {
    val maxEdge = if (maxSizePx > 0) maxSizePx else DEFAULT_DRAWABLE_BITMAP_MAX_PX
    val sourceBitmap = (drawable as? BitmapDrawable)?.bitmap
    val intrinsicWidth = if (sourceBitmap != null) sourceBitmap.width else drawable.intrinsicWidth
    val intrinsicHeight = if (sourceBitmap != null) sourceBitmap.height else drawable.intrinsicHeight
    // Both dimensions are always positive; an intrinsic-less side falls back to the max edge.
    var width = intrinsicWidth.takeIf { it > 0 } ?: maxEdge
    var height = intrinsicHeight.takeIf { it > 0 } ?: maxEdge
    val maxDim = maxOf(width, height)
    if (maxDim > maxEdge) {
        val scale = maxEdge.toFloat() / maxDim.toFloat()
        width = (width * scale).roundToInt().coerceAtLeast(1)
        height = (height * scale).roundToInt().coerceAtLeast(1)
    }
    return runCatching {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (sourceBitmap != null) {
            canvas.drawBitmap(
                sourceBitmap,
                null,
                android.graphics.Rect(0, 0, width, height),
                android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG),
            )
        } else {
            if (zoomFactor > 1f) {
                val padX = ((width * (zoomFactor - 1f)) / 2f).roundToInt()
                val padY = ((height * (zoomFactor - 1f)) / 2f).roundToInt()
                drawable.setBounds(-padX, -padY, width + padX, height + padY)
            } else {
                drawable.setBounds(0, 0, width, height)
            }
            drawable.draw(canvas)
        }
        bitmap
    }.getOrNull()
}

/**
 * Default in-memory edge for launcher/action icon bitmaps. Badges are drawn at ~21 dp, so 96 px
 * keeps them sharp on xxxhdpi screens while bounding the memory a single huge source can claim.
 */
internal const val DEFAULT_DRAWABLE_BITMAP_MAX_PX = 96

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

private val LOCAL_ARTWORK_SCHEMES = setOf("content", "file", "android.resource")

/** True only for local offline artwork URIs (`content://`, `file://`, `android.resource://`). */
internal fun isLocalArtworkUri(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val scheme = raw.substringBefore(':', missingDelimiterValue = "").lowercase()
    return scheme in LOCAL_ARTWORK_SCHEMES
}

/** True when a decoded candidate bitmap is strictly sharper than the current one. */
internal fun shouldReplaceArtwork(
    currentWidth: Int,
    currentHeight: Int,
    candidateWidth: Int,
    candidateHeight: Int,
): Boolean {
    if (candidateWidth <= 0 || candidateHeight <= 0) return false
    if (currentWidth <= 0 || currentHeight <= 0) return true
    return maxOf(candidateWidth, candidateHeight) > maxOf(currentWidth, currentHeight)
}

/** Returns the largest valid bitmap among [candidates] by pixel area. */
internal fun selectLargestArtworkBitmap(vararg candidates: Bitmap?): Bitmap? =
    candidates
        .filterNotNull()
        .filter { it.width > 0 && it.height > 0 }
        .maxByOrNull { it.width.toLong() * it.height.toLong() }

private fun extractLocalArtworkUri(metadata: MediaMetadata?): Uri? {
    if (metadata == null) return null
    val raw = metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
    return raw?.takeIf(::isLocalArtworkUri)?.let(Uri::parse)
}

private fun decodeLocalArtworkUri(context: Context, uri: Uri, maxSizePx: Int): Bitmap? =
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val maxDim = maxOf(w, h)
                if (maxDim > maxSizePx && maxDim > 0) {
                    val scale = maxSizePx.toFloat() / maxDim.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / (sampleSize * 2) >= maxSizePx && maxDim > 0) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@runCatching null
            downscaleArtwork(decoded, maxSizePx)
        }
    }.getOrNull()

internal data class ArtworkCacheKey(
    val packageName: String,
    val title: String,
    val artist: String,
)

internal data class CustomActionsCacheKey(
    val packageName: String,
    val actions: List<String>,
)

internal fun shouldReuseCachedArtwork(
    forceRefresh: Boolean,
    previousKey: ArtworkCacheKey?,
    currentKey: ArtworkCacheKey,
    hasCachedArtwork: Boolean,
): Boolean = !forceRefresh && hasCachedArtwork && previousKey == currentKey

/**
 * Whether a session refresh should read and map the app's custom actions. Only the Expanded
 * media widget can display (or send) them; the Default compact card skips the package-resource
 * lookups custom action icons require, so the Default style costs no extra IPC or allocations.
 */
internal fun shouldReadCustomActions(style: MediaWidgetStyle): Boolean =
    style == MediaWidgetStyle.EXPANDED

/** Largest artwork edge requested for the selected media widget [style]. */
internal fun artworkMaxSizeForStyle(style: MediaWidgetStyle): Int =
    if (style == MediaWidgetStyle.EXPANDED) EXPANDED_ARTWORK_MAX_PX else COMPACT_ARTWORK_MAX_PX

/**
 * Whether [refreshFromControllers] must re-listen / re-read state after [style] changes from
 * [previousStyle]: switching between Default and Expanded changes both the artwork size and
 * whether custom actions are read.
 */
internal fun styleChangeNeedsRefresh(previousStyle: MediaWidgetStyle, newStyle: MediaWidgetStyle): Boolean =
    previousStyle != newStyle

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
    private var cachedArtworkMaxSizePx = 0
    private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pendingArtworkJob: Job? = null
    private var uriArtworkAttemptedKey: ArtworkCacheKey? = null
    private val customActionIconCache = HashMap<String, ImageBitmap?>()
    private var customActionsKey: CustomActionsCacheKey? = null
    private var customActionsSnapshot: List<MediaCustomAction>? = null

    /**
     * Largest artwork edge kept in memory. The compact pill only needs a thumbnail; the expanded
     * card uses the artwork as a full-bleed background, so it asks for a larger copy.
     */
    @Volatile
    private var artworkMaxSizePx = COMPACT_ARTWORK_MAX_PX

    /**
     * Whether the selected media widget style can show custom actions ([MediaWidgetStyle.EXPANDED]).
     * While false, [refreshFromControllers] skips reading custom actions and never resolves their
     * icons, so the default compact card costs no extra session IPC or icon allocations.
     */
    @Volatile
    private var customActionsEnabled = false

    /**
     * Applies the selected media widget [style] to the monitor: the artwork edge and whether
     * custom actions are read. Switching styles re-reads the active session immediately (artwork
     * for the new size, custom actions for the newly enabled/disabled state); a no-op when the
     * style is unchanged.
     */
    fun applyMediaWidgetStyle(style: MediaWidgetStyle) {
        val previousStyle = if (customActionsEnabled) MediaWidgetStyle.EXPANDED else MediaWidgetStyle.DEFAULT
        val nextCustomActions = shouldReadCustomActions(style)
        val nextArtworkMax = artworkMaxSizeForStyle(style)
        val currentArtworkMax = artworkMaxSizePx
        if (!styleChangeNeedsRefresh(previousStyle, style) && nextArtworkMax == currentArtworkMax) return
        artworkMaxSizePx = nextArtworkMax
        customActionsEnabled = nextCustomActions
        pendingArtworkJob?.cancel()
        pendingArtworkJob = null
        uriArtworkAttemptedKey = null
        if (!nextCustomActions) {
            // Switching back to Default drops all custom-action memory (cached icons, key and
            // snapshot); only the EXPANDED -> DEFAULT transition clears it.
            customActionIconCache.clear()
            customActionsKey = null
            customActionsSnapshot = null
        }
        if (isListening) {
            refreshFromControllers(
                trackedControllers.map { it.first },
                forceArtworkRefresh = true,
                forceCustomActionRefresh = true,
            )
        }
    }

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
        pendingArtworkJob?.cancel()
        pendingArtworkJob = null
        uriArtworkAttemptedKey = null
        cachedArtworkKey = null
        cachedArtwork = null
        cachedArtworkMaxSizePx = 0
        customActionIconCache.clear()
        customActionsKey = null
        customActionsSnapshot = null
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
            // Custom action glyphs render at 24 dp; 72 px covers xxxhdpi without keeping a large source.
            drawable?.let { drawableToBitmap(it, maxSizePx = CUSTOM_ACTION_ICON_MAX_PX) }?.asImageBitmap()
        }.getOrNull()
        if (customActionIconCache.size > 32) customActionIconCache.clear()
        customActionIconCache[key] = icon
        return icon
    }

    /**
     * Opens what is playing, like a tap on the system media player: the media notification's
     * `contentIntent` first, then the session's launch intent (many apps, Spotify included, leave
     * it unset), then the package's main activity. Both intents go through [sendPendingIntent]
     * (API 34+ blocks them otherwise).
     */
    fun openMediaApp(launchContext: Context) {
        val controller = activeController
        if (controller != null &&
            MediaNotificationListener.openMediaNotification(launchContext, controller.sessionToken)
        ) {
            return
        }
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
        forceCustomActionRefresh: Boolean = false,
    ) {
        val candidates = controllers.map { controller ->
            val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
            val title = extractTitle(controller.metadata)
            SessionCandidate(state = state, hasTitle = title.isNotBlank())
        }
        val idx = selectActiveSessionIndex(candidates)
        if (idx !in controllers.indices) {
            activeController = null
            pendingArtworkJob?.cancel()
            pendingArtworkJob = null
            uriArtworkAttemptedKey = null
            cachedArtworkKey = null
            cachedArtwork = null
            cachedArtworkMaxSizePx = 0
            customActionIconCache.clear()
            customActionsKey = null
            customActionsSnapshot = null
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
            val rawArt = selectLargestArtworkBitmap(
                metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART),
                metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART),
                metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            )
            val scaled = rawArt?.let { downscaleArtwork(it, maxSizePx = artworkMaxSizePx).asImageBitmap() }
            cachedArtworkKey = artKey
            cachedArtworkMaxSizePx = artworkMaxSizePx
            cachedArtwork = scaled
            scaled
        }

        if (artworkMaxSizePx == EXPANDED_ARTWORK_MAX_PX && uriArtworkAttemptedKey != artKey) {
            uriArtworkAttemptedKey = artKey
            pendingArtworkJob?.cancel()
            pendingArtworkJob = null
            extractLocalArtworkUri(metadata)?.let { uri ->
                val targetMaxPx = artworkMaxSizePx
                pendingArtworkJob = artworkScope.launch {
                    val decoded = decodeLocalArtworkUri(context, uri, targetMaxPx) ?: return@launch
                    mainHandler.post {
                        if (!isListening || cachedArtworkKey != artKey || artworkMaxSizePx != targetMaxPx) {
                            return@post
                        }
                        val current = cachedArtwork
                        if (shouldReplaceArtwork(
                                currentWidth = current?.width ?: 0,
                                currentHeight = current?.height ?: 0,
                                candidateWidth = decoded.width,
                                candidateHeight = decoded.height,
                            )
                        ) {
                            val upgraded = decoded.asImageBitmap()
                            cachedArtwork = upgraded
                            cachedArtworkMaxSizePx = targetMaxPx
                            _playbackState.value = _playbackState.value?.copy(artwork = upgraded)
                        }
                    }
                }
            }
        }

        val playback = chosen.playbackState
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val actions = playback?.actions ?: 0L
        val customActions = if (customActionsEnabled) {
            resolveCustomActions(chosen.packageName, playback, forceCustomActionRefresh)
        } else {
            emptyList()
        }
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
            customActions = customActions,
        )
    }

    /**
     * Maps the active session's custom actions to renderable entries. Only called while the
     * expanded card is selected: the default compact widget ignores custom actions entirely, so
     * the default style avoids the per-action package-resource/IPC lookups their icons need.
     */
    private fun resolveCustomActions(
        packageName: String,
        playback: PlaybackState?,
        forceRefresh: Boolean,
    ): List<MediaCustomAction> {
        val raw = playback?.customActions.orEmpty()
        if (raw.isEmpty()) {
            if (forceRefresh) customActionsKey = null
            return emptyList()
        }
        val key = CustomActionsCacheKey(
            packageName = packageName,
            actions = raw.map { "${it.action}|${it.name}|${it.icon}" },
        )
        if (!forceRefresh && key == customActionsKey && customActionsSnapshot != null) {
            return customActionsSnapshot.orEmpty()
        }
        val resolved = raw.map { custom ->
            MediaCustomAction(
                action = custom.action.orEmpty(),
                name = custom.name?.toString().orEmpty(),
                icon = loadCustomActionIcon(packageName, custom.icon),
                extras = custom.extras,
            )
        }
        customActionsKey = key
        customActionsSnapshot = resolved
        return resolved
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

/** Largest edge for media-app custom action glyphs (rendered at 24 dp). */
internal const val CUSTOM_ACTION_ICON_MAX_PX = 72

internal const val COMPACT_ARTWORK_MAX_PX = 160
internal const val EXPANDED_ARTWORK_MAX_PX = 1080
