package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EditFavoritesSheetShortcutTest {

    private val userHandle = Process.myUserHandle()

    private val browser = AppInfo(
        appLabel = "Browser",
        packageName = "com.browser",
        activityClassName = "com.browser.Main",
        userHandle = userHandle,
        userSerialNumber = 0L,
    )

    @Test
    fun `folder preview resolves shortcut owner label and custom icon`() {
        val stored = HomeShortcut(
            position = 0,
            packageName = "com.browser",
            shortcutId = "web-grok",
            label = "Grok",
            customLabel = "Ask Grok",
            customIcon = "outline:WEB",
            placement = ShortcutPlacement.FOLDER_ONLY.id,
        )
        val entries = resolveFolderShortcutEntries(
            memberships = listOf(FolderShortcut(5L, 2, "com.browser", "web-grok", "0")),
            shortcuts = listOf(stored),
            allAppsByKey = mapOf(browser.appKey to browser),
        )

        val entry = entries.single()
        assertEquals("shortcut:com.browser|0|web-grok", entry.stableKey)
        assertEquals(2, entry.position)
        assertEquals(browser, entry.app)
        assertEquals("Ask Grok", entry.label)
        assertEquals("outline:WEB", entry.shortcut.customIcon)
    }

    @Test
    fun `folder preview keeps stored membership even when shortcut row is absent or app uninstalled`() {
        val entries = resolveFolderShortcutEntries(
            memberships = listOf(
                FolderShortcut(5L, 0, "com.browser", "missing-row", "0"),
                FolderShortcut(5L, 1, "com.uninstalled", "web", "0"),
            ),
            shortcuts = emptyList(),
            allAppsByKey = mapOf(browser.appKey to browser),
        )

        val entry = entries.single()
        assertEquals("shortcut:com.browser|0|missing-row", entry.stableKey)
        assertEquals("com.browser", entry.shortcut.packageName)
        assertEquals("missing-row", entry.shortcut.shortcutId)
    }
}
