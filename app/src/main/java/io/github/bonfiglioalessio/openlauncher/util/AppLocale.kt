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
     * (AndroidX, Material), so only languages whose `values-<tag>` file sets
     * `language_supported` to `true` are listed.
     */
    fun availableTags(context: Context): List<String> {
        cachedTags?.let { return it }
        val supported = context.resources.assets.locales
            .asSequence()
            .filter { it.isNotBlank() }
            .filter { tag -> isSupported(context, Locale.forLanguageTag(tag)) }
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

    private fun isSupported(context: Context, locale: Locale): Boolean {
        if (locale.language == DEFAULT_LANGUAGE) return true
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        return context.createConfigurationContext(configuration)
            .resources
            .getBoolean(R.bool.language_supported)
    }

    /**
     * Locale shown by the UI: the saved language, or the system one when the
     * app follows the device. Unlike [android.content.res.Configuration], it
     * does not change when the activity handles a `uiMode` update.
     */
    fun uiLocale(context: Context): Locale =
        localeForTag(selectedTag(context), systemLocale())

    /** Pure part of [uiLocale], so the resolution can be unit tested. */
    fun localeForTag(tag: String, systemLocale: Locale): Locale =
        if (tag == SYSTEM) systemLocale else Locale.forLanguageTag(tag)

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
        return base.createConfigurationContext(localeOverride(locale))
    }

    /**
     * Overrides the locale only. A copy of the full configuration would also pin values such as
     * `uiMode`, so a light/dark switch would not reach the UI until the next launch.
     */
    internal fun localeOverride(locale: Locale): Configuration = Configuration().apply { setLocale(locale) }

    /**
     * Resolves UI copy with the saved language. Use it for non-Activity
     * contexts, such as services and the application context, whose base
     * context is not wrapped with the saved locale.
     */
    fun localizedString(context: Context, resId: Int): String =
        wrap(context).getString(resId)

    private fun applyDefault(tag: String) {
        Locale.setDefault(if (tag == SYSTEM) systemLocale() else Locale.forLanguageTag(tag))
    }

    private fun systemLocale(): Locale = Resources.getSystem().configuration.locales[0]
}
