package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppInfoTest {

    private val userHandle = Process.myUserHandle()

    private fun appInfo(
        label: String = "TestApp",
        pkg: String = "com.test.app",
        activity: String? = "com.test.app.MainActivity",
        serial: Long = 0L,
        firstInstallTime: Long = 0L,
        isSystemApp: Boolean = false,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = activity,
        userHandle = userHandle,
        userSerialNumber = serial,
        firstInstallTime = firstInstallTime,
        isSystemApp = isSystemApp,
    )

    @Test
    fun `compareTo is case-insensitive`() {
        val lower = appInfo(label = "alpha")
        val upper = appInfo(label = "Alpha")
        assertEquals(0, lower.compareTo(upper))
    }

    @Test
    fun `compareTo orders alphabetically ignoring case`() {
        val a = appInfo(label = "banana")
        val b = appInfo(label = "Apple")
        assertTrue(a.compareTo(b) > 0)
        assertTrue(b.compareTo(a) < 0)
    }

    @Test
    fun `sorting a list of AppInfo is case-insensitive alphabetical`() {
        val apps = listOf(
            appInfo(label = "Zebra"),
            appInfo(label = "apple"),
            appInfo(label = "Mango"),
            appInfo(label = "banana"),
        )
        val sorted = apps.sorted()
        assertEquals(
            listOf("apple", "banana", "Mango", "Zebra"),
            sorted.map { it.appLabel },
        )
    }

    @Test
    fun `appKey combines packageName and userSerialNumber`() {
        val personal = appInfo(pkg = "com.chat.app", serial = 0L)
        val work = appInfo(pkg = "com.chat.app", serial = 10L)
        assertEquals("com.chat.app|0", personal.appKey)
        assertEquals("com.chat.app|10", work.appKey)
        assertNotEquals(personal.appKey, work.appKey)
    }

    @Test
    fun `computeSectionChar normalizes accented letters and groups non-letters under hash`() {
        assertEquals('E', computeSectionChar("Èlive"))
        assertEquals('A', computeSectionChar("Àncora"))
        assertEquals('C', computeSectionChar("café"))
        assertEquals('#', computeSectionChar("1Password"))
        assertEquals('#', computeSectionChar(""))
        assertEquals('#', computeSectionChar("   "))
    }

    @Test
    fun `normalizeAppLabel strips diacritics and punctuation`() {
        assertEquals("cafeapp", normalizeAppLabel("Café-App"))
        assertEquals("elive", normalizeAppLabel("Èlive"))
        assertEquals("ancora1", normalizeAppLabel("Àncora_1"))
    }

    @Test
    fun `extractAppInitials handles multi-word camelCase and acronyms`() {
        assertEquals("ft", extractAppInitials("Foody Tracker"))
        assertEquals("wa", extractAppInitials("WhatsApp"))
        assertEquals("ytm", extractAppInitials("YT Music"))
        assertEquals("msd", extractAppInitials("MSDefender"))
        assertEquals("ndk", extractAppInitials("Note di Keep"))
    }

    @Test
    fun `scoreAppSearchMatch ranks prefix word initials substring and anchored fuzzy`() {
        val foody = appInfo(label = "Foody Tracker")
        val whatsapp = appInfo(label = "WhatsApp")
        val keep = appInfo(label = "Note di Keep")
        val instagram = appInfo(label = "Instagram")
        val ytMusic = appInfo(label = "YT Music")

        assertEquals(100, scoreAppSearchMatch(foody.appLabel, foody.normalizedLabel, "foo", "foo"))
        assertEquals(80, scoreAppSearchMatch(keep.appLabel, keep.normalizedLabel, "keep", "keep"))
        assertEquals(60, scoreAppSearchMatch(foody.appLabel, foody.normalizedLabel, "ft", "ft"))
        assertEquals(60, scoreAppSearchMatch(whatsapp.appLabel, whatsapp.normalizedLabel, "wa", "wa"))
        assertEquals(60, scoreAppSearchMatch(keep.appLabel, keep.normalizedLabel, "ndk", "ndk"))
        assertEquals(100, scoreAppSearchMatch(ytMusic.appLabel, ytMusic.normalizedLabel, "ytm", "ytm"))
        assertEquals(40, scoreAppSearchMatch(foody.appLabel, foody.normalizedLabel, "ood", "ood"))
        assertEquals(20, scoreAppSearchMatch(instagram.appLabel, instagram.normalizedLabel, "ig", "ig"))
        // Should not match anchored subsequence if first character differs
        assertEquals(0, scoreAppSearchMatch(instagram.appLabel, instagram.normalizedLabel, "nt", "nt"))
    }
}
