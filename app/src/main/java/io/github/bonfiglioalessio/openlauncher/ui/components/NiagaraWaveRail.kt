package io.github.bonfiglioalessio.openlauncher.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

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

fun computeRestingRailTop(
    positionPercent: Int,
    minTopPx: Float,
    maxTopPx: Float,
): Float {
    if (maxTopPx <= minTopPx) return minTopPx
    val fraction = positionPercent.coerceIn(0, 100) / 100f
    return minTopPx + (maxTopPx - minTopPx) * fraction
}

fun computeDynamicWaveParams(
    distFromEdgePx: Float,
    baseShiftPx: Float,
    baseRadiusPx: Float,
    pullDeadzonePx: Float,
    maxTotalShiftPx: Float,
    pullDamping: Float = 0.65f,
): Pair<Float, Float> {
    val extraPull = ((distFromEdgePx - pullDeadzonePx) * pullDamping).coerceAtLeast(0f)
    val effectiveShift = (baseShiftPx + extraPull).coerceAtMost(maxTotalShiftPx.coerceAtLeast(baseShiftPx))
    val addedShift = (effectiveShift - baseShiftPx).coerceAtLeast(0f)
    val effectiveRadius = baseRadiusPx + addedShift * 0.85f
    return effectiveShift to effectiveRadius
}

data class RailMetrics(
    val railHeightDp: Float,
    val letterFontSizeDp: Float,
    val letterLineHeightDp: Float,
    val letterWidthDp: Float,
    /** Width of the edge touch strip that drives scrubbing. */
    val hitWidthDp: Float,
    /** Full width of the visual rail container; never narrower than the letter column needs. */
    val railWidthDp: Float,
    val bubbleOuterSizeDp: Float,
    val bubbleInnerSizeDp: Float,
    val bubbleFontSizeDp: Float,
    val bubbleIconSizeDp: Float,
)

enum class RailSide {
    LEFT,
    RIGHT,
}

/**
 * Visual scrub state shared between the two rail instances in dual-edge mode so the visible
 * right-side rail animates when the (hidden) left-side rail is scrubbed.
 */
class RailScrubVisualState {
    val railTop = mutableFloatStateOf(Float.NaN)
    val fingerY = mutableFloatStateOf(-10_000f)
    val distFromEdge = mutableFloatStateOf(0f)
}

data class DualRailVisibility(
    val leftVisible: Boolean,
    val rightVisible: Boolean,
    val leftScrubbing: Boolean,
    val rightScrubbing: Boolean,
    val activeSide: RailSide,
)

fun resolveDualRailVisibility(
    leftHandMode: Boolean,
    alphabetOnBothSides: Boolean,
    showAlphabetOnHome: Boolean,
    isScrubbing: Boolean,
    isAlphabetBrowse: Boolean,
    activeScrubSide: RailSide?,
    rightSideOnly: Boolean = true,
): DualRailVisibility {
    val preferredSide = if (leftHandMode) RailSide.LEFT else RailSide.RIGHT
    if (!alphabetOnBothSides) {
        val visible = showAlphabetOnHome || isAlphabetBrowse || isScrubbing
        return DualRailVisibility(
            leftVisible = leftHandMode && visible,
            rightVisible = !leftHandMode && visible,
            leftScrubbing = leftHandMode && isScrubbing,
            rightScrubbing = !leftHandMode && isScrubbing,
            activeSide = preferredSide,
        )
    }

    val activeSide = activeScrubSide ?: preferredSide
    if (!rightSideOnly) {
        // Legacy dual-edge mode: the visible rail follows whichever side is being scrubbed.
        return when {
            isScrubbing -> DualRailVisibility(
                leftVisible = activeSide == RailSide.LEFT,
                rightVisible = activeSide == RailSide.RIGHT,
                leftScrubbing = activeSide == RailSide.LEFT,
                rightScrubbing = activeSide == RailSide.RIGHT,
                activeSide = activeSide,
            )
            isAlphabetBrowse -> DualRailVisibility(
                leftVisible = activeSide == RailSide.LEFT,
                rightVisible = activeSide == RailSide.RIGHT,
                leftScrubbing = false,
                rightScrubbing = false,
                activeSide = activeSide,
            )
            else -> DualRailVisibility(
                leftVisible = showAlphabetOnHome && leftHandMode,
                rightVisible = showAlphabetOnHome && !leftHandMode,
                leftScrubbing = false,
                rightScrubbing = false,
                activeSide = activeSide,
            )
        }
    }

    // Single visible rail: it follows the preferred side (right, or left in left-hand mode),
    // and both edges still drive it.
    return when {
        isScrubbing -> DualRailVisibility(
            leftVisible = preferredSide == RailSide.LEFT,
            rightVisible = preferredSide == RailSide.RIGHT,
            leftScrubbing = preferredSide == RailSide.LEFT,
            rightScrubbing = preferredSide == RailSide.RIGHT,
            activeSide = preferredSide,
        )
        isAlphabetBrowse -> DualRailVisibility(
            leftVisible = preferredSide == RailSide.LEFT,
            rightVisible = preferredSide == RailSide.RIGHT,
            leftScrubbing = false,
            rightScrubbing = false,
            activeSide = preferredSide,
        )
        else -> DualRailVisibility(
            leftVisible = preferredSide == RailSide.LEFT && showAlphabetOnHome,
            rightVisible = preferredSide == RailSide.RIGHT && showAlphabetOnHome,
            leftScrubbing = false,
            rightScrubbing = false,
            activeSide = preferredSide,
        )
    }
}

