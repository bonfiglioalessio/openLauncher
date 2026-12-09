package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import io.github.bonfiglioalessio.openlauncher.R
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

    private const val DEFAULT_LANGUAGE = "en"
    private const val PREFS_NAME = "openlauncher_locale"
    private const val KEY_TAG = "language_tag"

    @Volatile
    private var cachedTags: List<String>? = null

    fun selectedTag(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TAG, SYSTEM)
            ?.takeIf { it.isNotBlank() }
            ?: SYSTEM

    /**
     * Idiomas con traducción propia. `AssetManager.getLocales()` incluye
     * también los idiomas de las dependencias (AndroidX, Material), así que se
     * comprueba si el vocabulario del parser está realmente traducido. Crear un
     * `values-<tag>` nuevo basta para que aparezca en Ajustes.
     */
    fun availableTags(context: Context): List<String> {
        cachedTags?.let { return it }
        val resources = context.resources
        val defaultWords = scheduleWords(context, Locale.ROOT)
        val supported = resources.assets.locales
            .asSequence()
            .filter { it.isNotBlank() }
            .filter { tag ->
                val locale = Locale.forLanguageTag(tag)
                locale.language == DEFAULT_LANGUAGE ||
                    scheduleWords(context, locale) != defaultWords
            }
            .sortedBy { it.length }
            .distinctBy { Locale.forLanguageTag(it).language.ifBlank { it } }
            .toMutableList()
        if (supported.none { Locale.forLanguageTag(it).language == DEFAULT_LANGUAGE }) {
            supported.add(0, DEFAULT_LANGUAGE)
        }
        val tags = supported.sortedBy { languageName(it) }
        cachedTags = tags
        return tags
    }

    private fun scheduleWords(context: Context, locale: Locale): List<String> {
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        return context.createConfigurationContext(configuration)
            .resources
            .getStringArray(R.array.schedule_relative_prefixes)
            .toList()
    }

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
