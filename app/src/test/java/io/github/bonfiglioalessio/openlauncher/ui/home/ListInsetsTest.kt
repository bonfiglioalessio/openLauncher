package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ListInsetsTest {

    @Test
    fun `clampListSidePaddingDp clamps to supported range`() {
        assertEquals(MIN_LIST_SIDE_PADDING_DP, clampListSidePaddingDp(0))
        assertEquals(MIN_LIST_SIDE_PADDING_DP, clampListSidePaddingDp(-5))
        assertEquals(32, clampListSidePaddingDp(32))
        assertEquals(MAX_LIST_SIDE_PADDING_DP, clampListSidePaddingDp(99))
    }

    @Test
    fun `listInsets uses symmetric sidePaddingDp while preserving rail strip`() {
        assertEquals(24.dp to 24.dp, listInsets(leftHandMode = false, railVisible = false))
        assertEquals(40.dp to 40.dp, listInsets(leftHandMode = false, railVisible = false, sidePaddingDp = 40))
        assertEquals(12.dp to 44.dp, listInsets(leftHandMode = false, railVisible = true, sidePaddingDp = 12))
        assertEquals(52.dp to 52.dp, listInsets(leftHandMode = false, railVisible = true, sidePaddingDp = 52))
        assertEquals(44.dp to 24.dp, listInsets(leftHandMode = true, railVisible = true, sidePaddingDp = 24))
        assertEquals(44.dp to 16.dp, listInsets(leftHandMode = true, railVisible = true, sidePaddingDp = 16))
        assertEquals(56.dp to 56.dp, listInsets(leftHandMode = true, railVisible = true, sidePaddingDp = 56))
    }
}
