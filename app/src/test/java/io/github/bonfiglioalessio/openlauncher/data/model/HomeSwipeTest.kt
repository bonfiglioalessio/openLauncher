package io.github.bonfiglioalessio.openlauncher.data.model

import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSwipeTest {

    @Test
    fun `parseHomeSwipeAction round-trips every action a swipe can hold`() {
        val actions = QuickButtonAction.builtInActions.filterNot { it == QuickButtonAction.EditQuickButton } +
            QuickButtonAction.LaunchApp("com.google.android.gm|10")
        for (action in actions) {
            assertEquals(action, parseHomeSwipeAction(action.toStorageValue()))
        }
    }

    @Test
    fun `parseHomeSwipeAction reads values stored before all four directions were configurable`() {
        assertEquals(QuickButtonAction.None, parseHomeSwipeAction("none"))
        assertEquals(QuickButtonAction.AllApps, parseHomeSwipeAction("all_apps"))
        assertEquals(
            QuickButtonAction.LaunchApp("com.android.settings|0"),
            parseHomeSwipeAction("app:com.android.settings|0"),
        )
    }

    @Test
    fun `parseHomeSwipeAction treats missing, unknown and button-only values as not configured`() {
        for (raw in listOf(null, "", "   ", "app:", "app:   ", "invalid_value", "edit_quick_button")) {
            assertNull("raw=$raw", parseHomeSwipeAction(raw))
        }
    }

    @Test
    fun `unconfigured swipes keep the original gestures and mirror All apps in left-hand mode`() {
        val rightHanded = HomePrefs()
        assertEquals(QuickButtonAction.Search, rightHanded.resolvedSwipe(HomeSwipeDirection.UP))
        assertEquals(QuickButtonAction.ExpandNotifications, rightHanded.resolvedSwipe(HomeSwipeDirection.DOWN))
        assertEquals(QuickButtonAction.AllApps, rightHanded.resolvedSwipe(HomeSwipeDirection.LEFT))
        assertEquals(QuickButtonAction.None, rightHanded.resolvedSwipe(HomeSwipeDirection.RIGHT))

        val leftHanded = HomePrefs(leftHandMode = true)
        assertEquals(QuickButtonAction.Search, leftHanded.resolvedSwipe(HomeSwipeDirection.UP))
        assertEquals(QuickButtonAction.ExpandNotifications, leftHanded.resolvedSwipe(HomeSwipeDirection.DOWN))
        assertEquals(QuickButtonAction.None, leftHanded.resolvedSwipe(HomeSwipeDirection.LEFT))
        assertEquals(QuickButtonAction.AllApps, leftHanded.resolvedSwipe(HomeSwipeDirection.RIGHT))
    }

    @Test
    fun `configured swipes win over defaults and stay independent per direction`() {
        for (leftHand in listOf(false, true)) {
            val prefs = HomePrefs(
                leftHandMode = leftHand,
                swipeUpAction = "none",
                swipeDownAction = "search",
                swipeLeftAction = "app:com.android.settings|0",
                swipeRightAction = "torch",
            )
            assertEquals(QuickButtonAction.None, prefs.resolvedSwipe(HomeSwipeDirection.UP))
            assertEquals(QuickButtonAction.Search, prefs.resolvedSwipe(HomeSwipeDirection.DOWN))
            assertEquals(
                QuickButtonAction.LaunchApp("com.android.settings|0"),
                prefs.resolvedSwipe(HomeSwipeDirection.LEFT),
            )
            assertEquals(QuickButtonAction.Torch, prefs.resolvedSwipe(HomeSwipeDirection.RIGHT))
        }
    }

    @Test
    fun `gestureActions covers swipes always and the Quick button only while it is shown`() {
        val hidden = HomePrefs(quickButtonTapAction = "hub", swipeRightAction = "lock_screen")
        assertTrue(hidden.gestureActions.any { it.requiresAccessibility })
        assertFalse(hidden.gestureActions.any { it.requiresNotificationAccess })

        val shown = hidden.copy(showQuickButton = true)
        assertTrue(shown.gestureActions.any { it.requiresNotificationAccess })

        assertFalse(HomePrefs().gestureActions.any { it.requiresAccessibility || it.requiresNotificationAccess })
    }
}
