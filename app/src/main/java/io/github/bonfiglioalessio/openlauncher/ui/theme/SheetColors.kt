package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colors for surfaces the launcher draws itself (bottom sheets, pickers, dialogs).
 * They follow the system light/dark theme; content drawn straight over the wallpaper
 * (Home, drawer, clock) does not use these and stays wallpaper-driven.
 */
@Immutable
data class SheetColors(
    val isLight: Boolean,
    /** Translucent bottom-sheet container. */
    val container: Color,
    /** Opaque surface for dialogs opened from a sheet (date/time pickers). */
    val surface: Color,
    /** Primary content: text, icons, outlines and translucent overlays via `.copy(alpha)`. */
    val ink: Color,
    /** Fill of selected options and primary buttons; same as [ink] in the monochrome themes. */
    val accent: Color,
    /** Content placed on an [accent]-filled pill or button. */
    val onAccent: Color,
    /** Recessed well behind previews (e.g. widget previews). */
    val well: Color,
    /** Destructive action accent. */
    val danger: Color,
)

val DarkSheetColors = SheetColors(
    isLight = false,
    container = Color(0xF7161618),
    surface = Color(0xFF1E1E22),
    ink = Color.White,
    accent = Color.White,
    onAccent = Color(0xFF141416),
    well = Color.Black.copy(alpha = 0.25f),
    danger = Color(0xFFFF7A7A),
)

val LightSheetColors = SheetColors(
    isLight = true,
    // Opaque: on light surfaces a translucent sheet lets the text underneath show through.
    container = Color(0xFFF3F3F5),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF161618),
    accent = Color(0xFF161618),
    onAccent = Color.White,
    well = Color.Black.copy(alpha = 0.06f),
    danger = Color(0xFFC62828),
)

val LocalSheetColors = staticCompositionLocalOf { DarkSheetColors }

/** Shorthand for [SheetColors.ink] of the current theme. */
val SheetInk: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.ink

/** Shorthand for [SheetColors.accent] of the current theme. */
val SheetAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.accent

/** Shorthand for [SheetColors.onAccent] of the current theme. */
val SheetOnAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.onAccent
