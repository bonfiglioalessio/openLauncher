package io.github.bonfiglioalessio.openlauncher.ui.theme

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** Whether the system builds a Material You palette from the wallpaper (Android 12+). */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsDynamicColor(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/**
 * Fills of the controls drawn over the wallpaper: Quick chips, the Quick button, the bottom bar,
 * the media and To-Do cards, and the cards of the Search, Timeline and Hub overlays. They stay
 * dark in both themes because their content is white; dynamic color only tints them (see
 * [tintedHomeControlColors]) and the glass style makes them more see-through (see [asGlass]).
 */
@Immutable
data class HomeControlColors(
    /** Translucent chips, bars and cards. */
    val card: Color,
    /** Translucent round buttons. */
    val button: Color,
    /** Search field, over the Search scrim. */
    val searchField: Color,
    /** Round keyboard button in Search. */
    val searchButton: Color,
    /** Chip or button with unread notifications. */
    val unread: Color,
    /** Chip or button that is switched on (torch). */
    val active: Color,
    /** Content placed on [active]. */
    val onActive: Color,
    /** Glass style: lighter fills, a sheen and a lit rim (see [homeControlSurface]). */
    val glass: Boolean = false,
    /** Clear glass, over a frosted wallpaper: the fills are a faint white veil (see [asClearGlass]). */
    val clear: Boolean = false,
)

val MonochromeHomeControlColors = HomeControlColors(
    card = Color(0xCC16161A),
    button = Color(0xBB1C1C1E),
    searchField = Color(0x991C1C1E),
    searchButton = Color(0xCC242426),
    unread = Color(0xE0222228),
    active = Color.White,
    onActive = Color(0xFF141416),
)

val LocalHomeControlColors = staticCompositionLocalOf { MonochromeHomeControlColors }

private const val CONTROL_TINT = 0.40f
private const val UNREAD_TINT = 0.60f

/** Monochrome control fills pulled towards the wallpaper accent of [darkScheme], same opacity. */
internal fun tintedHomeControlColors(darkScheme: ColorScheme): HomeControlColors {
    val tint = darkScheme.primaryContainer
    val base = MonochromeHomeControlColors
    return HomeControlColors(
        card = base.card.tintedWith(tint, CONTROL_TINT),
        button = base.button.tintedWith(tint, CONTROL_TINT),
        searchField = base.searchField.tintedWith(tint, CONTROL_TINT),
        searchButton = base.searchButton.tintedWith(tint, CONTROL_TINT),
        unread = base.unread.tintedWith(tint, UNREAD_TINT),
        active = darkScheme.primary,
        onActive = darkScheme.onPrimary,
    )
}

/** [SheetColors] built from a Material [scheme], using the M3 roles for sheets and dialogs. */
internal fun sheetColorsFrom(scheme: ColorScheme, darkTheme: Boolean): SheetColors = SheetColors(
    isLight = !darkTheme,
    container = scheme.surfaceContainerLow,
    surface = scheme.surfaceContainerHigh,
    ink = scheme.onSurface,
    accent = scheme.primary,
    onAccent = scheme.onPrimary,
    well = if (darkTheme) DarkSheetColors.well else LightSheetColors.well,
    danger = scheme.error,
)

/** The palette Android derived from the wallpaper, re-read when the configuration changes. */
@RequiresApi(Build.VERSION_CODES.S)
@Composable
internal fun rememberDynamicColorScheme(darkTheme: Boolean): ColorScheme {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, darkTheme) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
}

private fun Color.tintedWith(tint: Color, fraction: Float): Color =
    lerp(copy(alpha = 1f), tint.copy(alpha = 1f), fraction).copy(alpha = alpha)
