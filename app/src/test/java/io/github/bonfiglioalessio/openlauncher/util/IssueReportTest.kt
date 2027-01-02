package io.github.bonfiglioalessio.openlauncher.util

import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.StoredOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IssueReportTest {

    private val environment = IssueEnvironment(
        appVersion = "1.7.0-rc.2",
        device = "Samsung SM-S936B",
        androidVersion = "Android 17 (API 37)",
        language = "en-US",
        settings = listOf("Icon pack: Outline (built-in)", "Media widget"),
    )

    @Test
    fun `issueDeviceName titles the brand and does not repeat it`() {
        assertEquals("Samsung SM-S936B", issueDeviceName("samsung", "SM-S936B"))
        assertEquals("Google Pixel 9", issueDeviceName("Google", "Pixel 9"))
        assertEquals("OnePlus 12", issueDeviceName("OnePlus", "OnePlus 12"))
        assertEquals("Pixel 9", issueDeviceName("", "Pixel 9"))
        assertEquals("Unknown", issueDeviceName(" ", " "))
    }

    @Test
    fun `issueAndroidVersion shows release and API level`() {
        assertEquals("Android 17 (API 37)", issueAndroidVersion("17", 37))
    }

    @Test
    fun `issueReportedSettings lists only enabled or changed settings`() {
        val defaults = issueReportedSettings(HomePrefs())
        assertEquals("Icon pack: System default", defaults.first())
        assertTrue("Media widget" in defaults)
        assertFalse("Web search off" in defaults)
        assertFalse("Left-hand mode" in defaults)
        assertFalse(defaults.any { it.startsWith("File search") })
        assertFalse(defaults.any { it.startsWith("Widgets overlay") })
        assertFalse(defaults.any { it.startsWith("App font") })
        assertFalse(defaults.any { it.startsWith("Mindful delay") })
        assertFalse(defaults.any { it.startsWith("Wallpaper blur") })
        assertFalse("Glass controls" in defaults)
        assertFalse("Folder popup window" in defaults)
        assertFalse("Folder full page" in defaults)

        val custom = issueReportedSettings(
            HomePrefs(
                iconPackPackage = BUILTIN_OUTLINE_ICON_PACK,
                showMediaWidget = false,
                alphabetOnBothSides = true,
                leftHandMode = true,
                bottomBarMode = BottomBarMode.GEMINI.id,
                inlineNotificationsFavorites = true,
                inlineNotificationsAppList = true,
                folderOpenStyle = FolderOpenStyle.POPUP.id,
                appFontPreset = AppFontPreset.WORK_SANS.id,
                glassControls = true,
                showClock = false,
                searchWeb = false,
                searchFileFolders = setOf("content://tree/docs", "content://tree/work"),
                overlayWidgets = listOf(
                    StoredOverlayWidget(1, "com.example.a", 0L),
                    StoredOverlayWidget(2, "com.example.b", 0L),
                ),
                mindfulDelayEnabled = true,
                mindfulDelaySeconds = 5,
                mindfulDelayAppKeys = setOf("com.social.a|0", "com.video.b|0"),
            )
        )
        assertEquals("Icon pack: Outline (built-in)", custom.first())
        assertFalse("Media widget" in custom)
        assertTrue("Web search off" in custom)
        assertTrue("File search (2 folders)" in custom)
        assertTrue("Widgets overlay (2)" in custom)
        assertTrue("Mindful delay (5s, 2 apps)" in custom)
        assertTrue("Notification badges" in defaults)
        assertTrue(
            "Notification badges (dot)" in issueReportedSettings(
                HomePrefs(notificationBadgeStyle = NotificationBadgeStyle.DOT.id),
            ),
        )
        assertTrue(
            "Wallpaper blur: pages" in issueReportedSettings(
                HomePrefs(wallpaperBlurMode = WallpaperBlurMode.OVERLAYS.id),
            ),
        )
        assertTrue(
            "Wallpaper blur: everywhere" in issueReportedSettings(
                HomePrefs(wallpaperBlurMode = WallpaperBlurMode.ALWAYS.id),
            ),
        )
        assertTrue("Alphabet scroll on both sides" in custom)
        assertTrue("Left-hand mode" in custom)
        assertTrue("Ask Gemini bar" in custom)
        assertTrue("Inline notifications (favorites, app list)" in custom)
        assertTrue("Folder popup window" in custom)
        assertTrue("App font: Work Sans" in custom)
        assertTrue("Clock hidden" in custom)
        assertTrue("Glass controls" in custom)

        val fullPage = issueReportedSettings(
            HomePrefs(folderOpenStyle = FolderOpenStyle.FULL_PAGE.id)
        )
        assertTrue("Folder full page" in fullPage)
        assertFalse("Folder popup window" in fullPage)

        val floating = issueReportedSettings(
            HomePrefs(folderOpenStyle = FolderOpenStyle.FLOATING_SHEET.id)
        )
        assertTrue("Folder floating sheet" in floating)
    }

    @Test
    fun `toMarkdown fills the Environment section of the bug template`() {
        assertEquals(
            """
            - **OpenLauncher version**: `v1.7.0-rc.2`
            - **Device**: Samsung SM-S936B
            - **Android version**: Android 17 (API 37)
            - **App language**: en-US
            - **Settings enabled**: Icon pack: Outline (built-in), Media widget
            """.trimIndent(),
            environment.toMarkdown(),
        )
    }

    @Test
    fun `toBugReportUrl targets the repo and round-trips the encoded body`() {
        val url = environment.toBugReportUrl()
        assertTrue(url.startsWith("$PROJECT_REPO_URL/issues/new?labels=bug&title=%5BBug%5D%20&body="))
        assertFalse(url.contains('+'))
        assertFalse(url.contains(' '))
        val body = URLDecoder.decode(url.substringAfter("&body="), Charsets.UTF_8.name())
        assertEquals(environment.toBugReportBody(), body)
        assertTrue(body.contains("## Steps to Reproduce"))
        assertTrue(body.contains("## Environment\n" + environment.toMarkdown()))
    }

    @Test
    fun `project pages URLs point to discussions, support and privacy policy`() {
        assertEquals(
            "https://github.com/bonfiglioalessio/openLauncher/discussions",
            PROJECT_DISCUSSIONS_URL,
        )
        assertEquals(
            "https://bonfiglioalessio.github.io/openLauncher/support.html",
            PROJECT_SUPPORT_URL,
        )
        assertEquals(
            "https://bonfiglioalessio.github.io/openLauncher/privacy-policy.html",
            PROJECT_PRIVACY_POLICY_URL,
        )
    }
}
