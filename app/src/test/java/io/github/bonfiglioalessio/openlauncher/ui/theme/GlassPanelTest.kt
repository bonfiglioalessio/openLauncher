package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPanelTest {

    /** The monochrome dark sheet and the one Dynamic color builds from a Material dark scheme. */
    private val sheets = listOf(DarkSheetColors, sheetColorsFrom(darkColorScheme(), darkTheme = true))

    /** Wallpapers of every kind: the slate one the tint was tuned on, vivid, light, dark, gray. */
    private val wallpapers = listOf(
        Color(0xFF445264),
        Color(0xFFC81E1E),
        Color(0xFF28A046),
        Color(0xFFF0D23C),
        Color(0xFF783CC8),
        Color(0xFFFAFAFA),
        Color(0xFF050508),
        Color(0xFF808080),
    )

    /** Contrast of sheet text drawn with the ink at [inkAlpha] on [fill], itself over black. */
    private fun SheetColors.inkContrast(inkAlpha: Float, fill: Color): Float {
        val surface = fill.compositeOver(Color.Black)
        return contrastRatio(ink.copy(alpha = inkAlpha).compositeOver(surface), surface)
    }

    /** The faintest text on a sheet is the ink at 52% (captions, hints). */
    private fun SheetColors.faintestInkContrast(fill: Color): Float = inkContrast(0.52f, fill)

    @Test
    fun `a glass panel leans toward the wallpaper's color and stays as opaque`() {
        sheets.forEach { colors ->
            val slate = colors.tintedContainer(Color(0xFF445264))
            assertEquals(colors.container.alpha, slate.alpha, 0.005f)
            assertTrue("$slate", slate.blue - slate.red > colors.container.blue - colors.container.red)
            val red = colors.tintedContainer(Color(0xFFC81E1E))
            assertTrue("$red", red.red - red.blue > colors.container.red - colors.container.blue)
        }
    }

    @Test
    fun `a vivid wallpaper tints the panel without coloring it`() {
        sheets.forEach { colors ->
            wallpapers.forEach { wallpaper ->
                val tinted = colors.tintedContainer(wallpaper)
                val channels = listOf(tinted.red, tinted.green, tinted.blue)
                assertTrue("$wallpaper: $tinted", channels.max() - channels.min() <= 0.06f)
                assertTrue("$wallpaper: $tinted", channels.max() <= 0.20f)
            }
        }
    }

    @Test
    fun `text on a glass panel keeps its contrast whatever the wallpaper`() {
        sheets.forEach { colors ->
            val plain = colors.faintestInkContrast(colors.container)
            wallpapers.forEach { wallpaper ->
                val tinted = colors.tintedContainer(wallpaper)
                val faintest = colors.faintestInkContrast(tinted)
                assertTrue("$wallpaper: $faintest (plain $plain)", faintest >= plain - 0.3f)
                assertTrue("$wallpaper: $faintest", faintest >= 4.2f)
                assertTrue("$wallpaper", colors.inkContrast(1f, tinted) >= 7f)
            }
        }
    }

    @Test
    fun `a panel keeps its fill when the wallpaper has no color to give`() {
        sheets.forEach { colors ->
            assertEquals(colors.container, colors.tintedContainer(Color.Unspecified))
        }
    }

    @Test
    fun `a glass panel dims what is behind it less than a plain one`() {
        assertTrue(GLASS_PANEL_SCRIM_ALPHA < SHEET_SCRIM_ALPHA)
        assertTrue(GLASS_PANEL_SCRIM_ALPHA >= 0.30f)
    }

    /** Scrims of a full-page folder: over a sharp and over a blurred wallpaper. */
    private val pageScrims = listOf(0.58f, BLURRED_PAGE_SCRIM_ALPHA)

    @Test
    fun `a glass page dims the wallpaper as a glass panel dims Home`() {
        pageScrims.forEach { plain ->
            assertEquals(GLASS_PANEL_SCRIM_ALPHA, glassPageScrimAlpha(plain, glass = true, lightWallpaper = false), 0f)
        }
    }

    @Test
    fun `a page keeps its scrim without glass and over a light wallpaper`() {
        pageScrims.forEach { plain ->
            assertEquals(plain, glassPageScrimAlpha(plain, glass = false, lightWallpaper = false), 0f)
            assertEquals(plain, glassPageScrimAlpha(plain, glass = false, lightWallpaper = true), 0f)
            // White text over a light wallpaper needs the whole scrim.
            assertEquals(plain, glassPageScrimAlpha(plain, glass = true, lightWallpaper = true), 0f)
        }
    }

    @Test
    fun `glass never makes a page darker`() {
        assertEquals(0.20f, glassPageScrimAlpha(0.20f, glass = true, lightWallpaper = false), 0f)
    }
}
