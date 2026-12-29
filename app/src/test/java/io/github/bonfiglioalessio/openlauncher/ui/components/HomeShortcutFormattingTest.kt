package io.github.bonfiglioalessio.openlauncher.ui.components

import io.github.bonfiglioalessio.openlauncher.util.ShortcutIconCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeShortcutFormattingTest {

    @Test
    fun formatShortcutSubtitle_includesAppNameWhenDifferent() {
        assertEquals(
            "YouTube · Shortcut",
            formatShortcutSubtitle(
                shortcutLabel = "Shorts",
                appLabel = "YouTube",
                shortcutTag = "Shortcut",
            ),
        )
    }

    @Test
    fun formatShortcutSubtitle_omitsAppNameWhenMatchingIgnoringCase() {
        assertEquals(
            "Shortcut",
            formatShortcutSubtitle(
                shortcutLabel = "YouTube",
                appLabel = " youtube ",
                shortcutTag = "Shortcut",
            ),
        )
    }

    @Test
    fun formatShortcutSubtitle_omitsAppNameWhenBlank() {
        assertEquals(
            "Shortcut",
            formatShortcutSubtitle(
                shortcutLabel = "Shorts",
                appLabel = "   ",
                shortcutTag = "Shortcut",
            ),
        )
    }

    @Test
    fun shortcutIconCacheKey_separatesRawAndOutlineAndKeepsPackagePrefix() {
        val rawKey = ShortcutIconCache.cacheKey(
            packageName = "com.google.android.youtube",
            userSerial = 0L,
            shortcutId = "shorts",
            sizePx = 96,
            outlineMode = false,
        )
        val outlineKey = ShortcutIconCache.cacheKey(
            packageName = "com.google.android.youtube",
            userSerial = 0L,
            shortcutId = "shorts",
            sizePx = 96,
            outlineMode = true,
        )
        assertNotEquals(rawKey, outlineKey)
        assertTrue(rawKey.startsWith("com.google.android.youtube|"))
        assertTrue(outlineKey.startsWith("com.google.android.youtube|"))
    }
}
