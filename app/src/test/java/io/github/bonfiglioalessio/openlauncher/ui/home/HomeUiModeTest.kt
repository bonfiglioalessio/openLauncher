package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import org.junit.Assert.assertSame
import org.junit.Test

class HomeUiModeTest {

    @Test
    fun `a full-page folder returns to the A-Z list it was opened from, otherwise Home`() {
        val browse = HomeUiMode.AlphabetBrowse(targetSection = 'T')
        assertSame(browse, browse.folderPageReturnMode())
        assertSame(HomeUiMode.Home, HomeUiMode.Home.folderPageReturnMode())
        assertSame(
            HomeUiMode.Home,
            HomeUiMode.AlphabetScrubbing(RailEntry.Letter('M')).folderPageReturnMode(),
        )
        assertSame(HomeUiMode.Home, HomeUiMode.Search.folderPageReturnMode())
        assertSame(HomeUiMode.Home, HomeUiMode.RecentInstalls.folderPageReturnMode())
        assertSame(HomeUiMode.Home, HomeUiMode.Widgets.folderPageReturnMode())
    }
}
