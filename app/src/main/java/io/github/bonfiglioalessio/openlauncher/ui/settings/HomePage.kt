package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.countShownCalendars
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.home.resolveAllowHomeRotation
import io.github.bonfiglioalessio.openlauncher.ui.home.resolveTwoColumnLayout
import io.github.bonfiglioalessio.openlauncher.ui.home.widgetHeightLabelRes
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import kotlin.math.roundToInt

@Composable
internal fun HomePage(ui: SettingsUi) {
    SectionHeader(SettingsSection.HEADER)
    ClockRow(ui)
    WeatherRows(ui)

    SectionDivider()
    SectionHeader(SettingsSection.HOME_WIDGETS)
    ShowHomeWidgetsRow(ui)
    CalendarsRow(ui)
    CalendarAppRow(ui)
    WidgetCarouselRow(ui)
    WidgetsPageRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.FAVORITES)
    ShowFavoritesOnHomeRow(ui)
    ManageFavoritesRow(ui)
    FavoritesDisplayModeRow(ui)
    FavoritesSpacingRow(ui)

    SectionDivider()
    MediaWidgetRows(ui)

    SectionDivider()
    SectionHeader(SettingsSection.SYSTEM_BARS)
    HideStatusBarRow(ui)
    HideNavBarRow(ui)

    // Rotation can be locked on phones too, where it is the only row and goes without a header.
    val wide = isAvailable(Setting.TWO_COLUMN)
    if (wide || isAvailable(Setting.ALLOW_ROTATION)) SectionDivider()
    if (wide) SectionHeader(SettingsSection.WIDE)
    AllowRotationRow(ui)
    TwoColumnRow(ui)
    HomeSidePaddingRow(ui)
}

@Composable
private fun ClockRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.CLOCK,
        subtitle = if (ui.homePrefs.showClock) {
            "${stringResource(ui.clockStyle.labelRes)} · ${clockFontLabel(ui)} · ${
                stringResource(ui.clockFormat.labelRes)
            }"
        } else {
            stringResource(R.string.clock_hidden)
        },
        onClick = { ui.nav.open(SettingsPage.CLOCK) },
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
private fun WidgetsPageRow(ui: SettingsUi) {
    val count = ui.homePrefs.overlayWidgets.size
    SettingsAction(
        setting = Setting.WIDGETS_PAGE,
        subtitle = if (count == 0) {
            stringResource(R.string.settings_widgets_page_empty)
        } else {
            pluralStringResource(R.plurals.settings_widgets_page_count, count, count)
        },
        onClick = ui.openWidgetsPage,
    )
}

@Composable
private fun MediaWidgetRows(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.MEDIA_WIDGET,
        checked = ui.homePrefs.showMediaWidget,
        onCheckedChange = { enabled -> ui.save { setShowMediaWidget(enabled) } },
    )
    if (ui.homePrefs.showMediaWidget) {
        val style = ui.homePrefs.resolvedMediaWidgetStyle
        val styleSubtitle = if (style == MediaWidgetStyle.EXPANDED) {
            "${mediaWidgetStyleLabel(style)} · ${mediaWidgetHeightLabel(ui.homePrefs.resolvedMediaWidgetHeight)}"
        } else {
            mediaWidgetStyleLabel(style)
        }
        SettingsAction(
            setting = Setting.MEDIA_WIDGET_STYLE,
            subtitle = styleSubtitle,
            onClick = { ui.open(SettingsSheet.MediaWidgetStyle) },
        )
    }
}

@Composable
private fun HideStatusBarRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.HIDE_STATUS_BAR,
        checked = ui.homePrefs.hideStatusBar,
        onCheckedChange = { enabled -> ui.save { setHideStatusBar(enabled) } },
    )
}

@Composable
private fun HideNavBarRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.HIDE_NAV_BAR,
        checked = ui.homePrefs.hideNavBar,
        onCheckedChange = { enabled -> ui.save { setHideNavBar(enabled) } },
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
