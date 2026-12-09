package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeWidgetModelTest {

    @Test
    fun `parseStoredHomeWidgets handles blank malformed duplicates and caps at MAX_HOME_WIDGETS`() {
        assertTrue(parseStoredHomeWidgets(null).isEmpty())
        assertTrue(parseStoredHomeWidgets("   ").isEmpty())

        val raw = listOf(
            "10|com.weather|0",
            "bad-token",
            "-3|com.negative|0",
            "0|com.zero|0",
            "10|com.weather.dup|0",
            "11||0",
            "12|com.calendar|10",
            "13|com.notes|0",
            "14|com.clock|0",
            "15|com.music|0",
            "16|com.fitness|0",
            "17|com.news|0",
            "18|com.stocks|0",
            "19|com.extra|0",
        ).joinToString("\n")

        val parsed = parseStoredHomeWidgets(raw)
        assertEquals(MAX_HOME_WIDGETS, parsed.size)
        assertEquals(
            listOf(
                StoredHomeWidget(10, "com.weather", 0L),
                StoredHomeWidget(12, "com.calendar", 10L),
                StoredHomeWidget(13, "com.notes", 0L),
                StoredHomeWidget(14, "com.clock", 0L),
                StoredHomeWidget(15, "com.music", 0L),
                StoredHomeWidget(16, "com.fitness", 0L),
                StoredHomeWidget(17, "com.news", 0L),
                StoredHomeWidget(18, "com.stocks", 0L),
            ),
            parsed,
        )
    }

    @Test
    fun `serializeStoredHomeWidgets round-trips with parseStoredHomeWidgets`() {
        val widgets = listOf(
            StoredHomeWidget(4, "com.google.android.deskclock", 0L),
            StoredHomeWidget(9, "com.work.calendar", 10L),
        )
        val raw = serializeStoredHomeWidgets(widgets)
        assertEquals(widgets, parseStoredHomeWidgets(raw))
    }

    @Test
    fun `WidgetCarouselHeight fromId resolves presets and defaults unknown to MEDIUM`() {
        assertEquals(WidgetCarouselHeight.COMPACT, WidgetCarouselHeight.fromId("compact"))
        assertEquals(WidgetCarouselHeight.MEDIUM, WidgetCarouselHeight.fromId("medium"))
        assertEquals(WidgetCarouselHeight.LARGE, WidgetCarouselHeight.fromId("large"))
        assertEquals(WidgetCarouselHeight.MEDIUM, WidgetCarouselHeight.fromId(null))
        assertEquals(WidgetCarouselHeight.MEDIUM, WidgetCarouselHeight.fromId("unknown"))
        assertEquals(128, WidgetCarouselHeight.COMPACT.heightDp)
        assertEquals(184, WidgetCarouselHeight.MEDIUM.heightDp)
        assertEquals(252, WidgetCarouselHeight.LARGE.heightDp)
    }

    @Test
    fun `reconcileStoredWidgets keeps paused work widgets hidden and prunes unbound personal or private`() {
        val personalValid = StoredHomeWidget(1, "com.clock", 0L)
        val personalUninstalled = StoredHomeWidget(2, "com.gone", 0L)
        val workPaused = StoredHomeWidget(3, "com.work.cal", 10L)
        val privateWidget = StoredHomeWidget(4, "com.secret", 15L)

        val result = reconcileStoredWidgets(
            stored = listOf(personalValid, personalUninstalled, workPaused, privateWidget),
            pausedProfileSerials = setOf(10L),
            privateProfileSerials = setOf(15L),
            isBound = { id -> id == 1 }, // Work paused returns false/null temporarily from AppWidgetManager
        )

        assertEquals(listOf(personalValid, workPaused), result.keptStored)
        assertEquals(listOf(personalValid), result.activeWidgets)
        assertEquals(listOf(2, 4), result.prunedIds)
    }

    @Test
    fun `buildCarouselSlots preserves zero-widget fast path and places Glance first when content exists`() {
        assertTrue(buildCarouselSlots(hasGlanceContent = true, activeWidgetIds = emptyList()).isEmpty())
        assertTrue(buildCarouselSlots(hasGlanceContent = false, activeWidgetIds = emptyList()).isEmpty())

        assertEquals(
            listOf(CarouselSlot.Glance, CarouselSlot.Widget(10), CarouselSlot.Widget(20)),
            buildCarouselSlots(hasGlanceContent = true, activeWidgetIds = listOf(10, 20)),
        )
        assertEquals(
            listOf(CarouselSlot.Widget(10), CarouselSlot.Widget(20)),
            buildCarouselSlots(hasGlanceContent = false, activeWidgetIds = listOf(10, 20)),
        )
    }
}
