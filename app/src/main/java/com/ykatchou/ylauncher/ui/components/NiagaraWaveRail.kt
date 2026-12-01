package com.ykatchou.ylauncher.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ykatchou.ylauncher.R
import com.ykatchou.ylauncher.data.model.RailEntry
import com.ykatchou.ylauncher.ui.theme.HomeTextColor
import com.ykatchou.ylauncher.ui.theme.WallpaperTextShadow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

data class WaveTransform(
    val translationX: Float,
    val scale: Float,
    val alpha: Float,
)

fun computeWaveTransform(
    itemCenterY: Float,
    fingerY: Float,
    waveRadiusPx: Float,
    maxShiftPx: Float,
    leftHandMode: Boolean,
): WaveTransform {
    val dist = abs(itemCenterY - fingerY)
    if (waveRadiusPx <= 0f || dist >= waveRadiusPx) {
        return WaveTransform(translationX = 0f, scale = 1f, alpha = 0.68f)
    }
    val factor = 0.5f * (1f + cos(PI.toFloat() * (dist / waveRadiusPx)))
    val direction = if (leftHandMode) 1f else -1f
    return WaveTransform(
        translationX = maxShiftPx * factor * direction,
        scale = 1f + 0.45f * factor,
        alpha = 0.68f + 0.32f * factor,
    )
}

fun railIndexForY(y: Float, railHeightPx: Float, count: Int): Int {
    if (count <= 0 || railHeightPx <= 0f) return -1
    return ((y / railHeightPx) * count).toInt().coerceIn(0, count - 1)
}

fun computeInitialRailTop(
    downY: Float,
    currentRailTop: Float,
    isAlreadyVisible: Boolean,
    railHeightPx: Float,
    minTopPx: Float,
    maxTopPx: Float,
): Float {
    if (maxTopPx <= minTopPx) return minTopPx
    if (!isAlreadyVisible) {
        return (downY - railHeightPx * 0.45f).coerceIn(minTopPx, maxTopPx)
    }
    val clamped = currentRailTop.coerceIn(minTopPx, maxTopPx)
    return if (downY in clamped..(clamped + railHeightPx)) {
        clamped
    } else {
        computeDraggedRailTop(
            fingerY = downY,
            currentRailTop = clamped,
            railHeightPx = railHeightPx,
            count = 1,
            minTopPx = minTopPx,
            maxTopPx = maxTopPx,
        )
    }
}

fun computeDraggedRailTop(
    fingerY: Float,
    currentRailTop: Float,
    railHeightPx: Float,
    count: Int,
    minTopPx: Float,
    maxTopPx: Float,
): Float {
    if (maxTopPx <= minTopPx) return minTopPx
    val clamped = currentRailTop.coerceIn(minTopPx, maxTopPx)
    val halfRow = if (count > 0) (railHeightPx / count) * 0.5f else 0f
    return when {
        fingerY < clamped + halfRow -> (fingerY - halfRow).coerceIn(minTopPx, maxTopPx)
        fingerY > clamped + railHeightPx - halfRow -> (fingerY - railHeightPx + halfRow).coerceIn(minTopPx, maxTopPx)
        else -> clamped
    }
}

fun computeDynamicWaveParams(
    distFromEdgePx: Float,
    baseShiftPx: Float,
    baseRadiusPx: Float,
    pullDeadzonePx: Float,
    maxTotalShiftPx: Float,
): Pair<Float, Float> {
    val extraPull = (distFromEdgePx - pullDeadzonePx).coerceAtLeast(0f)
    val effectiveShift = (baseShiftPx + extraPull).coerceAtMost(maxTotalShiftPx.coerceAtLeast(baseShiftPx))
    val addedShift = (effectiveShift - baseShiftPx).coerceAtLeast(0f)
    val effectiveRadius = baseRadiusPx + addedShift * 0.85f
    return effectiveShift to effectiveRadius
}

