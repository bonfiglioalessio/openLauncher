package io.github.bonfiglioalessio.openlauncher.util

import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import java.net.URLEncoder
import java.util.Locale

const val PROJECT_REPO_URL = "https://github.com/bonfiglioalessio/openLauncher"
const val PROJECT_DISCUSSIONS_URL = "$PROJECT_REPO_URL/discussions"
const val PROJECT_PAGES_URL = "https://bonfiglioalessio.github.io/openLauncher"
const val PROJECT_PRIVACY_POLICY_URL = "$PROJECT_PAGES_URL/privacy-policy.html"
const val PROJECT_SUPPORT_URL = "$PROJECT_PAGES_URL/support.html"

/**
 * Device and launcher details for a bug report. The text stays in English on purpose: it fills the
 * English GitHub issue template for the maintainer, not UI copy. Nothing leaves the device until
 * the user submits the issue in their browser.
 */
data class IssueEnvironment(
    val appVersion: String,
    val device: String,
    val androidVersion: String,
    val language: String,
    val settings: List<String>,
)

/** "Samsung SM-S936B", without repeating the brand when the model already starts with it ("Pixel 9" stays). */
fun issueDeviceName(manufacturer: String, model: String): String {
    val brand = manufacturer.trim()
    val name = model.trim()
    if (brand.isEmpty()) return name.ifEmpty { "Unknown" }
    if (name.startsWith(brand, ignoreCase = true)) return name
    val titledBrand = brand.replaceFirstChar { it.titlecase(Locale.ROOT) }
    return if (name.isEmpty()) titledBrand else "$titledBrand $name"
}

fun issueAndroidVersion(release: String, sdkInt: Int): String = "Android $release (API $sdkInt)"

/** The settings that most often change how a bug shows up, as short English labels. */
fun issueReportedSettings(prefs: HomePrefs): List<String> = buildList {
    add(
        "Icon pack: " + when (val pack = prefs.iconPackPackage) {
            null -> "System default"
            BUILTIN_OUTLINE_ICON_PACK -> "Outline (built-in)"
            else -> pack
        }
    )
    if (prefs.dynamicColor) add("Dynamic color")
    if (prefs.glassControls) add("Glass controls")
    when (prefs.resolvedWallpaperBlurMode) {
        WallpaperBlurMode.OFF -> Unit
        WallpaperBlurMode.OVERLAYS -> add("Wallpaper blur: pages")
        WallpaperBlurMode.ALWAYS -> add("Wallpaper blur: everywhere")
    }
    if (prefs.showMediaWidget) add("Media widget")
    if (prefs.showAlphabetOnHome) add("Alphabet on Home")
    if (prefs.alphabetOnBothSides) add("Alphabet scroll on both sides")
    if (prefs.leftHandMode) add("Left-hand mode")
    when (BottomBarMode.fromId(prefs.bottomBarMode)) {
        BottomBarMode.SEARCH -> add("Search bar")
        BottomBarMode.GEMINI -> add("Ask Gemini bar")
        BottomBarMode.NONE -> Unit
    }
    if (prefs.showQuickChips) add("Quick chips")
    if (prefs.showQuickButton) add("Quick button")
    if (prefs.showHomeWidgets && prefs.homeWidgets.isNotEmpty()) add("Home widgets (${prefs.homeWidgets.size})")
    if (prefs.overlayWidgets.isNotEmpty()) add("Widgets overlay (${prefs.overlayWidgets.size})")
    if (prefs.showNotificationPreviews) {
        add(
            if (prefs.resolvedNotificationBadgeStyle == NotificationBadgeStyle.DOT) {
                "Notification badges (dot)"
            } else {
                "Notification badges"
            },
        )
    }
    val inline = buildList {
        if (prefs.inlineNotificationsFavorites) add("favorites")
        if (prefs.inlineNotificationsFolders) add("folders")
        if (prefs.inlineNotificationsAppList) add("app list")
    }
    if (inline.isNotEmpty()) add("Inline notifications (${inline.joinToString()})")
    if (prefs.doubleTapToLock) add("Double-tap to lock")
    if (!prefs.showClock) add("Clock hidden")
    if (!prefs.showFavoritesOnHome) add("Favorites hidden on Home")
    when (FolderOpenStyle.fromId(prefs.folderOpenStyle)) {
        FolderOpenStyle.FLOATING_SHEET -> add("Folder floating sheet")
        FolderOpenStyle.POPUP -> add("Folder popup window")
        FolderOpenStyle.FULL_PAGE -> add("Folder full page")
        FolderOpenStyle.BOTTOM_SHEET -> Unit
    }
    if (!prefs.searchWeb) add("Web search off")
    if (prefs.searchContacts) add("Contact search")
    if (prefs.searchFileFolders.isNotEmpty()) add("File search (${prefs.searchFileFolders.size} folders)")
    if (prefs.mindfulDelayEnabled) {
        add("Mindful delay (${prefs.mindfulDelaySeconds}s, ${prefs.mindfulDelayAppKeys.size} apps)")
    }
    val font = AppFontPreset.entries.firstOrNull { it.id == prefs.appFontPreset }
    if (font != null && font != AppFontPreset.DEFAULT) add("App font: ${font.fixedLabel ?: font.id}")
    if (!prefs.hideStatusBar) add("Status bar shown")
    if (!prefs.hideNavBar) add("Navigation bar shown")
}

/** The Environment lines of the bug report template, ready to paste into an issue. */
fun IssueEnvironment.toMarkdown(): String = buildString {
    appendLine("- **OpenLauncher version**: `v$appVersion`")
    appendLine("- **Device**: $device")
    appendLine("- **Android version**: $androidVersion")
    appendLine("- **App language**: $language")
    append("- **Settings enabled**: ${settings.joinToString().ifEmpty { "Defaults" }}")
}

/** The full bug report body, mirroring `.github/ISSUE_TEMPLATE/bug_report.md` with Environment filled in. */
fun IssueEnvironment.toBugReportBody(): String = """
    |## Description
    |<!-- What happened vs. what you expected. -->
    |
    |## Steps to Reproduce
    |1.
    |2.
    |3.
    |
    |## Environment
    |${toMarkdown()}
    |
    |## Additional Context
    |<!-- Screenshots, screen recordings, or crash logs if available. -->
    |""".trimMargin()

/** A GitHub new-issue URL with the bug label, title prefix and pre-filled body. */
fun IssueEnvironment.toBugReportUrl(): String =
    "$PROJECT_REPO_URL/issues/new?labels=bug&title=${encodeQuery("[Bug] ")}&body=${encodeQuery(toBugReportBody())}"

// URLEncoder writes spaces as '+'; %20 reads the same in every browser and in GitHub's form fields.
private fun encodeQuery(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
