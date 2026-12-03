package io.github.bonfiglioalessio.openlauncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class AppRowSwipeMathTest {

    @Test
    fun `computeSwipeNudgePx clamps displacement and preserves handedness sign`() {
        assertEquals(0f, computeSwipeNudgePx(0f, maxNudgePx = 24f, swipeDirection = 1f), 0.001f)
        assertEquals(0f, computeSwipeNudgePx(-10f, maxNudgePx = 24f, swipeDirection = 1f), 0.001f)
        assertEquals(0f, computeSwipeNudgePx(20f, maxNudgePx = 0f, swipeDirection = 1f), 0.001f)

        assertEquals(7f, computeSwipeNudgePx(20f, maxNudgePx = 24f, swipeDirection = 1f), 0.001f)
        assertEquals(24f, computeSwipeNudgePx(200f, maxNudgePx = 24f, swipeDirection = 1f), 0.001f)

        assertEquals(-7f, computeSwipeNudgePx(20f, maxNudgePx = 24f, swipeDirection = -1f), 0.001f)
        assertEquals(-24f, computeSwipeNudgePx(200f, maxNudgePx = 24f, swipeDirection = -1f), 0.001f)
    }
}
