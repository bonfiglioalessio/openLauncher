package io.github.bonfiglioalessio.openlauncher.util

import android.content.res.Configuration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLocaleTest {

    @Test
    fun `saved language overrides the locale and nothing else`() {
        val override = AppLocale.localeOverride(Locale.ITALIAN)

        assertEquals(Locale.ITALIAN, override.locales[0])
        assertEquals(Configuration.UI_MODE_NIGHT_UNDEFINED, override.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        assertEquals(0f, override.fontScale)
        assertEquals(Configuration.DENSITY_DPI_UNDEFINED, override.densityDpi)
    }

    @Test
    fun `ui locale follows the saved language`() {
        assertEquals(
            Locale.forLanguageTag("es"),
            AppLocale.localeForTag("es", Locale.ITALIAN),
        )
        assertEquals(
            Locale.forLanguageTag("it"),
            AppLocale.localeForTag("it", Locale.ENGLISH),
        )
    }

    @Test
    fun `ui locale follows the system language when none is saved`() {
        assertEquals(
            Locale.ITALIAN,
            AppLocale.localeForTag(AppLocale.SYSTEM, Locale.ITALIAN),
        )
    }

    @Test
    fun `greek locale resolves tag and autonym`() {
        assertEquals(
            Locale.forLanguageTag("el"),
            AppLocale.localeForTag("el", Locale.ENGLISH),
        )
        assertEquals("Ελληνικά", AppLocale.languageName("el"))
    }
}
