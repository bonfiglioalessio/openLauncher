package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPanelTest {

    /** The monochrome dark sheet and the one Dynamic color builds from a Material dark scheme. */
    private val sheets = listOf(DarkSheetColors, sheetColorsFrom(darkColorScheme(), darkTheme = true))

    private fun gray(value: Float) = Color(value, value, value)

    /** What is left of a backdrop of this lightness behind the sheet's scrim. */
    private fun behindScrim(value: Float) = gray(value * (1f - SHEET_SCRIM_ALPHA))

    @Test
    fun `a frosted sheet keeps its color and lets clearly more through`() {
        sheets.forEach { colors ->
            val frosted = colors.frostedContainer(lightBackdrop = false)
            assertEquals(colors.container.copy(alpha = 1f), frosted.copy(alpha = 1f))
            assertTrue("$frosted", frosted.alpha <= colors.container.alpha - 0.30f)
        }
    }

    @Test
    fun `a frosted sheet is never more opaque than the plain one`() {
        sheets.forEach { colors ->
            listOf(false, true).forEach { lightBackdrop ->
                assertTrue(colors.frostedContainer(lightBackdrop).alpha <= colors.container.alpha)
            }
        }
    }

    @Test
    fun `primary text stays readable on a frosted sheet over the brightest backdrop`() {
        sheets.forEach { colors ->
            val contrast = colors.inkContrast(1f, colors.frostedContainer(lightBackdrop = false), brightestSheetBackdrop())
            assertTrue("$contrast", contrast >= 7f)
        }
    }

    @Test
    fun `the faintest text keeps most of its contrast over a backdrop that takes white text`() {
        sheets.forEach { colors ->
            val frosted = colors.frostedContainer(lightBackdrop = false)
            // Up to a mid gray behind the sheet: a wallpaper brighter than that takes dark text.
            listOf(0f, 0.25f, 0.5f).forEach { lightness ->
                val backdrop = behindScrim(lightness)
                val contrast = colors.dimmestInkContrast(frosted, backdrop)
                assertTrue("$lightness: $contrast", contrast >= 4f)
            }
        }
    }

    @Test
    fun `over a light backdrop the faintest text is as readable as on the plain sheet`() {
        sheets.forEach { colors ->
            val backdrop = brightestSheetBackdrop()
            val plain = colors.dimmestInkContrast(colors.container, backdrop)
            val frosted = colors.dimmestInkContrast(colors.frostedContainer(lightBackdrop = true), backdrop)
            assertTrue("$frosted (plain $plain)", frosted >= minOf(4.5f, plain))
        }
    }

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

    @Test
    fun `a tinted panel leans toward the wallpaper's color and stays as opaque`() {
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
    fun `text on a tinted panel keeps its contrast whatever the wallpaper`() {
        sheets.forEach { colors ->
            val plain = colors.dimmestInkContrast(colors.container, Color.Black)
            wallpapers.forEach { wallpaper ->
                val tinted = colors.tintedContainer(wallpaper)
                val faintest = colors.dimmestInkContrast(tinted, Color.Black)
                assertTrue("$wallpaper: $faintest (plain $plain)", faintest >= plain - 0.3f)
                assertTrue("$wallpaper: $faintest", faintest >= 4.2f)
                assertTrue("$wallpaper", colors.inkContrast(1f, tinted, Color.Black) >= 7f)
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
    fun `a glass panel inside the launcher dims Home less than a frosted sheet`() {
        assertTrue(GLASS_IN_WINDOW_SCRIM_ALPHA < SHEET_SCRIM_ALPHA)
        assertTrue(GLASS_IN_WINDOW_SCRIM_ALPHA >= 0.30f)
    }

    @Test
    fun `the monochrome sheet still shows a light backdrop through`() {
        val frosted = DarkSheetColors.frostedContainer(lightBackdrop = true)
        assertTrue("$frosted", frosted.alpha <= 0.80f)
        assertTrue(frosted.alpha > DarkSheetColors.frostedContainer(lightBackdrop = false).alpha)
    }
}
