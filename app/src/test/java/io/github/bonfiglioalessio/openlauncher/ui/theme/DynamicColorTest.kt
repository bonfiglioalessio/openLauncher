package io.github.bonfiglioalessio.openlauncher.ui.theme

import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicColorTest {

    /** Tone 30 containers of very different hues, as Material You produces in a dark scheme. */
    private val darkContainers = listOf(
        Color(0xFF004A77), // blue
        Color(0xFF0F5223), // green
        Color(0xFF5B4300), // yellow
        Color(0xFF8C1D18), // red
        Color(0xFF633B48), // pink
    )

    @Test
    fun `dynamic color needs Android 12`() {
        assertFalse(supportsDynamicColor(Build.VERSION_CODES.R))
        assertTrue(supportsDynamicColor(Build.VERSION_CODES.S))
    }

    @Test
    fun `monochrome accent matches ink so default sheets are unchanged`() {
        assertEquals(DarkSheetColors.ink, DarkSheetColors.accent)
        assertEquals(LightSheetColors.ink, LightSheetColors.accent)
    }

    @Test
    fun `home controls are tinted but keep their opacity`() {
        val base = MonochromeHomeControlColors
        val tinted = tintedHomeControlColors(darkColorScheme(primaryContainer = darkContainers.first()))

        assertNotEquals(base.card, tinted.card)
        assertEquals(base.card.alpha, tinted.card.alpha, 0.005f)
        assertEquals(base.button.alpha, tinted.button.alpha, 0.005f)
        assertEquals(base.unread.alpha, tinted.unread.alpha, 0.005f)
        assertTrue(tinted.card.blue > base.card.blue)
    }

    @Test
    fun `dimmed white text stays readable on tinted chips`() {
        darkContainers.forEach { container ->
            val tinted = tintedHomeControlColors(darkColorScheme(primaryContainer = container))
            listOf(tinted.card, tinted.unread).forEach { fill ->
                // Worst case: the translucent fill over a white wallpaper.
                val shown = fill.compositeOver(Color.White)
                val ratio = contrast(HomeTextColorDim.compositeOver(shown), shown)
                assertTrue("contrast $ratio on $container", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun `sheet colors follow the scheme roles`() {
        val scheme = lightColorScheme(primary = Color(0xFF00639B), error = Color(0xFFB3261E))
        val sheet = sheetColorsFrom(scheme, darkTheme = false)

        assertTrue(sheet.isLight)
        assertEquals(scheme.surfaceContainerLow, sheet.container)
        assertEquals(scheme.onSurface, sheet.ink)
        assertEquals(scheme.primary, sheet.accent)
        assertEquals(scheme.onPrimary, sheet.onAccent)
        assertEquals(scheme.error, sheet.danger)
        assertFalse(sheetColorsFrom(darkColorScheme(), darkTheme = true).isLight)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }
}
