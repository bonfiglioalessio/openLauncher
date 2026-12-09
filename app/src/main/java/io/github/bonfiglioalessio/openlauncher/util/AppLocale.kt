package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/**
 * Locale de la app distinta de la del sistema.
 *
 * Se guarda en SharedPreferences (no en DataStore) porque [wrap] debe leerla de
 * forma síncrona en attachBaseContext, antes de inflar recursos. El valor
 * "system" significa seguir el idioma del dispositivo.
 */
object AppLocale {
    const val SYSTEM = "system"

    private const val PREFS_NAME = "openlauncher_locale"
    private const val KEY_TAG = "language_tag"

    fun selectedTag(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TAG, SYSTEM)
            ?.takeIf { it.isNotBlank() }
            ?: SYSTEM

    /**
     * Idiomas con recursos propios (`values-<tag>`). Al crear un
     * `values-<idioma>` nuevo aparece solo en Ajustes, sin listas en código.
     */
    fun availableTags(context: Context): List<String> =
        context.assets.locales
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy { languageName(it) }

    /** Nombre del idioma en su propio idioma: English, Italiano, Español, Deutsch. */
    fun languageName(tag: String): String {
        val locale = Locale.forLanguageTag(tag)
        val name = locale.getDisplayLanguage(locale).ifBlank { tag }
        return name.replaceFirstChar { it.titlecase(locale) }
    }

    fun select(context: Context, tag: String) {
        val normalized = if (tag == SYSTEM) SYSTEM else Locale.forLanguageTag(tag).toLanguageTag()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TAG, normalized)
            .apply()
        applyDefault(normalized)
    }

    /**
     * Devuelve un Context con la configuración del idioma elegido. Sin idioma
     * propio restaura el locale del sistema, que puede haber quedado pisado por
     * [applyDefault] en una selección anterior.
     */
    fun wrap(base: Context): Context {
        val tag = selectedTag(base)
        if (tag == SYSTEM) {
            Locale.setDefault(systemLocale())
            return base
        }
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        return base.createConfigurationContext(configuration)
    }

    private fun applyDefault(tag: String) {
        Locale.setDefault(if (tag == SYSTEM) systemLocale() else Locale.forLanguageTag(tag))
    }

    private fun systemLocale(): Locale = Resources.getSystem().configuration.locales[0]
}
