package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTopSpacerTest {

    @Test
    fun `default clock position preserves existing top spacer fractions`() {
        assertEquals(
            0.24f,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 50,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            0.19f,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 50,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = true,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            0.16f,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 50,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = true,
                hasTodoCard = true,
            ),
            0.0001f,
        )
        assertEquals(
            0.17f,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 50,
                hasCarouselWidgets = true,
                carouselHeight = WidgetCarouselHeight.COMPACT,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            0.13f,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 50,
                hasCarouselWidgets = true,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            0.09f,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 50,
                hasCarouselWidgets = true,
                carouselHeight = WidgetCarouselHeight.LARGE,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
    }

    @Test
    fun `clock position scales smoothly between min and max and clamps out of bounds`() {
        val min = computeHomeTopSpacerFraction(
            showClock = true,
            clockPositionPercent = 0,
            hasCarouselWidgets = false,
            carouselHeight = WidgetCarouselHeight.MEDIUM,
            hasUpcomingCard = false,
            hasTodoCard = false,
        )
        val mid = computeHomeTopSpacerFraction(
            showClock = true,
            clockPositionPercent = 50,
            hasCarouselWidgets = false,
            carouselHeight = WidgetCarouselHeight.MEDIUM,
            hasUpcomingCard = false,
            hasTodoCard = false,
        )
        val max = computeHomeTopSpacerFraction(
            showClock = true,
            clockPositionPercent = 100,
            hasCarouselWidgets = false,
            carouselHeight = WidgetCarouselHeight.MEDIUM,
            hasUpcomingCard = false,
            hasTodoCard = false,
        )
        assertEquals(0.04f, min, 0.0001f)
        assertEquals(0.24f, mid, 0.0001f)
        assertEquals(0.40f, max, 0.0001f)
        assertTrue(min < mid && mid < max)

        assertEquals(
            min,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = -20,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            max,
            computeHomeTopSpacerFraction(
                showClock = true,
                clockPositionPercent = 200,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
    }

    @Test
    fun `hiding clock yields compact apps-only, glance, and carousel fractions`() {
        assertEquals(
            0.14f,
            computeHomeTopSpacerFraction(
                showClock = false,
                clockPositionPercent = 100,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            0.10f,
            computeHomeTopSpacerFraction(
                showClock = false,
                clockPositionPercent = 0,
                hasCarouselWidgets = false,
                carouselHeight = WidgetCarouselHeight.MEDIUM,
                hasUpcomingCard = true,
                hasTodoCard = false,
            ),
            0.0001f,
        )
        assertEquals(
            0.06f,
            computeHomeTopSpacerFraction(
                showClock = false,
                clockPositionPercent = 100,
                hasCarouselWidgets = true,
                carouselHeight = WidgetCarouselHeight.LARGE,
                hasUpcomingCard = false,
                hasTodoCard = false,
            ),
            0.0001f,
        )
    }

    @Test
    fun `computeFavoritesStartIndex accounts for clock, chips below clock, glance or carousel, and chips above favorites`() {
        assertEquals(0, computeFavoritesStartIndex(showClock = false, hasCarouselWidgets = false, hasGlanceContent = false, hasChipsAboveFavorites = false))
        assertEquals(1, computeFavoritesStartIndex(showClock = false, hasCarouselWidgets = false, hasGlanceContent = false, hasChipsAboveFavorites = true))
        assertEquals(2, computeFavoritesStartIndex(showClock = true, hasCarouselWidgets = false, hasGlanceContent = false, hasChipsAboveFavorites = false))
        assertEquals(3, computeFavoritesStartIndex(showClock = true, hasCarouselWidgets = false, hasGlanceContent = false, hasChipsAboveFavorites = true))
        assertEquals(2, computeFavoritesStartIndex(showClock = false, hasCarouselWidgets = true, hasGlanceContent = false, hasChipsAboveFavorites = true))
        assertEquals(3, computeFavoritesStartIndex(showClock = true, hasCarouselWidgets = true, hasGlanceContent = true, hasChipsAboveFavorites = true))
        assertEquals(1, computeFavoritesStartIndex(showClock = false, hasCarouselWidgets = false, hasGlanceContent = false, hasChipsBelowClock = true))
        assertEquals(2, computeFavoritesStartIndex(showClock = true, hasCarouselWidgets = false, hasGlanceContent = false, hasChipsBelowClock = true))
        assertEquals(2, computeFavoritesStartIndex(showClock = false, hasCarouselWidgets = true, hasGlanceContent = false, hasChipsBelowClock = true))
        assertEquals(3, computeFavoritesStartIndex(showClock = true, hasCarouselWidgets = true, hasGlanceContent = false, hasChipsBelowClock = true))
        assertEquals(3, computeFavoritesStartIndex(showClock = true, hasCarouselWidgets = false, hasGlanceContent = true, hasChipsBelowClock = true))
    }

    @Test
    fun `compact height scales the top spacer down`() {
        val default = computeHomeTopSpacerFraction(
            showClock = true,
            clockPositionPercent = 50,
            hasCarouselWidgets = false,
            carouselHeight = WidgetCarouselHeight.MEDIUM,
            hasUpcomingCard = false,
            hasTodoCard = false,
        )
        val compact = computeHomeTopSpacerFraction(
            showClock = true,
            clockPositionPercent = 50,
            hasCarouselWidgets = false,
            carouselHeight = WidgetCarouselHeight.MEDIUM,
            hasUpcomingCard = false,
            hasTodoCard = false,
            compactHeight = true,
        )
        assertEquals(0.18f, compact, 0.0001f)
        assertTrue(compact < default)
    }
}
