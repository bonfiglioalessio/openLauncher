package com.ykatchou.ylauncher.data.model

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
}
