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

    @Test
    fun `quick chips style enums parse known ids and fall back to defaults`() {
        assertEquals(QuickChipsPlacement.TOP, QuickChipsPlacement.fromId("top"))
        assertEquals(QuickChipsPlacement.BELOW_CLOCK, QuickChipsPlacement.fromId("below_clock"))
        assertEquals(QuickChipsPlacement.ABOVE_FAVORITES, QuickChipsPlacement.fromId("above_favorites"))
        assertEquals(QuickChipsPlacement.BOTTOM, QuickChipsPlacement.fromId("bottom"))
        assertEquals(QuickChipsPlacement.BOTTOM, QuickChipsPlacement.fromId(null))
        assertEquals(QuickChipsPlacement.BOTTOM, QuickChipsPlacement.fromId("unknown"))

        assertEquals(QuickChipsShape.SQUARE, QuickChipsShape.fromId("square"))
        assertEquals(QuickChipsShape.ROUNDED, QuickChipsShape.fromId("rounded"))
        assertEquals(QuickChipsShape.PILL, QuickChipsShape.fromId("pill"))
        assertEquals(QuickChipsShape.ROUNDED, QuickChipsShape.fromId(null))
        assertEquals(QuickChipsShape.ROUNDED, QuickChipsShape.fromId("unknown"))

        assertEquals(QuickChipsAlignment.START, QuickChipsAlignment.fromId("start"))
        assertEquals(QuickChipsAlignment.CENTER, QuickChipsAlignment.fromId("center"))
        assertEquals(QuickChipsAlignment.START, QuickChipsAlignment.fromId(null))
        assertEquals(QuickChipsAlignment.START, QuickChipsAlignment.fromId("unknown"))

        assertEquals(QuickChipsDisplayMode.DEFAULT, QuickChipsDisplayMode.fromId("default"))
        assertEquals(QuickChipsDisplayMode.ICONS_ONLY, QuickChipsDisplayMode.fromId("icons_only"))
        assertEquals(QuickChipsDisplayMode.TEXT_ONLY, QuickChipsDisplayMode.fromId("text_only"))
        assertEquals(QuickChipsDisplayMode.DEFAULT, QuickChipsDisplayMode.fromId(null))
        assertEquals(QuickChipsDisplayMode.DEFAULT, QuickChipsDisplayMode.fromId("unknown"))

        assertTrue(QuickChipsDisplayMode.DEFAULT.showIcon)
        assertTrue(QuickChipsDisplayMode.DEFAULT.showText)
        assertTrue(QuickChipsDisplayMode.ICONS_ONLY.showIcon)
        assertEquals(false, QuickChipsDisplayMode.ICONS_ONLY.showText)
        assertEquals(false, QuickChipsDisplayMode.TEXT_ONLY.showIcon)
        assertTrue(QuickChipsDisplayMode.TEXT_ONLY.showText)
    }
}
