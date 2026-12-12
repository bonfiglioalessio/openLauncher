package io.github.bonfiglioalessio.openlauncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class InlineNotificationsTest {

    @Test
    fun `inlineBadgeCount keeps the count-only badge and falls back to readable notifications`() {
        assertEquals(5, inlineBadgeCount(badgeCount = 5, expandableCount = 2))
        assertEquals(2, inlineBadgeCount(badgeCount = 0, expandableCount = 2))
        assertEquals(0, inlineBadgeCount(badgeCount = 0, expandableCount = 0))
    }
}
