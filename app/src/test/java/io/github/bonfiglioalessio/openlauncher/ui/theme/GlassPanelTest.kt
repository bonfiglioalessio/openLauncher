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

    @Test
    fun `the monochrome sheet still shows a light backdrop through`() {
        val frosted = DarkSheetColors.frostedContainer(lightBackdrop = true)
        assertTrue("$frosted", frosted.alpha <= 0.80f)
        assertTrue(frosted.alpha > DarkSheetColors.frostedContainer(lightBackdrop = false).alpha)
    }
}
