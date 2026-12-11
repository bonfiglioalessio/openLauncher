package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1C1C1E),
    onPrimary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF121214),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
)

@Composable
fun OpenLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val scaledTypography = if (fontScale != 1f) {
        OpenLauncherTypography.copy(
            displayLarge = OpenLauncherTypography.displayLarge.copy(fontSize = OpenLauncherTypography.displayLarge.fontSize * fontScale),
            displayMedium = OpenLauncherTypography.displayMedium.copy(fontSize = OpenLauncherTypography.displayMedium.fontSize * fontScale),
            headlineLarge = OpenLauncherTypography.headlineLarge.copy(fontSize = OpenLauncherTypography.headlineLarge.fontSize * fontScale),
            headlineMedium = OpenLauncherTypography.headlineMedium.copy(fontSize = OpenLauncherTypography.headlineMedium.fontSize * fontScale),
            headlineSmall = OpenLauncherTypography.headlineSmall.copy(fontSize = OpenLauncherTypography.headlineSmall.fontSize * fontScale),
            titleLarge = OpenLauncherTypography.titleLarge.copy(fontSize = OpenLauncherTypography.titleLarge.fontSize * fontScale),
            titleMedium = OpenLauncherTypography.titleMedium.copy(fontSize = OpenLauncherTypography.titleMedium.fontSize * fontScale),
            bodyLarge = OpenLauncherTypography.bodyLarge.copy(fontSize = OpenLauncherTypography.bodyLarge.fontSize * fontScale),
            bodyMedium = OpenLauncherTypography.bodyMedium.copy(fontSize = OpenLauncherTypography.bodyMedium.fontSize * fontScale),
            bodySmall = OpenLauncherTypography.bodySmall.copy(fontSize = OpenLauncherTypography.bodySmall.fontSize * fontScale),
            labelLarge = OpenLauncherTypography.labelLarge.copy(fontSize = OpenLauncherTypography.labelLarge.fontSize * fontScale),
            labelMedium = OpenLauncherTypography.labelMedium.copy(fontSize = OpenLauncherTypography.labelMedium.fontSize * fontScale),
            labelSmall = OpenLauncherTypography.labelSmall.copy(fontSize = OpenLauncherTypography.labelSmall.fontSize * fontScale),
        )
    } else {
        OpenLauncherTypography
    }

    CompositionLocalProvider(
        LocalSheetColors provides if (darkTheme) DarkSheetColors else LightSheetColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content,
        )
    }
}
