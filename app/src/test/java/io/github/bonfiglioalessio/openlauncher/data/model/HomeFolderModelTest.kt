package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeFolderModelTest {

    private val userHandle = Process.myUserHandle()

    private fun app(
        label: String,
        pkg: String,
        serial: Long = 0L,
        isWork: Boolean = false,
        isPaused: Boolean = false,
        isPrivate: Boolean = false,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.MainActivity",
        userHandle = userHandle,
        userSerialNumber = serial,
        isWorkProfile = isWork,
        isProfilePaused = isPaused,
        isPrivateSpace = isPrivate,
    )

    @Test
    fun `normalizeFolderName trims caps at MAX_FOLDER_NAME_LENGTH and falls back on blank`() {
        assertEquals("Folder", normalizeFolderName("   ", "Folder"))
        assertEquals("Social", normalizeFolderName("  Social  ", "Folder"))
        val longName = "A".repeat(MAX_FOLDER_NAME_LENGTH + 10)
        assertEquals(MAX_FOLDER_NAME_LENGTH, normalizeFolderName(longName, "Folder").length)
    }

    @Test
    fun `buildHomeEntries interleaves apps and folders sorts by position preserves empty or paused folders and drops private apps`() {
        val whatsapp = app("WhatsApp", "com.whatsapp", serial = 0L)
        val chrome = app("Chrome", "com.chrome", serial = 0L)
        val slackPersonal = app("Slack", "com.slack", serial = 0L)
        val slackWork = app("Slack Work", "com.slack", serial = 10L, isWork = true)
        val slackPausedWork = app("Slack Paused", "com.slack", serial = 11L, isWork = true, isPaused = true)
        val secretApp = app("Secret", "com.secret", serial = 15L, isPrivate = true)

        val favorites = listOf(
            FavoriteApp(position = 2, packageName = "com.chrome", displayName = "Chrome", userHandleString = ""),
            FavoriteApp(position = 0, packageName = "com.whatsapp", displayName = "WhatsApp", userHandleString = "0"),
            FavoriteApp(position = 4, packageName = "com.secret", displayName = "Secret", userHandleString = "15"),
        )
        val folders = listOf(
            HomeFolder(id = 1L, name = "Comms", position = 1),
            HomeFolder(id = 2L, name = "Paused Only", position = 3),
        )
        val folderApps = listOf(
            FolderApp(folderId = 1L, position = 1, packageName = "com.slack", displayName = "Slack Work", userHandleString = "10"),
            FolderApp(folderId = 1L, position = 0, packageName = "com.slack", displayName = "Slack", userHandleString = ""),
            FolderApp(folderId = 1L, position = 2, packageName = "com.secret", displayName = "Secret", userHandleString = "15"),
            FolderApp(folderId = 2L, position = 0, packageName = "com.slack", displayName = "Slack Paused", userHandleString = "11"),
        )

        val entries = buildHomeEntries(
            favorites = favorites,
            folders = folders,
            folderApps = folderApps,
            allApps = listOf(whatsapp, chrome, slackPersonal, slackWork, slackPausedWork, secretApp),
        )

        assertEquals(4, entries.size)
        val e0 = entries[0] as HomeEntry.App
        val e1 = entries[1] as HomeEntry.Folder
        val e2 = entries[2] as HomeEntry.App
        val e3 = entries[3] as HomeEntry.Folder

        assertEquals(whatsapp.appKey, e0.appInfo.appKey)
        assertEquals(1L, e1.id)
        assertEquals(listOf(slackPersonal, slackWork), e1.apps)
        assertEquals(3, e1.totalStoredCount)
        assertEquals(chrome.appKey, e2.appInfo.appKey)
        // Paused-only folder remains visible on Home with empty resolved apps list
        assertEquals(2L, e3.id)
        assertTrue(e3.apps.isEmpty())
        assertEquals(1, e3.totalStoredCount)
    }

    @Test
    fun `aggregateFolderNotifications sums counts only when previews enabled`() {
        val a = app("A", "com.a", serial = 0L)
        val b = app("B", "com.b", serial = 10L, isWork = true)
        val previews = mapOf(
            a.appKey to AppNotificationPreview(a.appKey, "hi", 2),
            b.appKey to AppNotificationPreview(b.appKey, "msg", 5),
        )

        assertEquals(7, aggregateFolderNotifications(listOf(a, b), previews, showPreviews = true))
        assertEquals(0, aggregateFolderNotifications(listOf(a, b), previews, showPreviews = false))
    }

    @Test
    fun `buildHomeEntries places shortcuts by position and drops unusable or deleted ones`() {
        val macro = app("MacroDroid", "com.arlosoft.macrodroid")
        val workMail = app("Mail", "com.mail", serial = 10L, isWork = true, isPaused = true)
        val secret = app("Secret", "com.secret", serial = 15L, isPrivate = true)
        val chrome = app("Chrome", "com.chrome")

        val favorites = listOf(
            FavoriteApp(position = 0, packageName = "com.chrome", displayName = "Chrome", userHandleString = "0"),
        )
        val shortcuts = listOf(
            HomeShortcut(position = 2, packageName = "com.arlosoft.macrodroid", shortcutId = "m2", label = "Old name"),
            HomeShortcut(position = 1, packageName = "com.arlosoft.macrodroid", shortcutId = "m1", label = "Lights on"),
            // Owning app paused, in Private Space, or not installed: not shown.
            HomeShortcut(position = 3, packageName = "com.mail", shortcutId = "compose", label = "Compose", userHandleString = "10"),
            HomeShortcut(position = 4, packageName = "com.secret", shortcutId = "s", label = "S", userHandleString = "15"),
            HomeShortcut(position = 5, packageName = "com.gone", shortcutId = "g", label = "Gone"),
            // Deleted by the app: missing from the live map.
            HomeShortcut(position = 6, packageName = "com.arlosoft.macrodroid", shortcutId = "deleted", label = "Deleted"),
        )
        val live = mapOf(
            homeShortcutKey("com.arlosoft.macrodroid", "0", "m1") to LiveShortcut(label = "Lights on"),
            homeShortcutKey("com.arlosoft.macrodroid", "0", "m2") to
                LiveShortcut(label = "Lights off", isEnabled = false, disabledMessage = "Macro disabled"),
        )

        val entries = buildHomeEntries(
            favorites = favorites,
            folders = emptyList(),
            folderApps = emptyList(),
            allApps = listOf(macro, workMail, secret, chrome),
            shortcuts = shortcuts,
            liveShortcuts = live,
        )

        assertEquals(
            listOf("app:com.chrome|0", "shortcut:com.arlosoft.macrodroid|0|m1", "shortcut:com.arlosoft.macrodroid|0|m2"),
            entries.map { it.stableKey },
        )
        val off = entries[2] as HomeEntry.Shortcut
        assertEquals("Lights off", off.label)
        assertEquals(false, off.isEnabled)
        assertEquals("Macro disabled", off.disabledMessage)
        assertEquals(macro.appKey, off.app.appKey)

        // Without access to the system (not the default launcher) the stored label is used.
        val offline = buildHomeEntries(
            favorites = emptyList(),
            folders = emptyList(),
            folderApps = emptyList(),
            allApps = listOf(macro),
            shortcuts = shortcuts,
            liveShortcuts = null,
        )
        assertEquals(listOf("Lights on", "Old name", "Deleted"), offline.map { (it as HomeEntry.Shortcut).label })
    }

    @Test
    fun `buildHomeEntries leaves drawer-only folders out of Home`() {
        val homeFolder = HomeFolder(id = 1L, name = "Home", position = 0, placement = FolderPlacement.HOME.id)
        val bothFolder = HomeFolder(id = 2L, name = "Both", position = 1, placement = FolderPlacement.BOTH.id)
        val drawerFolder = HomeFolder(id = 3L, name = "Drawer", position = 2, placement = FolderPlacement.DRAWER.id)

        val entries = buildHomeEntries(
            favorites = emptyList(),
            folders = listOf(homeFolder, bothFolder, drawerFolder),
            folderApps = emptyList(),
            allApps = emptyList(),
        )

        assertEquals(listOf("Home", "Both"), entries.map { (it as HomeEntry.Folder).name })
    }

    @Test
    fun `buildFolderEntries resolves folders regardless of their placement`() {
        val chat = app("Chat", "com.chat")
        val folders = listOf(
            HomeFolder(id = 1L, name = "Home", position = 0, placement = FolderPlacement.HOME.id),
            HomeFolder(id = 2L, name = "Drawer", position = 1, placement = FolderPlacement.DRAWER.id, customIcon = "outline:FOLDER_FILES"),
        )
        val folderApps = listOf(
            FolderApp(folderId = 2L, position = 0, packageName = "com.chat", displayName = "Chat", userHandleString = "0"),
        )

        val entries = buildFolderEntries(folders, folderApps, listOf(chat))

        assertEquals(listOf("Home", "Drawer"), entries.map { it.name })
        assertEquals(listOf(chat), entries[1].apps)
        assertEquals(null, entries[0].customIcon)
        assertEquals("outline:FOLDER_FILES", entries[1].customIcon)
    }

    @Test
    fun `FolderOpenStyle defaults to bottom sheet and round-trips`() {
        assertEquals(FolderOpenStyle.BOTTOM_SHEET, FolderOpenStyle.fromId(null))
        assertEquals(FolderOpenStyle.BOTTOM_SHEET, FolderOpenStyle.fromId("unknown"))
        assertEquals(FolderOpenStyle.POPUP, FolderOpenStyle.fromId("popup"))
        assertEquals(FolderOpenStyle.FLOATING_SHEET, FolderOpenStyle.fromId("floating_sheet"))
        assertEquals(FolderOpenStyle.FULL_PAGE, FolderOpenStyle.fromId("full_page"))
        assertEquals(FolderOpenStyle.BOTTOM_SHEET, FolderOpenStyle.fromId("bottom_sheet"))
    }

    @Test
    fun `HomeFolder storedWidget and buildFolderEntries propagate valid widget and height`() {
        val valid = HomeFolder(
            id = 1L,
            name = "Weather",
            position = 0,
            widgetId = 77,
            widgetPackageName = "com.weather",
            widgetUserSerial = 0L,
            widgetHeight = WidgetCarouselHeight.LARGE.id,
        )
        val invalid = HomeFolder(
            id = 2L,
            name = "Broken",
            position = 1,
            widgetId = 0,
            widgetPackageName = "",
            widgetUserSerial = -1L,
        )

        assertEquals(StoredHomeWidget(77, "com.weather", 0L), valid.storedWidget)
        assertEquals(WidgetCarouselHeight.LARGE, valid.resolvedWidgetHeight)
        assertNull(invalid.storedWidget)
        assertEquals(WidgetCarouselHeight.MEDIUM, invalid.resolvedWidgetHeight)

        val entries = buildFolderEntries(listOf(valid, invalid), emptyList(), emptyList())
        assertEquals(StoredHomeWidget(77, "com.weather", 0L), entries[0].widget)
        assertEquals(WidgetCarouselHeight.LARGE, entries[0].widgetHeight)
        assertNull(entries[1].widget)
        assertEquals(WidgetCarouselHeight.MEDIUM, entries[1].widgetHeight)
    }
}
