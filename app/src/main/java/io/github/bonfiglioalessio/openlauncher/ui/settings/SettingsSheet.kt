package io.github.bonfiglioalessio.openlauncher.ui.settings

import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackup
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection

/** Which end of the night-dim schedule the time picker is editing. */
internal enum class NightDimTimeTarget {
    START,
    END,
}

/** The sheet or dialog open over Settings. Only one is shown at a time. */
internal sealed interface SettingsSheet {
    data object EditFavorites : SettingsSheet
    data object EditQuickChips : SettingsSheet
    data object EditQuickButton : SettingsSheet
    data object EditWidgets : SettingsSheet
    data object MindfulDelayApps : SettingsSheet
    data object HiddenApps : SettingsSheet
    data object CustomizedApps : SettingsSheet
    data object MutedHubApps : SettingsSheet
    data object SearchFiles : SettingsSheet
    data object CalendarPicker : SettingsSheet
    data object AssistantApp : SettingsSheet
    data object AssistantOtherApp : SettingsSheet
    data object CalendarApp : SettingsSheet
    data object ClockApp : SettingsSheet
    data object WeatherTempUnit : SettingsSheet
    data object WeatherApp : SettingsSheet
    data object IconPack : SettingsSheet
    data object ClockFont : SettingsSheet
    data object SystemMetrics : SettingsSheet
    data object StandbyMetrics : SettingsSheet
    data object AppFont : SettingsSheet
    data object NotificationBadgeStyle : SettingsSheet
    data object InlineNotifications : SettingsSheet
    data object BottomBar : SettingsSheet
    data object SearchEngine : SettingsSheet
    data object AssistantSearchEngine : SettingsSheet
    data object Theme : SettingsSheet
    data object WallpaperBlur : SettingsSheet
    data object FavoritesDisplayMode : SettingsSheet
    data object DrawerDisplayMode : SettingsSheet
    data object SearchDisplayMode : SettingsSheet
    data object FavoritesSpacing : SettingsSheet
    data object MediaWidgetStyle : SettingsSheet
    data object DrawerFoldersMode : SettingsSheet
    data object FolderIconStyle : SettingsSheet
    data object FolderOpenStyle : SettingsSheet
    data object Language : SettingsSheet
    data object AccessibilityDisclosure : SettingsSheet
    data object Support : SettingsSheet
    data object ExportBackup : SettingsSheet
    data class RestoreBackup(val backup: LauncherBackup) : SettingsSheet
    data class Swipe(val direction: HomeSwipeDirection) : SettingsSheet
    data class NightDimTime(val target: NightDimTimeTarget) : SettingsSheet
}

/** The row a sheet opened from Home leads to in Settings; null for one that belongs to no row. */
internal val SettingsSheet.setting: Setting?
    get() = when (this) {
        SettingsSheet.EditQuickChips -> Setting.QUICK_CHIPS
        SettingsSheet.EditQuickButton -> Setting.QUICK_BUTTON
        SettingsSheet.EditWidgets -> Setting.WIDGET_CAROUSEL
        SettingsSheet.CalendarPicker -> Setting.CALENDARS
        SettingsSheet.ClockApp -> Setting.CLOCK_APP
        SettingsSheet.AssistantApp, SettingsSheet.AssistantOtherApp -> Setting.ASSISTANT_APP
        SettingsSheet.WeatherTempUnit -> Setting.WEATHER_UNIT
        SettingsSheet.WeatherApp -> Setting.WEATHER_APP
        SettingsSheet.SystemMetrics -> Setting.CLOCK_SYSTEM_INFO
        SettingsSheet.SearchEngine -> Setting.WEB_SEARCH_ENGINE
        SettingsSheet.AssistantSearchEngine -> Setting.ASSISTANT_SEARCH_ENGINE
        SettingsSheet.MediaWidgetStyle -> Setting.MEDIA_WIDGET_STYLE
        else -> null
    }
