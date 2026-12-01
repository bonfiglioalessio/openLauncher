package com.ykatchou.ylauncher.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
        return WaveTransform(translationX = 0f, scale = 1f, alpha = 0.7f)
    }
    val factor = 0.5f * (1f + cos(PI.toFloat() * (dist / waveRadiusPx)))
    val direction = if (leftHandMode) 1f else -1f
    return WaveTransform(
        translationX = maxShiftPx * factor * direction,
        scale = 1f + 0.35f * factor,
        alpha = 0.7f + 0.3f * factor,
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
    onEntryTap: (RailEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val waveRadiusPx = with(density) { 120.dp.toPx() }
    val maxShiftPx = with(density) { 46.dp.toPx() }

    var railHeightPx by remember { mutableIntStateOf(0) }
    val fingerYState = remember { mutableFloatStateOf(-10_000f) }

    val railAlpha by animateFloatAsState(
        targetValue = if (isVisible || isScrubbing) 1f else 0f,
        animationSpec = tween(durationMillis = if (isVisible || isScrubbing) 140 else 200),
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

    val hitWidth = if (isVisible || isScrubbing) 48.dp else 28.dp

    Box(
        modifier = modifier
            .width(hitWidth)
            .onSizeChanged { railHeightPx = it.height }
            .pointerInput(entries) {
                if (entries.isEmpty()) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val heightF = size.height.toFloat().coerceAtLeast(1f)
                    val startIndex = railIndexForY(down.position.y, heightF, entries.size)
                    if (startIndex < 0) return@awaitEachGesture

                    fingerYState.floatValue = down.position.y
                    var lastIndex = startIndex
                    var dragged = false

                    onScrubStart(entries[startIndex])
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) break

                        change.consume()
                        fingerYState.floatValue = change.position.y
                        if (abs(change.position.y - down.position.y) > viewConfiguration.touchSlop) {
                            dragged = true
                        }
                        val nextIndex = railIndexForY(change.position.y, heightF, entries.size)
                        if (nextIndex in entries.indices && nextIndex != lastIndex) {
                            lastIndex = nextIndex
                            dragged = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onScrubMove(entries[nextIndex])
                        }
                    }

                    if (!dragged && lastIndex in entries.indices) {
                        onEntryTap(entries[lastIndex])
                    }
                    onScrubEnd()
                }
            },
        contentAlignment = if (leftHandMode) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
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
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = HomeTextColor,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(shadow = WallpaperTextShadow),
                    modifier = Modifier.graphicsLayer {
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
