package io.github.bonfiglioalessio.openlauncher.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLockAccessibilityLogicTest {

    private val pkg = "io.github.bonfiglioalessio.openlauncher"
    private val fullName = "$pkg/$pkg.service.ScreenLockAccessibilityService"
    private val shortName = "$pkg/.service.ScreenLockAccessibilityService"

    @Test
    fun `isServiceListed returns false for null or blank setting`() {
        assertFalse(ScreenLockAccessibilityService.isServiceListed(null, fullName, shortName))
        assertFalse(ScreenLockAccessibilityService.isServiceListed("", fullName, shortName))
        assertFalse(ScreenLockAccessibilityService.isServiceListed("   ", fullName, shortName))
    }

    @Test
    fun `isServiceListed matches exact full component name`() {
        assertTrue(ScreenLockAccessibilityService.isServiceListed(fullName, fullName, shortName))
    }

    @Test
    fun `isServiceListed matches exact short component name`() {
        assertTrue(ScreenLockAccessibilityService.isServiceListed(shortName, fullName, shortName))
    }

    @Test
    fun `isServiceListed matches component within colon-separated list`() {
        val setting = "com.example.other/.OtherService:$shortName:com.another/.Service"
        assertTrue(ScreenLockAccessibilityService.isServiceListed(setting, fullName, shortName))
    }

    @Test
    fun `isServiceListed rejects unrelated or partial prefix names`() {
        val setting = "com.example.other/.OtherService:${fullName}Extra"
        assertFalse(ScreenLockAccessibilityService.isServiceListed(setting, fullName, shortName))
    }
}
