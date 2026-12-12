package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TextSizeTest {

    @Test
    fun `area size starts from the app name size at the current scale`() {
        assertEquals(17, areaTextSpForScale(1f))
        assertEquals(20, areaTextSpForScale(1.2f))
        assertEquals(14, areaTextSpForScale(0.85f))
    }

    @Test
    fun `area size and scale stay in range`() {
        assertEquals(MIN_AREA_TEXT_SP, clampAreaTextSp(1))
        assertEquals(MAX_AREA_TEXT_SP, clampAreaTextSp(100))
        assertEquals(1f, textScaleForAreaSp(APP_LABEL_BASE_SP), 0.0001f)
        assertEquals(MAX_AREA_TEXT_SP / 17f, textScaleForAreaSp(500), 0.0001f)
    }

    @Test
    fun `app text scale percent is clamped`() {
        assertEquals(85, clampTextScalePercent(10))
        assertEquals(150, clampTextScalePercent(200))
        assertEquals(120, clampTextScalePercent(120))
    }
}
