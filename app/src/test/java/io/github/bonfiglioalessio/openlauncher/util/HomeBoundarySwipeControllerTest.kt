package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeBoundarySwipeControllerTest {

    private fun createController() = HomeBoundarySwipeController(
        staticPullThresholdPx = 48f,
        scrollablePullThresholdPx = 80f,
        flingVelocityThresholdPx = 1500f,
        minFlickPullPx = 12f,
    )

    @Test
    fun `scrolling down to bottom in the same gesture never triggers UP`() {
        val controller = createController()
        // List starts mid-scroll / able to scroll forward
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = true,
            canScrollBackward = false,
        )

        // List consumes scroll while moving down
        assertFalse(
            controller.onPostScroll(
                consumedY = -120f,
                availableY = 0f,
                canScrollForward = true,
                canScrollBackward = true,
            ),
        )
        // Reaches bottom and has leftover upward pull in the same gesture
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -110f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = -2000f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `scrolling up to top in the same gesture never triggers DOWN`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )

        assertFalse(
            controller.onPostScroll(
                consumedY = 120f,
                availableY = 0f,
                canScrollForward = true,
                canScrollBackward = true,
            ),
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = 110f,
                canScrollForward = true,
                canScrollBackward = false,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = 2000f,
                canScrollForward = true,
                canScrollBackward = false,
            ),
        )
    }

    @Test
    fun `catching a moving fling at boundary never triggers`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = true,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -120f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = -2500f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )

        controller.onPostFling()

        controller.onGestureStart(
            isScrollInProgress = true,
            canScrollForward = true,
            canScrollBackward = false,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = 120f,
                canScrollForward = true,
                canScrollBackward = false,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = 2500f,
                canScrollForward = true,
                canScrollBackward = false,
            ),
        )
    }

    @Test
    fun `scrollable list resting at bottom ignores small pull below threshold`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -50f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = -100f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `scrollable list resting at bottom emits haptic cue once and fires UP on pre-fling`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )

        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -45f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertTrue(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -40f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        // Additional pull does not re-emit haptic cue
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -30f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )

        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(
                velocityY = -50f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `reversing pull below threshold cancels trigger and allows haptic cue again on re-pull`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )

        assertTrue(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -90f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        // Reverse pull during pre-scroll cancels back below threshold (-40f)
        controller.onPreScrollDelta(50f)

        assertNull(
            controller.onPreFling(
                velocityY = 0f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )

        // New gesture or continued pull before pre-fling re-arms haptic cue once crossed again
        controller.onPostFling()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertTrue(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -90f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        controller.onPreScrollDelta(50f)
        assertTrue(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -50f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(
                velocityY = 0f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `quick upward flick at resting bottom fires when minFlickPullPx and velocity met`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -15f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(
                velocityY = -1800f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `flick below minFlickPullPx or in opposite direction does not fire`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -8f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = -2000f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )

        controller.onPostFling()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -20f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        // Opposite velocity
        assertNull(
            controller.onPreFling(
                velocityY = 2000f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `scrolling backward then returning to bottom in same gesture disarms pull`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        // User scrolls back up first (list consumes positive delta)
        assertFalse(
            controller.onPostScroll(
                consumedY = 40f,
                availableY = 0f,
                canScrollForward = true,
                canScrollBackward = true,
            ),
        )
        // Then returns to bottom and pulls in the same gesture
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -120f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
        assertNull(
            controller.onPreFling(
                velocityY = -2000f,
                canScrollForward = false,
                canScrollBackward = true,
            ),
        )
    }

    @Test
    fun `short non-scrollable list triggers UP and DOWN at static threshold without scrollable haptic`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = -50f,
                canScrollForward = false,
                canScrollBackward = false,
            ),
        )
        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(
                velocityY = 0f,
                canScrollForward = false,
                canScrollBackward = false,
            ),
        )
        controller.onPostFling()

        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        assertFalse(
            controller.onPostScroll(
                consumedY = 0f,
                availableY = 50f,
                canScrollForward = false,
                canScrollBackward = false,
            ),
        )
        assertEquals(
            SwipeDirection.DOWN,
            controller.onPreFling(
                velocityY = 0f,
                canScrollForward = false,
                canScrollBackward = false,
            ),
        )
        controller.onPostFling()

        // Quick flicks also work on non-scrollable list
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        controller.onPostScroll(0f, -14f, canScrollForward = false, canScrollBackward = false)
        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(-1600f, canScrollForward = false, canScrollBackward = false),
        )
        controller.onPostFling()

        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        controller.onPostScroll(0f, 14f, canScrollForward = false, canScrollBackward = false)
        assertEquals(
            SwipeDirection.DOWN,
            controller.onPreFling(1600f, canScrollForward = false, canScrollBackward = false),
        )
    }

    @Test
    fun `onGestureCancel disarms before pre-fling`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        controller.onPostScroll(0f, -90f, canScrollForward = false, canScrollBackward = false)
        controller.onGestureCancel()
        assertNull(controller.onPreFling(-2000f, canScrollForward = false, canScrollBackward = false))
    }

    @Test
    fun `no double firing in one gesture and onPostFling allows next gesture`() {
        val controller = createController()
        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        controller.onPostScroll(0f, -60f, canScrollForward = false, canScrollBackward = false)
        assertEquals(
            SwipeDirection.UP,
            controller.onPreFling(0f, canScrollForward = false, canScrollBackward = false),
        )
        // Second pre-fling or post-scroll in same gesture must not fire
        assertFalse(controller.onPostScroll(0f, -60f, canScrollForward = false, canScrollBackward = false))
        assertNull(controller.onPreFling(-2000f, canScrollForward = false, canScrollBackward = false))

        controller.onPostFling()

        controller.onGestureStart(
            isScrollInProgress = false,
            canScrollForward = false,
            canScrollBackward = false,
        )
        controller.onPostScroll(0f, 60f, canScrollForward = false, canScrollBackward = false)
        assertEquals(
            SwipeDirection.DOWN,
            controller.onPreFling(0f, canScrollForward = false, canScrollBackward = false),
        )
    }
}
