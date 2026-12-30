package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavStateTest {

    @Test
    fun `opened without a row it starts on the hub, where Back leaves Settings`() {
        val nav = SettingsNavState(focus = null)
        assertEquals(SettingsPage.HUB, nav.current)
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
        assertEquals(SettingsPage.HUB, nav.current)
    }

    @Test
    fun `opened on a row it starts on that row's page, where Back leaves Settings`() {
        val weather = SettingsNavState(Setting.WEATHER)
        assertEquals(SettingsPage.CLOCK, weather.current)
        assertFalse(weather.canGoBack)

        val screenSaver = SettingsNavState(Setting.STANDBY_SCREENSAVER)
        assertEquals(SettingsPage.STANDBY, screenSaver.current)
        assertFalse(screenSaver.back())
    }

    @Test
    fun `Back retraces the pages that were opened`() {
        val nav = SettingsNavState(focus = null)
        nav.open(SettingsPage.APPEARANCE)
        nav.open(SettingsPage.STANDBY)
        nav.open(SettingsPage.CLOCK)

        assertTrue(nav.back())
        assertEquals(SettingsPage.STANDBY, nav.current)
        assertTrue(nav.back())
        assertEquals(SettingsPage.APPEARANCE, nav.current)
        assertTrue(nav.back())
        assertEquals(SettingsPage.HUB, nav.current)
        assertFalse(nav.back())
    }

    @Test
    fun `from the screen saver link Back returns from Clock to StandBy, then leaves`() {
        val nav = SettingsNavState(Setting.STANDBY_SCREENSAVER)
        nav.open(SettingsPage.CLOCK)
        assertTrue(nav.canGoBack)
        assertTrue(nav.back())
        assertEquals(SettingsPage.STANDBY, nav.current)
        assertFalse(nav.canGoBack)
    }

    @Test
    fun `opening the current page again does not stack it twice`() {
        val nav = SettingsNavState(focus = null)
        nav.open(SettingsPage.HOME)
        nav.open(SettingsPage.HOME)
        assertTrue(nav.back())
        assertEquals(SettingsPage.HUB, nav.current)
    }

    @Test
    fun `the opened pages survive being saved and restored`() {
        val nav = SettingsNavState(focus = null)
        nav.open(SettingsPage.APPEARANCE)
        nav.open(SettingsPage.CLOCK)

        val saved = with(SettingsNavState.Saver) { SaverScope { true }.save(nav) }
        val restored = SettingsNavState.Saver.restore(checkNotNull(saved))

        assertEquals(SettingsPage.CLOCK, restored?.current)
        assertEquals(true, restored?.back())
        assertEquals(SettingsPage.APPEARANCE, restored?.current)
        assertEquals(true, restored?.back())
        assertEquals(SettingsPage.HUB, restored?.current)
    }

    @Test
    fun `a saved state with nothing usable restores to the hub`() {
        val restored = SettingsNavState.Saver.restore(listOf("A_PAGE_THAT_NO_LONGER_EXISTS"))
        assertEquals(SettingsPage.HUB, restored?.current)
        assertEquals(false, restored?.canGoBack)
    }

    @Test
    fun `the route carries the row to open Settings on`() {
        assertEquals("settings", settingsRoute())
        assertEquals("settings?focus=weather", settingsRoute(Setting.WEATHER))
        assertEquals("settings?focus=standby_screensaver", settingsRoute(Setting.STANDBY_SCREENSAVER))
        assertEquals("settings?focus={focus}", SETTINGS_ROUTE)
    }

    @Test
    fun `a row that is on screen is the one to scroll to`() {
        val shown = setOf(Setting.WEATHER, Setting.WEATHER_UNIT, Setting.WEATHER_APP)
        assertEquals(Setting.WEATHER, resolveFocusAnchor(Setting.WEATHER, shown))
        assertEquals(Setting.WEATHER_APP, resolveFocusAnchor(Setting.WEATHER_APP, shown))
    }

    @Test
    fun `a hidden row leads to the switch that reveals it`() {
        assertEquals(Setting.WEATHER, resolveFocusAnchor(Setting.WEATHER_APP, setOf(Setting.WEATHER)))
        assertEquals(
            Setting.SHOW_CLOCK,
            resolveFocusAnchor(Setting.WEATHER_APP, setOf(Setting.SHOW_CLOCK)),
        )
        assertEquals(
            Setting.SHOW_CLOCK,
            resolveFocusAnchor(Setting.CLOCK_FONT_WEIGHT, setOf(Setting.SHOW_CLOCK)),
        )
        assertEquals(
            Setting.CLOCK_FONT,
            resolveFocusAnchor(Setting.CLOCK_FONT_WEIGHT, setOf(Setting.SHOW_CLOCK, Setting.CLOCK_FONT)),
        )
    }

    @Test
    fun `nothing to scroll to when neither the row nor its switches are on screen`() {
        assertNull(resolveFocusAnchor(Setting.WEATHER_APP, emptySet()))
        assertNull(resolveFocusAnchor(Setting.NOTIFICATION_ACCESS, setOf(Setting.WEATHER)))
    }
}
