package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `resolveRowTouchTargetStyle wraps content when fillWidth is false`() {
        val iconAndLabel = resolveRowTouchTargetStyle(fillWidth = false, showIcon = true, iconOnly = false)
        assertFalse(iconAndLabel.fillWidth)
        assertEquals(48.dp, iconAndLabel.minWidth)
        assertEquals(Dp.Unspecified, iconAndLabel.minHeight)
        assertTrue(iconAndLabel.clipRounded)
        assertEquals(12.dp, iconAndLabel.endPadding)

        val labelOnly = resolveRowTouchTargetStyle(fillWidth = false, showIcon = false, iconOnly = false)
        assertFalse(labelOnly.fillWidth)
        assertEquals(48.dp, labelOnly.minWidth)
        assertEquals(48.dp, labelOnly.minHeight)
        assertTrue(labelOnly.clipRounded)
        assertEquals(12.dp, labelOnly.endPadding)

        val iconOnly = resolveRowTouchTargetStyle(fillWidth = false, showIcon = true, iconOnly = true)
        assertFalse(iconOnly.fillWidth)
        assertEquals(48.dp, iconOnly.minWidth)
        assertEquals(Dp.Unspecified, iconOnly.minHeight)
        assertTrue(iconOnly.clipRounded)
        assertEquals(16.dp, iconOnly.endPadding)
    }

    @Test
    fun `resolveRowTouchTargetStyle fills width when fillWidth is true except iconOnly`() {
        val iconAndLabel = resolveRowTouchTargetStyle(fillWidth = true, showIcon = true, iconOnly = false)
        assertTrue(iconAndLabel.fillWidth)
        assertEquals(Dp.Unspecified, iconAndLabel.minWidth)
        assertEquals(Dp.Unspecified, iconAndLabel.minHeight)
        assertFalse(iconAndLabel.clipRounded)
        assertEquals(0.dp, iconAndLabel.endPadding)

        val labelOnly = resolveRowTouchTargetStyle(fillWidth = true, showIcon = false, iconOnly = false)
        assertTrue(labelOnly.fillWidth)
        assertEquals(Dp.Unspecified, labelOnly.minWidth)
        assertEquals(48.dp, labelOnly.minHeight)
        assertFalse(labelOnly.clipRounded)
        assertEquals(0.dp, labelOnly.endPadding)

        val iconOnly = resolveRowTouchTargetStyle(fillWidth = true, showIcon = true, iconOnly = true)
        assertFalse(iconOnly.fillWidth)
        assertEquals(48.dp, iconOnly.minWidth)
        assertEquals(Dp.Unspecified, iconOnly.minHeight)
        assertTrue(iconOnly.clipRounded)
        assertEquals(16.dp, iconOnly.endPadding)
    }

    @Test
    fun `shouldFillRowWidth switches to content-hugging at the 600dp wide-screen breakpoint`() {
        assertTrue(shouldFillRowWidth(360.dp))
        assertTrue(shouldFillRowWidth(599.dp))
        assertFalse(shouldFillRowWidth(600.dp))
        assertFalse(shouldFillRowWidth(900.dp))
    }

    @Test
    fun `resolveRowTouchTargetStyle adjusts minHeight in names-only mode based on verticalPadding`() {
        val compactNamesOnly = resolveRowTouchTargetStyle(
            fillWidth = true,
            showIcon = false,
            iconOnly = false,
            verticalPadding = 6.dp,
        )
        assertEquals(40.dp, compactNamesOnly.minHeight)

        val defaultNamesOnly = resolveRowTouchTargetStyle(
            fillWidth = true,
            showIcon = false,
            iconOnly = false,
            verticalPadding = 10.dp,
        )
        assertEquals(48.dp, defaultNamesOnly.minHeight)

        val relaxedNamesOnly = resolveRowTouchTargetStyle(
            fillWidth = true,
            showIcon = false,
            iconOnly = false,
            verticalPadding = 16.dp,
        )
        assertEquals(48.dp, relaxedNamesOnly.minHeight)

        val compactWithIcon = resolveRowTouchTargetStyle(
            fillWidth = true,
            showIcon = true,
            iconOnly = false,
            verticalPadding = 6.dp,
        )
        assertEquals(Dp.Unspecified, compactWithIcon.minHeight)
    }
}
