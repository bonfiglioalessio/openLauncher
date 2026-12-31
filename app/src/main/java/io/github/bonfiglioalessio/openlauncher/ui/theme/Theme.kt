package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.isSpecified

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

private val LocalBaseTypography = staticCompositionLocalOf { OpenLauncherTypography }

/**
 * [dynamicColor] swaps the monochrome palette for the wallpaper-based one on Android 12+;
 * older versions ignore it. [glassControls] gives the controls over the wallpaper the glass style,
 * which stays more opaque over a [lightWallpaper] and is clear where the wallpaper is frosted:
 * on Home when [frostedHome] (its wallpaper is blurred), elsewhere through [homeControlColorsOver].
 */
@Composable
fun OpenLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    glassControls: Boolean = false,
    lightWallpaper: Boolean = false,
    frostedHome: Boolean = false,
    fontScale: Float = 1f,
    appFontFamily: FontFamily? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme
    val sheetColors: SheetColors
    val plainControlColors: HomeControlColors
    if (dynamicColor && supportsDynamicColor()) {
        // Home controls keep white content, so they are tinted from the dark palette in both themes.
        val darkDynamicScheme = rememberDynamicColorScheme(darkTheme = true)
        colorScheme = if (darkTheme) darkDynamicScheme else rememberDynamicColorScheme(darkTheme = false)
        sheetColors = remember(colorScheme, darkTheme) { sheetColorsFrom(colorScheme, darkTheme) }
        plainControlColors = remember(darkDynamicScheme) { tintedHomeControlColors(darkDynamicScheme) }
    } else {
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
        sheetColors = if (darkTheme) DarkSheetColors else LightSheetColors
        plainControlColors = MonochromeHomeControlColors
    }
    val glassPalettes = remember(plainControlColors, glassControls, lightWallpaper) {
        if (glassControls) {
            GlassPalettes(
                sharp = plainControlColors.asGlass(lightWallpaper),
                frosted = plainControlColors.asClearGlass(lightWallpaper),
            )
        } else {
            null
        }
    }
    val homeControlColors = glassPalettes?.over(frostedHome) ?: plainControlColors

    val baseTypography = remember(appFontFamily) { typographyForFont(appFontFamily) }
    val typography = remember(baseTypography, fontScale) { scaledTypography(fontScale, baseTypography) }

    CompositionLocalProvider(
        LocalSheetColors provides sheetColors,
        LocalGlassPalettes provides glassPalettes,
        LocalHomeControlColors provides homeControlColors,
        LocalBaseTypography provides baseTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}

/**
 * Gives [content] the app typography at [scale], measured from the base sizes rather than
 * the app text size, so Home and the drawer can have their own size.
 */
@Composable
fun AreaTextScale(
    scale: Float,
    content: @Composable () -> Unit,
) {
    val baseTypography = LocalBaseTypography.current
    val typography = remember(baseTypography, scale) { scaledTypography(scale, baseTypography) }
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = typography,
        content = content,
    )
}

/** [OpenLauncherTypography] with [fontFamily] applied to all 15 Material slots, or unchanged when null. */
internal fun typographyForFont(fontFamily: FontFamily?): Typography {
    if (fontFamily == null) return OpenLauncherTypography
    return OpenLauncherTypography.mapStyles { it.copy(fontFamily = fontFamily) }
}

/** [base] typography with every font size and line height multiplied by [scale]. */
internal fun scaledTypography(
    scale: Float,
    base: Typography = OpenLauncherTypography,
): Typography {
    if (scale == 1f) return base
    return base.mapStyles { it.scaled(scale) }
}

private inline fun Typography.mapStyles(transform: (TextStyle) -> TextStyle): Typography = copy(
    displayLarge = transform(displayLarge),
    displayMedium = transform(displayMedium),
    displaySmall = transform(displaySmall),
    headlineLarge = transform(headlineLarge),
    headlineMedium = transform(headlineMedium),
    headlineSmall = transform(headlineSmall),
    titleLarge = transform(titleLarge),
    titleMedium = transform(titleMedium),
    titleSmall = transform(titleSmall),
    bodyLarge = transform(bodyLarge),
    bodyMedium = transform(bodyMedium),
    bodySmall = transform(bodySmall),
    labelLarge = transform(labelLarge),
    labelMedium = transform(labelMedium),
    labelSmall = transform(labelSmall),
)

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)
