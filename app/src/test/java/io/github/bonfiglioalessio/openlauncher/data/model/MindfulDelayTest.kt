package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MindfulDelayTest {

    private val userHandle = Process.myUserHandle()

    private fun app(
        pkg: String,
        serial: Long = 0L,
        isPrivate: Boolean = false,
    ) = AppInfo(
        appLabel = pkg.substringAfterLast('.'),
        packageName = pkg,
        activityClassName = "$pkg.MainActivity",
        userHandle = userHandle,
        userSerialNumber = serial,
        isPrivateSpace = isPrivate,
    )

    @Test
    fun `clampMindfulDelaySeconds keeps values within 2 to 15`() {
        assertEquals(MIN_MINDFUL_DELAY_SECONDS, clampMindfulDelaySeconds(-5))
        assertEquals(MIN_MINDFUL_DELAY_SECONDS, clampMindfulDelaySeconds(0))
        assertEquals(MIN_MINDFUL_DELAY_SECONDS, clampMindfulDelaySeconds(1))
        assertEquals(2, clampMindfulDelaySeconds(2))
        assertEquals(5, clampMindfulDelaySeconds(5))
        assertEquals(15, clampMindfulDelaySeconds(15))
        assertEquals(MAX_MINDFUL_DELAY_SECONDS, clampMindfulDelaySeconds(30))
    }

    @Test
    fun `shouldTriggerMindfulDelay respects enabled flag, profile isolation, and Private Space`() {
        val personal = app("com.social.app", serial = 0L)
        val work = app("com.social.app", serial = 10L)
        val privateApp = app("com.social.app", serial = 15L, isPrivate = true)
        val selected = setOf(personal.appKey, privateApp.appKey)

        assertFalse(shouldTriggerMindfulDelay(enabled = false, selectedAppKeys = selected, app = personal))
        assertTrue(shouldTriggerMindfulDelay(enabled = true, selectedAppKeys = selected, app = personal))
        assertFalse(shouldTriggerMindfulDelay(enabled = true, selectedAppKeys = selected, app = work))
        assertFalse(shouldTriggerMindfulDelay(enabled = true, selectedAppKeys = selected, app = privateApp))
        assertFalse(shouldTriggerMindfulDelay(enabled = true, selectedAppKeys = emptySet(), app = personal))
    }

    @Test
    fun `sanitizeMindfulDelayAppKeys drops malformed and Private Space entries`() {
        val result = sanitizeMindfulDelayAppKeys(
            keys = setOf(
                " com.social.app|0 ",
                "com.video.app|10",
                "com.secret.app|15",
                "",
                "missing_pipe",
                "|0",
                "com.blank.serial|",
            ),
            privateAppKeys = setOf("com.secret.app|15"),
        )
        assertEquals(setOf("com.social.app|0", "com.video.app|10"), result)
    }

    @Test
    fun `mindfulDelayRemainingSeconds ceilings positive remaining milliseconds`() {
        assertEquals(0, mindfulDelayRemainingSeconds(-100L))
        assertEquals(0, mindfulDelayRemainingSeconds(0L))
        assertEquals(1, mindfulDelayRemainingSeconds(1L))
        assertEquals(1, mindfulDelayRemainingSeconds(1_000L))
        assertEquals(2, mindfulDelayRemainingSeconds(1_001L))
        assertEquals(3, mindfulDelayRemainingSeconds(2_500L))
        assertEquals(3, mindfulDelayRemainingSeconds(3_000L))
    }

    @Test
    fun `mindfulDelayProgress maps elapsed fraction into 0 to 1`() {
        assertEquals(1f, mindfulDelayProgress(1_000L, 0L), 0.0001f)
        assertEquals(0f, mindfulDelayProgress(3_000L, 3_000L), 0.0001f)
        assertEquals(0f, mindfulDelayProgress(4_000L, 3_000L), 0.0001f)
        assertEquals(0.5f, mindfulDelayProgress(1_500L, 3_000L), 0.0001f)
        assertEquals(1f, mindfulDelayProgress(0L, 3_000L), 0.0001f)
        assertEquals(1f, mindfulDelayProgress(-200L, 3_000L), 0.0001f)
    }
}
