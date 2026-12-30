package io.github.bonfiglioalessio.openlauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WideLayoutTest {

    @Test
    fun `phone portrait stays single column with unscaled icons`() {
        val info = computeWideLayout(
            widthDp = 395,
            heightDp = 880,
            smallestWidthDp = 395,
            allowHomeRotation = false,
            twoColumnLayout = false,
        )
        assertFalse(info.isLargeScreen)
        assertFalse(info.twoColumnActive)
        assertFalse(info.showsWideSettings)
        assertEquals(395, info.contentWidthDp)
        assertEquals(0, info.wideSidePaddingDp)
        assertEquals(1f, info.iconScale)
        assertEquals(1f, info.railScale)
    }

    @Test
    fun `tablet portrait defaults to two columns centered with capped icon scale`() {
        val info = computeWideLayout(
            widthDp = 876,
            heightDp = 1400,
            smallestWidthDp = 876,
            allowHomeRotation = true,
            twoColumnLayout = true,
        )
        assertTrue(info.isLargeScreen)
        assertTrue(info.twoColumnActive)
        assertTrue(info.showsWideSettings)
        assertEquals(720, info.contentWidthDp)
        assertEquals((876 - 720) / 2, info.wideSidePaddingDp)
        assertEquals(1.3f, info.iconScale)
        assertEquals(1.3f, info.railScale)
    }

    @Test
    fun `tablet with two-column off centers a single narrow column`() {
        val info = computeWideLayout(
            widthDp = 876,
            heightDp = 1400,
            smallestWidthDp = 876,
            allowHomeRotation = true,
            twoColumnLayout = false,
        )
        assertTrue(info.isLargeScreen)
        assertFalse(info.twoColumnActive)
        assertEquals(520, info.contentWidthDp)
        assertEquals((876 - 520) / 2, info.wideSidePaddingDp)
        assertEquals(1.3f, info.iconScale)
    }

    @Test
    fun `tablet landscape scales icons by height below the cap`() {
        val info = computeWideLayout(
            widthDp = 1400,
            heightDp = 876,
            smallestWidthDp = 876,
            allowHomeRotation = true,
            twoColumnLayout = true,
        )
        assertTrue(info.twoColumnActive)
        assertEquals(720, info.contentWidthDp)
        assertEquals(340, info.wideSidePaddingDp)
        assertEquals(876f / 780f, info.iconScale, 0.001f)
    }

    @Test
    fun `phone landscape allows two columns only when rotation and layout are on`() {
        val rotationOff = computeWideLayout(880, 460, 395, allowHomeRotation = false, twoColumnLayout = true)
        assertFalse(rotationOff.twoColumnActive)
        assertEquals(880, rotationOff.contentWidthDp)
        assertTrue(rotationOff.showsWideSettings)

        val layoutOff = computeWideLayout(880, 460, 395, allowHomeRotation = true, twoColumnLayout = false)
        assertFalse(layoutOff.twoColumnActive)
        assertEquals(520, layoutOff.contentWidthDp)

        val on = computeWideLayout(880, 460, 395, allowHomeRotation = true, twoColumnLayout = true)
        assertTrue(on.twoColumnActive)
        assertEquals(720, on.contentWidthDp)
    }

    @Test
    fun `positive side padding offset narrows the Home column`() {
        val info = computeWideLayout(
            widthDp = 876,
            heightDp = 1400,
            smallestWidthDp = 876,
            allowHomeRotation = true,
            twoColumnLayout = true,
            sidePaddingOffsetDp = 40,
        )
        assertEquals(118, info.wideSidePaddingDp)
        assertEquals(876 - 2 * 118, info.contentWidthDp)
    }

    @Test
    fun `negative side padding offset widens Home without going past the screen edge`() {
        val wider = computeWideLayout(
            widthDp = 876,
            heightDp = 1400,
            smallestWidthDp = 876,
            allowHomeRotation = true,
            twoColumnLayout = true,
            sidePaddingOffsetDp = -40,
        )
        assertEquals(38, wider.wideSidePaddingDp)
        assertEquals(800, wider.contentWidthDp)

        val edgeToEdge = computeWideLayout(
            widthDp = 876,
            heightDp = 1400,
            smallestWidthDp = 876,
            allowHomeRotation = true,
            twoColumnLayout = true,
            sidePaddingOffsetDp = -500,
        )
        assertEquals(0, edgeToEdge.wideSidePaddingDp)
        assertEquals(876, edgeToEdge.contentWidthDp)
    }

    @Test
    fun `side padding offset is ignored on phones`() {
        val info = computeWideLayout(
            widthDp = 395,
            heightDp = 880,
            smallestWidthDp = 395,
            allowHomeRotation = false,
            twoColumnLayout = false,
            sidePaddingOffsetDp = 80,
        )
        assertEquals(0, info.wideSidePaddingDp)
        assertEquals(395, info.contentWidthDp)
    }

    @Test
    fun `open two-column pref on a narrow portrait phone falls back to single column`() {
        val info = computeWideLayout(395, 880, 395, allowHomeRotation = true, twoColumnLayout = true)
        assertFalse(info.twoColumnActive)
        assertEquals(395, info.contentWidthDp)
        assertEquals(1f, info.iconScale)
    }

    @Test
    fun `short tablet landscape sets compact height`() {
        val landscape = computeWideLayout(1280, 600, 800, allowHomeRotation = true, twoColumnLayout = true)
        assertTrue(landscape.isLargeScreen)
        assertTrue(landscape.compactHeight)
        val portrait = computeWideLayout(800, 1280, 800, allowHomeRotation = true, twoColumnLayout = true)
        assertFalse(portrait.compactHeight)
    }

    @Test
    fun `unset wide prefs follow foldable large-screen state`() {
        assertFalse(resolveAllowHomeRotation(null, 395))
        assertTrue(resolveAllowHomeRotation(null, 800))
        assertFalse(resolveAllowHomeRotation(false, 800))
        assertFalse(resolveTwoColumnLayout(null, 395))
        assertTrue(resolveTwoColumnLayout(null, 800))
        assertTrue(resolveTwoColumnLayout(true, 395))
    }

    @Test
    fun `android 16 ignores rotation locks only on large displays`() {
        assertFalse(rotationLockIsEnforced(800, sdkInt = 36))
        assertTrue(rotationLockIsEnforced(395, sdkInt = 36))
        assertTrue(rotationLockIsEnforced(800, sdkInt = 35))
    }
}
