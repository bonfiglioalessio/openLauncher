package io.github.bonfiglioalessio.openlauncher.util

import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Process
import android.os.UserHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ExtensionsTest {

    @Test
    @Config(sdk = [35])
    fun `pendingIntentStartOptions returns null below API 34 and bundles the start mode on API 34+`() {
        assertNull(pendingIntentStartOptions(sdkInt = Build.VERSION_CODES.TIRAMISU))
        assertTrue(pendingIntentStartOptions(sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE) != null)
        assertTrue(pendingIntentStartOptions(sdkInt = Build.VERSION_CODES.BAKLAVA) != null)
    }

    @Test
    fun `sendPendingIntent sends active PendingIntents and returns false for null or canceled ones`() {
        val app = RuntimeEnvironment.getApplication()
        assertFalse(app.sendPendingIntent(null))

        val pendingIntent = PendingIntent.getActivity(
            app,
            0,
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com/item")),
            PendingIntent.FLAG_IMMUTABLE,
        )
        assertTrue(app.sendPendingIntent(pendingIntent))

        pendingIntent.cancel()
        assertFalse(app.sendPendingIntent(pendingIntent))
    }

    @Test
    fun `uninstallApp attaches EXTRA_USER for target UserHandle`() {
        val app = RuntimeEnvironment.getApplication()
        val userHandle: UserHandle = Process.myUserHandle()

        app.uninstallApp("com.example.workapp", userHandle)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_DELETE, startedIntent.action)
        assertEquals("package:com.example.workapp", startedIntent.dataString)
        @Suppress("DEPRECATION")
        assertEquals(userHandle, startedIntent.getParcelableExtra<UserHandle>(Intent.EXTRA_USER))
    }

    @Test
    fun `WebSearchEngine buildSearchUrl encodes query cleanly for all engines`() {
        assertEquals("https://duckduckgo.com/?q=hello%20world", WebSearchEngine.DUCKDUCKGO.buildSearchUrl(" hello world "))
        assertEquals("https://www.google.com/search?q=c%2B%2B", WebSearchEngine.GOOGLE.buildSearchUrl("c++"))
        assertEquals("https://www.startpage.com/sp/search?query=pixel", WebSearchEngine.STARTPAGE.buildSearchUrl("pixel"))
        assertEquals("https://search.brave.com/search?q=kotlin", WebSearchEngine.BRAVE.buildSearchUrl("kotlin"))
        assertEquals("https://kagi.com/search?q=launcher", WebSearchEngine.KAGI.buildSearchUrl("launcher"))
    }

    @Test
    fun `openSearch starts ACTION_VIEW with selected engine URI`() {
        val app = RuntimeEnvironment.getApplication()

        app.openSearch("open launcher", WebSearchEngine.GOOGLE)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, startedIntent.action)
        assertEquals("https://www.google.com/search?q=open%20launcher", startedIntent.dataString)
    }

    @Test
    fun `openGeminiText prefers Gemini app over Google Search assist when installed`() {
        val app = RuntimeEnvironment.getApplication()
        val shadowPm = Shadows.shadowOf(app.packageManager)

        val geminiPkg = PackageInfo().apply { packageName = "com.google.android.apps.bard" }
        shadowPm.installPackage(geminiPkg)
        val geminiIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage("com.google.android.apps.bard")
        }
        val geminiResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.google.android.apps.bard"
                name = "com.google.android.apps.bard.shellapp.BardEntryPointActivity"
            }
        }
        shadowPm.addResolveInfoForIntent(geminiIntent, geminiResolve)

        app.openGeminiText()

        val started = Shadows.shadowOf(app).nextStartedActivity
        assertEquals("com.google.android.apps.bard", started.component?.packageName)
    }
}
