package io.github.bonfiglioalessio.openlauncher.util

import android.net.Uri
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import java.util.Locale

enum class BottomBarMode(val id: String) {
    NONE("none"),
    SEARCH("search"),
    GEMINI("gemini");

    companion object {
        fun fromId(id: String?): BottomBarMode =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

const val WEB_SEARCH_QUERY_PLACEHOLDER = "%s"
const val CUSTOM_WEB_SEARCH_URL_MAX_LENGTH = 2048
private val CUSTOM_WEB_SEARCH_PLACEHOLDERS = listOf("%s", "{searchTerms}", "{query}")

enum class CustomWebSearchUrlError {
    BLANK,
    TOO_LONG,
    INVALID_SCHEME,
    MISSING_PLACEHOLDER,
    MIXED_PLACEHOLDERS,
    MULTIPLE_PLACEHOLDERS,
    MALFORMED,
}

/**
 * Validates a custom web search URL template: an `http://` or `https://` URL parsed with [Uri],
 * with a host and exactly one query placeholder (`%s`, `{searchTerms}`, or `{query}`). Leading
 * and trailing whitespace/newlines are trimmed before validation; blank values, whitespace or
 * control characters inside the template, mixed or repeated placeholders, missing hosts,
 * malformed URLs, non-http(s) schemes and templates over [CUSTOM_WEB_SEARCH_URL_MAX_LENGTH]
 * characters are rejected. [normalizeCustomWebSearchUrl] stores the trimmed template with brace
 * placeholders canonicalized to [WEB_SEARCH_QUERY_PLACEHOLDER]; building a URL uses a single
 * literal replacement so literal `%` characters never go through `String.format`.
 */
fun validateCustomWebSearchUrl(raw: String?): CustomWebSearchUrlError? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return CustomWebSearchUrlError.BLANK
    if (trimmed.length > CUSTOM_WEB_SEARCH_URL_MAX_LENGTH) return CustomWebSearchUrlError.TOO_LONG
    if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return CustomWebSearchUrlError.MALFORMED

    val counts = CUSTOM_WEB_SEARCH_PLACEHOLDERS.map { token -> countOccurrences(trimmed, token) }
    val totalPlaceholders = counts.sum()
    if (totalPlaceholders == 0) return CustomWebSearchUrlError.MISSING_PLACEHOLDER
    if (counts.count { it > 0 } > 1) return CustomWebSearchUrlError.MIXED_PLACEHOLDERS
    if (totalPlaceholders > 1) return CustomWebSearchUrlError.MULTIPLE_PLACEHOLDERS

    val token = CUSTOM_WEB_SEARCH_PLACEHOLDERS[counts.indexOfFirst { it > 0 }]
    val canonical = trimmed.replace(token, WEB_SEARCH_QUERY_PLACEHOLDER)
    if (canonical.length > CUSTOM_WEB_SEARCH_URL_MAX_LENGTH) return CustomWebSearchUrlError.TOO_LONG

    val sample = canonical.replace(WEB_SEARCH_QUERY_PLACEHOLDER, "test")
    val uri = try {
        Uri.parse(sample)
    } catch (_: Exception) {
        return CustomWebSearchUrlError.MALFORMED
    }
    val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return CustomWebSearchUrlError.MALFORMED
    if (scheme != "http" && scheme != "https") return CustomWebSearchUrlError.INVALID_SCHEME
    if (!uri.isHierarchical || uri.host.isNullOrBlank() || !hasValidAuthority(uri)) {
        return CustomWebSearchUrlError.MALFORMED
    }
    return null
}

private fun countOccurrences(text: String, token: String): Int {
    var count = 0
    var index = text.indexOf(token)
    while (index >= 0) {
        count++
        index = text.indexOf(token, index + token.length)
    }
    return count
}

private fun hasValidAuthority(uri: Uri): Boolean {
    val authority = uri.encodedAuthority ?: return false
    if (authority.isEmpty()) return false
    val hostPort = authority.substringAfterLast('@')
    if (hostPort.isEmpty()) return false
    if (hostPort.startsWith("[")) {
        val close = hostPort.indexOf(']')
        if (close <= 1) return false
        val rest = hostPort.substring(close + 1)
        return rest.isEmpty() || (rest.startsWith(":") && isValidPort(rest.substring(1)))
    }
    if (hostPort.any { it == '[' || it == ']' || it == '\\' }) return false
    val colon = hostPort.indexOf(':')
    if (colon >= 0) {
        if (colon == 0 || hostPort.indexOf(':', colon + 1) >= 0) return false
        if (!isValidPort(hostPort.substring(colon + 1))) return false
    }
    return true
}

private fun isValidPort(rawPort: String): Boolean {
    if (rawPort.isEmpty() || rawPort.any { it !in '0'..'9' }) return false
    val port = rawPort.toIntOrNull() ?: return false
    return port in 1..65535
}

/** Returns the trimmed, canonical (`%s`) template when valid, otherwise null. */
fun normalizeCustomWebSearchUrl(raw: String?): String? {
    if (raw == null || validateCustomWebSearchUrl(raw) != null) return null
    val trimmed = raw.trim()
    val token = CUSTOM_WEB_SEARCH_PLACEHOLDERS.firstOrNull { trimmed.contains(it) } ?: return null
    return trimmed.replace(token, WEB_SEARCH_QUERY_PLACEHOLDER)
}

/** A short label for UI: the custom template's host, non-default port and path, or null when unset/invalid. */
fun customWebSearchDisplayName(raw: String?): String? {
    val canonical = normalizeCustomWebSearchUrl(raw) ?: return null
    val uri = try {
        Uri.parse(canonical.replace(WEB_SEARCH_QUERY_PLACEHOLDER, ""))
    } catch (_: Exception) {
        return null
    }
    val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
    val bracketedHost = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host
    val scheme = uri.scheme?.lowercase(Locale.ROOT)
    val port = uri.port
    val isDefaultPort = (scheme == "http" && port == 80) || (scheme == "https" && port == 443)
    val authority = if (port >= 0 && !isDefaultPort) "$bracketedHost:$port" else bracketedHost
    val path = uri.path.orEmpty()
    return if (path.isNotBlank() && path != "/") authority + path else authority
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
    KAGI("kagi", "Kagi", "https://kagi.com/search?q=%s", "https://kagi.com/"),
    CUSTOM("custom", "Custom", "", "");

    fun resolveSearchUrlTemplate(customTemplate: String? = null): String =
        if (this == CUSTOM) {
            normalizeCustomWebSearchUrl(customTemplate) ?: DUCKDUCKGO.searchUrlTemplate
        } else {
            searchUrlTemplate
        }

    fun buildSearchUrl(query: String, customTemplate: String? = null): String =
        resolveSearchUrlTemplate(customTemplate)
            .replace(WEB_SEARCH_QUERY_PLACEHOLDER, Uri.encode(query.trim()))

    fun buildHomeUrl(customTemplate: String? = null): String =
        if (this == CUSTOM) {
            normalizeCustomWebSearchUrl(customTemplate)
                ?.replace(WEB_SEARCH_QUERY_PLACEHOLDER, "")
                ?: DUCKDUCKGO.homeUrl
        } else {
            homeUrl
        }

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

/** Style of the built-in media player card on Home. */
enum class MediaWidgetStyle(val id: String) {
    DEFAULT("default"),
    EXPANDED("expanded");

    companion object {
        fun fromId(id: String?): MediaWidgetStyle =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Height preset for the Expanded media player card on Home. */
enum class MediaWidgetHeight(val id: String) {
    COMPACT("compact"),
    MEDIUM("medium"),
    LARGE("large");

    companion object {
        fun fromId(id: String?): MediaWidgetHeight =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

/** How apps, folders, and shortcuts are displayed across Home favorites, App drawer, and Search. */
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
