package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.ui.home.resolveAllowHomeRotation
import io.github.bonfiglioalessio.openlauncher.ui.home.resolveTwoColumnLayout
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import kotlin.math.roundToInt

@Composable
internal fun NavigationAndSearchPage(ui: SettingsUi) {
    SectionHeader(SettingsSection.SEARCH)
    BottomBarRow(ui)
    AssistantAppRow(ui)
    SearchWebRows(ui)
    SearchAssistantRows(ui)
    SearchContactsRow(ui)
    SearchFilesRow(ui)
    SearchDisplayModeRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.GESTURES)
    HomeSwipeDirection.entries.forEach { direction -> SwipeRow(ui, direction) }
    QuickButtonRow(ui)
    DoubleTapLockRows(ui)

    SectionDivider()
    SectionHeader(SettingsSection.DRAWER)
    HiddenAppsRow(ui)
    DrawerDisplayModeRow(ui)
    LeftHandModeRow(ui)
    AlphabetSidesRows(ui)
    ShowAlphabetOnHomeRow(ui)
    AlphabetPositionRow(ui)
    AlphabetEdgeSizeRow(ui)

    // Rotation can be locked on phones too, where it is the only row and goes without a header.
    val wide = isAvailable(Setting.TWO_COLUMN)
    if (wide || isAvailable(Setting.ALLOW_ROTATION)) SectionDivider()
    if (wide) SectionHeader(SettingsSection.WIDE)
    AllowRotationRow(ui)
    TwoColumnRow(ui)
    HomeSidePaddingRow(ui)
}

@Composable
private fun BottomBarRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.BOTTOM_BAR,
        subtitle = when (ui.bottomBarMode) {
            BottomBarMode.NONE -> stringResource(R.string.bottom_bar_off)
            BottomBarMode.SEARCH -> stringResource(R.string.bottom_bar_search)
            BottomBarMode.GEMINI -> stringResource(R.string.bottom_bar_gemini)
        },
        onClick = { ui.open(SettingsSheet.BottomBar) },
    )
}

/** Shown while something opens the assistant: the bottom bar, or a gesture bound to it. */
@Composable
private fun AssistantAppRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val assistantIsReachable = ui.bottomBarMode != BottomBarMode.NONE ||
        QuickButtonAction.Assistant in prefs.gestureActions
    if (assistantIsReachable) {
        SettingsAction(
            setting = Setting.ASSISTANT_APP,
            subtitle = prefs.assistantAppKey?.let(ui::appLabel) ?: ui.assistantSearchEngine.label,
            onClick = { ui.open(SettingsSheet.AssistantApp) },
        )
    }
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
            subtitle = ui.webSearchEngine.label,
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

@Composable
private fun SwipeRow(ui: SettingsUi, direction: HomeSwipeDirection) {
    SettingsAction(
        setting = direction.setting,
        subtitle = formatQuickButtonActionLabel(ui.homePrefs.resolvedSwipe(direction), ui.appList),
        onClick = { ui.open(SettingsSheet.Swipe(direction)) },
    )
}

@Composable
private fun QuickButtonRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val tap = prefs.resolvedQuickButtonTap
    val swipeUp = prefs.resolvedQuickButtonSwipeUp
    val longPress = prefs.resolvedQuickButtonLongPress
    val tapLabel = formatQuickButtonActionLabel(tap, ui.appList)
    val swipeUpLabel = formatQuickButtonActionLabel(swipeUp, ui.appList)
    val longPressLabel = formatQuickButtonActionLabel(longPress, ui.appList)
    val parts = buildList {
        if (tap != QuickButtonAction.None) add(tapLabel)
        if (swipeUp != QuickButtonAction.None) add("↑ $swipeUpLabel")
        // Long press edits the button unless it was given another action: nothing to report.
        if (longPress != QuickButtonAction.None && longPress != QuickButtonAction.EditQuickButton) {
            add(longPressLabel)
        }
    }
    SettingsAction(
        setting = Setting.QUICK_BUTTON,
        subtitle = if (!prefs.showQuickButton || parts.isEmpty()) {
            stringResource(R.string.settings_off)
        } else {
            parts.joinToString(" · ")
        },
        onClick = { ui.open(SettingsSheet.EditQuickButton) },
    )
}

@Composable
private fun DoubleTapLockRows(ui: SettingsUi) {
    if (isAvailable(Setting.DOUBLE_TAP_LOCK)) {
        SettingsToggle(
            setting = Setting.DOUBLE_TAP_LOCK,
            checked = ui.homePrefs.doubleTapToLock,
            onCheckedChange = ui::setDoubleTapToLock,
        )
        if (ui.accessibilityMissing) {
            SettingsAction(
                setting = Setting.ENABLE_ACCESSIBILITY,
                onClick = { ui.open(SettingsSheet.AccessibilityDisclosure) },
            )
        }
    }
}

