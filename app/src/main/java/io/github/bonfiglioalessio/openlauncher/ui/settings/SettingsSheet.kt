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
    data object SearchFiles : SettingsSheet
    data object CalendarPicker : SettingsSheet
    data object AssistantApp : SettingsSheet
    data object AssistantOtherApp : SettingsSheet
    data object CalendarApp : SettingsSheet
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
    data object FavoritesDisplayMode : SettingsSheet
    data object DrawerDisplayMode : SettingsSheet
    data object SearchDisplayMode : SettingsSheet
    data object FavoritesSpacing : SettingsSheet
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
