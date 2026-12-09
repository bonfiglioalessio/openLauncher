package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import org.junit.Assert.assertEquals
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
}
