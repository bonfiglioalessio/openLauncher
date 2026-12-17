package io.github.bonfiglioalessio.openlauncher.util

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class HorizontalSwipeDirection {
    LEFT,
    RIGHT,
}

@Immutable
sealed interface HomeSwipeAction {
    data object Default : HomeSwipeAction
    data object None : HomeSwipeAction
    data object AllApps : HomeSwipeAction
    data class LaunchApp(val appKey: String) : HomeSwipeAction

    fun toStorageValue(): String? = when (this) {
        Default -> null
        None -> NONE_ID
        AllApps -> ALL_APPS_ID
        is LaunchApp -> "$APP_PREFIX$appKey"
    }

    companion object {
        private const val NONE_ID = "none"
        private const val ALL_APPS_ID = "all_apps"
        private const val APP_PREFIX = "app:"

        fun fromStorageValue(raw: String?): HomeSwipeAction {
            val trimmed = raw?.trim().orEmpty()
            return when {
                trimmed.isEmpty() -> Default
                trimmed == NONE_ID -> None
                trimmed == ALL_APPS_ID -> AllApps
                trimmed.startsWith(APP_PREFIX) -> {
                    val key = trimmed.removePrefix(APP_PREFIX).trim()
                    if (key.isEmpty()) Default else LaunchApp(key)
                }
                else -> Default
            }
        }
    }
}

fun resolveHomeSwipeAction(
    direction: HorizontalSwipeDirection,
    configured: HomeSwipeAction,
    leftHandMode: Boolean,
): HomeSwipeAction {
    if (configured != HomeSwipeAction.Default) return configured
    val isDefaultAllAppsDirection =
        (leftHandMode && direction == HorizontalSwipeDirection.RIGHT) ||
            (!leftHandMode && direction == HorizontalSwipeDirection.LEFT)
    return if (isDefaultAllAppsDirection) HomeSwipeAction.AllApps else HomeSwipeAction.None
}

enum class BottomBarMode(val id: String) {
    NONE("none"),
    SEARCH("search"),
    GEMINI("gemini");

    companion object {
        fun fromId(id: String?): BottomBarMode =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class WebSearchEngine(
    val id: String,
    val label: String,
    val searchUrlTemplate: String,
) {
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s"),
    STARTPAGE("startpage", "Startpage", "https://www.startpage.com/sp/search?query=%s"),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=%s"),
    KAGI("kagi", "Kagi", "https://kagi.com/search?q=%s");

    fun buildSearchUrl(query: String): String =
        searchUrlTemplate.format(Uri.encode(query.trim()))

    companion object {
        fun fromId(id: String?): WebSearchEngine =
            entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

/** Theme for launcher-drawn surfaces (Settings, sheets, dialogs); Home follows the wallpaper. */
enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/** How favorite items (apps, folders, shortcuts) are displayed on Home. */
enum class FavoritesDisplayMode(val id: String) {
    DEFAULT("default"),
    ICONS_ONLY("icons_only"),
    NAMES_ONLY("names_only");

    val showIcon: Boolean get() = this != NAMES_ONLY
    val showLabel: Boolean get() = this != ICONS_ONLY

    companion object {
        fun fromId(id: String?): FavoritesDisplayMode =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
