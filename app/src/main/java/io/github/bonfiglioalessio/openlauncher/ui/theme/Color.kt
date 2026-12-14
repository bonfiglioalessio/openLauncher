package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow

// Shared text shadow for crisp readability over any wallpaper
val WallpaperTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.65f),
    offset = Offset(1f, 1f),
    blurRadius = 5f,
)

// Home screen text (renders over wallpaper — always white with shadow)
val HomeTextColor = Color.White
val HomeTextColorDim = Color(0xBDFFFFFF)

/**
 * Text colors for Home components (app rows, clock) that may also be shown inside a sheet:
 * white with a shadow over the wallpaper, overridden by light sheets via [LocalOverlayText].
 */
@Immutable
data class OverlayTextColors(
    val text: Color,
    val textDim: Color,
    /** Null on opaque surfaces, where no shadow is needed. */
    val shadow: Shadow?,
    /** Light veil behind full-screen lists drawn over the wallpaper (A–Z drawer). */
    val listScrim: Color = Color.Black.copy(alpha = 0.16f),
    /** True when the text is dark (light wallpaper or light sheet). */
    val isDarkText: Boolean = false,
)

val WallpaperOverlayText = OverlayTextColors(
    text = HomeTextColor,
    textDim = HomeTextColorDim,
    shadow = WallpaperTextShadow,
)

/** Dark text for light wallpapers, with a soft light halo instead of the dark drop shadow. */
val LightWallpaperOverlayText = OverlayTextColors(
    text = Color(0xFF161618),
    textDim = Color(0xBA161618),
    shadow = Shadow(
        color = Color.White.copy(alpha = 0.55f),
        offset = Offset(0f, 1f),
        blurRadius = 4f,
    ),
    listScrim = Color.White.copy(alpha = 0.20f),
    isDarkText = true,
)

val LocalOverlayText = staticCompositionLocalOf { WallpaperOverlayText }

/** Whether Home should use dark text/icons because the wallpaper is light (see MainActivity). */
val LocalHomeDarkText = staticCompositionLocalOf { false }

/** 24-hour times on Home surfaces, from Settings → Clock format; null outside Home (follow the phone). */
val LocalUse24hClock = staticCompositionLocalOf<Boolean?> { null }

// Light theme
val LightBackground = Color(0xFFFAFAFC)
val LightOnBackground = Color(0xFF161618)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF161618)
val LightSurfaceVariant = Color(0xFFEAEAEF)
val LightOnSurfaceVariant = Color(0xFF4C4C52)

// Dark theme
val DarkBackground = Color(0xFF121214)
val DarkOnBackground = Color(0xFFF2F2F7)
val DarkSurface = Color(0xFF1C1C1E)
val DarkOnSurface = Color(0xFFF2F2F7)
val DarkSurfaceVariant = Color(0xFF2C2C2E)
val DarkOnSurfaceVariant = Color(0xFFAEAEB2)
