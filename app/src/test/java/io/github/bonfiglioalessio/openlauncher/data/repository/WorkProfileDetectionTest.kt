package io.github.bonfiglioalessio.openlauncher.data.repository

import android.os.UserManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkProfileDetectionTest {

    @Test
    fun `resolveIsWorkProfile rejects primary user regardless of userType`() {
        assertFalse(resolveIsWorkProfile(isPrimaryProfile = true, userType = null))
        assertFalse(resolveIsWorkProfile(isPrimaryProfile = true, userType = UserManager.USER_TYPE_PROFILE_MANAGED))
    }

    @Test
    fun `resolveIsWorkProfile accepts managed profile and pre-API35 secondary fallback`() {
        assertTrue(resolveIsWorkProfile(isPrimaryProfile = false, userType = null))
        assertTrue(resolveIsWorkProfile(isPrimaryProfile = false, userType = UserManager.USER_TYPE_PROFILE_MANAGED))
    }

    @Test
    fun `resolveIsWorkProfile excludes Private Space and Clone profiles`() {
        assertFalse(resolveIsWorkProfile(isPrimaryProfile = false, userType = UserManager.USER_TYPE_PROFILE_PRIVATE))
        assertFalse(resolveIsWorkProfile(isPrimaryProfile = false, userType = UserManager.USER_TYPE_PROFILE_CLONE))
    }

    @Test
    fun `shouldIncludeProfile keeps primary and work profiles while filtering paused non-work profiles`() {
        assertTrue(shouldIncludeProfile(isPrimaryProfile = true, isWorkProfile = false, isQuietModeEnabled = false))
        assertTrue(shouldIncludeProfile(isPrimaryProfile = true, isWorkProfile = false, isQuietModeEnabled = true))
        assertTrue(shouldIncludeProfile(isPrimaryProfile = false, isWorkProfile = true, isQuietModeEnabled = false))
        assertTrue(shouldIncludeProfile(isPrimaryProfile = false, isWorkProfile = true, isQuietModeEnabled = true))
        assertTrue(shouldIncludeProfile(isPrimaryProfile = false, isWorkProfile = false, isQuietModeEnabled = false))
        assertFalse(shouldIncludeProfile(isPrimaryProfile = false, isWorkProfile = false, isQuietModeEnabled = true))
    }
}
