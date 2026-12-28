package io.github.bonfiglioalessio.openlauncher.util

import android.net.Uri
import androidx.compose.runtime.Immutable
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo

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
    val homeUrl: String,
) {
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com/"),
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s", "https://www.google.com/"),
    STARTPAGE("startpage", "Startpage", "https://www.startpage.com/sp/search?query=%s", "https://www.startpage.com/"),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=%s", "https://search.brave.com/"),
    KAGI("kagi", "Kagi", "https://kagi.com/search?q=%s", "https://kagi.com/");

    fun buildSearchUrl(query: String): String =
        searchUrlTemplate.format(Uri.encode(query.trim()))

    companion object {
        fun fromId(id: String?): WebSearchEngine =
            entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

enum class AssistantSearchEngine(
    val id: String,
    val label: String,
    val searchUrlTemplate: String,
    val homeUrl: String,
    val sharePackage: String? = null,
    val appPackages: List<String> = emptyList(),
) {
    GEMINI(
        id = "gemini",
        label = "Gemini",
        searchUrlTemplate = "https://www.google.com/search?udm=50&q=%s",
        homeUrl = "https://gemini.google.com/",
        sharePackage = "com.google.android.apps.bard",
        appPackages = listOf("com.google.android.apps.bard"),
    ),
    CHATGPT(
        id = "chatgpt",
        label = "ChatGPT",
        searchUrlTemplate = "https://chatgpt.com/?q=%s",
        homeUrl = "https://chatgpt.com/",
        appPackages = listOf("com.openai.chatgpt"),
    ),
    PERPLEXITY(
        id = "perplexity",
        label = "Perplexity",
        searchUrlTemplate = "https://www.perplexity.ai/search?q=%s",
        homeUrl = "https://www.perplexity.ai/",
        appPackages = listOf("ai.perplexity.app.android"),
    ),
    CLAUDE(
        id = "claude",
        label = "Claude",
        searchUrlTemplate = "https://claude.ai/new?q=%s",
        homeUrl = "https://claude.ai/",
        appPackages = listOf("com.anthropic.claude"),
    ),
    DUCK_AI("duck_ai", "Duck.ai", "https://duckduckgo.com/?ia=chat&prompt=1&q=%s", "https://duck.ai/"),
    MISTRAL(
        id = "mistral",
        label = "Mistral",
        searchUrlTemplate = "https://chat.mistral.ai/chat?q=%s",
        homeUrl = "https://chat.mistral.ai/",
        appPackages = listOf("ai.mistral.chat"),
    );

    fun buildSearchUrl(query: String): String =
        searchUrlTemplate.format(Uri.encode(query.trim()))

    fun resolveInstalledApp(apps: List<AppInfo>): AppInfo? {
        if (appPackages.isEmpty()) return null
        val candidates = apps.filterNot { it.isPrivateSpace }
        return appPackages.firstNotNullOfOrNull { pkg ->
            candidates.firstOrNull { it.packageName == pkg && it.userSerialNumber == 0L }
                ?: candidates.firstOrNull { it.packageName == pkg }
        }
    }

    companion object {
        fun fromId(id: String?): AssistantSearchEngine =
            entries.firstOrNull { it.id == id } ?: GEMINI

        fun fromPackage(packageName: String): AssistantSearchEngine? =
            entries.firstOrNull { packageName in it.appPackages }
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

/** Vertical row padding for favorite items (apps, folders, shortcuts) on Home. */
enum class FavoritesSpacing(val id: String, val verticalPaddingDp: Int) {
    COMPACT("compact", 6),
    DEFAULT("default", 10),
    RELAXED("relaxed", 16);

    companion object {
        fun fromId(id: String?): FavoritesSpacing =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
