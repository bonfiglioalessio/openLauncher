package io.github.bonfiglioalessio.openlauncher.util

enum class SwipeDirection {
    UP,
    DOWN,
}

/**
 * Accumulates frame-by-frame vertical scroll/drag deltas so gentle 120Hz swipes
 * trigger reliably once [thresholdPx] is reached without double-firing.
 */
class SwipeThresholdTracker(
    private val thresholdPx: Float,
) {
    private var accumulated = 0f
    private var triggered = false

    fun onDelta(dy: Float): SwipeDirection? {
        if (triggered || dy == 0f) return null
        if ((accumulated > 0f && dy < 0f) || (accumulated < 0f && dy > 0f)) {
            accumulated = 0f
        }
        accumulated += dy
        return when {
            accumulated <= -thresholdPx -> {
                triggered = true
                SwipeDirection.UP
            }
            accumulated >= thresholdPx -> {
                triggered = true
                SwipeDirection.DOWN
            }
            else -> null
        }
    }

    fun reset() {
        accumulated = 0f
        triggered = false
    }
}
