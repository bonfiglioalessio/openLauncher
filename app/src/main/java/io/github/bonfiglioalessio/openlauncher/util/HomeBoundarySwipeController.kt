package io.github.bonfiglioalessio.openlauncher.util

import kotlin.math.abs

/**
 * Tracks vertical overscroll pulls at the top and bottom bounds of the Home list.
 *
 * A gesture that actively scrolls the list to its edge—or catches an in-flight fling—cannot
 * trigger Search or expand the notification shade in the same motion; a deliberate pull
 * starting while the list rests at that boundary is required instead.
 */
class HomeBoundarySwipeController(
    private val staticPullThresholdPx: Float,
    private val scrollablePullThresholdPx: Float,
    private val flingVelocityThresholdPx: Float,
    private val minFlickPullPx: Float,
) {
    private var armed = false
    private var fired = false
    private var canPullUp = false
    private var canPullDown = false
    private var listIsScrollable = false
    private var edgePull = 0f
    private var thresholdFeedbackSent = false

    fun onGestureStart(
        isScrollInProgress: Boolean,
        canScrollForward: Boolean,
        canScrollBackward: Boolean,
    ) {
        armed = true
        fired = false
        edgePull = 0f
        thresholdFeedbackSent = false
        listIsScrollable = canScrollForward || canScrollBackward
        canPullUp = !isScrollInProgress && !canScrollForward
        canPullDown = !isScrollInProgress && !canScrollBackward
    }

    fun onGestureCancel() {
        armed = false
        edgePull = 0f
        canPullUp = false
        canPullDown = false
        thresholdFeedbackSent = false
    }

    fun onPreScrollDelta(availableY: Float) {
        if (!armed || fired || availableY == 0f) return
        if (edgePull != 0f && availableY * edgePull < 0f) {
            edgePull = if (abs(availableY) >= abs(edgePull)) 0f else edgePull + availableY
            if (abs(edgePull) < activeThresholdPx()) {
                thresholdFeedbackSent = false
            }
        }
    }

    /**
     * Records leftover boundary delta after the list scrolls.
     *
     * @return `true` once per gesture when a scrollable list crosses the pull threshold,
     * signaling that a subtle haptic cue can be emitted.
     */
    fun onPostScroll(
        consumedY: Float,
        availableY: Float,
        canScrollForward: Boolean,
        canScrollBackward: Boolean,
    ): Boolean {
        if (!armed || fired) return false
        if (abs(consumedY) > 0.5f) {
            edgePull = 0f
            thresholdFeedbackSent = false
            canPullUp = false
            canPullDown = false
            return false
        }
        if (abs(availableY) <= 0.5f) return false

        val direction = when {
            availableY < 0f && !canScrollForward -> SwipeDirection.UP
            availableY > 0f && !canScrollBackward -> SwipeDirection.DOWN
            else -> return false
        }
        val eligible = when (direction) {
            SwipeDirection.UP -> canPullUp
            SwipeDirection.DOWN -> canPullDown
        }
        if (!eligible) return false

        if (edgePull * availableY < 0f) {
            edgePull = 0f
            thresholdFeedbackSent = false
        }
        edgePull += availableY

        if (listIsScrollable && !thresholdFeedbackSent && abs(edgePull) >= activeThresholdPx()) {
            thresholdFeedbackSent = true
            return true
        }
        return false
    }

    fun onPreFling(
        velocityY: Float,
        canScrollForward: Boolean,
        canScrollBackward: Boolean,
    ): SwipeDirection? {
        if (!armed || fired || edgePull == 0f) return null

        val direction = when {
            edgePull < 0f && !canScrollForward -> SwipeDirection.UP
            edgePull > 0f && !canScrollBackward -> SwipeDirection.DOWN
            else -> return null
        }
        val eligible = when (direction) {
            SwipeDirection.UP -> canPullUp
            SwipeDirection.DOWN -> canPullDown
        }
        if (!eligible) return null

        val passedPull = abs(edgePull) >= activeThresholdPx()
        val passedFlick = abs(edgePull) >= minFlickPullPx &&
            edgePull * velocityY > 0f &&
            abs(velocityY) >= flingVelocityThresholdPx
        if (!passedPull && !passedFlick) return null

        fired = true
        armed = false
        edgePull = 0f
        thresholdFeedbackSent = false
        return direction
    }

    fun onPostFling() {
        armed = false
        edgePull = 0f
        canPullUp = false
        canPullDown = false
        thresholdFeedbackSent = false
    }

    fun reset() {
        onPostFling()
        fired = false
    }

    private fun activeThresholdPx(): Float =
        if (listIsScrollable) scrollablePullThresholdPx else staticPullThresholdPx
}
