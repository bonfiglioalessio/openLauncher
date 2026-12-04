package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSwipeActionTest {

    @Test
    fun `fromStorageValue and toStorageValue round-trip valid actions`() {
        assertEquals(HomeSwipeAction.Default, HomeSwipeAction.fromStorageValue(null))
        assertEquals(HomeSwipeAction.Default, HomeSwipeAction.fromStorageValue(""))
        assertEquals(HomeSwipeAction.Default, HomeSwipeAction.fromStorageValue("   "))
        assertEquals(HomeSwipeAction.Default, HomeSwipeAction.fromStorageValue("app:"))
        assertEquals(HomeSwipeAction.Default, HomeSwipeAction.fromStorageValue("app:   "))
        assertEquals(HomeSwipeAction.Default, HomeSwipeAction.fromStorageValue("invalid_value"))

        assertEquals(HomeSwipeAction.None, HomeSwipeAction.fromStorageValue("none"))
        assertEquals("none", HomeSwipeAction.None.toStorageValue())

        assertEquals(HomeSwipeAction.AllApps, HomeSwipeAction.fromStorageValue("all_apps"))
        assertEquals("all_apps", HomeSwipeAction.AllApps.toStorageValue())

        val settingsAction = HomeSwipeAction.LaunchApp("com.android.settings|0")
        assertEquals(settingsAction, HomeSwipeAction.fromStorageValue("app:com.android.settings|0"))
        assertEquals("app:com.android.settings|0", settingsAction.toStorageValue())

        val workAction = HomeSwipeAction.LaunchApp("com.google.android.gm|10")
        assertEquals(workAction, HomeSwipeAction.fromStorageValue("app:com.google.android.gm|10"))
        assertEquals("app:com.google.android.gm|10", workAction.toStorageValue())

        assertEquals(null, HomeSwipeAction.Default.toStorageValue())
    }

    @Test
    fun `resolveHomeSwipeAction preserves left-hand and right-hand defaults`() {
        assertEquals(
            HomeSwipeAction.AllApps,
            resolveHomeSwipeAction(
                direction = HorizontalSwipeDirection.LEFT,
                configured = HomeSwipeAction.Default,
                leftHandMode = false,
            ),
        )
        assertEquals(
            HomeSwipeAction.None,
            resolveHomeSwipeAction(
                direction = HorizontalSwipeDirection.RIGHT,
                configured = HomeSwipeAction.Default,
                leftHandMode = false,
            ),
        )
        assertEquals(
            HomeSwipeAction.AllApps,
            resolveHomeSwipeAction(
                direction = HorizontalSwipeDirection.RIGHT,
                configured = HomeSwipeAction.Default,
                leftHandMode = true,
            ),
        )
        assertEquals(
            HomeSwipeAction.None,
            resolveHomeSwipeAction(
                direction = HorizontalSwipeDirection.LEFT,
                configured = HomeSwipeAction.Default,
                leftHandMode = true,
            ),
        )
    }

    @Test
    fun `resolveHomeSwipeAction overrides defaults when explicitly configured`() {
        val settingsApp = HomeSwipeAction.LaunchApp("com.android.settings|0")
        for (leftHand in listOf(false, true)) {
            for (direction in HorizontalSwipeDirection.entries) {
                assertEquals(
                    HomeSwipeAction.None,
                    resolveHomeSwipeAction(direction, HomeSwipeAction.None, leftHand),
                )
                assertEquals(
                    HomeSwipeAction.AllApps,
                    resolveHomeSwipeAction(direction, HomeSwipeAction.AllApps, leftHand),
                )
                assertEquals(
                    settingsApp,
                    resolveHomeSwipeAction(direction, settingsApp, leftHand),
                )
            }
        }
    }
}