@Composable
private fun HiddenAppsRow(ui: SettingsUi) {
    val count = ui.hiddenApps.size
    SettingsAction(
        setting = Setting.HIDDEN_APPS,
        subtitle = if (count == 0) {
            stringResource(R.string.settings_hidden_apps_none)
        } else {
            pluralStringResource(R.plurals.settings_hidden_apps_count, count, count)
        },
        onClick = { ui.open(SettingsSheet.HiddenApps) },
    )
}

@Composable
private fun DrawerDisplayModeRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.DRAWER_DISPLAY_MODE,
        subtitle = favoritesDisplayModeLabel(ui.homePrefs.resolvedDrawerDisplayMode),
        onClick = { ui.open(SettingsSheet.DrawerDisplayMode) },
    )
}

@Composable
private fun LeftHandModeRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.LEFT_HAND_MODE,
        checked = ui.homePrefs.leftHandMode,
        onCheckedChange = { enabled -> ui.save { setLeftHandMode(enabled) } },
    )
}

@Composable
private fun AlphabetSidesRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.ALPHABET_BOTH_SIDES,
        checked = prefs.alphabetOnBothSides,
        onCheckedChange = { enabled -> ui.save { setAlphabetOnBothSides(enabled) } },
    )
    if (prefs.alphabetOnBothSides) {
        SettingsToggle(
            setting = Setting.ALPHABET_RIGHT_ONLY,
            checked = prefs.alphabetRightSideOnly,
            onCheckedChange = { enabled -> ui.save { setAlphabetRightSideOnly(enabled) } },
        )
    }
}

@Composable
private fun ShowAlphabetOnHomeRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.SHOW_ALPHABET_HOME,
        checked = ui.homePrefs.showAlphabetOnHome,
        onCheckedChange = { enabled -> ui.save { setShowAlphabetOnHome(enabled) } },
    )
}

@Composable
private fun AlphabetPositionRow(ui: SettingsUi) {
    val saved = ui.homePrefs.alphabetRailPositionPercent
    var slider by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    SettingsSliderRow(
        setting = Setting.ALPHABET_POSITION,
        valueLabel = "${slider.roundToInt()}%",
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = {
            val percent = slider.roundToInt()
            ui.save { setAlphabetRailPositionPercent(percent) }
        },
        valueRange = 0f..100f,
        steps = 19,
    )
}

@Composable
private fun AlphabetEdgeSizeRow(ui: SettingsUi) {
    val saved = ui.homePrefs.alphabetEdgeSizeDp
    var slider by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    SettingsSliderRow(
        setting = Setting.ALPHABET_EDGE_SIZE,
        valueLabel = "${slider.roundToInt()} dp",
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = {
            val sizeDp = slider.roundToInt()
            ui.save { setAlphabetEdgeSizeDp(sizeDp) }
        },
        valueRange = 16f..64f,
        steps = 23,
    )
}

@Composable
private fun AllowRotationRow(ui: SettingsUi) {
    if (isAvailable(Setting.ALLOW_ROTATION)) {
        SettingsToggle(
            setting = Setting.ALLOW_ROTATION,
            checked = resolveAllowHomeRotation(
                ui.homePrefs.allowHomeRotation,
                LocalConfiguration.current.smallestScreenWidthDp,
            ),
            onCheckedChange = { enabled -> ui.save { setAllowHomeRotation(enabled) } },
        )
    }
}

@Composable
private fun TwoColumnRow(ui: SettingsUi) {
    if (isAvailable(Setting.TWO_COLUMN)) {
        SettingsToggle(
            setting = Setting.TWO_COLUMN,
            checked = resolveTwoColumnLayout(
                ui.homePrefs.twoColumnLayout,
                LocalConfiguration.current.smallestScreenWidthDp,
            ),
            onCheckedChange = { enabled -> ui.save { setTwoColumnLayout(enabled) } },
        )
    }
}

@Composable
private fun HomeSidePaddingRow(ui: SettingsUi) {
    if (isAvailable(Setting.HOME_SIDE_PADDING)) {
        val saved = ui.homePrefs.homeSidePaddingOffsetDp
        var slider by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
        val offsetDp = slider.roundToInt()
        SettingsSliderRow(
            setting = Setting.HOME_SIDE_PADDING,
            valueLabel = if (offsetDp > 0) "+$offsetDp dp" else "$offsetDp dp",
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = {
                val dp = slider.roundToInt()
                ui.save { setHomeSidePaddingOffset(dp) }
            },
            valueRange = PrefsRepository.HOME_SIDE_PADDING_OFFSET_MIN_DP.toFloat()..
                PrefsRepository.HOME_SIDE_PADDING_OFFSET_MAX_DP.toFloat(),
            steps = 29,
        )
    }
}
