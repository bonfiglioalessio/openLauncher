package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.runtime.Composable

@Composable
internal fun SystemAndBackupPage(ui: SettingsUi) {
    SectionHeader(SettingsSection.BACKUP)
    SettingsAction(
        setting = Setting.BACKUP_EXPORT,
        onClick = { ui.open(SettingsSheet.ExportBackup) },
    )
    SettingsAction(
        setting = Setting.BACKUP_IMPORT,
        onClick = ui::importBackup,
    )

    SectionDivider()
    SectionHeader(SettingsSection.SYSTEM)
    SettingsAction(
        setting = Setting.REFRESH_APPS,
        onClick = ui::refreshApps,
    )
    SettingsAction(
        setting = Setting.DEFAULT_LAUNCHER,
        onClick = ui::openDefaultLauncher,
    )
    SettingsAction(
        setting = Setting.LANGUAGE,
        subtitle = languageLabel(ui),
        onClick = { ui.open(SettingsSheet.Language) },
    )
}
