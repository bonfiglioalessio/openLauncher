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
import io.github.bonfiglioalessio.openlauncher.data.calendar.countShownCalendars
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.home.widgetHeightLabelRes
import kotlin.math.roundToInt

@Composable
internal fun HomePage(ui: SettingsUi) {
    SectionHeader(SettingsSection.FAVORITES)
    ShowFavoritesOnHomeRow(ui)
    ManageFavoritesRow(ui)
    FavoritesDisplayModeRow(ui)
    FavoritesSpacingRow(ui)
    DrawerFoldersRow(ui)
    FolderIconStyleRow(ui)
    FolderOpenStyleRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.HOME_WIDGETS)
    ShowHomeWidgetsRow(ui)
    CalendarsRow(ui)
    CalendarAppRow(ui)
    WeatherRows(ui)
    WidgetCarouselRow(ui)
    QuickChipsRow(ui)
    MediaWidgetRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.NOTIFICATIONS)
    NotificationAccessRow(ui)
    NotificationBadgesRow(ui)
    NotificationBadgeStyleRow(ui)
    InlineNotificationsRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.FOCUS)
    MindfulDelayRows(ui)
}

@Composable
private fun ShowFavoritesOnHomeRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.SHOW_FAVORITES_ON_HOME,
        checked = ui.homePrefs.showFavoritesOnHome,
        onCheckedChange = { enabled -> ui.save { setShowFavoritesOnHome(enabled) } },
    )
}

@Composable
private fun ManageFavoritesRow(ui: SettingsUi) {
    val homeItemsCount = ui.favorites.size + ui.folders.count { it.isOnHome } + ui.homeShortcuts.size
    SettingsAction(
        setting = Setting.MANAGE_FAVORITES,
        subtitle = pluralStringResource(R.plurals.settings_favorites_count, homeItemsCount, homeItemsCount),
        onClick = { ui.open(SettingsSheet.EditFavorites) },
    )
}

@Composable
private fun FavoritesDisplayModeRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.FAVORITES_DISPLAY_MODE,
        subtitle = favoritesDisplayModeLabel(ui.homePrefs.resolvedFavoritesDisplayMode),
        onClick = { ui.open(SettingsSheet.FavoritesDisplayMode) },
    )
}

@Composable
private fun FavoritesSpacingRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.FAVORITES_SPACING,
        subtitle = favoritesSpacingLabel(ui.homePrefs.resolvedFavoritesSpacing),
        onClick = { ui.open(SettingsSheet.FavoritesSpacing) },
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
private fun FolderIconStyleRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.FOLDER_ICON_STYLE,
        subtitle = folderIconStyleLabel(ui.homePrefs.resolvedFolderIconStyle),
        onClick = { ui.open(SettingsSheet.FolderIconStyle) },
    )
}

@Composable
private fun FolderOpenStyleRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.FOLDER_OPEN_STYLE,
        subtitle = folderOpenStyleLabel(ui.homePrefs.resolvedFolderOpenStyle),
        onClick = { ui.open(SettingsSheet.FolderOpenStyle) },
    )
}

@Composable
private fun ShowHomeWidgetsRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.SHOW_HOME_WIDGETS,
        checked = ui.homePrefs.showHomeWidgets,
        onCheckedChange = { enabled -> ui.save { setShowHomeWidgets(enabled) } },
    )
}

