package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.util.openNotificationSettings
import kotlin.math.roundToInt

@Composable
internal fun NotificationsPage(ui: SettingsUi) {
    SectionHeader(SettingsSection.NOTIFICATIONS)
    NotificationAccessRow(ui)
    NotificationBadgesRow(ui)
    NotificationBadgeStyleRow(ui)
    InlineNotificationsRow(ui)
    MutedHubAppsRow(ui)
    SystemNotificationsRow()

    SectionDivider()
    SectionHeader(SettingsSection.FOCUS)
    MindfulDelayRows(ui)
}

/** Shown only while a feature that reads notifications is on without notification access. */
@Composable
private fun NotificationAccessRow(ui: SettingsUi) {
    if (ui.notifAccessMissing) {
        val context = LocalContext.current
        SettingsAction(
            setting = Setting.NOTIFICATION_ACCESS,
            onClick = { MediaNotificationListener.openSettings(context) },
        )
    }
}

@Composable
private fun NotificationBadgesRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.NOTIFICATION_BADGES,
        checked = ui.homePrefs.showNotificationPreviews,
        onCheckedChange = { enabled -> ui.save { setShowNotificationPreviews(enabled) } },
    )
}

/** Shown while badges are drawn somewhere: on apps, inline, or on the Hub quick chip. */
@Composable
private fun NotificationBadgeStyleRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val hasAnyBadgeSurface = prefs.showNotificationPreviews ||
        prefs.anyInlineNotifications ||
        (prefs.showQuickChips && prefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) })
    if (hasAnyBadgeSurface) {
        SettingsAction(
            setting = Setting.NOTIFICATION_BADGE_STYLE,
            subtitle = notificationBadgeStyleLabel(prefs.resolvedNotificationBadgeStyle),
            onClick = { ui.open(SettingsSheet.NotificationBadgeStyle) },
        )
    }
}

@Composable
private fun InlineNotificationsRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsAction(
        setting = Setting.INLINE_NOTIFICATIONS,
        subtitle = formatInlineNotificationsSummary(
            favorites = prefs.inlineNotificationsFavorites,
            folders = prefs.inlineNotificationsFolders,
            appList = prefs.inlineNotificationsAppList,
            favoritesLabel = stringResource(R.string.settings_inline_notif_favorites),
            foldersLabel = stringResource(R.string.settings_inline_notif_folders),
            appListLabel = stringResource(R.string.settings_inline_notif_app_list),
            offLabel = stringResource(R.string.settings_off),
        ),
        onClick = { ui.open(SettingsSheet.InlineNotifications) },
    )
}

@Composable
private fun MutedHubAppsRow(ui: SettingsUi) {
    val count = ui.homePrefs.mutedHubPackages.size
    SettingsAction(
        setting = Setting.MUTED_HUB_APPS,
        subtitle = if (count == 0) {
            stringResource(R.string.settings_muted_hub_apps_none)
        } else {
            pluralStringResource(R.plurals.settings_muted_hub_apps_count, count, count)
        },
        onClick = { ui.open(SettingsSheet.MutedHubApps) },
    )
}

@Composable
private fun SystemNotificationsRow() {
    val context = LocalContext.current
    SettingsAction(
        setting = Setting.SYSTEM_NOTIFICATIONS,
        onClick = { context.openNotificationSettings() },
    )
}

@Composable
private fun MindfulDelayRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.MINDFUL_DELAY,
        checked = prefs.mindfulDelayEnabled,
        onCheckedChange = { enabled -> ui.save { setMindfulDelayEnabled(enabled) } },
    )
    if (prefs.mindfulDelayEnabled) {
        var slider by remember(prefs.mindfulDelaySeconds) {
            mutableFloatStateOf(prefs.mindfulDelaySeconds.toFloat())
        }
        SettingsSliderRow(
            setting = Setting.MINDFUL_DELAY_DURATION,
            valueLabel = stringResource(R.string.settings_mindful_delay_duration_value, slider.roundToInt()),
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = {
                val seconds = slider.roundToInt()
                ui.save { setMindfulDelaySeconds(seconds) }
            },
            valueRange = MIN_MINDFUL_DELAY_SECONDS.toFloat()..MAX_MINDFUL_DELAY_SECONDS.toFloat(),
            steps = MAX_MINDFUL_DELAY_SECONDS - MIN_MINDFUL_DELAY_SECONDS - 1,
        )
        val appList = ui.appList
        val appsCount = remember(appList, prefs.mindfulDelayAppKeys) {
            appList.count { !it.isPrivateSpace && it.appKey in prefs.mindfulDelayAppKeys }
        }
        SettingsAction(
            setting = Setting.MINDFUL_DELAY_APPS,
            subtitle = if (appsCount == 0) {
                stringResource(R.string.settings_mindful_delay_apps_none)
            } else {
                pluralStringResource(R.plurals.settings_mindful_delay_apps_count, appsCount, appsCount)
            },
            onClick = { ui.open(SettingsSheet.MindfulDelayApps) },
        )
    }
}
