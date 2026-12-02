package io.github.bonfiglioalessio.openlauncher.util

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.bonfiglioalessio.openlauncher.ui.theme.JosefinSans
import io.github.bonfiglioalessio.openlauncher.ui.theme.WorkSans
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ClockFontHelperTest {

    @Test
    fun `fromId resolves known presets and defaults unknown ids to josefin_bold`() {
        assertEquals(ClockFontPreset.JOSEFIN_BOLD, ClockFontPreset.fromId("josefin_bold"))
        assertEquals(ClockFontPreset.JOSEFIN_LIGHT, ClockFontPreset.fromId("josefin_light"))
        assertEquals(ClockFontPreset.WORK_SANS, ClockFontPreset.fromId("work_sans"))
        assertEquals(ClockFontPreset.SERIF, ClockFontPreset.fromId("serif"))
        assertEquals(ClockFontPreset.MONO, ClockFontPreset.fromId("mono"))
        assertEquals(ClockFontPreset.CUSTOM, ClockFontPreset.fromId("custom"))
        assertEquals(ClockFontPreset.JOSEFIN_BOLD, ClockFontPreset.fromId("missing"))
        assertEquals(ClockFontPreset.JOSEFIN_BOLD, ClockFontPreset.fromId(null))
    }

    @Test
    fun `resolveClockFontSpec maps built-in presets and falls back when custom font is absent`() {
        val context = RuntimeEnvironment.getApplication()
        customFontFile(context).delete()

        assertEquals(
            ClockFontSpec(JosefinSans, FontWeight.Bold),
            resolveClockFontSpec(context, ClockFontPreset.JOSEFIN_BOLD.id),
        )
        assertEquals(
            ClockFontSpec(JosefinSans, FontWeight.Light),
            resolveClockFontSpec(context, ClockFontPreset.JOSEFIN_LIGHT.id),
        )
        assertEquals(
            ClockFontSpec(WorkSans, FontWeight.Medium),
            resolveClockFontSpec(context, ClockFontPreset.WORK_SANS.id),
        )
        assertEquals(
            ClockFontSpec(FontFamily.Serif, FontWeight.Bold),
            resolveClockFontSpec(context, ClockFontPreset.SERIF.id),
        )
        assertEquals(
            ClockFontSpec(FontFamily.Monospace, FontWeight.Bold),
            resolveClockFontSpec(context, ClockFontPreset.MONO.id),
        )
        assertEquals(
            ClockFontSpec(JosefinSans, FontWeight.Bold),
            resolveClockFontSpec(context, ClockFontPreset.CUSTOM.id),
        )
    }

    @Test
    fun `ClockStyle fromId resolves all styles and falls back to OUTLINE`() {
        assertEquals(ClockStyle.CLASSIC, ClockStyle.fromId("classic"))
        assertEquals(ClockStyle.MINIMAL, ClockStyle.fromId("minimal"))
        assertEquals(ClockStyle.OUTLINE, ClockStyle.fromId("outline"))
        assertEquals(ClockStyle.STACKED, ClockStyle.fromId("stacked"))
        assertEquals(ClockStyle.OUTLINE, ClockStyle.fromId("unknown"))
        assertEquals(ClockStyle.OUTLINE, ClockStyle.fromId(null))
    }
}
