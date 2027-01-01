package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.customWebSearchDisplayName

@Composable
internal fun SearchPage(ui: SettingsUi) {
    SearchWebRows(ui)
    SearchAssistantRows(ui)
    SearchContactsRow(ui)
    SearchFilesRow(ui)
    SearchDisplayModeRow(ui)
}

@Composable
private fun SearchWebRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.SEARCH_WEB,
        checked = prefs.searchWeb,
        onCheckedChange = { enabled -> ui.save { setSearchWeb(enabled) } },
    )
    // A gesture can search the web even while the Search row for it is off.
    if (prefs.searchWeb || QuickButtonAction.WebSearch in prefs.gestureActions) {
        SettingsAction(
            setting = Setting.WEB_SEARCH_ENGINE,
            subtitle = if (ui.webSearchEngine == WebSearchEngine.CUSTOM) {
                customWebSearchDisplayName(ui.customWebSearchUrl)
                    ?: stringResource(R.string.settings_custom_search_engine)
            } else {
                ui.webSearchEngine.label
            },
            onClick = { ui.open(SettingsSheet.SearchEngine) },
        )
    }
}

@Composable
private fun SearchAssistantRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.SEARCH_ASSISTANT,
        checked = prefs.searchAssistant,
        onCheckedChange = { enabled -> ui.save { setSearchAssistant(enabled) } },
    )
    if (prefs.searchAssistant) {
        SettingsAction(
            setting = Setting.ASSISTANT_SEARCH_ENGINE,
            subtitle = ui.assistantSearchEngine.label,
            onClick = { ui.open(SettingsSheet.AssistantSearchEngine) },
        )
    }
}

@Composable
private fun SearchContactsRow(ui: SettingsUi) {
    val enabled = ui.homePrefs.searchContacts
    val granted = ui.permissions.contacts
    SettingsToggle(
        setting = Setting.SEARCH_CONTACTS,
        subtitle = if (enabled && !granted) {
            stringResource(R.string.settings_search_contacts_needs_permission)
        } else {
            settingDescription(Setting.SEARCH_CONTACTS)
        },
        checked = enabled && granted,
        onCheckedChange = ui::setSearchContacts,
    )
}

@Composable
private fun SearchFilesRow(ui: SettingsUi) {
    val foldersCount = ui.homePrefs.searchFileFolders.size
    SettingsAction(
        setting = Setting.SEARCH_FILES,
        subtitle = if (foldersCount == 0) {
            settingDescription(Setting.SEARCH_FILES)
        } else {
            pluralStringResource(R.plurals.settings_search_files_folders_count, foldersCount, foldersCount)
        },
        onClick = { ui.open(SettingsSheet.SearchFiles) },
    )
}

@Composable
private fun SearchDisplayModeRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.SEARCH_DISPLAY_MODE,
        subtitle = favoritesDisplayModeLabel(ui.homePrefs.resolvedSearchDisplayMode),
        onClick = { ui.open(SettingsSheet.SearchDisplayMode) },
    )
}