/** Asks for calendar access until it is granted, then picks the calendars shown on Home. */
@Composable
private fun CalendarsRow(ui: SettingsUi) {
    if (!ui.permissions.calendar) {
        SettingsAction(
            setting = Setting.CALENDARS,
            title = stringResource(R.string.settings_calendar_access),
            subtitle = stringResource(R.string.settings_calendar_not_granted),
            onClick = ui::requestCalendarAccess,
        )
    } else {
        val total = ui.calendars.size
        val shown = countShownCalendars(ui.calendars, ui.homePrefs.hiddenCalendarIds)
        SettingsAction(
            setting = Setting.CALENDARS,
            subtitle = when {
                total == 0 -> stringResource(R.string.settings_calendar_granted)
                shown == total -> pluralStringResource(R.plurals.settings_calendars_all, total, total)
                shown == 0 -> stringResource(R.string.settings_calendars_none_selected)
                else -> stringResource(R.string.settings_calendars_partial, shown, total)
            },
            onClick = { ui.open(SettingsSheet.CalendarPicker) },
        )
    }
}

@Composable
private fun CalendarAppRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.CALENDAR_APP,
        subtitle = ui.homePrefs.calendarAppKey?.let(ui::appLabel)
            ?: stringResource(R.string.settings_system_default),
        onClick = { ui.open(SettingsSheet.CalendarApp) },
    )
}

@Composable
private fun WeatherRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val snapshot = ui.weatherSnapshot
    val locale = rememberAppLocale()
    SettingsToggle(
        setting = Setting.WEATHER,
        subtitle = when {
            !prefs.showWeather -> settingDescription(Setting.WEATHER)
            snapshot != null && isWeatherSnapshotFresh(snapshot, System.currentTimeMillis()) -> {
                val temperature = formatWeatherTemperature(
                    tempKelvin = snapshot.tempKelvin,
                    unit = prefs.resolvedWeatherTempUnit,
                    locale = locale,
                    includeUnitSymbol = true,
                )
                buildList {
                    add(temperature)
                    if (snapshot.conditionLabel.isNotBlank()) add(snapshot.conditionLabel)
                    if (snapshot.location.isNotBlank()) add(snapshot.location)
                }.joinToString(" · ")
            }
            else -> stringResource(R.string.settings_show_weather_waiting)
        },
        checked = prefs.showWeather,
        onCheckedChange = { enabled -> ui.save { setShowWeather(enabled) } },
    )
    if (prefs.showWeather) {
        SettingsAction(
            setting = Setting.WEATHER_UNIT,
            subtitle = weatherTempUnitLabel(prefs.resolvedWeatherTempUnit),
            onClick = { ui.open(SettingsSheet.WeatherTempUnit) },
        )
        SettingsAction(
            setting = Setting.WEATHER_APP,
            subtitle = prefs.weatherAppKey?.let(ui::appLabel)
                ?: stringResource(R.string.settings_system_default),
            onClick = { ui.open(SettingsSheet.WeatherApp) },
        )
    }
}

@Composable
private fun WidgetCarouselRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val heightLabel = stringResource(
        widgetHeightLabelRes(WidgetCarouselHeight.fromId(prefs.widgetCarouselHeight)),
    )
    SettingsAction(
        setting = Setting.WIDGET_CAROUSEL,
        subtitle = if (prefs.homeWidgets.isEmpty()) {
            stringResource(R.string.settings_widget_carousel_empty)
        } else {
            pluralStringResource(
                R.plurals.settings_widget_carousel_summary,
                prefs.homeWidgets.size,
                prefs.homeWidgets.size,
                heightLabel,
            )
        },
        onClick = { ui.open(SettingsSheet.EditWidgets) },
    )
}

@Composable
private fun QuickChipsRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsAction(
        setting = Setting.QUICK_CHIPS,
        subtitle = if (!prefs.showQuickChips) {
            stringResource(R.string.settings_off)
        } else {
            pluralStringResource(
                R.plurals.settings_quick_chips_on_summary,
                prefs.quickChips.size,
                prefs.quickChips.size,
            )
        },
        onClick = { ui.open(SettingsSheet.EditQuickChips) },
    )
}

@Composable
private fun MediaWidgetRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.MEDIA_WIDGET,
        checked = ui.homePrefs.showMediaWidget,
        onCheckedChange = { enabled -> ui.save { setShowMediaWidget(enabled) } },
    )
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
