package io.github.bonfiglioalessio.openlauncher.ui.theme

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
