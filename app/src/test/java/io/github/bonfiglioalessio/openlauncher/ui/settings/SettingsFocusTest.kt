package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsFocusTest {

    private fun focus(vararg shown: Setting) = SettingsFocusState(mutableStateOf(null)).apply {
        shown.forEach { attach(it, BringIntoViewRequester()) }
    }

    @Test
    fun `a requested row is highlighted once and then forgotten`() = runTest {
        val focus = focus(Setting.THEME, Setting.WALLPAPER)
        focus.request(Setting.WALLPAPER)
        assertEquals(Setting.WALLPAPER, focus.target)

        focus.showTarget()
        assertEquals(Setting.WALLPAPER, focus.highlighted)
        assertNull(focus.target)

        focus.clearHighlight()
        assertNull(focus.highlighted)
    }

    @Test
    fun `a row hidden behind a switch highlights the switch`() = runTest {
        val focus = focus(Setting.WEATHER)
        focus.request(Setting.WEATHER_UNIT)
        focus.showTarget()
        assertEquals(Setting.WEATHER, focus.highlighted)
    }

    @Test
    fun `sheets opened from Home lead to the row that opens them`() {
        assertEquals(Setting.QUICK_CHIPS, SettingsSheet.EditQuickChips.setting)
        assertEquals(Setting.WIDGET_CAROUSEL, SettingsSheet.EditWidgets.setting)
        assertEquals(Setting.ASSISTANT_APP, SettingsSheet.AssistantOtherApp.setting)
        assertEquals(Setting.CLOCK_APP, SettingsSheet.ClockApp.setting)
        assertEquals(Setting.CLOCK_SYSTEM_INFO, SettingsSheet.SystemMetrics.setting)
        assertEquals(Setting.MEDIA_WIDGET_STYLE, SettingsSheet.MediaWidgetStyle.setting)
        assertNull(SettingsSheet.AccessibilityDisclosure.setting)
    }

    @Test
    fun `clockTabForSetting routes clock and complications settings to their tabs`() {
        listOf(
            Setting.SHOW_CLOCK,
            Setting.CLOCK_STYLE,
            Setting.CLOCK_FONT,
            Setting.CLOCK_FONT_WEIGHT,
            Setting.CLOCK_FORMAT,
            Setting.CLOCK_POSITION,
        ).forEach { setting ->
            assertEquals(setting.id, ClockTab.CLOCK, clockTabForSetting(setting))
        }
        listOf(
            Setting.SHOW_DATE,
            Setting.CLOCK_SYSTEM_INFO,
            Setting.SHOW_NEXT_ALARM,
            Setting.WEATHER,
            Setting.WEATHER_UNIT,
            Setting.WEATHER_APP,
            Setting.CLOCK_APP,
        ).forEach { setting ->
            assertEquals(setting.id, ClockTab.COMPLICATIONS, clockTabForSetting(setting))
        }
        assertNull(clockTabForSetting(null))
        assertNull(clockTabForSetting(Setting.THEME))
        assertNull(clockTabForSetting(Setting.STANDBY_SHOW_DATE))
    }
}