@Composable
fun NiagaraWaveRail(
    entries: List<RailEntry>,
    isVisible: Boolean,
    isScrubbing: Boolean,
    activeEntry: RailEntry?,
    leftHandMode: Boolean,
    onScrubStart: (RailEntry) -> Unit,
    onScrubMove: (RailEntry) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }

    val baseWaveRadiusPx = with(density) { 155.dp.toPx() }
    val baseMaxShiftPx = with(density) { 76.dp.toPx() }
    val pullDeadzonePx = with(density) { 36.dp.toPx() }
    val maxTotalShiftPx = (screenWidthPx * 0.70f).coerceAtLeast(baseMaxShiftPx)
    val exclusionHeightPx = with(density) { 200.dp.toPx() }
    val minRailTopPx = with(density) { 48.dp.toPx() }
    val bottomMarginPx = with(density) { 36.dp.toPx() }
    val badgeGapPx = with(density) { 40.dp.toPx() }
    val badgeHalfPx = with(density) { 22.dp.toPx() }
    val badgeEdgeMarginPx = with(density) { 56.dp.toPx() }
    val dragStartSlopPx = with(density) { 6.dp.toPx() }

    val maxRailHeightDp = (screenHeightDp * 0.56f).dp
    val compactHeightDp = (entries.size * 19).dp.coerceIn(140.dp, maxRailHeightDp)
    val defaultRailHeightPx = with(density) { compactHeightDp.toPx() }

    var containerHeightPx by remember { mutableIntStateOf(0) }
    var railHeightPx by remember { mutableIntStateOf(0) }
    val railTopState = remember { mutableFloatStateOf(Float.NaN) }
    val fingerYState = remember { mutableFloatStateOf(-10_000f) }
    val distFromEdgeState = remember { mutableFloatStateOf(0f) }

    val currentIsVisible by rememberUpdatedState(isVisible)
    val currentOnScrubStart by rememberUpdatedState(onScrubStart)
    val currentOnScrubMove by rememberUpdatedState(onScrubMove)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    val railAlpha by animateFloatAsState(
        targetValue = if (isVisible || isScrubbing) 1f else 0f,
        animationSpec = tween(durationMillis = if (isVisible || isScrubbing) 130 else 190),
        label = "railAlpha",
    )
    val waveProgress by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioNoBouncy,
        ),
        label = "waveProgress",
    )

    val hitWidth = when {
        isVisible || isScrubbing -> 56.dp
        leftHandMode -> 36.dp
        else -> 44.dp
    }

    fun triggerHaptic(entry: RailEntry) {
        val isBoundary = entry == RailEntry.Favorites || entry == RailEntry.Launcher
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (isBoundary) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            }
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    fun resolveRailHeightPx(): Float =
        (if (railHeightPx > 0) railHeightPx.toFloat() else defaultRailHeightPx).coerceAtLeast(1f)

    fun resolveMaxTopPx(totalHeight: Float, railH: Float): Float =
        (totalHeight - bottomMarginPx - railH).coerceAtLeast(minRailTopPx)

    fun resolveEffectiveRailTop(): Float {
        val railH = resolveRailHeightPx()
        val totalH = if (containerHeightPx > 0) containerHeightPx.toFloat() else railH + minRailTopPx + bottomMarginPx
        val maxTop = resolveMaxTopPx(totalH, railH)
        val raw = railTopState.floatValue
        return if (raw.isNaN()) (minRailTopPx + maxTop) * 0.5f else raw.coerceIn(minRailTopPx, maxTop)
    }

    val exclusionModifier = if (!isVisible || isScrubbing) {
        Modifier.systemGestureExclusion { coords ->
            val w = coords.size.width.toFloat()
            val h = coords.size.height.toFloat()
            val center = h * 0.55f
            val top = (center - exclusionHeightPx * 0.5f).coerceAtLeast(0f)
            val bottom = (top + exclusionHeightPx).coerceAtMost(h)
            Rect(0f, top, w, bottom)
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(hitWidth)
            .then(exclusionModifier)
            .onSizeChanged { containerHeightPx = it.height }
            .pointerInput(entries, leftHandMode) {
                if (entries.isEmpty()) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val totalH = size.height.toFloat().coerceAtLeast(1f)
                    val totalW = size.width.toFloat().coerceAtLeast(1f)
                    val railH = resolveRailHeightPx()
                    val maxTop = resolveMaxTopPx(totalH, railH)
                    val defaultTop = (minRailTopPx + maxTop) * 0.5f
                    val curTop = if (railTopState.floatValue.isNaN()) defaultTop else railTopState.floatValue

                    val initialTop = computeInitialRailTop(
                        downY = down.position.y,
                        currentRailTop = curTop,
                        isAlreadyVisible = currentIsVisible,
                        railHeightPx = railH,
                        minTopPx = minRailTopPx,
                        maxTopPx = maxTop,
                    )
                    val startIndex = railIndexForY(down.position.y - initialTop, railH, entries.size)
                    if (startIndex < 0) return@awaitEachGesture

                    var scrubbingStarted = false
                    var lastIndex = startIndex

                    fun edgeDistance(posX: Float, width: Float): Float =
                        if (leftHandMode) posX.coerceAtLeast(0f) else (width - posX).coerceAtLeast(0f)

                    fun beginScrub(posX: Float, posY: Float, top: Float, index: Int) {
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        railTopState.floatValue = top
                        fingerYState.floatValue = posY
                        distFromEdgeState.floatValue = edgeDistance(posX, width)
                        lastIndex = index
                        val entry = entries[index]
                        currentOnScrubStart(entry)
                        scrubbingStarted = true
                        triggerHaptic(entry)
                    }

                    try {
                        if (!currentIsVisible) {
                            beginScrub(down.position.x, down.position.y, initialTop, startIndex)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) break

                            if (!change.pressed) {
                                if (!scrubbingStarted && change.changedToUp()) {
                                    beginScrub(down.position.x, down.position.y, initialTop, startIndex)
                                }
                                break
                            }

                            if (!scrubbingStarted) {
                                val dx = abs(change.position.x - down.position.x)
                                val dy = abs(change.position.y - down.position.y)
                                if (dx >= dragStartSlopPx || dy >= dragStartSlopPx) {
                                    val curRailH = resolveRailHeightPx()
                                    val curMaxTop = resolveMaxTopPx(size.height.toFloat().coerceAtLeast(1f), curRailH)
                                    val movedTop = computeDraggedRailTop(
                                        fingerY = change.position.y,
                                        currentRailTop = initialTop,
                                        railHeightPx = curRailH,
                                        count = entries.size,
                                        minTopPx = minRailTopPx,
                                        maxTopPx = curMaxTop,
                                    )
                                    val movedIdx = railIndexForY(change.position.y - movedTop, curRailH, entries.size)
                                        .coerceIn(0, entries.size - 1)
                                    beginScrub(change.position.x, change.position.y, movedTop, movedIdx)
                                    change.consume()
                                }
                                continue
                            }

                            change.consume()
                            val curRailH = resolveRailHeightPx()
                            val curMaxTop = resolveMaxTopPx(size.height.toFloat().coerceAtLeast(1f), curRailH)
                            val newTop = computeDraggedRailTop(
                                fingerY = change.position.y,
                                currentRailTop = railTopState.floatValue,
                                railHeightPx = curRailH,
                                count = entries.size,
                                minTopPx = minRailTopPx,
                                maxTopPx = curMaxTop,
                            )
                            railTopState.floatValue = newTop
                            fingerYState.floatValue = change.position.y
                            distFromEdgeState.floatValue = edgeDistance(change.position.x, size.width.toFloat())

                            val nextIndex = railIndexForY(change.position.y - newTop, curRailH, entries.size)
                            if (nextIndex in entries.indices && nextIndex != lastIndex) {
                                lastIndex = nextIndex
                                val entry = entries[nextIndex]
                                triggerHaptic(entry)
                                currentOnScrubMove(entry)
                            }
                        }
                    } finally {
                        if (scrubbingStarted) {
                            currentOnScrubEnd()
                        }
                    }
                }
            },
        contentAlignment = if (leftHandMode) Alignment.TopStart else Alignment.TopEnd,
    ) {
        Column(
            modifier = Modifier
                .width(hitWidth)
                .height(compactHeightDp)
                .onSizeChanged { railHeightPx = it.height }
                .graphicsLayer {
                    translationY = resolveEffectiveRailTop()
                }
                .padding(
                    start = if (leftHandMode) 12.dp else 0.dp,
                    end = if (leftHandMode) 0.dp else 12.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (leftHandMode) Alignment.Start else Alignment.End,
        ) {
            val count = entries.size.coerceAtLeast(1)
            entries.forEachIndexed { index, entry ->
                val isSelected = isScrubbing && activeEntry == entry
                val label = when (entry) {
                    RailEntry.Favorites -> "☆"
                    is RailEntry.Letter -> entry.char.toString()
                    RailEntry.Launcher -> "°"
                }

                Text(
                    text = label,
                    fontSize = 13.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = HomeTextColor,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(shadow = WallpaperTextShadow),
                    modifier = Modifier
                        .width(22.dp)
                        .graphicsLayer {
                            val railH = resolveRailHeightPx()
                            val effectiveTop = resolveEffectiveRailTop()
                            val (effectiveShift, effectiveRadius) = computeDynamicWaveParams(
                                distFromEdgePx = distFromEdgeState.floatValue,
                                baseShiftPx = baseMaxShiftPx,
                                baseRadiusPx = baseWaveRadiusPx,
                                pullDeadzonePx = pullDeadzonePx,
                                maxTotalShiftPx = maxTotalShiftPx,
                            )
                            val itemCenterY = effectiveTop + (index + 0.5f) * (railH / count)
                            val wave = computeWaveTransform(
                                itemCenterY = itemCenterY,
                                fingerY = fingerYState.floatValue,
                                waveRadiusPx = effectiveRadius,
                                maxShiftPx = effectiveShift,
                                leftHandMode = leftHandMode,
                            )
                            translationX = wave.translationX * waveProgress
                            val scale = 1f + (wave.scale - 1f) * waveProgress
                            scaleX = scale
                            scaleY = scale
                            alpha = railAlpha * (if (waveProgress > 0.01f) wave.alpha else 0.78f)
                        },
                )
            }
        }

        val currentActiveEntry = activeEntry
        if (waveProgress > 0.05f && currentActiveEntry != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        val railH = resolveRailHeightPx()
                        val effectiveTop = resolveEffectiveRailTop()
                        val (effectiveShift, _) = computeDynamicWaveParams(
                            distFromEdgePx = distFromEdgeState.floatValue,
                            baseShiftPx = baseMaxShiftPx,
                            baseRadiusPx = baseWaveRadiusPx,
                            pullDeadzonePx = pullDeadzonePx,
                            maxTotalShiftPx = maxTotalShiftPx,
                        )
                        val direction = if (leftHandMode) 1f else -1f
                        val maxBadgeShift = (screenWidthPx - badgeEdgeMarginPx).coerceAtLeast(baseMaxShiftPx)
                        val badgeShift = (effectiveShift + badgeGapPx).coerceAtMost(maxBadgeShift)
                        translationX = direction * badgeShift * waveProgress
                        translationY = fingerYState.floatValue
                            .coerceIn(effectiveTop, effectiveTop + railH) - badgeHalfPx
                        alpha = waveProgress
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (currentActiveEntry) {
                    RailEntry.Favorites -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x551C1C1E), CircleShape)
                                .border(1.dp, HomeTextColor.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "☆",
                                fontSize = 18.sp,
                                color = HomeTextColor,
                            )
                        }
                    }
                    RailEntry.Launcher -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x551C1C1E), CircleShape)
                                .border(1.dp, HomeTextColor.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = null,
                                tint = HomeTextColor,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    is RailEntry.Letter -> {
                        Text(
                            text = currentActiveEntry.char.toString(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            color = HomeTextColor.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                        )
                    }
                }
            }
        }
    }
}
