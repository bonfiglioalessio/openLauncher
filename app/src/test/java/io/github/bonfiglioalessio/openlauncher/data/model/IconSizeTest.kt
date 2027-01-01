package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class IconSizeTest {

    @Test
    fun `icon size stays in range`() {
        assertEquals(MIN_ICON_SIZE_DP, clampIconSizeDp(1))
        assertEquals(MAX_ICON_SIZE_DP, clampIconSizeDp(500))
        assertEquals(40, clampIconSizeDp(40))
    }

    @Test
    fun `the default size and both ends are on a slider step`() {
        assertEquals(0, (DEFAULT_ICON_SIZE_DP - MIN_ICON_SIZE_DP) % ICON_SIZE_STEP_DP)
        assertEquals(0, (MAX_ICON_SIZE_DP - MIN_ICON_SIZE_DP) % ICON_SIZE_STEP_DP)
    }
}
