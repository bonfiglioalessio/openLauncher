package io.github.bonfiglioalessio.openlauncher.ui.settings

import io.github.bonfiglioalessio.openlauncher.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SettingsSearchTest {

    private val phone = SettingsEnvironment(sdkInt = 35, smallestScreenWidthDp = 411, screenWidthDp = 411)
    private val tablet = phone.copy(smallestScreenWidthDp = 800, screenWidthDp = 1280)

    private val resourceNames: Map<Int, String> =
        R.string::class.java.fields.associate { it.getInt(null) to it.name }

    private val english = strings("values")
    private val italian = strings("values-it")

    /** Texts of one language, read from its file: unit tests run without the app's resources. */
    private fun strings(folder: String): Map<String, String> {
        val file = listOf(File("src/main/res"), File("app/src/main/res"))
            .first { it.isDirectory }
            .resolve("$folder/strings.xml")
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            .getElementsByTagName("string")
        return (0 until nodes.length)
            .map { nodes.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent.replace("\\'", "'") }
    }

    private fun index(
        environment: SettingsEnvironment = phone,
        texts: Map<String, String> = english,
    ): List<SettingSearchEntry> = settingSearchIndex(environment) { texts.getValue(resourceNames.getValue(it)) }

    private fun search(query: String, index: List<SettingSearchEntry> = index()): List<Setting> =
        searchSettings(index, query).map { it.setting }

    @Test
    fun `every searchable setting comes first or shares its title when searched by it`() {
        val index = index(tablet)
        index.forEach { entry ->
            assertEquals(entry.title, searchSettings(index, entry.title).first().title)
        }
    }

    @Test
    fun `a title match comes before keywords, descriptions and paths`() {
        fun entry(setting: Setting, title: String, description: String = "", keywords: List<String> = emptyList(), path: String = "") =
            SettingSearchEntry(setting, title, description, keywords, path)
        val index = listOf(
            entry(Setting.THEME, "One", path = "Clock"),
            entry(Setting.WEATHER, "Two", description = "Next to the clock"),
            entry(Setting.LANGUAGE, "Three", keywords = listOf("clock")),
            entry(Setting.CLOCK_STYLE, "Big clock"),
            entry(Setting.CLOCK, "Clock"),
            entry(Setting.BOTTOM_BAR, "Dock"),
        )
        assertEquals(
            listOf(Setting.CLOCK, Setting.CLOCK_STYLE, Setting.LANGUAGE, Setting.WEATHER, Setting.THEME),
            searchSettings(index, "clock").map { it.setting },
        )
    }

    @Test
    fun `keywords find settings by words their texts do not use`() {
        assertEquals(Setting.THEME, search("dark").first())
        assertTrue(Setting.BOTTOM_BAR in search("dock"))
        assertTrue(Setting.CUSTOMIZED_APPS in search("rename"))
        val alarmResults = search("alarm")
        assertTrue(Setting.SHOW_NEXT_ALARM in alarmResults)
        assertTrue(Setting.STANDBY_SHOW_NEXT_ALARM in alarmResults)
        assertTrue(Setting.CLOCK_APP in alarmResults)
    }

    @Test
    fun `every word has to match`() {
        assertTrue(Setting.WEATHER_UNIT in search("weather celsius"))
        assertFalse(Setting.WEATHER_APP in search("weather celsius"))
        assertEquals(emptyList<Setting>(), search("weather qwertyuiop"))
    }

    @Test
    fun `a query without letters or digits finds nothing`() {
        listOf("", "   ", "?!", " - ").forEach { assertEquals(emptyList<Setting>(), search(it)) }
    }

    @Test
    fun `rows this device does not have stay out, and so do the prompts for a missing grant`() {
        assertFalse(Setting.TWO_COLUMN in search("tablet"))
        assertTrue(Setting.TWO_COLUMN in search("tablet", index(tablet)))
        val found = index().map { it.setting }
        assertFalse(Setting.NOTIFICATION_ACCESS in found)
        assertFalse(Setting.ENABLE_ACCESSIBILITY in found)
        assertTrue(Setting.PERMISSION_ACCESSIBILITY in found)
    }

    @Test
    fun `Italian finds settings with or without accents and by English words`() {
        assertTrue(Setting.CUSTOMIZED_APPS in search("personalizzati", index(texts = italian)))
        assertEquals(Setting.THEME, search("scuro", index(texts = italian)).first())
        assertTrue(Setting.THEME in search("dark", index(texts = italian)))
        val italianAlarmResults = search("sveglia", index(texts = italian))
        assertTrue(Setting.SHOW_NEXT_ALARM in italianAlarmResults)
        assertTrue(Setting.STANDBY_SHOW_NEXT_ALARM in italianAlarmResults)
        assertTrue(Setting.CLOCK_APP in italianAlarmResults)
        val accented = listOf(SettingSearchEntry(Setting.WEATHER_UNIT, "Unità", "", emptyList(), ""))
        listOf("unita", "Unità", "UNITÀ").forEach { assertEquals(accented, searchSettings(accented, it)) }
    }

    @Test
    fun `the path names each page once, then the section and the switch above the row`() {
        assertEquals(
            listOf(SettingsPage.HOME.titleRes, SettingsPage.CLOCK.titleRes),
            settingPath(Setting.SHOW_CLOCK),
        )
        assertEquals(
            listOf(
                SettingsPage.APPEARANCE.titleRes,
                SettingsSection.SCREEN.titleRes,
                Setting.WALLPAPER_NIGHT_DIM.titleRes,
            ),
            settingPath(Setting.WALLPAPER_NIGHT_DIM_START),
        )
        assertEquals(
            listOf(SettingsPage.HOME.titleRes, SettingsSection.FAVORITES.titleRes),
            settingPath(Setting.FAVORITES_SPACING),
        )
        assertEquals(listOf(SettingsPage.APP_LIST.titleRes), settingPath(Setting.HIDDEN_APPS))
    }
}
