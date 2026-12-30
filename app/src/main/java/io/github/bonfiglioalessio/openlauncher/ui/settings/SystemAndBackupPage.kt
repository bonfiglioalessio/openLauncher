package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.util.openAppInfo
import io.github.bonfiglioalessio.openlauncher.util.openLockScreenSettings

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
    LockScreenRow()

    SectionDivider()
    SectionHeader(SettingsSection.PERMISSIONS)
    PermissionRows(ui)
}

@Composable
private fun LockScreenRow() {
    val context = LocalContext.current
    SettingsAction(
        setting = Setting.LOCK_SCREEN,
        onClick = { context.openLockScreenSettings() },
    )
}

/** The system grants the launcher can use, each with its state and the way to change it. */
@Composable
private fun PermissionRows(ui: SettingsUi) {
    val context = LocalContext.current
    PermissionRow(
        setting = Setting.PERMISSION_NOTIFICATIONS,
        granted = ui.permissions.notificationAccess,
        usedForRes = R.string.settings_permission_notifications_use,
        onClick = { MediaNotificationListener.openSettings(context) },
    )
    if (isAvailable(Setting.PERMISSION_ACCESSIBILITY)) {
        PermissionRow(
            setting = Setting.PERMISSION_ACCESSIBILITY,
            granted = ui.permissions.accessibility,
            usedForRes = R.string.settings_permission_accessibility_use,
            onClick = {
                // The service is only offered after the disclosure, as Play requires.
                if (ui.permissions.accessibility) {
                    ScreenLockAccessibilityService.openSettings(context)
                } else {
                    ui.open(SettingsSheet.AccessibilityDisclosure)
                }
            },
        )
    }
    PermissionRow(
        setting = Setting.PERMISSION_CONTACTS,
        granted = ui.permissions.contacts,
        usedForRes = R.string.settings_permission_contacts_use,
        onClick = { context.openAppInfo(context.packageName) },
    )
    PermissionRow(
        setting = Setting.PERMISSION_CALENDAR,
        granted = ui.permissions.calendar,
        usedForRes = R.string.settings_permission_calendar_use,
        onClick = { context.openAppInfo(context.packageName) },
    )
}

@Composable
private fun PermissionRow(
    setting: Setting,
    granted: Boolean,
    usedForRes: Int,
    onClick: () -> Unit,
) {
    val state = stringResource(
        if (granted) R.string.settings_permission_granted else R.string.settings_permission_not_granted,
    )
    SettingsAction(
        setting = setting,
        subtitle = "$state · ${stringResource(usedForRes)}",
        onClick = onClick,
    )
}
