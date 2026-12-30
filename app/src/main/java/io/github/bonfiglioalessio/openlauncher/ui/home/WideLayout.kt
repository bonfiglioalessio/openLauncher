package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import kotlin.math.min

@Immutable
internal data class WideLayoutInfo(
    val isLargeScreen: Boolean,
    val widthDp: Int,
    val heightDp: Int,
    val twoColumnActive: Boolean,
    val contentWidthDp: Int,
    val iconScale: Float,
    /** Scale for the edge alphabet rail's hit zone and letters on wide screens. */
    val railScale: Float,
    val wideSidePaddingDp: Int,
    val showsWideSettings: Boolean,
    /** Short landscape/wide viewports where vertical chrome should stay tight. */
    val compactHeight: Boolean,
)

internal const val LARGE_SCREEN_SW_DP = 600
internal const val TWO_COLUMN_MIN_WIDTH_DP = 600
internal const val TWO_COLUMN_MAX_CONTENT_DP = 720
internal const val SINGLE_COLUMN_MAX_CONTENT_DP = 520
internal const val WIDE_SIDE_MARGIN_DP = 32
internal const val ICON_SCALE_MIN_HEIGHT_DP = 780f
internal const val ICON_SCALE_MAX = 1.3f
internal const val MIN_WIDE_CONTENT_WIDTH_DP = 360
internal const val COMPACT_HEIGHT_MAX_DP = 700
internal const val ANDROID_16_SDK = 36

/** Resolves an unset preference to the current large-screen default. */
internal fun resolveAllowHomeRotation(pref: Boolean?, smallestScreenWidthDp: Int): Boolean =
    pref ?: (smallestScreenWidthDp >= LARGE_SCREEN_SW_DP)

internal fun resolveTwoColumnLayout(pref: Boolean?, smallestScreenWidthDp: Int): Boolean =
    pref ?: (smallestScreenWidthDp >= LARGE_SCREEN_SW_DP)

/**
 * Android 16+ ignores `requestedOrientation` locks on large displays (sw >= 600dp),
 * so an explicit portrait lock cannot be enforced there.
 */
internal fun rotationLockIsEnforced(
    smallestScreenWidthDp: Int,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Boolean = sdkInt < ANDROID_16_SDK || smallestScreenWidthDp < LARGE_SCREEN_SW_DP

/**
 * Horizontal padding shared by full-screen overlays. Uses the current window container
 * width so padding stays centered across folds, resizes and multi-window changes.
 */
@Composable
internal fun rememberOverlayHorizontalPadding(
    maxContentWidthDp: Int = 560,
    minPaddingDp: Int = 20,
): Dp {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val widthDp = if (windowInfo.containerSize.width > 0) {
        with(density) { windowInfo.containerSize.width.toDp() }
    } else {
        configuration.screenWidthDp.dp
    }
    return maxOf(minPaddingDp.dp, (widthDp - maxContentWidthDp.dp) / 2)
}

internal fun computeWideLayout(
    widthDp: Int,
    heightDp: Int,
    smallestWidthDp: Int,
    allowHomeRotation: Boolean,
    twoColumnLayout: Boolean,
    sidePaddingOffsetDp: Int = 0,
): WideLayoutInfo {
    val isLarge = smallestWidthDp >= LARGE_SCREEN_SW_DP
    val twoCol = twoColumnLayout && widthDp >= TWO_COLUMN_MIN_WIDTH_DP && (isLarge || allowHomeRotation)
    val wide = isLarge || twoCol || (allowHomeRotation && widthDp >= TWO_COLUMN_MIN_WIDTH_DP)
    val baseContentWidth = when {
        twoCol -> min(widthDp - 2 * WIDE_SIDE_MARGIN_DP, TWO_COLUMN_MAX_CONTENT_DP)
        wide -> min(widthDp - 2 * WIDE_SIDE_MARGIN_DP, SINGLE_COLUMN_MAX_CONTENT_DP)
        else -> widthDp
    }.coerceAtLeast(0)
    val baseSidePad = if (wide) ((widthDp - baseContentWidth) / 2).coerceAtLeast(WIDE_SIDE_MARGIN_DP) else 0
    val offset = if (wide) {
        sidePaddingOffsetDp.coerceIn(
            PrefsRepository.HOME_SIDE_PADDING_OFFSET_MIN_DP,
            PrefsRepository.HOME_SIDE_PADDING_OFFSET_MAX_DP,
        )
    } else {
        0
    }
    val maxSidePad = ((widthDp - MIN_WIDE_CONTENT_WIDTH_DP) / 2).coerceAtLeast(0)
    val sidePad = if (wide) (baseSidePad + offset).coerceIn(0, maxSidePad) else 0
    val contentWidth = if (wide) (widthDp - 2 * sidePad).coerceAtLeast(0) else widthDp
    val iconScale = if (wide) (heightDp / ICON_SCALE_MIN_HEIGHT_DP).coerceIn(1f, ICON_SCALE_MAX) else 1f
    return WideLayoutInfo(
        isLargeScreen = isLarge,
        widthDp = widthDp,
        heightDp = heightDp,
        twoColumnActive = twoCol,
        contentWidthDp = contentWidth,
        iconScale = iconScale,
        railScale = if (wide) maxOf(1.3f, iconScale) else 1f,
        wideSidePaddingDp = sidePad,
        showsWideSettings = isLarge || widthDp >= LARGE_SCREEN_SW_DP,
        compactHeight = wide && heightDp <= COMPACT_HEIGHT_MAX_DP,
    )
}

@Composable
internal fun rememberWideLayoutInfo(
    twoColumnLayout: Boolean?,
    allowHomeRotation: Boolean?,
    sidePaddingOffsetDp: Int = 0,
): WideLayoutInfo {
    val config = LocalConfiguration.current
    val resolvedTwoColumn = resolveTwoColumnLayout(twoColumnLayout, config.smallestScreenWidthDp)
    val resolvedAllowRotation = resolveAllowHomeRotation(allowHomeRotation, config.smallestScreenWidthDp)
    return remember(
        config.screenWidthDp,
        config.screenHeightDp,
        config.smallestScreenWidthDp,
        resolvedTwoColumn,
        resolvedAllowRotation,
        sidePaddingOffsetDp,
    ) {
        computeWideLayout(
            widthDp = config.screenWidthDp,
            heightDp = config.screenHeightDp,
            smallestWidthDp = config.smallestScreenWidthDp,
            allowHomeRotation = resolvedAllowRotation,
            twoColumnLayout = resolvedTwoColumn,
            sidePaddingOffsetDp = sidePaddingOffsetDp,
        )
    }
}
