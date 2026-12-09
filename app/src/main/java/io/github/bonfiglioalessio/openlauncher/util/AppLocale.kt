package io.github.bonfiglioalessio.openlauncher.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import io.github.bonfiglioalessio.openlauncher.R
import java.util.Locale

/**
 * Stored in SharedPreferences (not DataStore) because [wrap] must read the
 * language synchronously in attachBaseContext, before inflating resources.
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
     * `AssetManager.getLocales()` also returns locales bundled by dependencies
     * (AndroidX, Material), so only languages with translated parser vocabulary
     * are listed.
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

    /** Restores the system locale, undoing a previous [applyDefault] call. */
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
