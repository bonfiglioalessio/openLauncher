package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickChipTest {

    @Test
    fun `parseQuickChips returns defaults on null and empty list on empty string`() {
        assertEquals(DEFAULT_QUICK_CHIPS, parseQuickChips(null))
        assertTrue(parseQuickChips("").isEmpty())
    }

    @Test
    fun `serialize and parse round-trips mixed actions and apps while deduplicating and dropping malformed`() {
        val chips = listOf(
            QuickChip.Action(QuickChipAction.ALL_APPS),
            QuickChip.App("com.whatsapp|0"),
            QuickChip.Action(QuickChipAction.TIMELINE),
            QuickChip.App("com.slack|10"),
        )
        val raw = serializeQuickChips(chips)
        assertEquals(chips, parseQuickChips(raw))

        val noisy = "action:all_apps\naction:unknown_action\napp:invalid_no_pipe\napp:com.whatsapp|0\naction:all_apps\ngarbage"
        assertEquals(
            listOf(
                QuickChip.Action(QuickChipAction.ALL_APPS),
                QuickChip.App("com.whatsapp|0"),
            ),
            parseQuickChips(noisy),
        )
    }
}
