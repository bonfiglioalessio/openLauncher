package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperContrastTest {

    @Test
    fun lightWallpaperWithoutDim_usesDarkText() {
        assertTrue(shouldUseDarkHomeText(wallpaperSupportsDarkText = true, wallpaperDimPercent = 0))
    }

    @Test
    fun darkWallpaper_keepsWhiteText() {
        assertFalse(shouldUseDarkHomeText(wallpaperSupportsDarkText = false, wallpaperDimPercent = 0))
    }

    @Test
    fun lightWallpaperBelowDimThreshold_usesDarkText() {
        assertTrue(
            shouldUseDarkHomeText(
                wallpaperSupportsDarkText = true,
                wallpaperDimPercent = DARK_TEXT_MAX_DIM_PERCENT - 1,
            ),
        )
    }

    @Test
    fun lightWallpaperDimmedEnough_keepsWhiteText() {
        assertFalse(
            shouldUseDarkHomeText(
                wallpaperSupportsDarkText = true,
                wallpaperDimPercent = DARK_TEXT_MAX_DIM_PERCENT,
            ),
        )
    }
}
