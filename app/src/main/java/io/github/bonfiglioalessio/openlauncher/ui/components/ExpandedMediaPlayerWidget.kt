package io.github.bonfiglioalessio.openlauncher.ui.components

import android.app.WallpaperColors
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.core.graphics.ColorUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.repeatOnLifecycle
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.media.MAX_EXPANDED_CUSTOM_ACTIONS
import io.github.bonfiglioalessio.openlauncher.data.media.MediaCustomAction
import io.github.bonfiglioalessio.openlauncher.data.media.drawableToBitmap
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.media.interpolatedMediaPositionMs
import io.github.bonfiglioalessio.openlauncher.data.media.seekPositionForFraction
import io.github.bonfiglioalessio.openlauncher.data.media.selectMediaCustomActions
import io.github.bonfiglioalessio.openlauncher.data.media.shouldShowMediaSeekBar
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sin

private val ExpandedInk = Color.White

/** Peak height of the playing squiggle, in dp (AOSP SquigglyProgress uses a gentle wave). */
private const val SQUIGGLE_AMPLITUDE_DP = 2.1f

/** Length of one full squiggle cycle, in dp. */
private const val SQUIGGLE_WAVELENGTH_DP = 24f

/** How fast the squiggle travels, in dp per second: one wavelength every ~3 s, like AOSP. */
private const val SQUIGGLE_TRAVEL_DP_PER_SEC = 8f

/** Squiggle travel speed in radians per second. */
private val SQUIGGLE_PHASE_SPEED =
    (2.0 * Math.PI * SQUIGGLE_TRAVEL_DP_PER_SEC / SQUIGGLE_WAVELENGTH_DP).toFloat()
private val ExpandedInkDim = Color.White.copy(alpha = 0.72f)

@Immutable
private data class ExpandedMediaMetrics(
    val cardCorner: Dp,
    val padStart: Dp,
    val padEnd: Dp,
    val padTop: Dp,
    val padBottom: Dp,
    val badgeSize: Dp,
    val badgeBottom: Dp,
    val titleSize: TextUnit,
    val titleLineHeight: TextUnit,
    val artistSize: TextUnit,
    val artistLineHeight: TextUnit,
    val titleArtistGap: Dp,
    val playSize: Dp,
    val playCornerPlaying: Dp,
    val playIconSize: Dp,
    val controlsGap: Dp,
    val bottomControlSize: Dp,
    val transportIconSize: Dp,
    val customIconSize: Dp,
)

private fun expandedMediaMetrics(height: MediaWidgetHeight): ExpandedMediaMetrics = when (height) {
    MediaWidgetHeight.COMPACT -> ExpandedMediaMetrics(
        cardCorner = 22.dp,
        padStart = 14.dp,
        padEnd = 12.dp,
        padTop = 8.dp,
        padBottom = 4.dp,
        badgeSize = 18.dp,
        badgeBottom = 3.dp,
        titleSize = 15.sp,
        titleLineHeight = 19.sp,
        artistSize = 12.5.sp,
        artistLineHeight = 16.sp,
        titleArtistGap = 1.dp,
        playSize = 46.dp,
        playCornerPlaying = 13.dp,
        playIconSize = 22.dp,
        controlsGap = 2.dp,
        bottomControlSize = 36.dp,
        transportIconSize = 22.dp,
        customIconSize = 20.dp,
    )
    MediaWidgetHeight.MEDIUM -> ExpandedMediaMetrics(
        cardCorner = 26.dp,
        padStart = 16.dp,
        padEnd = 14.dp,
        padTop = 10.dp,
        padBottom = 6.dp,
        badgeSize = 21.dp,
        badgeBottom = 5.dp,
        titleSize = 17.sp,
        titleLineHeight = 22.sp,
        artistSize = 13.5.sp,
        artistLineHeight = 17.sp,
        titleArtistGap = 2.dp,
        playSize = 52.dp,
        playCornerPlaying = 15.dp,
        playIconSize = 24.dp,
        controlsGap = 4.dp,
        bottomControlSize = 42.dp,
        transportIconSize = 26.dp,
        customIconSize = 22.dp,
    )
    MediaWidgetHeight.LARGE -> ExpandedMediaMetrics(
        cardCorner = 28.dp,
        padStart = 18.dp,
        padEnd = 16.dp,
        padTop = 14.dp,
        padBottom = 8.dp,
        badgeSize = 22.dp,
        badgeBottom = 8.dp,
        titleSize = 18.sp,
        titleLineHeight = 23.sp,
        artistSize = 14.sp,
        artistLineHeight = 18.sp,
        titleArtistGap = 2.dp,
        playSize = 60.dp,
        playCornerPlaying = 18.dp,
        playIconSize = 26.dp,
        controlsGap = 8.dp,
        bottomControlSize = 44.dp,
        transportIconSize = 28.dp,
        customIconSize = 24.dp,
    )
}

