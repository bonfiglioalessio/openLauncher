package io.github.bonfiglioalessio.openlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCategoryTest {

    @Test
    fun `the hub lists eight entries with unique resources`() {
        val entries = SettingsCategory.entries
        assertEquals(
            listOf(
                SettingsPage.APPEARANCE,
                SettingsPage.HOME,
                SettingsPage.GESTURES,
                SettingsPage.APP_LIST,
                SettingsPage.SEARCH,
                SettingsPage.NOTIFICATIONS,
                SettingsPage.STANDBY,
                SettingsPage.SYSTEM_AND_BACKUP,
            ),
            entries.map { it.page },
        )
        assertEquals(entries.size, entries.map { it.titleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.subtitleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.iconRes }.toSet().size)
    }

    private fun flagged(
        notifications: Boolean = false,
        accessibility: Boolean = false,
        contacts: Boolean = false,
    ) = SettingsCategory.entries.filter { it.needsAttention(notifications, accessibility, contacts) }

    @Test
    fun `no entry needs attention when nothing is missing`() {
        assertEquals(emptyList<SettingsCategory>(), flagged())
    }

    @Test
    fun `a missing grant flags only the entry that uses it`() {
        assertEquals(listOf(SettingsCategory.NOTIFICATIONS), flagged(notifications = true))
        assertEquals(listOf(SettingsCategory.GESTURES), flagged(accessibility = true))
        assertEquals(listOf(SettingsCategory.SEARCH), flagged(contacts = true))
    }

    @Test
    fun `formatInlineNotificationsSummary returns Off when none enabled`() {
        assertEquals(
            "Off",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = false,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }

    @Test
    fun `formatInlineNotificationsSummary joins enabled surfaces in order`() {
        assertEquals(
            "Folders",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = true,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
        assertEquals(
            "Favorites, Folders, App list",
            formatInlineNotificationsSummary(
                favorites = true,
                folders = true,
                appList = true,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }
}
