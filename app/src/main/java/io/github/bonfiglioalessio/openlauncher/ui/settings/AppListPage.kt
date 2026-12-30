package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import kotlin.math.roundToInt

@Composable
internal fun AppListPage(ui: SettingsUi) {
    HiddenAppsRow(ui)
    CustomizedAppsRow(ui)
    DrawerDisplayModeRow(ui)
    DrawerFoldersRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.ALPHABET)
    LeftHandModeRow(ui)
    AlphabetSidesRows(ui)
    ShowAlphabetOnHomeRow(ui)
    AlphabetPositionRow(ui)
    AlphabetEdgeSizeRow(ui)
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
private fun CustomizedAppsRow(ui: SettingsUi) {
    val count = ui.customizedApps.size
    SettingsAction(
        setting = Setting.CUSTOMIZED_APPS,
        subtitle = if (count == 0) {
            stringResource(R.string.settings_customized_apps_none)
        } else {
            pluralStringResource(R.plurals.settings_customized_apps_count, count, count)
        },
        onClick = { ui.open(SettingsSheet.CustomizedApps) },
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
private fun DrawerFoldersRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.DRAWER_FOLDERS,
        subtitle = drawerFoldersModeLabel(ui.homePrefs.resolvedDrawerFoldersMode),
        onClick = { ui.open(SettingsSheet.DrawerFoldersMode) },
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