fun computeRailMetrics(
    entryCount: Int,
    screenHeightDp: Float,
    systemFontScale: Float,
    leftHandMode: Boolean,
    edgeSizeDp: Float? = null,
    engagementScale: Float = 1f,
): RailMetrics {
    val scale = engagementScale.coerceIn(0.8f, 1.6f)
    val clampedFontScale = systemFontScale.coerceIn(0.85f, 1.35f)
    val heightScale = clampedFontScale.coerceAtLeast(1f)
    val baseMaxFraction = (0.56f + (heightScale - 1f) * 0.52f).coerceIn(0.56f, 0.74f)
    val maxHeightFraction = if (screenHeightDp < 560f) maxOf(baseMaxFraction, 0.76f) else baseMaxFraction
    val maxRailHeightDp = (screenHeightDp * maxHeightFraction)
        .coerceAtMost((screenHeightDp - 84f).coerceAtLeast(140f))
        .coerceAtLeast(140f)
    val desiredRowHeightDp = 19f * heightScale * scale
    val railHeightDp = (entryCount.coerceAtLeast(0) * desiredRowHeightDp).coerceIn(140f, maxRailHeightDp)
    val slotHeightDp = if (entryCount > 0) railHeightDp / entryCount else desiredRowHeightDp

    val desiredLetterDp = 13f * clampedFontScale * scale
    val maxLetterDp = (slotHeightDp * 0.84f).coerceAtLeast(7f).coerceAtMost(slotHeightDp)
    val letterFontSizeDp = desiredLetterDp.coerceAtMost(maxLetterDp)
    val letterLineHeightDp = (letterFontSizeDp + 1f).coerceAtMost(slotHeightDp.coerceAtLeast(letterFontSizeDp))
    val letterWidthDp = (letterFontSizeDp * 1.55f).coerceIn(22f, 28f * scale)

    val baseHitWidthDp = edgeSizeDp
        ?.coerceIn(16f, 64f)
        ?.times(scale)
        ?: (if (leftHandMode) 36f else 44f) * scale
    // The touch strip follows the edge-size setting (scaled on tablets), while the visual
    // rail keeps enough room for the letter column (letter width + edge padding + breathing room).
    val hitWidthDp = baseHitWidthDp
    val railWidthDp = maxOf(baseHitWidthDp, letterWidthDp + 14f)

    val bubbleScale = heightScale * scale
    return RailMetrics(
        railHeightDp = railHeightDp,
        letterFontSizeDp = letterFontSizeDp,
        letterLineHeightDp = letterLineHeightDp,
        letterWidthDp = letterWidthDp,
        hitWidthDp = hitWidthDp,
        railWidthDp = railWidthDp,
        bubbleOuterSizeDp = 44f * bubbleScale,
        bubbleInnerSizeDp = 42f * bubbleScale,
        bubbleFontSizeDp = 19f * bubbleScale,
        bubbleIconSizeDp = 20f * bubbleScale,
    )
}

