package io.github.bonfiglioalessio.openlauncher.data.model

import io.github.bonfiglioalessio.openlauncher.data.widget.canStartAddOverlayWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayWidgetTest {

    @Test
    fun `round-trips StoredOverlayWidget serialization and preserves order and heights`() {
        val widgets = listOf(
            StoredOverlayWidget(10, "com.example.weather", 0L, WidgetOverlayHeight.COMPACT),
            StoredOverlayWidget(11, "com.example.calendar", 10L, WidgetOverlayHeight.EXTRA_LARGE),
            StoredOverlayWidget(12, "com.example.notes", 0L, WidgetOverlayHeight.LARGE),
        )
        val raw = serializeStoredOverlayWidgets(widgets)
        assertEquals(widgets, parseStoredOverlayWidgets(raw))
    }

    @Test
    fun `parseStoredOverlayWidgets handles legacy 3-part format, drops invalid, deduplicates, and caps`() {
        val raw = buildString {
            appendLine("5|com.example.legacy|0")
            appendLine("5|com.example.dup|0|large")
            appendLine("0|com.example.zero|0|medium")
            appendLine("-2|com.example.neg|0|medium")
            appendLine("7|   |0|medium")
            appendLine("8|com.example.neguser|-1|medium")
            appendLine("9|com.example.unknownheight|0|huge")
            for (i in 20..40) {
                appendLine("$i|com.example.w$i|0|medium")
            }
        }
        val parsed = parseStoredOverlayWidgets(raw)
        assertEquals(MAX_OVERLAY_WIDGETS, parsed.size)
        assertEquals(WidgetOverlayHeight.MEDIUM, parsed[0].height)
        assertEquals(WidgetOverlayHeight.MEDIUM, parsed[1].height)
        assertEquals(listOf(5, 9), parsed.take(2).map { it.appWidgetId })
    }

    @Test
    fun `defaultForMinHeightDp maps dp thresholds to overlay height presets`() {
        assertEquals(WidgetOverlayHeight.COMPACT, WidgetOverlayHeight.defaultForMinHeightDp(80))
        assertEquals(WidgetOverlayHeight.MEDIUM, WidgetOverlayHeight.defaultForMinHeightDp(180))
        assertEquals(WidgetOverlayHeight.MEDIUM, WidgetOverlayHeight.defaultForMinHeightDp(0))
        assertEquals(WidgetOverlayHeight.LARGE, WidgetOverlayHeight.defaultForMinHeightDp(220))
        assertEquals(WidgetOverlayHeight.EXTRA_LARGE, WidgetOverlayHeight.defaultForMinHeightDp(320))
    }

    @Test
    fun `canStartAddOverlayWidget enforces pending op and cap`() {
        assertTrue(canStartAddOverlayWidget(hasPendingOp = false, currentOverlayWidgetCount = 0))
        assertTrue(canStartAddOverlayWidget(hasPendingOp = false, currentOverlayWidgetCount = MAX_OVERLAY_WIDGETS - 1))
        assertFalse(canStartAddOverlayWidget(hasPendingOp = false, currentOverlayWidgetCount = MAX_OVERLAY_WIDGETS))
        assertFalse(canStartAddOverlayWidget(hasPendingOp = true, currentOverlayWidgetCount = 0))
    }

    @Test
    fun `QuickButtonAction Widgets and QuickChipAction WIDGETS round-trip cleanly`() {
        val rawAction = QuickButtonAction.Widgets.toStorageValue()
        assertEquals("widgets", rawAction)
        assertTrue(QuickButtonAction.isBuiltInId(rawAction))
        assertEquals(QuickButtonAction.Widgets, QuickButtonAction.fromStorageValue(rawAction, QuickButtonAction.None))
        assertTrue(QuickButtonAction.Widgets in QuickButtonAction.builtInActions)

        val chip = QuickChip.Action(QuickChipAction.WIDGETS)
        assertEquals(listOf(chip), parseQuickChips(serializeQuickChips(listOf(chip))))
    }
}
