package io.github.bonfiglioalessio.openlauncher.util

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WallpaperIntentTest {

    private val app: Application = RuntimeEnvironment.getApplication()

    /** Makes startActivity throw for actions no activity handles, like a real device. */
    private fun install(vararg actions: String) {
        shadowOf(app).checkActivities(true)
        actions.forEachIndexed { index, action ->
            val component = ComponentName("com.example.system", "com.example.system.Page$index")
            shadowOf(app.packageManager).addOrUpdateActivity(
                ActivityInfo().apply {
                    packageName = component.packageName
                    name = component.className
                    exported = true
                },
            )
            shadowOf(app.packageManager).addIntentFilterForActivity(
                component,
                IntentFilter(action).apply { addCategory(Intent.CATEGORY_DEFAULT) },
            )
        }
    }

    @Test
    fun `wallpaper chooser targets ACTION_SET_WALLPAPER`() {
        val chooser = buildWallpaperChooserIntent("Wallpaper")

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals("Wallpaper", chooser.getCharSequenceExtra(Intent.EXTRA_TITLE))
        val target = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SET_WALLPAPER, target?.action)
    }

    @Test
    fun `wallpaper picker falls back to display settings without wallpaper apps`() {
        install(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
        app.openWallpaperPicker()
        assertEquals(Settings.ACTION_DISPLAY_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun `lock screen and notification pages open directly when the ROM has them`() {
        install("android.settings.LOCK_SCREEN_SETTINGS", "android.settings.NOTIFICATION_SETTINGS")
        app.openLockScreenSettings()
        assertEquals("android.settings.LOCK_SCREEN_SETTINGS", shadowOf(app).nextStartedActivity.action)
        app.openNotificationSettings()
        assertEquals("android.settings.NOTIFICATION_SETTINGS", shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun `missing pages fall back to the main Settings screen`() {
        install(Settings.ACTION_SETTINGS)
        app.openLockScreenSettings()
        assertEquals(Settings.ACTION_SETTINGS, shadowOf(app).nextStartedActivity.action)
        app.openNotificationSettings()
        assertEquals(Settings.ACTION_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun `dream settings opens ACTION_DREAM_SETTINGS when available`() {
        install(Settings.ACTION_DREAM_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
        app.openDreamSettings()
        assertEquals(Settings.ACTION_DREAM_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun `dream settings falls back to display settings`() {
        install(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
        app.openDreamSettings()
        assertEquals(Settings.ACTION_DISPLAY_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun `dream settings falls back to main settings when display settings is missing`() {
        install(Settings.ACTION_SETTINGS)
        app.openDreamSettings()
        assertEquals(Settings.ACTION_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }
}