fun resolveAccessibilityRailIndex(
    entries: List<RailEntry>,
    currentEntry: RailEntry?,
): Int {
    if (entries.isEmpty()) return -1
    return currentEntry?.let { entries.indexOf(it) }?.takeIf { it >= 0 } ?: 0
}

fun resolveRailEntryForProgress(
    entries: List<RailEntry>,
    progressValue: Float,
): RailEntry? {
    if (entries.isEmpty()) return null
    val index = progressValue.roundToInt().coerceIn(0, entries.lastIndex)
    return entries[index]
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
    allowSystemBackGesture: Boolean = isVisible,
    restingAlpha: Float = 0.78f,
    isOnHome: Boolean = !isVisible && !isScrubbing,
    restingPositionPercent: Int = 50,
    currentEntry: RailEntry? = activeEntry,
    exposeSemantics: Boolean = true,
    onAccessibilitySelect: (RailEntry) -> Unit = {},
    scrubVisualState: RailScrubVisualState? = null,
    edgeSizeDp: Int? = null,
    engagementScale: Float = 1f,
    /** When scrub visuals are shared, only the primary/visible rail should settle the resting position. */
    ownsRestingAnimation: Boolean = true,
    /** True when the partner rail (sharing these visuals) is already on screen. */
    partnerRailVisible: Boolean = false,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val windowSize = LocalWindowInfo.current.containerSize
    val screenHeightDp = with(density) { windowSize.height.toDp().value }
    val screenWidthPx = windowSize.width.toFloat()
    val metrics = computeRailMetrics(
        entryCount = entries.size,
        screenHeightDp = screenHeightDp,
        systemFontScale = density.fontScale,
        leftHandMode = leftHandMode,
        edgeSizeDp = edgeSizeDp?.toFloat(),
        engagementScale = engagementScale,
    )

    val baseWaveRadiusPx = with(density) { 140.dp.toPx() }
    val baseMaxShiftPx = with(density) { 68.dp.toPx() }
    val pullDeadzonePx = with(density) { 72.dp.toPx() }
    val maxTotalShiftPx = (screenWidthPx * 0.58f).coerceAtLeast(baseMaxShiftPx)
    val exclusionHeightPx = with(density) { 200.dp.toPx() }
    val minRailTopPx = with(density) { 48.dp.toPx() }
    val bottomMarginPx = with(density) { 36.dp.toPx() }
    val badgeGapPx = with(density) { 38.dp.toPx() }
    val badgeHalfPx = with(density) { (metrics.bubbleOuterSizeDp * 0.5f).dp.toPx() }
    val badgeEdgeMarginPx = with(density) { 56.dp.toPx() }
    val dragStartSlopPx = with(density) { 6.dp.toPx() }

    val compactHeightDp = metrics.railHeightDp.dp
    val defaultRailHeightPx = with(density) { compactHeightDp.toPx() }
    val letterFontSizeSp = with(density) { metrics.letterFontSizeDp.dp.toSp() }
    val letterLineHeightSp = with(density) { metrics.letterLineHeightDp.dp.toSp() }
    val bubbleFontSizeSp = with(density) { metrics.bubbleFontSizeDp.dp.toSp() }

    var containerHeightPx by remember { mutableIntStateOf(0) }
    var railHeightPx by remember { mutableIntStateOf(0) }
    val fallbackRailTopState = remember { mutableFloatStateOf(Float.NaN) }
    val fallbackFingerYState = remember { mutableFloatStateOf(-10_000f) }
    val fallbackDistFromEdgeState = remember { mutableFloatStateOf(0f) }
    val railTopState = scrubVisualState?.railTop ?: fallbackRailTopState
    val fingerYState = scrubVisualState?.fingerY ?: fallbackFingerYState
    val distFromEdgeState = scrubVisualState?.distFromEdge ?: fallbackDistFromEdgeState

    val currentIsVisible by rememberUpdatedState(isVisible)
    val currentOwnsRestingAnimation by rememberUpdatedState(ownsRestingAnimation)
    val currentPartnerRailVisible by rememberUpdatedState(partnerRailVisible)
    val currentAllowSystemBackGesture by rememberUpdatedState(allowSystemBackGesture)
    val currentRestingAlpha by rememberUpdatedState(restingAlpha)
    val currentRestingPositionPercent by rememberUpdatedState(restingPositionPercent)
    val currentOnScrubStart by rememberUpdatedState(onScrubStart)
    val currentOnScrubMove by rememberUpdatedState(onScrubMove)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)
    val currentOnAccessibilitySelect by rememberUpdatedState(onAccessibilitySelect)

    val railAlphaState = animateFloatAsState(
        targetValue = if (isVisible || isScrubbing) 1f else 0f,
        animationSpec = tween(durationMillis = if (isVisible || isScrubbing) 130 else 190),
        label = "railAlpha",
    )
    val waveProgressState = animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioNoBouncy,
        ),
        label = "waveProgress",
    )

    val hitWidth = metrics.hitWidthDp.dp
    val railWidth = metrics.railWidthDp.dp

    fun triggerHaptic(entry: RailEntry) {
        val isBoundary = entry == RailEntry.Favorites || entry == RailEntry.Folders ||
            entry == RailEntry.Work || entry == RailEntry.Private || entry == RailEntry.Launcher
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

    fun resolveRestingRailTop(totalHeight: Float, railH: Float): Float =
        computeRestingRailTop(
            positionPercent = currentRestingPositionPercent,
            minTopPx = minRailTopPx,
            maxTopPx = resolveMaxTopPx(totalHeight, railH),
        )

    fun resolveEffectiveRailTop(): Float {
        val railH = resolveRailHeightPx()
        val totalH = if (containerHeightPx > 0) containerHeightPx.toFloat() else railH + minRailTopPx + bottomMarginPx
        val maxTop = resolveMaxTopPx(totalH, railH)
        val raw = railTopState.floatValue
        return if (raw.isNaN()) resolveRestingRailTop(totalH, railH) else raw.coerceIn(minRailTopPx, maxTop)
    }

    LaunchedEffect(isOnHome, isScrubbing, restingPositionPercent, containerHeightPx, railHeightPx) {
        if (currentOwnsRestingAnimation && isOnHome && !isScrubbing && containerHeightPx > 0) {
            val railH = resolveRailHeightPx()
            val targetTop = resolveRestingRailTop(containerHeightPx.toFloat(), railH)
            val current = railTopState.floatValue
            if (current.isNaN()) {
                railTopState.floatValue = targetTop
            } else if (abs(current - targetTop) > 0.5f) {
                animate(
                    initialValue = current,
                    targetValue = targetTop,
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioNoBouncy,
                    ),
                ) { value, _ ->
                    railTopState.floatValue = value
                }
            }
        }
    }

    val exclusionModifier = if (!allowSystemBackGesture || isScrubbing) {
        Modifier.systemGestureExclusion { coords ->
            val w = coords.size.width.toFloat()
            val h = coords.size.height.toFloat()
            val railH = resolveRailHeightPx()
            val restingTop = resolveRestingRailTop(h, railH)
            val center = (restingTop + railH * 0.5f).coerceIn(0f, h)
            val top = (center - exclusionHeightPx * 0.5f).coerceAtLeast(0f)
            val bottom = (top + exclusionHeightPx).coerceAtMost(h)
            Rect(0f, top, w, bottom)
        }
    } else {
        Modifier
    }

    val railA11yLabel = stringResource(R.string.rail_a11y_label)
    val openAppsLabel = stringResource(R.string.rail_a11y_open_apps)
    val returnHomeLabel = stringResource(R.string.rail_a11y_return_home)
    val nextSectionLabel = stringResource(R.string.rail_a11y_next_section)
    val prevSectionLabel = stringResource(R.string.rail_a11y_prev_section)
    val jumpFavoritesLabel = stringResource(R.string.rail_a11y_jump_favorites)
    val jumpFoldersLabel = stringResource(R.string.rail_a11y_jump_folders)
    val jumpWorkLabel = stringResource(R.string.rail_a11y_jump_work)
    val jumpPrivateLabel = stringResource(R.string.rail_a11y_jump_private)
    val jumpLauncherLabel = stringResource(R.string.rail_a11y_jump_launcher)

    val a11yIndex = resolveAccessibilityRailIndex(entries, currentEntry)
    val resolvedA11yEntry = entries.getOrNull(a11yIndex)
    val a11yStateDesc = when (resolvedA11yEntry) {
        RailEntry.Favorites -> stringResource(R.string.rail_a11y_favorites)
        RailEntry.Folders -> stringResource(R.string.rail_a11y_folders)
        RailEntry.Work -> stringResource(R.string.rail_a11y_work)
        RailEntry.Private -> stringResource(R.string.rail_a11y_private)
        RailEntry.Launcher -> stringResource(R.string.rail_a11y_launcher)
        is RailEntry.Letter -> stringResource(R.string.rail_a11y_section, resolvedA11yEntry.char.toString())
        null -> ""
    }

    val semanticsModifier = if (entries.isEmpty() || !exposeSemantics) {
        Modifier.clearAndSetSemantics { hideFromAccessibility() }
    } else {
        Modifier.clearAndSetSemantics {
            contentDescription = railA11yLabel
            stateDescription = a11yStateDesc
            if (entries.size >= 2) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = a11yIndex.toFloat(),
                    range = 0f..entries.lastIndex.toFloat(),
                    steps = (entries.size - 2).coerceAtLeast(0),
                )
                setProgress { targetValue ->
                    val target = resolveRailEntryForProgress(entries, targetValue)
                        ?: return@setProgress false
                    if (target == resolvedA11yEntry) return@setProgress false
                    triggerHaptic(target)
                    currentOnAccessibilitySelect(target)
                    true
                }
            }
            onClick(label = if (isOnHome) openAppsLabel else returnHomeLabel) {
                val target = if (isOnHome) {
                    entries.firstOrNull {
                        it is RailEntry.Letter || it == RailEntry.Folders ||
                            it is RailEntry.Work || it is RailEntry.Private
                    } ?: entries.lastOrNull()
                } else {
                    RailEntry.Favorites
                } ?: return@onClick false
                triggerHaptic(target)
                currentOnAccessibilitySelect(target)
                true
            }
            val actions = buildList {
                if (a11yIndex + 1 < entries.size) {
                    add(
                        CustomAccessibilityAction(nextSectionLabel) {
                            val target = entries[a11yIndex + 1]
                            triggerHaptic(target)
                            currentOnAccessibilitySelect(target)
                            true
                        },
                    )
                }
                if (a11yIndex - 1 >= 0) {
                    add(
                        CustomAccessibilityAction(prevSectionLabel) {
                            val target = entries[a11yIndex - 1]
                            triggerHaptic(target)
                            currentOnAccessibilitySelect(target)
                            true
                        },
                    )
                }
                if (!isOnHome && RailEntry.Favorites in entries) {
                    add(
                        CustomAccessibilityAction(jumpFavoritesLabel) {
                            triggerHaptic(RailEntry.Favorites)
                            currentOnAccessibilitySelect(RailEntry.Favorites)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Folders && RailEntry.Folders in entries) {
                    add(
                        CustomAccessibilityAction(jumpFoldersLabel) {
                            triggerHaptic(RailEntry.Folders)
                            currentOnAccessibilitySelect(RailEntry.Folders)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Work && RailEntry.Work in entries) {
                    add(
                        CustomAccessibilityAction(jumpWorkLabel) {
                            triggerHaptic(RailEntry.Work)
                            currentOnAccessibilitySelect(RailEntry.Work)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Private && RailEntry.Private in entries) {
                    add(
                        CustomAccessibilityAction(jumpPrivateLabel) {
                            triggerHaptic(RailEntry.Private)
                            currentOnAccessibilitySelect(RailEntry.Private)
                            true
                        },
                    )
                }
                if (resolvedA11yEntry != RailEntry.Launcher && RailEntry.Launcher in entries) {
                    add(
                        CustomAccessibilityAction(jumpLauncherLabel) {
                            triggerHaptic(RailEntry.Launcher)
                            currentOnAccessibilitySelect(RailEntry.Launcher)
                            true
                        },
                    )
                }
            }
            if (actions.isNotEmpty()) {
                customActions = actions
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(railWidth)
            .then(semanticsModifier)
            .onSizeChanged { containerHeightPx = it.height },
        contentAlignment = if (leftHandMode) Alignment.TopStart else Alignment.TopEnd,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(hitWidth)
                .then(exclusionModifier)
                .pointerInput(entries, leftHandMode) {
                    if (entries.isEmpty()) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val totalH = size.height.toFloat().coerceAtLeast(1f)
                        val totalW = size.width.toFloat().coerceAtLeast(1f)
                        val railH = resolveRailHeightPx()
                        val maxTop = resolveMaxTopPx(totalH, railH)
                        val defaultTop = resolveRestingRailTop(totalH, railH)
                        val curTop = if (railTopState.floatValue.isNaN()) defaultTop else railTopState.floatValue

                        val initialTop = computeInitialRailTop(
                            downY = down.position.y,
                            currentRailTop = curTop,
                            isAlreadyVisible = currentIsVisible || currentPartnerRailVisible,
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
                            if (!currentAllowSystemBackGesture) {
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
        )
        Column(
            modifier = Modifier
                .width(railWidth)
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
            val typography = MaterialTheme.typography
            val railTextShadow = LocalOverlayText.current.shadow
            val railTextStyle = remember(typography, railTextShadow) {
                typography.labelSmall.copy(
                    shadow = railTextShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both,
                    ),
                )
            }
            entries.forEachIndexed { index, entry ->
                val waveItemModifier = Modifier.graphicsLayer {
                    val progress = waveProgressState.value
                    val currentRailAlpha = railAlphaState.value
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
                    translationX = wave.translationX * progress
                    val scale = 1f + (wave.scale - 1f) * progress
                    scaleX = scale
                    scaleY = scale
                    alpha = currentRailAlpha * (if (progress > 0.01f) wave.alpha else currentRestingAlpha)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .width(metrics.letterWidthDp.dp)
                        .then(waveItemModifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry == RailEntry.Work || entry == RailEntry.Private || entry == RailEntry.Folders) {
                        Icon(
                            painter = painterResource(
                                when (entry) {
                                    RailEntry.Private -> R.drawable.ic_lock
                                    RailEntry.Folders -> R.drawable.ic_folder
                                    else -> R.drawable.ic_work
                                },
                            ),
                            contentDescription = null,
                            tint = LocalOverlayText.current.text,
                            modifier = Modifier.size((metrics.letterFontSizeDp * 0.95f).dp),
                        )
                    } else {
                        val label = when (entry) {
                            RailEntry.Favorites -> "☆"
                            is RailEntry.Letter -> entry.char.toString()
                            RailEntry.Launcher -> "°"
                            RailEntry.Folders,
                            RailEntry.Work,
                            RailEntry.Private -> ""
                        }

                        Text(
                            text = label,
                            fontSize = letterFontSizeSp,
                            lineHeight = letterLineHeightSp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalOverlayText.current.text,
                            textAlign = TextAlign.Center,
                            style = railTextStyle,
                        )
                    }
                }
            }
        }

        val currentActiveEntry = activeEntry
        Box(
            modifier = Modifier
                .size(metrics.bubbleOuterSizeDp.dp)
                .graphicsLayer {
                    val progress = waveProgressState.value
                    val entry = currentActiveEntry
                    if (entry == null || progress <= 0.01f) {
                        alpha = 0f
                        return@graphicsLayer
                    }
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
                    translationX = direction * badgeShift * progress
                    translationY = fingerYState.floatValue
                        .coerceIn(effectiveTop, effectiveTop + railH) - badgeHalfPx
                    alpha = progress
                },
            contentAlignment = Alignment.Center,
        ) {
            if (currentActiveEntry != null) {
                Box(
                    modifier = Modifier
                        .size(metrics.bubbleInnerSizeDp.dp)
                        .background(Color(0xCC1C1C1E), CircleShape)
                        .border(1.dp, HomeTextColor.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when (currentActiveEntry) {
                        RailEntry.Favorites -> {
                            Text(
                                text = "☆",
                                fontSize = bubbleFontSizeSp,
                                maxLines = 1,
                                softWrap = false,
                                color = HomeTextColor,
                            )
                        }
                        RailEntry.Folders -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_folder),
                                contentDescription = null,
                                tint = HomeTextColor,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        RailEntry.Work -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_work),
                                contentDescription = null,
                                tint = HomeTextColor,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        RailEntry.Private -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_lock),
                                contentDescription = null,
                                tint = HomeTextColor,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        RailEntry.Launcher -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = null,
                                tint = HomeTextColor,
                                modifier = Modifier.size(metrics.bubbleIconSizeDp.dp),
                            )
                        }
                        is RailEntry.Letter -> {
                            Text(
                                text = currentActiveEntry.char.toString(),
                                fontSize = bubbleFontSizeSp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                                color = HomeTextColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
