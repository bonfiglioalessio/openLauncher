package com.ykatchou.ylauncher.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    val waveRadiusPx = with(density) { 155.dp.toPx() }
    val maxShiftPx = with(density) { 88.dp.toPx() }
    val exclusionHeightPx = with(density) { 200.dp.toPx() }

    val maxRailHeightDp = (screenHeightDp * 0.68f).dp
    val compactHeightDp = (entries.size * 22).dp.coerceIn(140.dp, maxRailHeightDp)

    var railHeightPx by remember { mutableIntStateOf(0) }
    val fingerYState = remember { mutableFloatStateOf(-10_000f) }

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
        isVisible || isScrubbing -> 64.dp
        leftHandMode -> 36.dp
        else -> 60.dp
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

    Box(
        modifier = modifier.width(hitWidth),
        contentAlignment = if (leftHandMode) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Column(
            modifier = Modifier
                .width(hitWidth)
                .height(compactHeightDp)
                .systemGestureExclusion { coords ->
                    val w = coords.size.width.toFloat()
                    val h = coords.size.height.toFloat()
                    val top = ((h - exclusionHeightPx) / 2f).coerceAtLeast(0f)
                    val bottom = (top + exclusionHeightPx).coerceAtMost(h)
                    Rect(0f, top, w, bottom)
                }
                .onSizeChanged { railHeightPx = it.height }
                .pointerInput(entries) {
                    if (entries.isEmpty()) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val heightF = size.height.toFloat().coerceAtLeast(1f)
                        val startIndex = railIndexForY(down.position.y, heightF, entries.size)
                        if (startIndex < 0) return@awaitEachGesture

                        var scrubbingStarted = false
                        try {
                            fingerYState.floatValue = down.position.y
                            var lastIndex = startIndex
                            val initialEntry = entries[startIndex]
                            onScrubStart(initialEntry)
                            scrubbingStarted = true
                            triggerHaptic(initialEntry)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break

                                change.consume()
                                fingerYState.floatValue = change.position.y
                                val nextIndex = railIndexForY(change.position.y, heightF, entries.size)
                                if (nextIndex in entries.indices && nextIndex != lastIndex) {
                                    lastIndex = nextIndex
                                    val entry = entries[nextIndex]
                                    triggerHaptic(entry)
                                    onScrubMove(entry)
                                }
                            }
                        } finally {
                            if (scrubbingStarted) {
                                onScrubEnd()
                            }
                        }
                    }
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
                            val heightF = railHeightPx.toFloat()
                            if (heightF <= 0f) {
                                alpha = railAlpha
                                return@graphicsLayer
                            }
                            val itemCenterY = (index + 0.5f) * (heightF / count)
                            val wave = computeWaveTransform(
                                itemCenterY = itemCenterY,
                                fingerY = fingerYState.floatValue,
                                waveRadiusPx = waveRadiusPx,
                                maxShiftPx = maxShiftPx,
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
    }
}
