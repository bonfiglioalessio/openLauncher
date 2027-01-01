package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperBlurLevel
import io.github.bonfiglioalessio.openlauncher.data.model.wallpaperBlurRadiusDp
import io.github.bonfiglioalessio.openlauncher.ui.theme.BLURRED_PAGE_SCRIM_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.DarkBackground
import io.github.bonfiglioalessio.openlauncher.ui.theme.DarkOnSurfaceVariant
import io.github.bonfiglioalessio.openlauncher.ui.theme.TEXT_PAGE_VEIL_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperBlurRequests
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperBlurState
import io.github.bonfiglioalessio.openlauncher.ui.theme.contrastRatio
import io.github.bonfiglioalessio.openlauncher.ui.theme.pageScrimAlpha
import io.github.bonfiglioalessio.openlauncher.ui.theme.resolveWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.ui.theme.textPageVeil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class WallpaperBlurTest {

    private val pages = listOf(
        HomeUiMode.AlphabetBrowse(),
        HomeUiMode.AlphabetBrowse(targetSection = 'M'),
        HomeUiMode.RecentInstalls,
        HomeUiMode.Search,
        HomeUiMode.Timeline,
        HomeUiMode.NotificationHub,
        HomeUiMode.Widgets,
        HomeUiMode.FolderPage(folderId = 1L, returnTo = HomeUiMode.Home),
        HomeUiMode.FolderPage(folderId = 1L, returnTo = HomeUiMode.AlphabetBrowse()),
    )
    private val scrubs = listOf(RailEntry.Favorites, RailEntry.Letter('A'), RailEntry.Letter('Z'), RailEntry.Folders)
        .map { HomeUiMode.AlphabetScrubbing(it) }

    @Test
    fun `off never blurs`() {
        (pages + scrubs + HomeUiMode.Home).forEach { mode ->
            assertFalse("$mode", wallpaperBlurWanted(WallpaperBlurMode.OFF, mode, wasBlurred = true))
        }
    }

    @Test
    fun `everywhere blurs Home, pages and scrubs alike`() {
        (pages + scrubs + HomeUiMode.Home).forEach { mode ->
            assertTrue("$mode", wallpaperBlurWanted(WallpaperBlurMode.ALWAYS, mode, wasBlurred = false))
        }
    }

    @Test
    fun `pages only blurs the full-screen pages and keeps Home sharp`() {
        pages.forEach { mode ->
            assertTrue("$mode", wallpaperBlurWanted(WallpaperBlurMode.OVERLAYS, mode, wasBlurred = false))
        }
        assertFalse(wallpaperBlurWanted(WallpaperBlurMode.OVERLAYS, HomeUiMode.Home, wasBlurred = false))
        assertFalse(wallpaperBlurWanted(WallpaperBlurMode.OVERLAYS, HomeUiMode.Home, wasBlurred = true))
    }

    @Test
    fun `a scrub from the list keeps its blur on every entry`() {
        scrubs.forEach { mode ->
            assertTrue("$mode", wallpaperBlurWanted(WallpaperBlurMode.OVERLAYS, mode, wasBlurred = true))
        }
    }

    @Test
    fun `a scrub from Home gets the blur with its first list, not on the Home entry`() {
        scrubs.forEach { mode ->
            val showsList = mode.entry != RailEntry.Favorites
            assertEquals("$mode", showsList, wallpaperBlurWanted(WallpaperBlurMode.OVERLAYS, mode, wasBlurred = false))
        }
    }

    @Test
    fun `a scrub changes the blur once at most before the finger lifts`() {
        var blurred = false
        var changesWhileScrubbing = 0
        val steps = listOf(
            HomeUiMode.Home to false,
            HomeUiMode.AlphabetScrubbing(RailEntry.Favorites) to false,
            HomeUiMode.AlphabetScrubbing(RailEntry.Letter('A')) to true,
            HomeUiMode.AlphabetScrubbing(RailEntry.Letter('B')) to true,
            HomeUiMode.AlphabetScrubbing(RailEntry.Favorites) to true,
            HomeUiMode.AlphabetScrubbing(RailEntry.Letter('C')) to true,
            HomeUiMode.AlphabetBrowse(targetSection = 'C') to true,
            HomeUiMode.AlphabetScrubbing(RailEntry.Letter('D')) to true,
            HomeUiMode.AlphabetScrubbing(RailEntry.Favorites) to true,
            HomeUiMode.Home to false,
        )
        steps.forEach { (mode, expected) ->
            val before = blurred
            blurred = wallpaperBlurWanted(WallpaperBlurMode.OVERLAYS, mode, blurred)
            assertEquals("$mode", expected, blurred)
            if (mode is HomeUiMode.AlphabetScrubbing && blurred != before) changesWhileScrubbing++
        }
        assertEquals(1, changesWhileScrubbing)
    }

    @Test
    fun `the blur applies only while the option is on and the system allows it`() {
        val off = WallpaperBlurState()
        assertFalse(off.isOn)
        assertEquals(off, resolveWallpaperBlur(WallpaperBlurMode.OFF, level = 2, systemBlurEnabled = true))
        assertEquals(off, resolveWallpaperBlur(WallpaperBlurMode.ALWAYS, level = 2, systemBlurEnabled = false))
        assertEquals(off, resolveWallpaperBlur(WallpaperBlurMode.OVERLAYS, level = 3, systemBlurEnabled = false))

        val on = resolveWallpaperBlur(WallpaperBlurMode.OVERLAYS, level = 2, systemBlurEnabled = true)
        assertTrue(on.isOn)
        assertEquals(WallpaperBlurMode.OVERLAYS, on.mode)
        assertEquals(wallpaperBlurRadiusDp(2), on.radiusDp)
    }

    @Test
    fun `blur levels are clamped and grow with the level`() {
        assertEquals(MIN_WALLPAPER_BLUR_LEVEL, clampWallpaperBlurLevel(-4))
        assertEquals(MAX_WALLPAPER_BLUR_LEVEL, clampWallpaperBlurLevel(99))
        assertEquals(wallpaperBlurRadiusDp(MIN_WALLPAPER_BLUR_LEVEL), wallpaperBlurRadiusDp(0))
        assertEquals(wallpaperBlurRadiusDp(MAX_WALLPAPER_BLUR_LEVEL), wallpaperBlurRadiusDp(9))
        val radii = (MIN_WALLPAPER_BLUR_LEVEL..MAX_WALLPAPER_BLUR_LEVEL).map { wallpaperBlurRadiusDp(it) }
        assertEquals(radii.sorted().distinct(), radii)
        assertTrue(radii.first() > 0)
    }

    @Test
    fun `unknown blur mode ids fall back to off`() {
        assertEquals(WallpaperBlurMode.OFF, WallpaperBlurMode.fromId(null))
        assertEquals(WallpaperBlurMode.OFF, WallpaperBlurMode.fromId("frosted"))
        WallpaperBlurMode.entries.forEach { mode ->
            assertEquals(mode, WallpaperBlurMode.fromId(mode.id))
        }
    }

    @Test
    fun `page scrims get lighter only over a blurred wallpaper`() {
        listOf(0.16f, 0.28f, 0.58f, 0.78f).forEach { plain ->
            assertEquals(plain, pageScrimAlpha(plain, blurred = false), 0f)
        }
        assertEquals(0.28f, pageScrimAlpha(0.28f, blurred = true), 0f)
        assertEquals(BLURRED_PAGE_SCRIM_ALPHA, pageScrimAlpha(0.78f, blurred = true), 0f)
    }

    @Test
    fun `white text keeps its contrast over a blurred white wallpaper`() {
        // Worst case: a white wallpaper under the lightest scrim a page uses when blurred.
        val background = 1f - BLURRED_PAGE_SCRIM_ALPHA
        val contrast = (1f + 0.05f) / (relativeLuminance(background) + 0.05f)
        assertTrue("contrast $contrast", contrast >= 4.5f)
    }

    @Test
    fun `the window gets the largest blur the screens on show ask for`() {
        val requests = WallpaperBlurRequests()
        assertEquals(0, requests.radiusPx)

        val home = Any()
        val settings = Any()
        requests.set(home, 0)
        assertEquals(0, requests.radiusPx)
        requests.set(settings, 144)
        assertEquals(144, requests.radiusPx)
        // Home leaves after Settings arrived: the blur Settings wants stays.
        requests.clear(home)
        assertEquals(144, requests.radiusPx)
        requests.set(settings, 240)
        assertEquals(240, requests.radiusPx)
        requests.clear(settings)
        assertEquals(0, requests.radiusPx)
    }

    @Test
    fun `the Settings veil keeps the page color and shows the wallpaper through`() {
        val veil = textPageVeil(DarkBackground, DarkOnSurfaceVariant, lightWallpaper = false)
        assertEquals(DarkBackground, veil.copy(alpha = 1f))
        // A color keeps its alpha in 8 bits.
        assertEquals(TEXT_PAGE_VEIL_ALPHA, veil.alpha, 0.005f)
    }

    @Test
    fun `over a light wallpaper the Settings veil keeps its dimmest text readable`() {
        val veil = textPageVeil(DarkBackground, DarkOnSurfaceVariant, lightWallpaper = true)
        assertEquals(DarkBackground, veil.copy(alpha = 1f))
        assertTrue(veil.alpha > TEXT_PAGE_VEIL_ALPHA)
        assertTrue(veil.alpha < 1f)
        val contrast = contrastRatio(DarkOnSurfaceVariant, veil.compositeOver(Color.White))
        assertTrue("contrast $contrast", contrast >= 4.5f)
    }

    /** WCAG relative luminance of an sRGB gray. */
    private fun relativeLuminance(gray: Float): Float =
        if (gray <= 0.03928f) gray / 12.92f else ((gray + 0.055f) / 1.055f).pow(2.4f)
}
