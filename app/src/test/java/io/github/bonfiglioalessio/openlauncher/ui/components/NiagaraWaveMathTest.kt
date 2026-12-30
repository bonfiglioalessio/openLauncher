package io.github.bonfiglioalessio.openlauncher.ui.components

import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NiagaraWaveMathTest {

    @Test
    fun `computeWaveTransform returns peak inward shift and scale at fingerY`() {
        val rightHand = computeWaveTransform(
            itemCenterY = 300f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = false,
        )
        assertEquals(-40f, rightHand.translationX, 0.001f)
        assertEquals(1.45f, rightHand.scale, 0.001f)
        assertEquals(1f, rightHand.alpha, 0.001f)

        val leftHand = computeWaveTransform(
            itemCenterY = 300f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = true,
        )
        assertEquals(40f, leftHand.translationX, 0.001f)
        assertEquals(1.45f, leftHand.scale, 0.001f)
    }

    @Test
    fun `computeWaveTransform drops to zero shift and neutral scale outside waveRadius`() {
        val outside = computeWaveTransform(
            itemCenterY = 500f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = false,
        )
        assertEquals(0f, outside.translationX, 0.001f)
        assertEquals(1f, outside.scale, 0.001f)
        assertEquals(0.68f, outside.alpha, 0.001f)
    }

    @Test
    fun `computeWaveTransform follows smooth raised cosine at half radius`() {
        val mid = computeWaveTransform(
            itemCenterY = 350f,
            fingerY = 300f,
            waveRadiusPx = 100f,
            maxShiftPx = 40f,
            leftHandMode = false,
        )
        assertEquals(-20f, mid.translationX, 0.01f)
        assertEquals(1.225f, mid.scale, 0.01f)
    }

    @Test
    fun `railIndexForY clamps out of bounds coordinates and handles empty rail`() {
        assertEquals(-1, railIndexForY(100f, 500f, 0))
        assertEquals(0, railIndexForY(-50f, 500f, 10))
        assertEquals(9, railIndexForY(600f, 500f, 10))
        assertEquals(5, railIndexForY(275f, 500f, 10))
    }

    @Test
    fun `computeInitialRailTop centers near finger when hidden and preserves when visible`() {
        val centered = computeInitialRailTop(
            downY = 500f,
            currentRailTop = 200f,
            isAlreadyVisible = false,
            railHeightPx = 400f,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(320f, centered, 0.001f)

        val clampedLow = computeInitialRailTop(
            downY = 20f,
            currentRailTop = 300f,
            isAlreadyVisible = false,
            railHeightPx = 400f,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(50f, clampedLow, 0.001f)

        val clampedHigh = computeInitialRailTop(
            downY = 950f,
            currentRailTop = 300f,
            isAlreadyVisible = false,
            railHeightPx = 400f,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(700f, clampedHigh, 0.001f)

        val preserved = computeInitialRailTop(
            downY = 450f,
            currentRailTop = 300f,
            isAlreadyVisible = true,
            railHeightPx = 400f,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(300f, preserved, 0.001f)

        val slidWhenOutsideVisible = computeInitialRailTop(
            downY = 120f,
            currentRailTop = 300f,
            isAlreadyVisible = true,
            railHeightPx = 400f,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(50f, slidWhenOutsideVisible, 0.001f)
    }

    @Test
    fun `computeDraggedRailTop locks inside bounds and slides smoothly beyond star and footer`() {
        // Inside [200 + 20, 600 - 20]: stays fixed
        val inside = computeDraggedRailTop(
            fingerY = 400f,
            currentRailTop = 200f,
            railHeightPx = 400f,
            count = 10,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(200f, inside, 0.001f)

        // Past top star: 150 < 220 -> 150 - 20 = 130
        val slideUp = computeDraggedRailTop(
            fingerY = 150f,
            currentRailTop = 200f,
            railHeightPx = 400f,
            count = 10,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(130f, slideUp, 0.001f)

        // Past bottom footer: 650 > 580 -> 650 - 400 + 20 = 270
        val slideDown = computeDraggedRailTop(
            fingerY = 650f,
            currentRailTop = 200f,
            railHeightPx = 400f,
            count = 10,
            minTopPx = 50f,
            maxTopPx = 700f,
        )
        assertEquals(270f, slideDown, 0.001f)

        // Clamped at min and max
        assertEquals(
            50f,
            computeDraggedRailTop(10f, 200f, 400f, 10, 50f, 700f),
            0.001f,
        )
        assertEquals(
            700f,
            computeDraggedRailTop(1200f, 200f, 400f, 10, 50f, 700f),
            0.001f,
        )
    }

    @Test
    fun `computeDynamicWaveParams stays baseline in deadzone and expands with damping`() {
        val inDeadzone = computeDynamicWaveParams(
            distFromEdgePx = 40f,
            baseShiftPx = 80f,
            baseRadiusPx = 140f,
            pullDeadzonePx = 72f,
            maxTotalShiftPx = 300f,
        )
        assertEquals(80f, inDeadzone.first, 0.001f)
        assertEquals(140f, inDeadzone.second, 0.001f)

        val pulledInward = computeDynamicWaveParams(
            distFromEdgePx = 172f,
            baseShiftPx = 80f,
            baseRadiusPx = 140f,
            pullDeadzonePx = 72f,
            maxTotalShiftPx = 300f,
        )
        // extraPull = (172 - 72) * 0.65 = 65 -> shift = 145, radius = 140 + 65 * 0.85 = 195.25
        assertEquals(145f, pulledInward.first, 0.001f)
        assertEquals(195.25f, pulledInward.second, 0.001f)

        val capped = computeDynamicWaveParams(
            distFromEdgePx = 600f,
            baseShiftPx = 80f,
            baseRadiusPx = 140f,
            pullDeadzonePx = 72f,
            maxTotalShiftPx = 300f,
        )
        // capped shift = 300 (added 220), radius = 140 + 220 * 0.85 = 327
        assertEquals(300f, capped.first, 0.001f)
        assertEquals(327f, capped.second, 0.001f)
    }

    @Test
    fun `computeRestingRailTop interpolates between min and max and clamps bounds`() {
        assertEquals(50f, computeRestingRailTop(0, minTopPx = 50f, maxTopPx = 450f), 0.001f)
        assertEquals(250f, computeRestingRailTop(50, minTopPx = 50f, maxTopPx = 450f), 0.001f)
        assertEquals(350f, computeRestingRailTop(75, minTopPx = 50f, maxTopPx = 450f), 0.001f)
        assertEquals(450f, computeRestingRailTop(100, minTopPx = 50f, maxTopPx = 450f), 0.001f)
        assertEquals(50f, computeRestingRailTop(-20, minTopPx = 50f, maxTopPx = 450f), 0.001f)
        assertEquals(450f, computeRestingRailTop(140, minTopPx = 50f, maxTopPx = 450f), 0.001f)
        assertEquals(100f, computeRestingRailTop(50, minTopPx = 100f, maxTopPx = 80f), 0.001f)
    }

    @Test
    fun `computeRailMetrics preserves baseline layout at standard font scale`() {
        val rightHand = computeRailMetrics(
            entryCount = 20,
            screenHeightDp = 800f,
            systemFontScale = 1.0f,
            leftHandMode = false,
        )
        assertEquals(380f, rightHand.railHeightDp, 0.001f)
        assertEquals(13f, rightHand.letterFontSizeDp, 0.001f)
        assertEquals(14f, rightHand.letterLineHeightDp, 0.001f)
        assertEquals(44f, rightHand.hitWidthDp, 0.001f)
        assertEquals(44f, rightHand.railWidthDp, 0.001f)
        assertEquals(44f, rightHand.bubbleOuterSizeDp, 0.001f)
        assertEquals(42f, rightHand.bubbleInnerSizeDp, 0.001f)
        assertEquals(19f, rightHand.bubbleFontSizeDp, 0.001f)

        val leftHand = computeRailMetrics(
            entryCount = 20,
            screenHeightDp = 800f,
            systemFontScale = 1.0f,
            leftHandMode = true,
        )
        assertEquals(36f, leftHand.hitWidthDp, 0.001f)
        assertEquals(36f, leftHand.railWidthDp, 0.001f)
    }

    @Test
    fun `computeRailMetrics decouples edge swipe size from the visual rail width`() {
        val narrow = computeRailMetrics(
            entryCount = 20,
            screenHeightDp = 800f,
            systemFontScale = 1.0f,
            leftHandMode = false,
            edgeSizeDp = 16f,
        )
        assertEquals(16f, narrow.hitWidthDp, 0.001f)
        assertEquals(maxOf(16f, narrow.letterWidthDp + 14f), narrow.railWidthDp, 0.001f)
        assertTrue(narrow.railWidthDp >= narrow.letterWidthDp + 12f)

        val sliderDefault = computeRailMetrics(
            entryCount = 20,
            screenHeightDp = 800f,
            systemFontScale = 1.0f,
            leftHandMode = false,
            edgeSizeDp = 32f,
        )
        assertEquals(32f, sliderDefault.hitWidthDp, 0.001f)
        assertEquals(36f, sliderDefault.railWidthDp, 0.001f)

        val wide = computeRailMetrics(
            entryCount = 20,
            screenHeightDp = 800f,
            systemFontScale = 1.0f,
            leftHandMode = true,
            edgeSizeDp = 64f,
        )
        assertEquals(64f, wide.hitWidthDp, 0.001f)
        assertEquals(64f, wide.railWidthDp, 0.001f)

        val clampedLow = computeRailMetrics(20, 800f, 1.0f, false, edgeSizeDp = 4f)
        val clampedHigh = computeRailMetrics(20, 800f, 1.0f, false, edgeSizeDp = 200f)
        assertEquals(16f, clampedLow.hitWidthDp, 0.001f)
        assertEquals(64f, clampedHigh.hitWidthDp, 0.001f)
    }

    @Test
    fun `computeRailMetrics prevents clipping under extreme system font scaling`() {
        val tallScreen = computeRailMetrics(
            entryCount = 28,
            screenHeightDp = 800f,
            systemFontScale = 2.0f,
            leftHandMode = false,
        )
        assertEquals(800f * 0.74f, tallScreen.railHeightDp, 0.001f)
        val tallSlotDp = tallScreen.railHeightDp / 28f
        assertTrue(tallScreen.letterLineHeightDp <= tallSlotDp + 0.001f)
        assertTrue(tallScreen.letterWidthDp + 12f <= tallScreen.railWidthDp + 0.001f)
        assertEquals(44f * 1.35f, tallScreen.bubbleOuterSizeDp, 0.001f)
        assertEquals(19f * 1.35f, tallScreen.bubbleFontSizeDp, 0.001f)

        val compactScreen = computeRailMetrics(
            entryCount = 28,
            screenHeightDp = 640f,
            systemFontScale = 2.0f,
            leftHandMode = true,
        )
        val compactSlotDp = compactScreen.railHeightDp / 28f
        assertTrue(compactScreen.letterLineHeightDp <= compactSlotDp + 0.001f)
        assertTrue(compactScreen.letterWidthDp + 12f <= compactScreen.railWidthDp + 0.001f)
    }

    @Test
    fun `accessibility rail index and progress helpers handle lookup, rounding, and bounds`() {
        assertEquals(-1, resolveAccessibilityRailIndex(emptyList(), RailEntry.Favorites))
        assertNull(resolveRailEntryForProgress(emptyList(), 0f))

        val entries = listOf(
            RailEntry.Favorites,
            RailEntry.Letter('A'),
            RailEntry.Letter('M'),
            RailEntry.Work,
            RailEntry.Launcher,
        )
        assertEquals(0, resolveAccessibilityRailIndex(entries, null))
        assertEquals(0, resolveAccessibilityRailIndex(entries, RailEntry.Letter('Z')))
        assertEquals(2, resolveAccessibilityRailIndex(entries, RailEntry.Letter('M')))
        assertEquals(3, resolveAccessibilityRailIndex(entries, RailEntry.Work))
        assertEquals(4, resolveAccessibilityRailIndex(entries, RailEntry.Launcher))

        assertEquals(RailEntry.Favorites, resolveRailEntryForProgress(entries, -2f))
        assertEquals(RailEntry.Letter('A'), resolveRailEntryForProgress(entries, 1.4f))
        assertEquals(RailEntry.Letter('M'), resolveRailEntryForProgress(entries, 1.6f))
        assertEquals(RailEntry.Work, resolveRailEntryForProgress(entries, 3.0f))
        assertEquals(RailEntry.Launcher, resolveRailEntryForProgress(entries, 10f))
    }

    @Test
    fun `resolveDualRailVisibility handles single-side mode across Home, Scrubbing and Browse`() {
        val rightHomeHidden = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = false,
            showAlphabetOnHome = false,
            isScrubbing = false,
            isAlphabetBrowse = false,
            activeScrubSide = RailSide.LEFT,
        )
        assertEquals(
            DualRailVisibility(
                leftVisible = false,
                rightVisible = false,
                leftScrubbing = false,
                rightScrubbing = false,
                activeSide = RailSide.RIGHT,
            ),
            rightHomeHidden,
        )

        val leftScrubbing = resolveDualRailVisibility(
            leftHandMode = true,
            alphabetOnBothSides = false,
            showAlphabetOnHome = false,
            isScrubbing = true,
            isAlphabetBrowse = false,
            activeScrubSide = RailSide.RIGHT,
        )
        assertEquals(
            DualRailVisibility(
                leftVisible = true,
                rightVisible = false,
                leftScrubbing = true,
                rightScrubbing = false,
                activeSide = RailSide.LEFT,
            ),
            leftScrubbing,
        )

        val rightBrowse = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = false,
            showAlphabetOnHome = false,
            isScrubbing = false,
            isAlphabetBrowse = true,
            activeScrubSide = null,
        )
        assertFalse(rightBrowse.leftVisible)
        assertTrue(rightBrowse.rightVisible)
        assertEquals(RailSide.RIGHT, rightBrowse.activeSide)
    }

    @Test
    fun `resolveDualRailVisibility handles dual-side Home, active scrub and browse side handoff`() {
        val bothHiddenOnHome = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = true,
            showAlphabetOnHome = false,
            isScrubbing = false,
            isAlphabetBrowse = false,
            activeScrubSide = null,
        )
        assertFalse(bothHiddenOnHome.leftVisible)
        assertFalse(bothHiddenOnHome.rightVisible)

        val preferredRightVisibleOnHome = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = true,
            showAlphabetOnHome = true,
            isScrubbing = false,
            isAlphabetBrowse = false,
            activeScrubSide = null,
        )
        assertFalse(preferredRightVisibleOnHome.leftVisible)
        assertTrue(preferredRightVisibleOnHome.rightVisible)
        assertFalse(preferredRightVisibleOnHome.leftScrubbing)
        assertFalse(preferredRightVisibleOnHome.rightScrubbing)

        val leftHandedShowsLeftRailOnHome = resolveDualRailVisibility(
            leftHandMode = true,
            alphabetOnBothSides = true,
            showAlphabetOnHome = true,
            isScrubbing = false,
            isAlphabetBrowse = false,
            activeScrubSide = null,
        )
        // Single-side mode keeps the visible rail on the preferred side (left in left-hand mode).
        assertTrue(leftHandedShowsLeftRailOnHome.leftVisible)
        assertFalse(leftHandedShowsLeftRailOnHome.rightVisible)
        assertFalse(leftHandedShowsLeftRailOnHome.leftScrubbing)
        assertFalse(leftHandedShowsLeftRailOnHome.rightScrubbing)
        assertEquals(RailSide.LEFT, leftHandedShowsLeftRailOnHome.activeSide)

        val leftHandedScrubbingFromRight = resolveDualRailVisibility(
            leftHandMode = true,
            alphabetOnBothSides = true,
            showAlphabetOnHome = false,
            isScrubbing = true,
            isAlphabetBrowse = false,
            activeScrubSide = RailSide.RIGHT,
        )
        assertEquals(
            DualRailVisibility(
                leftVisible = true,
                rightVisible = false,
                leftScrubbing = true,
                rightScrubbing = false,
                activeSide = RailSide.LEFT,
            ),
            leftHandedScrubbingFromRight,
        )

        val scrubbingLeft = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = true,
            showAlphabetOnHome = true,
            isScrubbing = true,
            isAlphabetBrowse = false,
            activeScrubSide = RailSide.LEFT,
        )
        assertEquals(
            DualRailVisibility(
                leftVisible = false,
                rightVisible = true,
                leftScrubbing = false,
                rightScrubbing = true,
                activeSide = RailSide.RIGHT,
            ),
            scrubbingLeft,
        )

        val browseAfterLeftScrub = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = true,
            showAlphabetOnHome = true,
            isScrubbing = false,
            isAlphabetBrowse = true,
            activeScrubSide = RailSide.LEFT,
        )
        assertEquals(
            DualRailVisibility(
                leftVisible = false,
                rightVisible = true,
                leftScrubbing = false,
                rightScrubbing = false,
                activeSide = RailSide.RIGHT,
            ),
            browseAfterLeftScrub,
        )

        val browseFallbackToPreferred = resolveDualRailVisibility(
            leftHandMode = true,
            alphabetOnBothSides = true,
            showAlphabetOnHome = false,
            isScrubbing = false,
            isAlphabetBrowse = true,
            activeScrubSide = null,
        )
        assertEquals(RailSide.LEFT, browseFallbackToPreferred.activeSide)
        assertTrue(browseFallbackToPreferred.leftVisible)
        assertFalse(browseFallbackToPreferred.rightVisible)
    }

    @Test
    fun `resolveDualRailVisibility legacy dual mode shows the active scrub side when rightSideOnly is off`() {
        val scrubbingLeft = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = true,
            showAlphabetOnHome = false,
            isScrubbing = true,
            isAlphabetBrowse = false,
            activeScrubSide = RailSide.LEFT,
            rightSideOnly = false,
        )
        assertTrue(scrubbingLeft.leftVisible)
        assertFalse(scrubbingLeft.rightVisible)
        assertTrue(scrubbingLeft.leftScrubbing)
        assertFalse(scrubbingLeft.rightScrubbing)
        assertEquals(RailSide.LEFT, scrubbingLeft.activeSide)

        val browseAfterRightScrub = resolveDualRailVisibility(
            leftHandMode = false,
            alphabetOnBothSides = true,
            showAlphabetOnHome = false,
            isScrubbing = false,
            isAlphabetBrowse = true,
            activeScrubSide = RailSide.RIGHT,
            rightSideOnly = false,
        )
        assertFalse(browseAfterRightScrub.leftVisible)
        assertTrue(browseAfterRightScrub.rightVisible)
        assertEquals(RailSide.RIGHT, browseAfterRightScrub.activeSide)
    }

    @Test
    fun `engagement scale widens the edge hit zone and letters`() {
        val base = computeRailMetrics(
            entryCount = 5,
            screenHeightDp = 800f,
            systemFontScale = 1f,
            leftHandMode = false,
        )
        val scaled = computeRailMetrics(
            entryCount = 5,
            screenHeightDp = 800f,
            systemFontScale = 1f,
            leftHandMode = false,
            engagementScale = 1.3f,
        )
        assertEquals(1.3f * base.hitWidthDp, scaled.hitWidthDp, 0.01f)
        assertEquals(1.3f * base.letterFontSizeDp, scaled.letterFontSizeDp, 0.01f)
    }

    @Test
    fun `engagement scale grows row height and letters on a full tall alphabet rail`() {
        val base = computeRailMetrics(
            entryCount = 26,
            screenHeightDp = 1400f,
            systemFontScale = 1f,
            leftHandMode = false,
        )
        val scaled = computeRailMetrics(
            entryCount = 26,
            screenHeightDp = 1400f,
            systemFontScale = 1f,
            leftHandMode = false,
            engagementScale = 1.3f,
        )
        assertEquals(1.3f * base.railHeightDp, scaled.railHeightDp, 0.01f)
        assertTrue(scaled.letterFontSizeDp > base.letterFontSizeDp)
    }

    @Test
    fun `computeRailMetrics fits all entries inside short landscape heights`() {
        for (entryCount in listOf(14, 28)) {
            val metrics = computeRailMetrics(
                entryCount = entryCount,
                screenHeightDp = 411f,
                systemFontScale = 1f,
                leftHandMode = false,
                engagementScale = 1.3f,
            )
            val slotHeightDp = metrics.railHeightDp / entryCount
            assertTrue(metrics.railHeightDp <= 411f - 84f + 0.001f)
            assertTrue(metrics.letterFontSizeDp <= slotHeightDp + 0.001f)
            assertTrue(metrics.letterLineHeightDp <= slotHeightDp + 0.001f)
        }
    }
}
