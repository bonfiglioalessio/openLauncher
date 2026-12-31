package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeControlSurfaceTest {

    /** The monochrome fills, and the same tinted by Material You containers of different hues. */
    private val palettes = listOf(MonochromeHomeControlColors) + listOf(
        Color(0xFF004A77), // blue
        Color(0xFF0F5223), // green
        Color(0xFF5B4300), // yellow
        Color(0xFF8C1D18), // red
        Color(0xFF633B48), // pink
    ).map { tintedHomeControlColors(darkColorScheme(primaryContainer = it)) }

    private val searchBackdrop = Color.Black.copy(alpha = SEARCH_SCRIM_ALPHA).compositeOver(Color.White)

    @Test
    fun `plain controls are not glass`() {
        palettes.forEach { assertFalse(it.glass) }
    }

    @Test
    fun `glass keeps the hue of every fill and never makes it more opaque`() {
        palettes.forEach { plain ->
            listOf(false, true).forEach { lightWallpaper ->
                val glass = plain.asGlass(lightWallpaper)
                assertTrue(glass.glass)
                fills(plain).zip(fills(glass)).forEach { (before, after) ->
                    assertEquals(before.copy(alpha = 1f), after.copy(alpha = 1f))
                    assertTrue("$before -> $after", after.alpha <= before.alpha)
                }
            }
        }
    }

    @Test
    fun `glass leaves the switched-on colors alone`() {
        palettes.forEach { plain ->
            val glass = plain.asGlass(lightWallpaper = false)
            assertEquals(plain.active, glass.active)
            assertEquals(plain.onActive, glass.onActive)
        }
    }

    @Test
    fun `glass lets clearly more wallpaper through when it takes white text`() {
        palettes.forEach { plain ->
            val glass = plain.asGlass(lightWallpaper = false)
            assertTrue(glass.card.alpha <= plain.card.alpha - 0.30f)
            assertTrue(glass.button.alpha <= plain.button.alpha - 0.25f)
            assertTrue(glass.searchField.alpha <= plain.searchField.alpha - 0.15f)
            assertTrue(glass.unread.alpha <= plain.unread.alpha - 0.20f)
        }
    }

    @Test
    fun `a control with something new still stands out in glass`() {
        palettes.forEach { plain ->
            listOf(false, true).forEach { lightWallpaper ->
                val glass = plain.asGlass(lightWallpaper)
                assertTrue(glass.unread.alpha > glass.card.alpha)
                assertTrue(glass.unread.alpha > glass.button.alpha)
            }
        }
    }

    @Test
    fun `white text on glass is never less readable than on the bare wallpaper`() {
        val backdrops = (0..20).map { step -> (step / 20f).let { Color(it, it, it) } }
        palettes.forEach { plain ->
            val glass = plain.asGlass(lightWallpaper = false)
            listOf(glass.card, glass.button, glass.searchButton, glass.unread).forEach { fill ->
                backdrops.forEach { backdrop ->
                    val onBareWallpaper = whiteTextContrastOn(Color.Transparent, backdrop)
                    val onGlass = whiteTextContrastOn(fill, backdrop)
                    assertTrue("$fill over $backdrop: $onGlass", onGlass >= minOf(4.5f, onBareWallpaper))
                }
            }
        }
    }

    @Test
    fun `white text keeps its contrast on glass over a light wallpaper`() {
        palettes.forEach { plain ->
            val glass = plain.asGlass(lightWallpaper = true)
            listOf(glass.card, glass.button, glass.searchButton, glass.unread).forEach { fill ->
                val contrast = whiteTextContrastOn(fill, backdrop = Color.White)
                assertTrue("$fill: $contrast", contrast >= 4.5f)
            }
            val contrast = whiteTextContrastOn(glass.searchField, searchBackdrop)
            assertTrue("search field ${glass.searchField}: $contrast", contrast >= 4.5f)
        }
    }

    @Test
    fun `white text stays readable on every line of a tall glass card on a page`() {
        // A Hub or Timeline card has text right under the top of its sheen. Its worst backdrop is
        // a white wallpaper under the lightest scrim those pages use.
        val backdrop = Color.Black.copy(alpha = BLURRED_PAGE_SCRIM_ALPHA).compositeOver(Color.White)
        palettes.forEach { plain ->
            listOf(false, true).forEach { lightWallpaper ->
                val card = plain.asGlass(lightWallpaper).card
                val contrast = whiteTextContrastOn(card, backdrop, sheen = GLASS_SHEEN_AT_TOP)
                assertTrue("$card: $contrast", contrast >= 4.5f)
            }
        }
    }

    private fun fills(colors: HomeControlColors): List<Color> =
        listOf(colors.card, colors.button, colors.searchField, colors.searchButton, colors.unread)
}
