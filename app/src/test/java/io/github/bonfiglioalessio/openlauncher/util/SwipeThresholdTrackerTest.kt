package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipeThresholdTrackerTest {

    @Test
    fun `accumulates small 120Hz deltas and fires once when threshold exceeded`() {
        val tracker = SwipeThresholdTracker(thresholdPx = 85f)

        // 7 frames of -12px = -84px -> not yet
        repeat(7) {
            assertNull(tracker.onDelta(-12f))
        }
        // 8th frame = -96px -> triggers UP once
        assertEquals(SwipeDirection.UP, tracker.onDelta(-12f))
        // 9th frame in same gesture -> must NOT double-fire
        assertNull(tracker.onDelta(-40f))

        tracker.reset()
        assertEquals(SwipeDirection.DOWN, tracker.onDelta(90f))
        assertNull(tracker.onDelta(50f))
    }

    @Test
    fun `resets accumulation cleanly on direction reversal`() {
        val tracker = SwipeThresholdTracker(thresholdPx = 85f)
        assertNull(tracker.onDelta(-60f))
        // Reversing direction should start fresh instead of needing 145px downward
        assertNull(tracker.onDelta(50f))
        assertEquals(SwipeDirection.DOWN, tracker.onDelta(40f))
    }
}
