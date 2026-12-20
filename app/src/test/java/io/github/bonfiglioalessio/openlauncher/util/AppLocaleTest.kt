package io.github.bonfiglioalessio.openlauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLocaleTest {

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
