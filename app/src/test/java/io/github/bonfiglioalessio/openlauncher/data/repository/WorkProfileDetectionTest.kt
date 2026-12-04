package io.github.bonfiglioalessio.openlauncher.data.repository

import android.os.UserManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkProfileDetectionTest {

    @Test
    fun `resolveProfileKind maps primary user to personal regardless of userType`() {
        assertEquals(ProfileKind.PERSONAL, resolveProfileKind(isPrimaryProfile = true, userType = null))
        assertEquals(
            ProfileKind.PERSONAL,
            resolveProfileKind(isPrimaryProfile = true, userType = UserManager.USER_TYPE_PROFILE_MANAGED),
        )
    }

    @Test
    fun `resolveProfileKind accepts managed profile and pre-API35 secondary fallback as work`() {
        assertEquals(ProfileKind.WORK, resolveProfileKind(isPrimaryProfile = false, userType = null))
        assertEquals(
            ProfileKind.WORK,
            resolveProfileKind(isPrimaryProfile = false, userType = UserManager.USER_TYPE_PROFILE_MANAGED),
        )
    }

    @Test
    fun `resolveProfileKind separates Private Space and Clone profiles from work`() {
        assertEquals(
            ProfileKind.PRIVATE,
            resolveProfileKind(isPrimaryProfile = false, userType = UserManager.USER_TYPE_PROFILE_PRIVATE),
        )
        assertEquals(
            ProfileKind.OTHER,
            resolveProfileKind(isPrimaryProfile = false, userType = UserManager.USER_TYPE_PROFILE_CLONE),
        )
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
