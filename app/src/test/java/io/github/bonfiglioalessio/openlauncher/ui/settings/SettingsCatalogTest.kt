package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.os.Build
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.backup.BackupSetting
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {

    private val phone = SettingsEnvironment(sdkInt = 35, smallestScreenWidthDp = 411, screenWidthDp = 411)

    @Test
    fun `ids are unique and resolve back to their setting`() {
        val ids = Setting.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        Setting.entries.forEach { assertEquals(it, Setting.fromId(it.id)) }
        assertNull(Setting.fromId(null))
        assertNull(Setting.fromId("not_a_setting"))
    }

    @Test
    fun `web search engine setting includes custom template and browser provider keywords`() {
        val setting = Setting.WEB_SEARCH_ENGINE
        assertEquals(SettingsPage.SEARCH, setting.page)
        assertTrue(PrefsRepository.WEB_SEARCH_ENGINE in setting.prefKeys)
        assertTrue(PrefsRepository.CUSTOM_WEB_SEARCH_URL in setting.prefKeys)
        assertEquals(R.string.settings_keywords_browser, setting.keywordsRes)
        assertTrue(BackupSetting.all.any { it.name == PrefsRepository.CUSTOM_WEB_SEARCH_URL.name })
    }

    @Test
    fun `every backed up setting has a row or is exempted on purpose`() {
        val writtenByRows = Setting.entries.flatMap { it.prefKeys }.map { it.name }.toSet()
        val withoutRow = BackupSetting.all.map { it.name }
            .filterNot { it in writtenByRows || it in Setting.backupKeysWithoutRow }
        assertEquals(emptyList<String>(), withoutRow)
    }

    @Test
    fun `exemptions only name backed up settings that no row writes`() {
        val backedUp = BackupSetting.all.map { it.name }.toSet()
        val writtenByRows = Setting.entries.flatMap { it.prefKeys }.map { it.name }.toSet()
        Setting.backupKeysWithoutRow.forEach { key ->
            assertTrue("$key is not backed up", key in backedUp)
            assertFalse("$key is written by a row", key in writtenByRows)
        }
    }

    @Test
    fun `a hidden row falls back to a row of its own page listed before it`() {
        Setting.entries.forEach { setting ->
            val parent = setting.parent ?: return@forEach
            assertEquals("${setting.id} and its parent are on different pages", setting.page, parent.page)
            assertTrue("${setting.id} is listed before its parent", parent.ordinal < setting.ordinal)
        }
    }

    @Test
    fun `rows of a page are listed together`() {
        val pagesInOrder = Setting.entries.map { it.page }
        val runs = pagesInOrder.filterIndexed { index, page -> index == 0 || pagesInOrder[index - 1] != page }
        assertEquals(runs.size, runs.toSet().size)
    }

    @Test
    fun `sections belong to the page of their rows`() {
        Setting.entries.forEach { setting ->
            setting.section?.let { assertEquals(setting.page, it.page) }
        }
        assertEquals(SettingsSection.entries.toSet(), Setting.entries.mapNotNull { it.section }.toSet())
    }

    @Test
    fun `every hub entry is one page deep and Clock hangs from Home`() {
        assertNull(SettingsPage.HUB.parent)
        assertEquals(0, SettingsPage.HUB.depth)
        SettingsCategory.entries.forEach { category ->
            assertEquals(SettingsPage.HUB, category.page.parent)
            assertEquals(1, category.page.depth)
        }
        assertEquals(SettingsPage.HOME, SettingsPage.CLOCK.parent)
        assertEquals(2, SettingsPage.CLOCK.depth)
    }

    @Test
    fun `every page but the hub holds rows`() {
        val pagesWithRows = Setting.entries.map { it.page }.toSet()
        assertEquals(SettingsPage.entries.toSet() - SettingsPage.HUB, pagesWithRows)
    }

    @Test
    fun `dynamic color needs Android 12 and double tap to lock Android 9`() {
        assertTrue(Setting.DYNAMIC_COLOR.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.S)))
        assertFalse(Setting.DYNAMIC_COLOR.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.R)))
        assertTrue(Setting.DOUBLE_TAP_LOCK.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.P)))
        assertFalse(Setting.DOUBLE_TAP_LOCK.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.O)))
        assertFalse(Setting.ENABLE_ACCESSIBILITY.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.O)))
    }

    @Test
    fun `wallpaper blur needs Android 12`() {
        listOf(Setting.WALLPAPER_BLUR, Setting.WALLPAPER_BLUR_LEVEL).forEach { setting ->
            assertTrue(setting.id, setting.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.S)))
            assertFalse(setting.id, setting.isAvailable(phone.copy(sdkInt = Build.VERSION_CODES.R)))
        }
    }

    @Test
    fun `wide layout rows need a wide window`() {
        val landscapePhone = phone.copy(screenWidthDp = 890)
        val tablet = phone.copy(smallestScreenWidthDp = 800, screenWidthDp = 1280)
        listOf(Setting.TWO_COLUMN, Setting.HOME_SIDE_PADDING).forEach { setting ->
            assertFalse(setting.isAvailable(phone))
            assertTrue(setting.isAvailable(landscapePhone))
            assertTrue(setting.isAvailable(tablet))
        }
    }

    @Test
    fun `rotation can be locked on phones, and on tablets before Android 16`() {
        val tablet = phone.copy(smallestScreenWidthDp = 800, screenWidthDp = 1280)
        assertTrue(Setting.ALLOW_ROTATION.isAvailable(phone.copy(sdkInt = 36)))
        assertTrue(Setting.ALLOW_ROTATION.isAvailable(tablet.copy(sdkInt = 35)))
        assertFalse(Setting.ALLOW_ROTATION.isAvailable(tablet.copy(sdkInt = 36)))
    }

    @Test
    fun `everything else is available everywhere`() {
        val gated = setOf(
            Setting.DYNAMIC_COLOR,
            Setting.WALLPAPER_BLUR,
            Setting.WALLPAPER_BLUR_LEVEL,
            Setting.DOUBLE_TAP_LOCK,
            Setting.ENABLE_ACCESSIBILITY,
            Setting.PERMISSION_ACCESSIBILITY,
            Setting.ALLOW_ROTATION,
            Setting.TWO_COLUMN,
            Setting.HOME_SIDE_PADDING,
        )
        val oldSmallPhone = SettingsEnvironment(sdkInt = 26, smallestScreenWidthDp = 320, screenWidthDp = 320)
        val newTablet = SettingsEnvironment(sdkInt = 36, smallestScreenWidthDp = 800, screenWidthDp = 1280)
        (Setting.entries - gated).forEach { setting ->
            assertTrue(setting.id, setting.isAvailable(oldSmallPhone))
            assertTrue(setting.id, setting.isAvailable(newTablet))
        }
    }
}