/**
 * Expanded Home media card inspired by Android's lock-screen player: full-bleed dimmed album art,
 * title and artist with a large rounded play/pause button, a seek bar, and previous/next plus the
 * media app's custom actions (Favorite, Repeat, Shuffle, ...). Swiping it sideways dismisses it
 * like the compact card.
 */
@Composable
fun ExpandedMediaPlayerWidget(
    state: MediaPlaybackState,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenApp: () -> Unit,
    onSeek: (Long) -> Unit,
    onCustomAction: (MediaCustomAction) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    height: MediaWidgetHeight = MediaWidgetHeight.MEDIUM,
    isVisible: Boolean = true,
) {
    val metrics = expandedMediaMetrics(height)
    // Visibility comes from the caller (showHomeContent && showMedia); lifecycle gating is done
    // inside MediaSeekBar with repeatOnLifecycle(RESUMED). The lifecycle state is read here only
    // to keep the squiggle amplitude visually flat outside RESUMED.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val cardShape = RoundedCornerShape(metrics.cardCorner)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    var widthPx by remember { mutableIntStateOf(0) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val dismissKey = mediaDismissKey(state)
    LaunchedEffect(dismissKey) {
        offsetX.snapTo(0f)
    }
    val dragState = rememberDraggableState { delta ->
        scope.launch { offsetX.snapTo(offsetX.value + delta) }
    }
    val dismissLabel = stringResource(R.string.media_dismiss)
    val controlColors = LocalHomeControlColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width }
            .graphicsLayer {
                val tx = offsetX.value
                translationX = tx
                alpha = if (widthPx > 0) {
                    (1f - (abs(tx) / (widthPx * 0.85f))).coerceIn(0f, 1f)
                } else {
                    1f
                }
            }
            .then(
                if (onDismiss != null) {
                    Modifier.draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStopped = { velocity ->
                            val currentOffset = offsetX.value
                            if (shouldDismissMediaCard(currentOffset, velocity, widthPx)) {
                                val target = (if (currentOffset >= 0f) 1f else -1f) *
                                    widthPx.coerceAtLeast(1) * 1.15f
                                scope.launch {
                                    offsetX.animateTo(target, tween(150))
                                    currentOnDismiss?.invoke()
                                }
                            } else {
                                scope.launch { offsetX.animateTo(0f, tween(180)) }
                            }
                        },
                    )
                } else {
                    Modifier
                }
            )
            .semantics {
                if (onDismiss != null) {
                    customActions = listOf(
                        CustomAccessibilityAction(dismissLabel) {
                            currentOnDismiss?.invoke()
                            true
                        }
                    )
                }
            }
            .homeControlSurface(
                // Artwork covers the fill. Without it, glass shows the wallpaper like the other cards.
                fill = if (controlColors.glass) controlColors.card else Color(0xF016161A),
                rim = Color.White.copy(alpha = 0.14f),
                shape = cardShape,
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.18f)),
                onClickLabel = stringResource(R.string.media_open_app),
                onClick = onOpenApp,
                onLongClickLabel = if (onLongClick != null) {
                    stringResource(R.string.settings_media_widget_style)
                } else {
                    null
                },
                onLongClick = onLongClick?.let { callback ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                },
            ),
    ) {
        if (state.artwork != null) {
            Image(
                bitmap = state.artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.36f),
                            0.5f to Color.Black.copy(alpha = 0.48f),
                            1f to Color.Black.copy(alpha = 0.62f),
                        )
                    ),
            )
        }

        val palette = rememberArtworkPalette(state.artwork)
        val appBadge = rememberMediaAppBadge(state.packageName)
        val playContainer = palette?.container ?: Color(0xFFF2F2F2)
        val playContent = palette?.onContainer ?: Color(0xFF1A1A1E)
        val badgeTint = playContainer

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = metrics.padStart,
                    end = metrics.padEnd,
                    top = metrics.padTop,
                    bottom = metrics.padBottom,
                ),
        ) {
            if (appBadge != null) {
                Image(
                    bitmap = appBadge.bitmap,
                    contentDescription = null,
                    colorFilter = if (appBadge.isMonochrome) ColorFilter.tint(badgeTint) else null,
                    modifier = Modifier
                        .padding(bottom = metrics.badgeBottom)
                        .size(metrics.badgeSize)
                        .then(
                            if (appBadge.isMonochrome) Modifier else Modifier.clip(RoundedCornerShape(6.dp))
                        ),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = metrics.titleSize,
                            lineHeight = metrics.titleLineHeight,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = ExpandedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.artist.isNotBlank()) {
                        Spacer(modifier = Modifier.height(metrics.titleArtistGap))
                        Text(
                            text = state.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = metrics.artistSize,
                                lineHeight = metrics.artistLineHeight,
                            ),
                            color = ExpandedInkDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                ExpandedPlayPauseButton(
                    isPlaying = state.isPlaying,
                    size = metrics.playSize,
                    cornerPlaying = metrics.playCornerPlaying,
                    iconSize = metrics.playIconSize,
                    containerColor = playContainer,
                    contentColor = playContent,
                    onClick = onTogglePlayPause,
                )
            }

            Spacer(modifier = Modifier.height(metrics.controlsGap))

            val showSeekBar = shouldShowMediaSeekBar(state.durationMs, state.canSeek)
            // Like the lock-screen player: Prev, seek bar, Next, then up to two custom actions
            // (Symfonium's Favorite and Repeat). Without a seek bar there is room for three.
            val custom = selectMediaCustomActions(
                state.customActions,
                max = if (showSeekBar) 2 else MAX_EXPANDED_CUSTOM_ACTIONS,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpandedTransportIcon(
                    iconRes = R.drawable.ic_skip_previous,
                    contentDescription = stringResource(R.string.media_previous),
                    touchSize = metrics.bottomControlSize,
                    iconSize = metrics.transportIconSize,
                    onClick = onPrevious,
                )
                if (showSeekBar) {
                    MediaSeekBar(
                        state = state,
                        onSeek = onSeek,
                        isVisible = isVisible,
                        isResumed = isResumed,
                        touchHeight = metrics.bottomControlSize,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                ExpandedTransportIcon(
                    iconRes = R.drawable.ic_skip_next,
                    contentDescription = stringResource(R.string.media_next),
                    touchSize = metrics.bottomControlSize,
                    iconSize = metrics.transportIconSize,
                    onClick = onNext,
                )
                custom.forEach { action ->
                    MediaCustomActionButton(
                        action = action,
                        touchSize = metrics.bottomControlSize,
                        iconSize = metrics.customIconSize,
                        onClick = { onCustomAction(action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaSeekBar(
    state: MediaPlaybackState,
    onSeek: (Long) -> Unit,
    isVisible: Boolean,
    isResumed: Boolean,
    touchHeight: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    // True while a finger is down on the seek bar (tap or drag).
    var isTouching by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    // current values read from inside the repeatOnLifecycle blocks so restarts after a lifecycle
    // return see the latest visibility/playback state without keying the lifecycle collection.
    val isVisibleNow by rememberUpdatedState(isVisible)
    val isPlayingNow by rememberUpdatedState(state.isPlaying)
    val isResumedNow by rememberUpdatedState(isResumed)
    val dragFractionNow by rememberUpdatedState(dragFraction)
    val isTouchingNow by rememberUpdatedState(isTouching)
    // Advances the interpolated position clock only while playback is running and the card is
    // visible. repeatOnLifecycle owns cancellation: the loop stops as soon as the lifecycle drops
    // below RESUMED and restarts when it returns; nowMs is refreshed whenever the effect
    // (re)starts after a visibility, lifecycle or playback change.
    LaunchedEffect(isVisible, state.isPlaying, state.positionMs, state.positionUpdateTimeMs, state.playbackSpeed) {
        nowMs = SystemClock.elapsedRealtime()
        if (!isVisible || !state.isPlaying) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            nowMs = SystemClock.elapsedRealtime()
            while (isPlayingNow && isVisibleNow) {
                delay(500)
                nowMs = SystemClock.elapsedRealtime()
            }
        }
    }
    val livePosition = interpolatedMediaPositionMs(
        positionMs = state.positionMs,
        positionUpdateTimeMs = state.positionUpdateTimeMs,
        playbackSpeed = state.playbackSpeed,
        isPlaying = state.isPlaying,
        durationMs = state.durationMs,
        nowMs = nowMs,
    )
    // After a seek, hold the chosen spot until the session reports a new position.
    var pendingSeekMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(state.positionMs, state.positionUpdateTimeMs) {
        pendingSeekMs = null
    }
    LaunchedEffect(pendingSeekMs) {
        if (pendingSeekMs != null) {
            delay(1500)
            pendingSeekMs = null
        }
    }
    val shownPosition = dragFraction?.let { seekPositionForFraction(it, state.durationMs) }
        ?: pendingSeekMs
        ?: livePosition
    val fraction = if (state.durationMs > 0L) {
        (shownPosition.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    // Squiggle amplitude eases between a wave (playing, resumed, untouched, not dragging and
    // visible) and a flat line (paused, hidden, outside RESUMED, touching/dragging, or the wave
    // frame loop is not running), like AOSP SquigglyProgress. When flat the phase loop is stopped,
    // so the line stays flat.
    val showWave = isResumed && isVisible && state.isPlaying && !isTouching && dragFraction == null
    val amplitudeState = animateFloatAsState(
        targetValue = if (showWave) SQUIGGLE_AMPLITUDE_DP else 0f,
        animationSpec = tween(durationMillis = if (state.isPlaying) 220 else 350),
        label = "mediaSquiggleAmplitude",
    )
    // Phase advances only while playing, resumed, visible and not touching/dragging; it is read
    // in the Canvas draw scope, never in composition. repeatOnLifecycle owns cancellation below
    // RESUMED; keying the effect on showWave alone stops frame work while flat and restarts it
    // when the wave resumes, without relaunching on every drag pixel. The inner condition reads
    // current values, so the loop exits if the wave flattens mid-frame.
    val phaseState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(showWave) {
        if (!showWave) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastFrameNanos = 0L
            while (isResumedNow && isVisibleNow && isPlayingNow && !isTouchingNow && dragFractionNow == null) {
                withFrameNanos { frameNanos ->
                    if (lastFrameNanos != 0L) {
                        val dtSeconds = (frameNanos - lastFrameNanos) / 1_000_000_000f
                        val next = phaseState.floatValue + dtSeconds * SQUIGGLE_PHASE_SPEED
                        phaseState.floatValue = next % (2f * Math.PI.toFloat())
                    }
                    lastFrameNanos = frameNanos
                }
            }
        }
    }
    val squigglePath = remember { Path() }

    var widthPx by remember { mutableIntStateOf(0) }
    val currentDuration by rememberUpdatedState(state.durationMs)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val seekLabel = stringResource(R.string.media_seek)

    fun commit(x: Float) {
        if (widthPx <= 0) return
        val target = seekPositionForFraction(x / widthPx, currentDuration)
        pendingSeekMs = target
        currentOnSeek(target)
    }

    Box(
        modifier = modifier
            .height(touchHeight)
            .onSizeChanged { widthPx = it.width }
            .semantics { contentDescription = seekLabel }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isTouching = true
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        isTouching = false
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset -> commit(offset.x) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0) dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0) dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragFraction?.let { f ->
                            val target = seekPositionForFraction(f, currentDuration)
                            pendingSeekMs = target
                            currentOnSeek(target)
                        }
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val stroke = 2.5.dp.toPx()
            val x = (size.width * fraction).coerceIn(0f, size.width)
            val thumbWidth = 3.5.dp.toPx()
            val thumbGap = 3.dp.toPx()
            // Inactive track: straight, subtle line right of the playhead.
            val inactiveStart = (x + thumbWidth / 2f + thumbGap).coerceAtMost(size.width)
            if (inactiveStart < size.width) {
                drawLine(
                    color = Color.White.copy(alpha = 0.3f),
                    start = Offset(inactiveStart, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            // Active track: squiggle while playing, flat line while paused.
            val activeEnd = (x - thumbWidth / 2f - thumbGap).coerceAtLeast(0f)
            val amplitude = amplitudeState.value.dp.toPx()
            if (activeEnd > 0f) {
                if (amplitude < 0.05f) {
                    drawLine(
                        color = ExpandedInk,
                        start = Offset(0f, cy),
                        end = Offset(activeEnd, cy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                } else {
                    // Phase is read here, in the draw scope, so each frame only redraws the Canvas.
                    val phase = phaseState.floatValue
                    val wavelength = SQUIGGLE_WAVELENGTH_DP.dp.toPx()
                    val step = 1.5.dp.toPx()
                    val taper = 10.dp.toPx()
                    val path = squigglePath
                    path.rewind()
                    var px = 0f
                    var first = true
                    while (true) {
                        val envelope = (minOf(px, activeEnd - px) / taper).coerceIn(0f, 1f)
                        val py = cy + amplitude * envelope *
                            sin(2.0 * Math.PI * px / wavelength + phase).toFloat()
                        if (first) {
                            path.moveTo(px, py)
                            first = false
                        } else {
                            path.lineTo(px, py)
                        }
                        if (px >= activeEnd) break
                        px = (px + step).coerceAtMost(activeEnd)
                    }
                    drawPath(
                        path = path,
                        color = ExpandedInk,
                        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
            // Vertical pill thumb at the playhead.
            val thumbHeight = 15.dp.toPx()
            val thumbLeft = (x - thumbWidth / 2f).coerceIn(0f, (size.width - thumbWidth).coerceAtLeast(0f))
            drawRoundRect(
                color = ExpandedInk,
                topLeft = Offset(thumbLeft, cy - thumbHeight / 2f),
                size = Size(thumbWidth, thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f),
            )
        }
    }
}

@Composable
private fun ExpandedPlayPauseButton(
    isPlaying: Boolean,
    size: Dp,
    cornerPlaying: Dp,
    iconSize: Dp,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val playCorner by animateDpAsState(
        targetValue = if (isPlaying) cornerPlaying else size / 2,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mediaPlayCorner",
    )
    val playShape = RoundedCornerShape(playCorner)
    Box(
        modifier = Modifier
            .size(size)
            .clip(playShape)
            .background(containerColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.2f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(tween(180), initialScale = 0.78f)) togetherWith
                    (fadeOut(tween(110)) + scaleOut(tween(130), targetScale = 0.78f))
            },
            label = "mediaPlayIcon",
        ) { playing ->
            Icon(
                painter = painterResource(
                    if (playing) R.drawable.ic_pause_filled else R.drawable.ic_play_filled
                ),
                contentDescription = stringResource(
                    if (playing) R.string.media_pause else R.string.media_play
                ),
                tint = contentColor,
                modifier = Modifier
                    .size(iconSize)
                    .offset(x = if (playing) 0.dp else 1.dp),
            )
        }
    }
}

@Composable
private fun ExpandedTransportIcon(
    iconRes: Int,
    contentDescription: String,
    touchSize: Dp = 44.dp,
    iconSize: Dp = 28.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(touchSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = ExpandedInk,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun MediaCustomActionButton(
    action: MediaCustomAction,
    touchSize: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    onClick: () -> Unit,
) {
    val label = action.name.ifBlank { action.action }
    Box(
        modifier = Modifier
            .size(touchSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (action.icon != null) {
            Image(
                bitmap = action.icon,
                contentDescription = label,
                colorFilter = ColorFilter.tint(ExpandedInk),
                modifier = Modifier.size(iconSize),
            )
        } else {
            Text(
                text = label,
                color = ExpandedInk,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

/** Lockscreen-style opaque pastel container and dark matching-hue foreground sampled from album art. */
@Immutable
internal data class ArtworkPalette(
    val container: Color,
    val onContainer: Color,
)

@Composable
private fun rememberArtworkPalette(artwork: ImageBitmap?): ArtworkPalette? {
    val palette by produceState<ArtworkPalette?>(initialValue = null, key1 = artwork) {
        value = if (artwork == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                runCatching { artworkPalette(artwork.asAndroidBitmap()) }.getOrNull()
            }
        }
    }
    return palette
}

/**
 * Lockscreen-style palette extracted from [bitmap]; null for empty or fully transparent art.
 *
 * Uses [WallpaperColors.fromBitmap] on API 27+ (matching SystemUI's media seed selection) on a
 * bounded 64 px copy so extraction never scans a full 1080 px image, falling back to 12x12 vibrant
 * sampling when unavailable. Produces an opaque light pastel [ArtworkPalette.container] and a dark
 * matching-hue [ArtworkPalette.onContainer]. Any temporary bitmaps are recycled before returning;
 * [bitmap] is never recycled.
 */
internal fun artworkPalette(bitmap: Bitmap): ArtworkPalette? {
    if (bitmap.width <= 0 || bitmap.height <= 0) return null
    val hardwareCopy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    } else {
        null
    }
    val readable = hardwareCopy ?: bitmap
    var sample: Bitmap? = null
    var paletteSample: Bitmap? = null
    try {
        // createScaledBitmap returns the source itself when it already has the target size.
        val created = Bitmap.createScaledBitmap(readable, SAMPLE_EDGE_PX, SAMPLE_EDGE_PX, true)
        sample = created.takeIf { it !== bitmap && it !== hardwareCopy }
        val pixels = created
        var bestScore = -1f
        var bestR = 0f
        var bestG = 0f
        var bestB = 0f
        var sumR = 0f
        var sumG = 0f
        var sumB = 0f
        var count = 0
        for (y in 0 until pixels.height) {
            for (x in 0 until pixels.width) {
                val c = pixels.getPixel(x, y)
                if (android.graphics.Color.alpha(c) < 128) continue
                val r = android.graphics.Color.red(c) / 255f
                val g = android.graphics.Color.green(c) / 255f
                val b = android.graphics.Color.blue(c) / 255f
                sumR += r
                sumG += g
                sumB += b
                count++
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val saturation = if (maxC > 0f) (maxC - minC) / maxC else 0f
                val score = saturation * (1f - abs(maxC - 0.6f))
                if (score > bestScore) {
                    bestScore = score
                    bestR = r
                    bestG = g
                    bestB = b
                }
            }
        }
        if (count == 0) return null

        val hsl = FloatArray(3)
        val systemSeed: Int? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                val maxDim = maxOf(readable.width, readable.height)
                val seedBitmap = if (maxDim > PALETTE_SAMPLE_MAX_PX) {
                    val scale = PALETTE_SAMPLE_MAX_PX.toFloat() / maxDim.toFloat()
                    val targetW = (readable.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (readable.height * scale).toInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(readable, targetW, targetH, true)
                    paletteSample = scaled.takeIf { it !== bitmap && it !== hardwareCopy && it !== sample }
                    scaled
                } else {
                    readable
                }
                val wc = WallpaperColors.fromBitmap(seedBitmap)
                val candidates = listOfNotNull(wc.primaryColor, wc.secondaryColor, wc.tertiaryColor)
                val chromatic = candidates.firstOrNull { candidate ->
                    val argb = candidate.toArgb()
                    ColorUtils.colorToHSL(argb, hsl)
                    hsl[1] >= 0.08f
                }
                (chromatic ?: wc.primaryColor).toArgb()
            }.getOrNull()
        } else {
            null
        }

        val seedArgb = systemSeed ?: run {
            val r = if (bestScore < 0.08f) sumR / count else bestR
            val g = if (bestScore < 0.08f) sumG / count else bestG
            val b = if (bestScore < 0.08f) sumB / count else bestB
            android.graphics.Color.rgb(
                (r * 255f).toInt().coerceIn(0, 255),
                (g * 255f).toInt().coerceIn(0, 255),
                (b * 255f).toInt().coerceIn(0, 255),
            )
        }
        ColorUtils.colorToHSL(seedArgb, hsl)
        if (hsl[1] < 0.08f) {
            return ArtworkPalette(
                container = Color(0xFFEBEBEB),
                onContainer = Color(0xFF1A1A1E),
            )
        }
        val containerArgb = ColorUtils.HSLToColor(
            floatArrayOf(hsl[0], (hsl[1] * 0.85f).coerceIn(0.45f, 0.90f), 0.88f),
        )
        val onContainerArgb = ColorUtils.HSLToColor(
            floatArrayOf(hsl[0], hsl[1].coerceIn(0.35f, 0.75f), 0.13f),
        )
        return ArtworkPalette(
            container = Color(containerArgb),
            onContainer = Color(onContainerArgb),
        )
    } finally {
        paletteSample?.let { if (!it.isRecycled) it.recycle() }
        sample?.let { if (!it.isRecycled) it.recycle() }
        hardwareCopy?.let { if (!it.isRecycled) it.recycle() }
    }
}

internal fun artworkPastelAccent(bitmap: Bitmap): Color? = artworkPalette(bitmap)?.container

private const val SAMPLE_EDGE_PX = 12
private const val PALETTE_SAMPLE_MAX_PX = 64

@Immutable
private data class MediaAppBadge(
    val bitmap: ImageBitmap,
    val isMonochrome: Boolean,
)

/**
 * The media app's badge above the title; null when unavailable. Prefers the active media
 * notification's monochrome small icon, then the adaptive monochrome icon layer (API 33+), so it
 * can be tinted with the song's pastel accent like Android's lock-screen media player. Falls back
 * to the full-color launcher icon. Loaded off the main thread via produceState, keyed by package
 * name, and bounded to the badge size via [drawableToBitmap].
 */
@Composable
private fun rememberMediaAppBadge(packageName: String): MediaAppBadge? {
    val context = LocalContext.current
    val badge by produceState<MediaAppBadge?>(initialValue = null, key1 = packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (packageName.isBlank()) {
                    null
                } else {
                    val smallIcon = MediaNotificationListener.loadMediaSmallIcon(context, packageName)
                    if (smallIcon != null) {
                        drawableToBitmap(smallIcon, maxSizePx = MEDIA_APP_BADGE_MAX_PX)
                            ?.asImageBitmap()
                            ?.let { MediaAppBadge(it, isMonochrome = true) }
                    } else {
                        val appIcon = context.packageManager.getApplicationIcon(packageName)
                        val monochrome = if (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            appIcon is AdaptiveIconDrawable
                        ) {
                            appIcon.monochrome
                        } else {
                            null
                        }
                        if (monochrome != null) {
                            drawableToBitmap(
                                monochrome,
                                maxSizePx = MEDIA_APP_BADGE_MAX_PX,
                                zoomFactor = 1.42f,
                            )?.asImageBitmap()?.let { MediaAppBadge(it, isMonochrome = true) }
                        } else {
                            drawableToBitmap(appIcon, maxSizePx = MEDIA_APP_BADGE_MAX_PX)
                                ?.asImageBitmap()
                                ?.let { MediaAppBadge(it, isMonochrome = false) }
                        }
                    }
                }
            }.getOrNull()
        }
    }
    return badge
}

/** Shown at 21 dp; 96 px keeps the badge sharp on xxxhdpi while bounding memory. */
private const val MEDIA_APP_BADGE_MAX_PX = 96
