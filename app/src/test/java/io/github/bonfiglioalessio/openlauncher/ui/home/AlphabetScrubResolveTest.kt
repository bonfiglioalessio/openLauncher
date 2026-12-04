package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.model.buildAppIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AlphabetScrubResolveTest {

    private val userHandle = Process.myUserHandle()

    private fun app(label: String, isWork: Boolean = false) = AppInfo(
        appLabel = label,
        packageName = "pkg.${label.lowercase()}",
        activityClassName = "pkg.${label.lowercase()}.Main",
        userHandle = userHandle,
        userSerialNumber = if (isWork) 10L else 0L,
        isWorkProfile = isWork,
    )

    @Test
    fun `resolveDisplayedScrubEntry returns activeEntry when header is visible in body`() {
        val index = buildAppIndex(listOf(app("Mail"), app("Notes"), app("Spotify")).sorted())
        val nHeaderIdx = index.sectionRowIndices.getValue('N')

        val resolved = resolveDisplayedScrubEntry(
            activeEntry = RailEntry.Letter('N'),
            appIndex = index,
            visibleRows = listOf(
                VisibleRowInfo(index = nHeaderIdx - 1, offset = -120),
                VisibleRowInfo(index = nHeaderIdx, offset = 0),
                VisibleRowInfo(index = nHeaderIdx + 1, offset = 80),
            ),
            firstVisibleItemIndex = nHeaderIdx,
        )

        assertEquals(RailEntry.Letter('N'), resolved)
    }

    @Test
    fun `resolveDisplayedScrubEntry ignores negative-offset top-padding items and falls back to firstVisibleItemIndex`() {
        val index = buildAppIndex(listOf(app("Alpha"), app("Mail"), app("Outlook"), app("Spotify")).sorted())
        val oHeaderIdx = index.sectionRowIndices.getValue('O')
        val sHeaderIdx = index.sectionRowIndices.getValue('S')
        // Simulates fast scrub from O to M: visibleRows still starts with negative-offset O rows in topPad,
        // while firstVisibleItemIndex is anchored at S (or even if S header landed at offset < 0).
        val resolved = resolveDisplayedScrubEntry(
            activeEntry = RailEntry.Letter('M'),
            appIndex = index,
            visibleRows = listOf(
                VisibleRowInfo(index = oHeaderIdx, offset = -240),
                VisibleRowInfo(index = oHeaderIdx + 1, offset = -120),
                VisibleRowInfo(index = sHeaderIdx, offset = 0),
            ),
            firstVisibleItemIndex = sHeaderIdx,
        )

        assertEquals(RailEntry.Letter('S'), resolved)
    }

    @Test
    fun `resolveDisplayedScrubEntry returns Launcher when footer is visible at non-negative offset even if Y is firstVisibleItemIndex`() {
        val index = buildAppIndex(listOf(app("YouTube"), app("YT Music")).sorted())
        val yHeaderIdx = index.sectionRowIndices.getValue('Y')
        val footerIdx = index.launcherFooterRowIndex

        val resolved = resolveDisplayedScrubEntry(
            activeEntry = RailEntry.Launcher,
            appIndex = index,
            visibleRows = listOf(
                VisibleRowInfo(index = yHeaderIdx, offset = 0),
                VisibleRowInfo(index = yHeaderIdx + 1, offset = 80),
                VisibleRowInfo(index = yHeaderIdx + 2, offset = 160),
                VisibleRowInfo(index = footerIdx, offset = 240),
            ),
            firstVisibleItemIndex = yHeaderIdx,
        )

        assertEquals(RailEntry.Launcher, resolved)
    }

    @Test
    fun `resolveDisplayedScrubEntry returns null when activeEntry is null`() {
        val index = buildAppIndex(listOf(app("Alpha")))

        assertNull(
            resolveDisplayedScrubEntry(
                activeEntry = null,
                appIndex = index,
                visibleRows = listOf(VisibleRowInfo(index = 0, offset = 0)),
                firstVisibleItemIndex = 0,
            )
        )
    }

    @Test
    fun `computeRowEdgeAlpha fades smoothly at top and bottom boundaries and stays opaque in center`() {
        assertEquals(0f, computeRowEdgeAlpha(20f, 1000f, 44f, 104f, 14f, 56f), 0.001f)
        assertEquals(0.5f, computeRowEdgeAlpha(74f, 1000f, 44f, 104f, 14f, 56f), 0.001f)
        assertEquals(1f, computeRowEdgeAlpha(500f, 1000f, 44f, 104f, 14f, 56f), 0.001f)
        assertEquals(0.5f, computeRowEdgeAlpha(965f, 1000f, 44f, 104f, 14f, 56f), 0.001f)
        assertEquals(0f, computeRowEdgeAlpha(990f, 1000f, 44f, 104f, 14f, 56f), 0.001f)
    }

    @Test
    fun `resolveDisplayedScrubEntry returns Work when WorkHeader is visible at non-negative offset`() {
        val index = buildAppIndex(
            listOf(app("YouTube"), app("Work Mail", isWork = true)).sorted(),
        )
        val yHeaderIdx = index.sectionRowIndices.getValue('Y')
        val workHeaderIdx = index.workHeaderRowIndex!!

        val resolved = resolveDisplayedScrubEntry(
            activeEntry = RailEntry.Work,
            appIndex = index,
            visibleRows = listOf(
                VisibleRowInfo(index = yHeaderIdx, offset = 0),
                VisibleRowInfo(index = yHeaderIdx + 1, offset = 80),
                VisibleRowInfo(index = workHeaderIdx, offset = 160),
                VisibleRowInfo(index = workHeaderIdx + 1, offset = 240),
            ),
            firstVisibleItemIndex = yHeaderIdx,
        )

        assertEquals(RailEntry.Work, resolved)
    }

    @Test
    fun `resolveDisplayedScrubEntry falls back to Work when firstVisibleItemIndex is WorkHeader or WorkApp`() {
        val index = buildAppIndex(
            listOf(app("Alpha"), app("Slack", isWork = true)).sorted(),
        )
        val workHeaderIdx = index.workHeaderRowIndex!!

        assertEquals(
            RailEntry.Work,
            resolveDisplayedScrubEntry(
                activeEntry = RailEntry.Letter('A'),
                appIndex = index,
                visibleRows = listOf(VisibleRowInfo(index = workHeaderIdx, offset = 0)),
                firstVisibleItemIndex = workHeaderIdx,
            ),
        )
        assertEquals(
            RailEntry.Work,
            resolveDisplayedScrubEntry(
                activeEntry = RailEntry.Launcher,
                appIndex = index,
                visibleRows = listOf(VisibleRowInfo(index = workHeaderIdx + 1, offset = 0)),
                firstVisibleItemIndex = workHeaderIdx + 1,
            ),
        )
    }

    @Test
    fun `resolveDisplayedScrubEntry maps Private Space rows to Private rail entry`() {
        val privateBank = app("Bank").copy(userSerialNumber = 11L, isPrivateSpace = true)
        val index = buildAppIndex(
            listOf(app("Alpha"), privateBank).sorted(),
            PrivateSpaceState(isPresent = true, isLocked = false),
        )
        val privateHeaderIdx = index.privateHeaderRowIndex!!

        val resolvedHeader = resolveDisplayedScrubEntry(
            activeEntry = RailEntry.Private,
            appIndex = index,
            visibleRows = listOf(VisibleRowInfo(index = privateHeaderIdx, offset = 0)),
            firstVisibleItemIndex = privateHeaderIdx,
        )
        val resolvedApp = resolveDisplayedScrubEntry(
            activeEntry = RailEntry.Letter('A'),
            appIndex = index,
            visibleRows = listOf(VisibleRowInfo(index = privateHeaderIdx + 1, offset = 0)),
            firstVisibleItemIndex = privateHeaderIdx + 1,
        )

        assertEquals(RailEntry.Private, resolvedHeader)
        assertEquals(RailEntry.Private, resolvedApp)
    }
}
