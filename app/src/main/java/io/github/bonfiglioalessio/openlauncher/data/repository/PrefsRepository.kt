package io.github.bonfiglioalessio.openlauncher.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.bonfiglioalessio.openlauncher.data.model.APP_LABEL_BASE_SP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_LONG_PRESS
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_SWIPE_UP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_TAP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_CHIPS
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_WALLPAPER_NIGHT_DIM_END_MINUTES
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_WALLPAPER_NIGHT_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_WALLPAPER_NIGHT_DIM_START_MINUTES
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.areaTextSpForScale
import io.github.bonfiglioalessio.openlauncher.data.model.defaultHomeSwipeAction
import io.github.bonfiglioalessio.openlauncher.data.model.parseHomeSwipeAction
import io.github.bonfiglioalessio.openlauncher.data.model.clampAreaTextSp
import io.github.bonfiglioalessio.openlauncher.data.model.clampIconSizeDp
import io.github.bonfiglioalessio.openlauncher.data.model.clampTextScalePercent
import io.github.bonfiglioalessio.openlauncher.data.model.clampTimeOfDayMinutes
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperBlurLevel
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperDimPercent
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperNightDimPercent
import io.github.bonfiglioalessio.openlauncher.data.model.clampWidgetCornerRadiusDp
import io.github.bonfiglioalessio.openlauncher.data.model.textScaleForAreaSp
import io.github.bonfiglioalessio.openlauncher.data.model.decodeAppKeyValues
import io.github.bonfiglioalessio.openlauncher.data.model.decodeCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.encodeAppKeyValues
import io.github.bonfiglioalessio.openlauncher.data.model.encodeCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.sanitizeCustomAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_OVERLAY_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.StoredOverlayWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetOverlayHeight
import io.github.bonfiglioalessio.openlauncher.data.model.parseQuickChips
import io.github.bonfiglioalessio.openlauncher.data.model.parseStoredHomeWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.parseStoredOverlayWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.serializeQuickChips
import io.github.bonfiglioalessio.openlauncher.data.model.serializeStoredHomeWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.serializeStoredOverlayWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_SEARCH_FILE_FOLDERS
import io.github.bonfiglioalessio.openlauncher.data.model.clampMindfulDelaySeconds
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.weather.deserializeWeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.serializeWeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.ui.home.DEFAULT_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.ui.home.clampListSidePaddingDp
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.DEFAULT_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.FavoritesSpacing
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.normalizeCustomWebSearchUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class RootUiPrefs(
    val fontScale: Float = 1f,
    val appFontPreset: AppFontPreset = AppFontPreset.DEFAULT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val glassControls: Boolean = false,
    val wallpaperDimPercent: Int = 0,
    val wallpaperNightDimEnabled: Boolean = false,
    val wallpaperNightDimPercent: Int = DEFAULT_WALLPAPER_NIGHT_DIM_PERCENT,
    val wallpaperNightDimStartMinutes: Int = DEFAULT_WALLPAPER_NIGHT_DIM_START_MINUTES,
    val wallpaperNightDimEndMinutes: Int = DEFAULT_WALLPAPER_NIGHT_DIM_END_MINUTES,
    val wallpaperBlurMode: WallpaperBlurMode = WallpaperBlurMode.OFF,
    val wallpaperBlurLevel: Int = DEFAULT_WALLPAPER_BLUR_LEVEL,
    val homeWidgetCount: Int = 0,
    val overlayWidgetCount: Int = 0,
    /** Explicit rotation pref; null follows the large-screen default. */
    val allowHomeRotation: Boolean? = null,
)

@Immutable
data class HomePrefs(
    val hideStatusBar: Boolean = true,
    val hideNavBar: Boolean = true,
    val leftHandMode: Boolean = false,
    val alphabetOnBothSides: Boolean = false,
    /** In dual-edge mode, keep the visible alphabet rail on the preferred side (respects left-hand mode). */
    val alphabetRightSideOnly: Boolean = true,
    /** Width (dp) of the edge strip that starts alphabet scrubbing and the rail hit width. */
    val alphabetEdgeSizeDp: Int = 32,
    /** Rotate Home when the device turns; null follows the large-screen default. */
    val allowHomeRotation: Boolean? = null,
    /** Split Home favorites into two columns on wide screens; null follows the large-screen default. */
    val twoColumnLayout: Boolean? = null,
    /** Shifts Home's horizontal side padding inward (positive) or outward (negative) on wide screens, in dp. */
    val homeSidePaddingOffsetDp: Int = 0,
    val textSizeScale: Float = 1f,
    /** When true, Home and the drawer use [homeTextSizeSp] and [drawerTextSizeSp] instead of [textSizeScale]. */
    val separateTextSizes: Boolean = false,
    val homeTextSizeSp: Int = APP_LABEL_BASE_SP,
    val drawerTextSizeSp: Int = APP_LABEL_BASE_SP,
    /** Icon size of Home favorites and of the folders opened from Home. */
    val homeIconSizeDp: Int = DEFAULT_ICON_SIZE_DP,
    /** Icon size in the drawer (A–Z list, recent installs, search) and in the folders opened from it. */
    val drawerIconSizeDp: Int = DEFAULT_ICON_SIZE_DP,
    val showMediaWidget: Boolean = true,
    /** Style of the built-in media card: the compact pill ([MediaWidgetStyle.DEFAULT]) or the expanded card. */
    val mediaWidgetStyle: String = MediaWidgetStyle.DEFAULT.id,
    /** Height preset of the expanded media card ([MediaWidgetHeight.MEDIUM] by default). */
    val mediaWidgetHeight: String = MediaWidgetHeight.MEDIUM.id,
    val iconPackPackage: String? = null,
    val clockFontPreset: String = ClockFontPreset.JOSEFIN_SANS.id,
    val clockFontWeight: String = ClockFontWeight.BOLD.id,
    val clockFontCustomName: String? = null,
    val appFontPreset: String = AppFontPreset.DEFAULT.id,
    val appFontCustomName: String? = null,
    val showNotificationPreviews: Boolean = true,
    val notificationBadgeStyle: String = NotificationBadgeStyle.COUNT.id,
    /** Tapping an app's badge expands its notifications under the row, per surface. */
    val inlineNotificationsFavorites: Boolean = false,
    val inlineNotificationsFolders: Boolean = false,
    val inlineNotificationsAppList: Boolean = false,
    /** Material You colors from the wallpaper (Android 12+) instead of the monochrome palette. */
    val dynamicColor: Boolean = false,
    /** Glass style on the controls drawn over the wallpaper: lighter fills and a lit rim. */
    val glassControls: Boolean = false,
    val wallpaperDimPercent: Int = 0,
    val wallpaperNightDimEnabled: Boolean = false,
    val wallpaperNightDimPercent: Int = DEFAULT_WALLPAPER_NIGHT_DIM_PERCENT,
    val wallpaperNightDimStartMinutes: Int = DEFAULT_WALLPAPER_NIGHT_DIM_START_MINUTES,
    val wallpaperNightDimEndMinutes: Int = DEFAULT_WALLPAPER_NIGHT_DIM_END_MINUTES,
    /** Where the system blurs the wallpaper behind the launcher (Android 12+). */
    val wallpaperBlurMode: String = WallpaperBlurMode.OFF.id,
    val wallpaperBlurLevel: Int = DEFAULT_WALLPAPER_BLUR_LEVEL,
    val clockStyle: String = ClockStyle.OUTLINE.id,
    val clockFormat: String = ClockFormat.SYSTEM.id,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showNextAlarm: Boolean = true,
    val clockPositionPercent: Int = DEFAULT_CLOCK_POSITION_PERCENT,
    val showGeminiBar: Boolean = false,
    val doubleTapToLock: Boolean = false,
    val showAlphabetOnHome: Boolean = false,
    val alphabetRailPositionPercent: Int = 50,
    val listSidePaddingDp: Int = DEFAULT_LIST_SIDE_PADDING_DP,
    val bottomBarMode: String = BottomBarMode.NONE.id,
    val assistantAppKey: String? = null,
    val calendarAppKey: String? = null,
    val showWeather: Boolean = false,
    val weatherTempUnit: String = WeatherTempUnit.AUTO.id,
    val weatherAppKey: String? = null,
    val headerSystemMetrics: List<SystemInfoMetric> = SystemInfoMetric.DEFAULT_ENABLED,
    val headerActiveSystemMetric: String = SystemInfoMetric.BATTERY.id,
    val searchWeb: Boolean = true,
    val webSearchEngine: String = WebSearchEngine.DUCKDUCKGO.id,
    /** Canonical validated template for [WebSearchEngine.CUSTOM], with `%s` as the query placeholder. */
    val customWebSearchUrl: String? = null,
    val searchAssistant: Boolean = true,
    val assistantSearchEngine: String = AssistantSearchEngine.GEMINI.id,
    /** Search lists matching contacts; also needs READ_CONTACTS. */
    val searchContacts: Boolean = false,
    /** SAF tree URIs picked for opt-in file search; device-local, never exported in backups. */
    val searchFileFolders: Set<String> = emptySet(),
    /** Home swipe actions as `QuickButtonAction` storage values; null follows the direction's default. */
    val swipeUpAction: String? = null,
    val swipeDownAction: String? = null,
    val swipeRightAction: String? = null,
    val swipeLeftAction: String? = null,
    val showHomeWidgets: Boolean = true,
    val showQuickChips: Boolean = false,
    val quickChips: List<QuickChip> = DEFAULT_QUICK_CHIPS,
    val quickChipsPlacement: String = QuickChipsPlacement.BOTTOM.id,
    val quickChipsShape: String = QuickChipsShape.ROUNDED.id,
    val quickChipsAlignment: String = QuickChipsAlignment.START.id,
    val quickChipsDisplayMode: String = QuickChipsDisplayMode.DEFAULT.id,
    val showQuickButton: Boolean = false,
    val quickButtonTapAction: String = QuickButtonAction.ID_SEARCH,
    val quickButtonSwipeUpAction: String = QuickButtonAction.ID_WEB_SEARCH,
    val quickButtonLongPressAction: String = QuickButtonAction.ID_EDIT_QUICK_BUTTON,
    val mutedHubPackages: Set<String> = emptySet(),
    /** Device-local CalendarContract calendar IDs hidden from NOW & Timeline. */
    val hiddenCalendarIds: Set<Long> = emptySet(),
    val showFavoriteLabels: Boolean = true,
    val favoritesDisplayMode: String = FavoritesDisplayMode.DEFAULT.id,
    val drawerDisplayMode: String = FavoritesDisplayMode.DEFAULT.id,
    val searchDisplayMode: String = FavoritesDisplayMode.DEFAULT.id,
    val favoritesSpacing: String = FavoritesSpacing.DEFAULT.id,
    /** When false, Home shows no favorites, folders or shortcuts; the drawer still has them. */
    val showFavoritesOnHome: Boolean = true,
    /** How folders placed in the drawer are listed: sorted into A–Z or in their own section. */
    val drawerFoldersMode: String = DrawerFoldersMode.SORTED.id,
    /** How folder icons are drawn: on a rounded card or as a bare icon. */
    val folderIconStyle: String = FolderIconStyle.CARD.id,
    /** How a folder opens when tapped: bottom sheet or centered popup window. */
    val folderOpenStyle: String = FolderOpenStyle.BOTTOM_SHEET.id,
    val homeWidgets: List<StoredHomeWidget> = emptyList(),
    val overlayWidgets: List<StoredOverlayWidget> = emptyList(),
    val widgetCarouselHeight: String = WidgetCarouselHeight.MEDIUM.id,
    val widgetMonochromeTheme: Boolean = true,
    val widgetCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    /** Device-local timestamp of the last "Clear all" in Recently installed; never exported in backups. */
    val recentInstallsClearedAtMs: Long = 0L,
    /** Opt-in pause before launching selected distracting apps. */
    val mindfulDelayEnabled: Boolean = false,
    val mindfulDelaySeconds: Int = DEFAULT_MINDFUL_DELAY_SECONDS,
    /** Profile-scoped `AppInfo.appKey`s (`package|userSerial`) delayed on launch; Private Space excluded. */
    val mindfulDelayAppKeys: Set<String> = emptySet(),
    val standbyShowDate: Boolean = true,
    val standbyShowNextAlarm: Boolean = true,
    val standbySystemMetrics: List<SystemInfoMetric> = SystemInfoMetric.DEFAULT_ENABLED,
    val standbyShowTimeline: Boolean = true,
    val standbyShowMedia: Boolean = true,
    val standbyNightMode: String = StandbyNightMode.AUTO.id,
    val standbyHideTimelineWhenLocked: Boolean = false,
) {
    val resolvedMediaWidgetStyle: MediaWidgetStyle
        get() = MediaWidgetStyle.fromId(mediaWidgetStyle)

    val resolvedMediaWidgetHeight: MediaWidgetHeight
        get() = MediaWidgetHeight.fromId(mediaWidgetHeight)

    val resolvedFavoritesDisplayMode: FavoritesDisplayMode
        get() = FavoritesDisplayMode.fromId(favoritesDisplayMode)

    val resolvedFavoritesSpacing: FavoritesSpacing
        get() = FavoritesSpacing.fromId(favoritesSpacing)

    val showFavoriteIcons: Boolean
        get() = resolvedFavoritesDisplayMode.showIcon

    val resolvedDrawerDisplayMode: FavoritesDisplayMode
        get() = FavoritesDisplayMode.fromId(drawerDisplayMode)

    val showDrawerIcons: Boolean
        get() = resolvedDrawerDisplayMode.showIcon

    val showDrawerLabels: Boolean
        get() = resolvedDrawerDisplayMode.showLabel

    val resolvedSearchDisplayMode: FavoritesDisplayMode
        get() = FavoritesDisplayMode.fromId(searchDisplayMode)

    val showSearchIcons: Boolean
        get() = resolvedSearchDisplayMode.showIcon

    val showSearchLabels: Boolean
        get() = resolvedSearchDisplayMode.showLabel

    val resolvedDrawerFoldersMode: DrawerFoldersMode
        get() = DrawerFoldersMode.fromId(drawerFoldersMode)

    val resolvedFolderIconStyle: FolderIconStyle
        get() = FolderIconStyle.fromId(folderIconStyle)

    val resolvedWallpaperBlurMode: WallpaperBlurMode
        get() = WallpaperBlurMode.fromId(wallpaperBlurMode)

    val resolvedFolderOpenStyle: FolderOpenStyle
        get() = FolderOpenStyle.fromId(folderOpenStyle)

    val resolvedNotificationBadgeStyle: NotificationBadgeStyle
        get() = NotificationBadgeStyle.fromId(notificationBadgeStyle)

    val resolvedQuickButtonTap: QuickButtonAction
        get() = QuickButtonAction.fromStorageValue(quickButtonTapAction, DEFAULT_QUICK_BUTTON_TAP)

    val resolvedQuickButtonSwipeUp: QuickButtonAction
        get() = QuickButtonAction.fromStorageValue(quickButtonSwipeUpAction, DEFAULT_QUICK_BUTTON_SWIPE_UP)

    val resolvedQuickButtonLongPress: QuickButtonAction
        get() = QuickButtonAction.fromStorageValue(quickButtonLongPressAction, DEFAULT_QUICK_BUTTON_LONG_PRESS)

    val resolvedQuickChipsPlacement: QuickChipsPlacement
        get() = QuickChipsPlacement.fromId(quickChipsPlacement)

    val resolvedQuickChipsShape: QuickChipsShape
        get() = QuickChipsShape.fromId(quickChipsShape)

    val resolvedQuickChipsAlignment: QuickChipsAlignment
        get() = QuickChipsAlignment.fromId(quickChipsAlignment)

    val resolvedQuickChipsDisplayMode: QuickChipsDisplayMode
        get() = QuickChipsDisplayMode.fromId(quickChipsDisplayMode)

    val resolvedWeatherTempUnit: WeatherTempUnit
        get() = WeatherTempUnit.fromId(weatherTempUnit)

    val resolvedActiveSystemMetric: SystemInfoMetric?
        get() = SystemInfoMetric.resolveActive(headerActiveSystemMetric, headerSystemMetrics)

    val resolvedStandbyNightMode: StandbyNightMode
        get() = StandbyNightMode.fromId(standbyNightMode)

    fun resolvedSwipe(direction: HomeSwipeDirection): QuickButtonAction {
        val stored = when (direction) {
            HomeSwipeDirection.UP -> swipeUpAction
            HomeSwipeDirection.DOWN -> swipeDownAction
            HomeSwipeDirection.LEFT -> swipeLeftAction
            HomeSwipeDirection.RIGHT -> swipeRightAction
        }
        return parseHomeSwipeAction(stored) ?: defaultHomeSwipeAction(direction, leftHandMode)
    }

    /** Every action a Home swipe or the visible Quick button can run, to tell which access they need. */
    val gestureActions: List<QuickButtonAction>
        get() = HomeSwipeDirection.entries.map(::resolvedSwipe) +
            if (showQuickButton) {
                listOf(resolvedQuickButtonTap, resolvedQuickButtonSwipeUp, resolvedQuickButtonLongPress)
            } else {
                emptyList()
            }

    /** True when at least one surface shows notifications inline, so their texts must be read. */
    val anyInlineNotifications: Boolean
        get() = inlineNotificationsFavorites || inlineNotificationsFolders || inlineNotificationsAppList

    /** Typography scale for the Home screen. */
    val homeTextScale: Float
        get() = if (separateTextSizes) textScaleForAreaSp(homeTextSizeSp) else textSizeScale

    /** Typography scale for the app drawer: A–Z list, recent installs and search. */
    val drawerTextScale: Float
        get() = if (separateTextSizes) textScaleForAreaSp(drawerTextSizeSp) else textSizeScale
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "openlauncher_prefs")

@Singleton
class PrefsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        dataStore = context.dataStore,
    )

    companion object Keys {
        const val HOME_SIDE_PADDING_OFFSET_MIN_DP = -120
        const val HOME_SIDE_PADDING_OFFSET_MAX_DP = 120

        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val HIDE_NAV_BAR = booleanPreferencesKey("hide_nav_bar")
        val LEFT_HAND_MODE = booleanPreferencesKey("left_hand_mode")
        val ALPHABET_ON_BOTH_SIDES = booleanPreferencesKey("alphabet_on_both_sides")
        val ALPHABET_RIGHT_SIDE_ONLY = booleanPreferencesKey("alphabet_right_side_only")
        val ALPHABET_EDGE_SIZE_DP = intPreferencesKey("alphabet_edge_size_dp")
        val ALLOW_HOME_ROTATION = booleanPreferencesKey("allow_home_rotation")
        val TWO_COLUMN_LAYOUT = booleanPreferencesKey("two_column_layout")
        val HOME_SIDE_PADDING_OFFSET_DP = intPreferencesKey("home_side_padding_offset_dp")
        val TEXT_SIZE_SCALE = intPreferencesKey("text_size_scale")
        val SEPARATE_TEXT_SIZES = booleanPreferencesKey("separate_text_sizes")
        /** App-name size on Home, in sp; unset follows [TEXT_SIZE_SCALE]. */
        val HOME_TEXT_SIZE_SP = intPreferencesKey("home_text_size_sp")
        /** App-name size in the drawer, in sp; unset follows [TEXT_SIZE_SCALE]. */
        val DRAWER_TEXT_SIZE_SP = intPreferencesKey("drawer_text_size_sp")
        val HOME_ICON_SIZE_DP = intPreferencesKey("home_icon_size_dp")
        val DRAWER_ICON_SIZE_DP = intPreferencesKey("drawer_icon_size_dp")
        val SHOW_MEDIA_WIDGET = booleanPreferencesKey("show_media_widget")
        val MEDIA_WIDGET_STYLE = stringPreferencesKey("media_widget_style")
        val MEDIA_WIDGET_HEIGHT = stringPreferencesKey("media_widget_height")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val CLOCK_FONT_PRESET = stringPreferencesKey("clock_font_preset")
        val CLOCK_FONT_WEIGHT = stringPreferencesKey("clock_font_weight")
        val CLOCK_FONT_CUSTOM_NAME = stringPreferencesKey("clock_font_custom_name")
        val APP_FONT_PRESET = stringPreferencesKey("app_font_preset")
        val APP_FONT_CUSTOM_NAME = stringPreferencesKey("app_font_custom_name")
        val SHOW_NOTIFICATION_PREVIEWS = booleanPreferencesKey("show_notification_previews")
        val NOTIFICATION_BADGE_STYLE = stringPreferencesKey("notification_badge_style")
        val INLINE_NOTIFICATIONS_FAVORITES = booleanPreferencesKey("inline_notifications_favorites")
        val INLINE_NOTIFICATIONS_FOLDERS = booleanPreferencesKey("inline_notifications_folders")
        val INLINE_NOTIFICATIONS_APP_LIST = booleanPreferencesKey("inline_notifications_app_list")
        val WALLPAPER_DIM_PERCENT = intPreferencesKey("wallpaper_dim_percent")
        val WALLPAPER_NIGHT_DIM_ENABLED = booleanPreferencesKey("wallpaper_night_dim_enabled")
        val WALLPAPER_NIGHT_DIM_PERCENT = intPreferencesKey("wallpaper_night_dim_percent")
        val WALLPAPER_NIGHT_DIM_START_MINUTES = intPreferencesKey("wallpaper_night_dim_start_minutes")
        val WALLPAPER_NIGHT_DIM_END_MINUTES = intPreferencesKey("wallpaper_night_dim_end_minutes")
        val WALLPAPER_BLUR_MODE = stringPreferencesKey("wallpaper_blur_mode")
        val WALLPAPER_BLUR_LEVEL = intPreferencesKey("wallpaper_blur_level")
        val LIST_SIDE_PADDING_DP = intPreferencesKey("list_side_padding_dp")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val SHOW_NEXT_ALARM = booleanPreferencesKey("show_next_alarm")
        val CLOCK_POSITION_PERCENT = intPreferencesKey("clock_position_percent")
        val SHOW_GEMINI_BAR = booleanPreferencesKey("show_gemini_bar")
        val DOUBLE_TAP_TO_LOCK = booleanPreferencesKey("double_tap_to_lock")
        val SHOW_ALPHABET_ON_HOME = booleanPreferencesKey("show_alphabet_on_home")
        val ALPHABET_RAIL_POSITION_PERCENT = intPreferencesKey("alphabet_rail_position_percent")
        val BOTTOM_BAR_MODE = stringPreferencesKey("bottom_bar_mode")
        val ASSISTANT_APP_KEY = stringPreferencesKey("assistant_app_key")
        val CALENDAR_APP_KEY = stringPreferencesKey("calendar_app_key")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather")
        val WEATHER_TEMP_UNIT = stringPreferencesKey("weather_temp_unit")
        val WEATHER_APP_KEY = stringPreferencesKey("weather_app_key")
        val HEADER_SYSTEM_METRICS = stringPreferencesKey("header_system_metrics")
        val HEADER_ACTIVE_SYSTEM_METRIC = stringPreferencesKey("header_active_system_metric")
        /** Cached local weather JSON from broadcast provider; never exported in backups. */
        val WEATHER_SNAPSHOT_RAW = stringPreferencesKey("weather_snapshot_raw")
        val SEARCH_WEB = booleanPreferencesKey("search_web")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val CUSTOM_WEB_SEARCH_URL = stringPreferencesKey("custom_web_search_url")
        val SEARCH_ASSISTANT = booleanPreferencesKey("search_assistant")
        val ASSISTANT_SEARCH_ENGINE = stringPreferencesKey("assistant_search_engine")
        val SEARCH_CONTACTS = booleanPreferencesKey("search_contacts")
        /** SAF tree URIs picked for opt-in file search; device-local, never exported in backups. */
        val SEARCH_FILE_FOLDERS = stringSetPreferencesKey("search_file_folders")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val GLASS_CONTROLS = booleanPreferencesKey("glass_controls")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        /** `AppInfo.appKey`s (`package|userSerial`) the user hid from the drawer. */
        val HIDDEN_APP_KEYS = stringSetPreferencesKey("hidden_app_keys")
        /** Names the user gave apps, as `appKey` + separator + label entries. */
        val CUSTOM_APP_LABELS = stringSetPreferencesKey("custom_app_labels")
        /** Icons the user picked, as `appKey` + separator + `AppIconOverride.id` entries. */
        val CUSTOM_APP_ICONS = stringSetPreferencesKey("custom_app_icons")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val SHOW_QUICK_CHIPS = booleanPreferencesKey("show_quick_chips")
        val QUICK_CHIPS_RAW = stringPreferencesKey("quick_chips_raw")
        val QUICK_CHIPS_PLACEMENT = stringPreferencesKey("quick_chips_placement")
        val QUICK_CHIPS_SHAPE = stringPreferencesKey("quick_chips_shape")
        val QUICK_CHIPS_ALIGNMENT = stringPreferencesKey("quick_chips_alignment")
        val QUICK_CHIPS_DISPLAY_MODE = stringPreferencesKey("quick_chips_display_mode")
        val SHOW_QUICK_BUTTON = booleanPreferencesKey("show_quick_button")
        val QUICK_BUTTON_TAP_ACTION = stringPreferencesKey("quick_button_tap_action")
        val QUICK_BUTTON_SWIPE_UP_ACTION = stringPreferencesKey("quick_button_swipe_up_action")
        val QUICK_BUTTON_LONG_PRESS_ACTION = stringPreferencesKey("quick_button_long_press_action")
        val MUTED_HUB_PACKAGES = stringSetPreferencesKey("muted_hub_packages")
        /** Device-local CalendarContract._ID values the user unticked from NOW & Timeline. */
        val HIDDEN_CALENDAR_IDS = stringSetPreferencesKey("hidden_calendar_ids")
        val SHOW_FAVORITE_LABELS = booleanPreferencesKey("show_favorite_labels")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        val DRAWER_DISPLAY_MODE = stringPreferencesKey("drawer_display_mode")
        val SEARCH_DISPLAY_MODE = stringPreferencesKey("search_display_mode")
        val FAVORITES_SPACING = stringPreferencesKey("favorites_spacing")
        val SHOW_FAVORITES_ON_HOME = booleanPreferencesKey("show_favorites_on_home")
        val DRAWER_FOLDERS_MODE = stringPreferencesKey("drawer_folders_mode")
        val FOLDER_ICON_STYLE = stringPreferencesKey("folder_icon_style")
        val FOLDER_OPEN_STYLE = stringPreferencesKey("folder_open_style")
        val HOME_WIDGETS_RAW = stringPreferencesKey("home_widgets_raw")
        /** Device-local widget IDs hosted in the Widgets overlay; never exported in backups. */
        val OVERLAY_WIDGETS_RAW = stringPreferencesKey("overlay_widgets_raw")
        val WIDGET_CAROUSEL_HEIGHT = stringPreferencesKey("widget_carousel_height")
        val WIDGET_MONOCHROME_THEME = booleanPreferencesKey("widget_monochrome_theme")
        val WIDGET_CORNER_RADIUS_DP = intPreferencesKey("widget_corner_radius_dp")
        /** Device-local timestamp of the last "Clear all" in Recently installed; never exported in backups. */
        val RECENT_INSTALLS_CLEARED_AT_MS = longPreferencesKey("recent_installs_cleared_at_ms")
        val MINDFUL_DELAY_ENABLED = booleanPreferencesKey("mindful_delay_enabled")
        val MINDFUL_DELAY_SECONDS = intPreferencesKey("mindful_delay_seconds")
        /** `AppInfo.appKey`s (`package|userSerial`) paused behind mindful delay; Private Space excluded. */
        val MINDFUL_DELAY_APP_KEYS = stringSetPreferencesKey("mindful_delay_app_keys")
        val STANDBY_SHOW_DATE = booleanPreferencesKey("standby_show_date")
        val STANDBY_SHOW_NEXT_ALARM = booleanPreferencesKey("standby_show_next_alarm")
        val STANDBY_SYSTEM_METRICS = stringPreferencesKey("standby_system_metrics")
        val STANDBY_SHOW_TIMELINE = booleanPreferencesKey("standby_show_timeline")
        val STANDBY_SHOW_MEDIA = booleanPreferencesKey("standby_show_media")
        val STANDBY_NIGHT_MODE = stringPreferencesKey("standby_night_mode")
        val STANDBY_HIDE_TIMELINE_WHEN_LOCKED = booleanPreferencesKey("standby_hide_timeline_when_locked")
    }

    /** Apps hidden from the drawer (A–Z, Work, recent installs); search shows them only on an exact full-name match. */
    val hiddenAppKeys: Flow<Set<String>> = dataStore.data
        .map { it[HIDDEN_APP_KEYS] ?: emptySet() }
        .distinctUntilChanged()

    /** `appKey -> name` for apps the user renamed. */
    val customAppLabels: Flow<Map<String, String>> = dataStore.data
        .map { decodeCustomAppLabels(it[CUSTOM_APP_LABELS] ?: emptySet()) }
        .distinctUntilChanged()

    /** `appKey -> AppIconOverride.id` for apps with a picked icon. */
    val customAppIcons: Flow<Map<String, String>> = dataStore.data
        .map { decodeAppKeyValues(it[CUSTOM_APP_ICONS] ?: emptySet()) }
        .distinctUntilChanged()

    val themeMode: Flow<ThemeMode> = dataStore.data
        .map { ThemeMode.fromId(it[THEME_MODE]) }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.id }
    }

    val dynamicColor: Flow<Boolean> = dataStore.data
        .map { it[DYNAMIC_COLOR] ?: false }
        .distinctUntilChanged()

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    suspend fun setGlassControls(enabled: Boolean) {
        dataStore.edit { it[GLASS_CONTROLS] = enabled }
    }

    val textSizeScale: Flow<Float> = dataStore.data.map { prefs ->
        textScaleOf(prefs)
    }.distinctUntilChanged()

    val appFontPreset: Flow<AppFontPreset> = dataStore.data
        .map { AppFontPreset.fromId(it[APP_FONT_PRESET]) }
        .distinctUntilChanged()

    val rootUiPrefs: Flow<RootUiPrefs> = dataStore.data.map { prefs ->
        RootUiPrefs(
            fontScale = textScaleOf(prefs),
            appFontPreset = AppFontPreset.fromId(prefs[APP_FONT_PRESET]),
            themeMode = ThemeMode.fromId(prefs[THEME_MODE]),
            dynamicColor = prefs[DYNAMIC_COLOR] ?: false,
            glassControls = prefs[GLASS_CONTROLS] ?: false,
            wallpaperDimPercent = clampWallpaperDimPercent(prefs[WALLPAPER_DIM_PERCENT] ?: 0),
            wallpaperNightDimEnabled = prefs[WALLPAPER_NIGHT_DIM_ENABLED] ?: false,
            wallpaperNightDimPercent = clampWallpaperNightDimPercent(
                prefs[WALLPAPER_NIGHT_DIM_PERCENT] ?: DEFAULT_WALLPAPER_NIGHT_DIM_PERCENT,
            ),
            wallpaperNightDimStartMinutes = clampTimeOfDayMinutes(
                prefs[WALLPAPER_NIGHT_DIM_START_MINUTES] ?: DEFAULT_WALLPAPER_NIGHT_DIM_START_MINUTES,
            ),
            wallpaperNightDimEndMinutes = clampTimeOfDayMinutes(
                prefs[WALLPAPER_NIGHT_DIM_END_MINUTES] ?: DEFAULT_WALLPAPER_NIGHT_DIM_END_MINUTES,
            ),
            wallpaperBlurMode = WallpaperBlurMode.fromId(prefs[WALLPAPER_BLUR_MODE]),
            wallpaperBlurLevel = clampWallpaperBlurLevel(
                prefs[WALLPAPER_BLUR_LEVEL] ?: DEFAULT_WALLPAPER_BLUR_LEVEL,
            ),
            homeWidgetCount = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW]).size,
            overlayWidgetCount = parseStoredOverlayWidgets(prefs[OVERLAY_WIDGETS_RAW]).size,
            allowHomeRotation = prefs[ALLOW_HOME_ROTATION],
        )
    }.distinctUntilChanged()

    private fun textScaleOf(prefs: Preferences): Float =
        clampTextScalePercent(prefs[TEXT_SIZE_SCALE] ?: DEFAULT_TEXT_SCALE_PERCENT) / 100f

    val homePrefs: Flow<HomePrefs> = dataStore.data.map { p ->
        val resolvedBottomBarMode = p[BOTTOM_BAR_MODE]?.let { BottomBarMode.fromId(it).id }
            ?: if (p[SHOW_GEMINI_BAR] == true) BottomBarMode.GEMINI.id else BottomBarMode.NONE.id
        val resolvedFavoritesDisplayMode = p[FAVORITES_DISPLAY_MODE]?.let { FavoritesDisplayMode.fromId(it) }
            ?: if (p[SHOW_FAVORITE_LABELS] == false) FavoritesDisplayMode.ICONS_ONLY else FavoritesDisplayMode.DEFAULT
        val textScale = textScaleOf(p)
        val customWebSearchUrl = normalizeCustomWebSearchUrl(p[CUSTOM_WEB_SEARCH_URL])
        val storedWebSearchEngine = WebSearchEngine.fromId(p[WEB_SEARCH_ENGINE])
        val resolvedWebSearchEngine = if (
            storedWebSearchEngine == WebSearchEngine.CUSTOM && customWebSearchUrl == null
        ) {
            WebSearchEngine.DUCKDUCKGO
        } else {
            storedWebSearchEngine
        }
        HomePrefs(
            hideStatusBar = p[HIDE_STATUS_BAR] ?: true,
            hideNavBar = p[HIDE_NAV_BAR] ?: true,
            leftHandMode = p[LEFT_HAND_MODE] ?: false,
            alphabetOnBothSides = p[ALPHABET_ON_BOTH_SIDES] ?: false,
            alphabetRightSideOnly = p[ALPHABET_RIGHT_SIDE_ONLY] ?: true,
            alphabetEdgeSizeDp = (p[ALPHABET_EDGE_SIZE_DP] ?: 32).coerceIn(16, 64),
            allowHomeRotation = p[ALLOW_HOME_ROTATION],
            twoColumnLayout = p[TWO_COLUMN_LAYOUT],
            homeSidePaddingOffsetDp = (p[HOME_SIDE_PADDING_OFFSET_DP] ?: 0).coerceIn(
                HOME_SIDE_PADDING_OFFSET_MIN_DP,
                HOME_SIDE_PADDING_OFFSET_MAX_DP,
            ),
            textSizeScale = textScale,
            separateTextSizes = p[SEPARATE_TEXT_SIZES] ?: false,
            homeTextSizeSp = p[HOME_TEXT_SIZE_SP]?.let(::clampAreaTextSp) ?: areaTextSpForScale(textScale),
            drawerTextSizeSp = p[DRAWER_TEXT_SIZE_SP]?.let(::clampAreaTextSp) ?: areaTextSpForScale(textScale),
            homeIconSizeDp = clampIconSizeDp(p[HOME_ICON_SIZE_DP] ?: DEFAULT_ICON_SIZE_DP),
            drawerIconSizeDp = clampIconSizeDp(p[DRAWER_ICON_SIZE_DP] ?: DEFAULT_ICON_SIZE_DP),
            showMediaWidget = p[SHOW_MEDIA_WIDGET] ?: true,
            mediaWidgetStyle = MediaWidgetStyle.fromId(p[MEDIA_WIDGET_STYLE]).id,
            mediaWidgetHeight = MediaWidgetHeight.fromId(p[MEDIA_WIDGET_HEIGHT]).id,
            iconPackPackage = p[ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
            clockFontPreset = ClockFontPreset.fromId(p[CLOCK_FONT_PRESET]).id,
            clockFontWeight = p[CLOCK_FONT_WEIGHT]?.let { ClockFontWeight.fromId(it).id }
                ?: if (p[CLOCK_FONT_PRESET] == ClockFontPreset.LEGACY_JOSEFIN_LIGHT_ID) {
                    ClockFontWeight.LIGHT.id
                } else {
                    ClockFontWeight.BOLD.id
                },
            clockFontCustomName = p[CLOCK_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() },
            appFontPreset = AppFontPreset.fromId(p[APP_FONT_PRESET]).id,
            appFontCustomName = p[APP_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() },
            showNotificationPreviews = p[SHOW_NOTIFICATION_PREVIEWS] ?: true,
            notificationBadgeStyle = NotificationBadgeStyle.fromId(p[NOTIFICATION_BADGE_STYLE]).id,
            inlineNotificationsFavorites = p[INLINE_NOTIFICATIONS_FAVORITES] ?: false,
            inlineNotificationsFolders = p[INLINE_NOTIFICATIONS_FOLDERS] ?: false,
            inlineNotificationsAppList = p[INLINE_NOTIFICATIONS_APP_LIST] ?: false,
            dynamicColor = p[DYNAMIC_COLOR] ?: false,
            glassControls = p[GLASS_CONTROLS] ?: false,
            wallpaperDimPercent = clampWallpaperDimPercent(p[WALLPAPER_DIM_PERCENT] ?: 0),
            wallpaperNightDimEnabled = p[WALLPAPER_NIGHT_DIM_ENABLED] ?: false,
            wallpaperNightDimPercent = clampWallpaperNightDimPercent(
                p[WALLPAPER_NIGHT_DIM_PERCENT] ?: DEFAULT_WALLPAPER_NIGHT_DIM_PERCENT,
            ),
            wallpaperNightDimStartMinutes = clampTimeOfDayMinutes(
                p[WALLPAPER_NIGHT_DIM_START_MINUTES] ?: DEFAULT_WALLPAPER_NIGHT_DIM_START_MINUTES,
            ),
            wallpaperNightDimEndMinutes = clampTimeOfDayMinutes(
                p[WALLPAPER_NIGHT_DIM_END_MINUTES] ?: DEFAULT_WALLPAPER_NIGHT_DIM_END_MINUTES,
            ),
            wallpaperBlurMode = WallpaperBlurMode.fromId(p[WALLPAPER_BLUR_MODE]).id,
            wallpaperBlurLevel = clampWallpaperBlurLevel(p[WALLPAPER_BLUR_LEVEL] ?: DEFAULT_WALLPAPER_BLUR_LEVEL),
            clockStyle = p[CLOCK_STYLE] ?: ClockStyle.OUTLINE.id,
            clockFormat = ClockFormat.fromId(p[CLOCK_FORMAT]).id,
            showClock = p[SHOW_CLOCK] ?: true,
            showDate = p[SHOW_DATE] ?: true,
            showNextAlarm = p[SHOW_NEXT_ALARM] ?: true,
            clockPositionPercent = (p[CLOCK_POSITION_PERCENT] ?: DEFAULT_CLOCK_POSITION_PERCENT)
                .coerceIn(MIN_CLOCK_POSITION_PERCENT, MAX_CLOCK_POSITION_PERCENT),
            showGeminiBar = resolvedBottomBarMode == BottomBarMode.GEMINI.id,
            doubleTapToLock = p[DOUBLE_TAP_TO_LOCK] ?: false,
            showAlphabetOnHome = p[SHOW_ALPHABET_ON_HOME] ?: false,
            alphabetRailPositionPercent = (p[ALPHABET_RAIL_POSITION_PERCENT] ?: 50).coerceIn(0, 100),
            listSidePaddingDp = clampListSidePaddingDp(p[LIST_SIDE_PADDING_DP] ?: DEFAULT_LIST_SIDE_PADDING_DP),
            bottomBarMode = resolvedBottomBarMode,
            assistantAppKey = p[ASSISTANT_APP_KEY]?.takeIf { it.isNotBlank() && it.contains('|') },
            calendarAppKey = p[CALENDAR_APP_KEY]?.takeIf { it.isNotBlank() && it.contains('|') },
            showWeather = p[SHOW_WEATHER] ?: false,
            weatherTempUnit = WeatherTempUnit.fromId(p[WEATHER_TEMP_UNIT]).id,
            weatherAppKey = p[WEATHER_APP_KEY]?.takeIf { it.isNotBlank() && it.contains('|') },
            headerSystemMetrics = SystemInfoMetric.parseEnabled(p[HEADER_SYSTEM_METRICS]),
            headerActiveSystemMetric = SystemInfoMetric.fromId(p[HEADER_ACTIVE_SYSTEM_METRIC])?.id
                ?: SystemInfoMetric.BATTERY.id,
            searchWeb = p[SEARCH_WEB] ?: true,
            webSearchEngine = resolvedWebSearchEngine.id,
            customWebSearchUrl = customWebSearchUrl,
            searchAssistant = p[SEARCH_ASSISTANT] ?: true,
            assistantSearchEngine = AssistantSearchEngine.fromId(p[ASSISTANT_SEARCH_ENGINE]).id,
            searchContacts = p[SEARCH_CONTACTS] ?: false,
            searchFileFolders = p[SEARCH_FILE_FOLDERS] ?: emptySet(),
            swipeUpAction = parseHomeSwipeAction(p[SWIPE_UP_ACTION])?.toStorageValue(),
            swipeDownAction = parseHomeSwipeAction(p[SWIPE_DOWN_ACTION])?.toStorageValue(),
            swipeRightAction = parseHomeSwipeAction(p[SWIPE_RIGHT_ACTION])?.toStorageValue(),
            swipeLeftAction = parseHomeSwipeAction(p[SWIPE_LEFT_ACTION])?.toStorageValue(),
            showHomeWidgets = p[SHOW_HOME_WIDGETS] ?: true,
            showQuickChips = p[SHOW_QUICK_CHIPS] ?: false,
            quickChips = parseQuickChips(p[QUICK_CHIPS_RAW]),
            quickChipsPlacement = QuickChipsPlacement.fromId(p[QUICK_CHIPS_PLACEMENT]).id,
            quickChipsShape = QuickChipsShape.fromId(p[QUICK_CHIPS_SHAPE]).id,
            quickChipsAlignment = QuickChipsAlignment.fromId(p[QUICK_CHIPS_ALIGNMENT]).id,
            quickChipsDisplayMode = QuickChipsDisplayMode.fromId(p[QUICK_CHIPS_DISPLAY_MODE]).id,
            showQuickButton = p[SHOW_QUICK_BUTTON] ?: false,
            quickButtonTapAction = QuickButtonAction.fromStorageValue(
                p[QUICK_BUTTON_TAP_ACTION],
                DEFAULT_QUICK_BUTTON_TAP,
            ).toStorageValue(),
            quickButtonSwipeUpAction = QuickButtonAction.fromStorageValue(
                p[QUICK_BUTTON_SWIPE_UP_ACTION],
                DEFAULT_QUICK_BUTTON_SWIPE_UP,
            ).toStorageValue(),
            quickButtonLongPressAction = QuickButtonAction.fromStorageValue(
                p[QUICK_BUTTON_LONG_PRESS_ACTION],
                DEFAULT_QUICK_BUTTON_LONG_PRESS,
            ).toStorageValue(),
            mutedHubPackages = p[MUTED_HUB_PACKAGES] ?: emptySet(),
            hiddenCalendarIds = (p[HIDDEN_CALENDAR_IDS] ?: emptySet())
                .mapNotNullTo(HashSet()) { it.toLongOrNull() },
            showFavoriteLabels = resolvedFavoritesDisplayMode.showLabel,
            favoritesDisplayMode = resolvedFavoritesDisplayMode.id,
            drawerDisplayMode = FavoritesDisplayMode.fromId(p[DRAWER_DISPLAY_MODE]).id,
            searchDisplayMode = FavoritesDisplayMode.fromId(p[SEARCH_DISPLAY_MODE]).id,
            favoritesSpacing = FavoritesSpacing.fromId(p[FAVORITES_SPACING]).id,
            showFavoritesOnHome = p[SHOW_FAVORITES_ON_HOME] ?: true,
            drawerFoldersMode = DrawerFoldersMode.fromId(p[DRAWER_FOLDERS_MODE]).id,
            folderIconStyle = FolderIconStyle.fromId(p[FOLDER_ICON_STYLE]).id,
            folderOpenStyle = FolderOpenStyle.fromId(p[FOLDER_OPEN_STYLE]).id,
            homeWidgets = parseStoredHomeWidgets(p[HOME_WIDGETS_RAW]),
            overlayWidgets = parseStoredOverlayWidgets(p[OVERLAY_WIDGETS_RAW]),
            widgetCarouselHeight = WidgetCarouselHeight.fromId(p[WIDGET_CAROUSEL_HEIGHT]).id,
            widgetMonochromeTheme = p[WIDGET_MONOCHROME_THEME] ?: true,
            widgetCornerRadiusDp = p[WIDGET_CORNER_RADIUS_DP]?.let(::clampWidgetCornerRadiusDp)
                ?: WIDGET_CORNER_RADIUS_AUTO,
            recentInstallsClearedAtMs = (p[RECENT_INSTALLS_CLEARED_AT_MS] ?: 0L).coerceAtLeast(0L),
            mindfulDelayEnabled = p[MINDFUL_DELAY_ENABLED] ?: false,
            mindfulDelaySeconds = clampMindfulDelaySeconds(p[MINDFUL_DELAY_SECONDS] ?: DEFAULT_MINDFUL_DELAY_SECONDS),
            mindfulDelayAppKeys = p[MINDFUL_DELAY_APP_KEYS] ?: emptySet(),
            standbyShowDate = p[STANDBY_SHOW_DATE] ?: true,
            standbyShowNextAlarm = p[STANDBY_SHOW_NEXT_ALARM] ?: true,
            standbySystemMetrics = SystemInfoMetric.parseEnabled(p[STANDBY_SYSTEM_METRICS]),
            standbyShowTimeline = p[STANDBY_SHOW_TIMELINE] ?: true,
            standbyShowMedia = p[STANDBY_SHOW_MEDIA] ?: true,
            standbyNightMode = StandbyNightMode.fromId(p[STANDBY_NIGHT_MODE]).id,
            standbyHideTimelineWhenLocked = p[STANDBY_HIDE_TIMELINE_WHEN_LOCKED] ?: false,
        )
    }.distinctUntilChanged()

    suspend fun setHideStatusBar(hide: Boolean) {
        dataStore.edit { it[HIDE_STATUS_BAR] = hide }
    }

    suspend fun setHideNavBar(hide: Boolean) {
        dataStore.edit { it[HIDE_NAV_BAR] = hide }
    }

    suspend fun setLeftHandMode(enabled: Boolean) {
        dataStore.edit { it[LEFT_HAND_MODE] = enabled }
    }

    suspend fun setAlphabetOnBothSides(enabled: Boolean) {
        dataStore.edit { it[ALPHABET_ON_BOTH_SIDES] = enabled }
    }

    suspend fun setAlphabetRightSideOnly(enabled: Boolean) {
        dataStore.edit { it[ALPHABET_RIGHT_SIDE_ONLY] = enabled }
    }

    suspend fun setAlphabetEdgeSizeDp(sizeDp: Int) {
        dataStore.edit { it[ALPHABET_EDGE_SIZE_DP] = sizeDp.coerceIn(16, 64) }
    }

    suspend fun setAllowHomeRotation(enabled: Boolean) {
        dataStore.edit { it[ALLOW_HOME_ROTATION] = enabled }
    }

    suspend fun setTwoColumnLayout(enabled: Boolean) {
        dataStore.edit { it[TWO_COLUMN_LAYOUT] = enabled }
    }

    suspend fun setHomeSidePaddingOffset(dp: Int) {
        dataStore.edit {
            it[HOME_SIDE_PADDING_OFFSET_DP] = dp.coerceIn(
                HOME_SIDE_PADDING_OFFSET_MIN_DP,
                HOME_SIDE_PADDING_OFFSET_MAX_DP,
            )
        }
    }

    suspend fun setTextSizeScale(scalePercent: Int) {
        dataStore.edit { it[TEXT_SIZE_SCALE] = clampTextScalePercent(scalePercent) }
    }

    /**
     * Turning separate sizes on saves the sizes Home and the drawer show at that moment, so
     * nothing changes on screen and later app text changes no longer move them.
     */
    suspend fun setSeparateTextSizes(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SEPARATE_TEXT_SIZES] = enabled
            if (enabled) {
                val current = areaTextSpForScale(textScaleOf(prefs))
                if (prefs[HOME_TEXT_SIZE_SP] == null) prefs[HOME_TEXT_SIZE_SP] = current
                if (prefs[DRAWER_TEXT_SIZE_SP] == null) prefs[DRAWER_TEXT_SIZE_SP] = current
            }
        }
    }

    suspend fun setHomeTextSizeSp(sp: Int) {
        dataStore.edit { it[HOME_TEXT_SIZE_SP] = clampAreaTextSp(sp) }
    }

    suspend fun setDrawerTextSizeSp(sp: Int) {
        dataStore.edit { it[DRAWER_TEXT_SIZE_SP] = clampAreaTextSp(sp) }
    }

    suspend fun setHomeIconSizeDp(dp: Int) {
        dataStore.edit { it[HOME_ICON_SIZE_DP] = clampIconSizeDp(dp) }
    }

    suspend fun setDrawerIconSizeDp(dp: Int) {
        dataStore.edit { it[DRAWER_ICON_SIZE_DP] = clampIconSizeDp(dp) }
    }

    suspend fun setShowMediaWidget(show: Boolean) {
        dataStore.edit { it[SHOW_MEDIA_WIDGET] = show }
    }

    suspend fun setMediaWidgetStyle(style: MediaWidgetStyle) {
        dataStore.edit { it[MEDIA_WIDGET_STYLE] = style.id }
    }

    suspend fun setMediaWidgetHeight(height: MediaWidgetHeight) {
        dataStore.edit { it[MEDIA_WIDGET_HEIGHT] = height.id }
    }

    suspend fun setIconPackPackage(packageName: String?) {
        dataStore.edit { prefs ->
            val trimmed = packageName?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                prefs.remove(ICON_PACK_PACKAGE)
            } else {
                prefs[ICON_PACK_PACKAGE] = trimmed
            }
        }
    }

    suspend fun setClockFont(presetId: String, customName: String? = null) {
        val resolved = ClockFontPreset.fromId(presetId)
        dataStore.edit { prefs ->
            prefs[CLOCK_FONT_PRESET] = resolved.id
            val trimmedCustom = customName?.trim().orEmpty()
            if (trimmedCustom.isNotEmpty()) {
                prefs[CLOCK_FONT_CUSTOM_NAME] = trimmedCustom
            } else if (resolved != ClockFontPreset.CUSTOM) {
                // Preserve existing custom font display name unless switching away only leaves it untouched
            }
        }
    }

    suspend fun setClockFontWeight(weightId: String) {
        dataStore.edit { it[CLOCK_FONT_WEIGHT] = ClockFontWeight.fromId(weightId).id }
    }

    suspend fun setAppFont(presetId: String, customName: String? = null) {
        val resolved = AppFontPreset.fromId(presetId)
        dataStore.edit { prefs ->
            prefs[APP_FONT_PRESET] = resolved.id
            val trimmedCustom = customName?.trim().orEmpty()
            if (trimmedCustom.isNotEmpty()) {
                prefs[APP_FONT_CUSTOM_NAME] = trimmedCustom
            }
        }
    }

    suspend fun setShowNotificationPreviews(show: Boolean) {
        dataStore.edit { it[SHOW_NOTIFICATION_PREVIEWS] = show }
    }

    suspend fun setNotificationBadgeStyle(style: NotificationBadgeStyle) {
        dataStore.edit { it[NOTIFICATION_BADGE_STYLE] = style.id }
    }

    suspend fun setInlineNotificationsFavorites(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_FAVORITES] = enabled }
    }

    suspend fun setInlineNotificationsFolders(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_FOLDERS] = enabled }
    }

    suspend fun setInlineNotificationsAppList(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_APP_LIST] = enabled }
    }

    suspend fun setWallpaperDimPercent(percent: Int) {
        dataStore.edit { it[WALLPAPER_DIM_PERCENT] = clampWallpaperDimPercent(percent) }
    }

    suspend fun setWallpaperBlurMode(mode: WallpaperBlurMode) {
        dataStore.edit { it[WALLPAPER_BLUR_MODE] = mode.id }
    }

    suspend fun setWallpaperBlurLevel(level: Int) {
        dataStore.edit { it[WALLPAPER_BLUR_LEVEL] = clampWallpaperBlurLevel(level) }
    }

    suspend fun setWallpaperNightDimEnabled(enabled: Boolean) {
        dataStore.edit { it[WALLPAPER_NIGHT_DIM_ENABLED] = enabled }
    }

    suspend fun setWallpaperNightDimPercent(percent: Int) {
        dataStore.edit { it[WALLPAPER_NIGHT_DIM_PERCENT] = clampWallpaperNightDimPercent(percent) }
    }

    suspend fun setWallpaperNightDimStartMinutes(minutes: Int) {
        dataStore.edit { it[WALLPAPER_NIGHT_DIM_START_MINUTES] = clampTimeOfDayMinutes(minutes) }
    }

    suspend fun setWallpaperNightDimEndMinutes(minutes: Int) {
        dataStore.edit { it[WALLPAPER_NIGHT_DIM_END_MINUTES] = clampTimeOfDayMinutes(minutes) }
    }

    suspend fun setListSidePaddingDp(dp: Int) {
        dataStore.edit { it[LIST_SIDE_PADDING_DP] = clampListSidePaddingDp(dp) }
    }

    suspend fun setClockStyle(styleId: String) {
        dataStore.edit { it[CLOCK_STYLE] = ClockStyle.fromId(styleId).id }
    }

    suspend fun setClockFormat(formatId: String) {
        dataStore.edit { it[CLOCK_FORMAT] = ClockFormat.fromId(formatId).id }
    }

    suspend fun setShowClock(show: Boolean) {
        dataStore.edit { it[SHOW_CLOCK] = show }
    }

    suspend fun setClockPositionPercent(percent: Int) {
        dataStore.edit {
            it[CLOCK_POSITION_PERCENT] = percent.coerceIn(
                MIN_CLOCK_POSITION_PERCENT,
                MAX_CLOCK_POSITION_PERCENT,
            )
        }
    }

    suspend fun setShowGeminiBar(show: Boolean) {
        dataStore.edit {
            it[SHOW_GEMINI_BAR] = show
            it[BOTTOM_BAR_MODE] = if (show) BottomBarMode.GEMINI.id else BottomBarMode.NONE.id
        }
    }

    suspend fun setSearchContacts(enabled: Boolean) {
        dataStore.edit { it[SEARCH_CONTACTS] = enabled }
    }

    suspend fun addSearchFileFolder(treeUri: String) {
        val clean = treeUri.trim()
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[SEARCH_FILE_FOLDERS] ?: emptySet()
            if (clean in current || current.size >= MAX_SEARCH_FILE_FOLDERS) return@edit
            prefs[SEARCH_FILE_FOLDERS] = current + clean
        }
    }

    suspend fun removeSearchFileFolder(treeUri: String) {
        dataStore.edit { prefs ->
            val current = prefs[SEARCH_FILE_FOLDERS] ?: return@edit
            val updated = current - treeUri
            if (updated.isEmpty()) {
                prefs.remove(SEARCH_FILE_FOLDERS)
            } else {
                prefs[SEARCH_FILE_FOLDERS] = updated
            }
        }
    }

    suspend fun setDoubleTapToLock(enabled: Boolean) {
        dataStore.edit { it[DOUBLE_TAP_TO_LOCK] = enabled }
    }

    suspend fun setShowAlphabetOnHome(show: Boolean) {
        dataStore.edit { it[SHOW_ALPHABET_ON_HOME] = show }
    }

    suspend fun setAlphabetRailPositionPercent(percent: Int) {
        dataStore.edit { it[ALPHABET_RAIL_POSITION_PERCENT] = percent.coerceIn(0, 100) }
    }

    suspend fun setBottomBarMode(modeId: String) {
        val resolved = BottomBarMode.fromId(modeId)
        dataStore.edit {
            it[BOTTOM_BAR_MODE] = resolved.id
            it[SHOW_GEMINI_BAR] = resolved == BottomBarMode.GEMINI
        }
    }

    suspend fun setSearchWeb(enabled: Boolean) {
        dataStore.edit { it[SEARCH_WEB] = enabled }
    }

    suspend fun setWebSearchEngine(engineId: String) {
        val resolved = WebSearchEngine.fromId(engineId)
        dataStore.edit { prefs ->
            val hasValidCustomUrl = normalizeCustomWebSearchUrl(prefs[CUSTOM_WEB_SEARCH_URL]) != null
            prefs[WEB_SEARCH_ENGINE] = if (resolved == WebSearchEngine.CUSTOM && !hasValidCustomUrl) {
                WebSearchEngine.DUCKDUCKGO.id
            } else {
                resolved.id
            }
        }
    }

    /** Saves a validated custom URL template and selects it as the active web search engine. */
    suspend fun setCustomWebSearchEngine(urlTemplate: String) {
        val clean = normalizeCustomWebSearchUrl(urlTemplate) ?: return
        dataStore.edit { prefs ->
            prefs[CUSTOM_WEB_SEARCH_URL] = clean
            prefs[WEB_SEARCH_ENGINE] = WebSearchEngine.CUSTOM.id
        }
    }

    suspend fun setSearchAssistant(enabled: Boolean) {
        dataStore.edit { it[SEARCH_ASSISTANT] = enabled }
    }

    suspend fun setAssistantSearchEngine(engineId: String) {
        dataStore.edit { it[ASSISTANT_SEARCH_ENGINE] = AssistantSearchEngine.fromId(engineId).id }
    }

    /** Null puts [direction] back on its default action. */
    suspend fun setHomeSwipeAction(direction: HomeSwipeDirection, action: QuickButtonAction?) {
        val key = when (direction) {
            HomeSwipeDirection.UP -> SWIPE_UP_ACTION
            HomeSwipeDirection.DOWN -> SWIPE_DOWN_ACTION
            HomeSwipeDirection.LEFT -> SWIPE_LEFT_ACTION
            HomeSwipeDirection.RIGHT -> SWIPE_RIGHT_ACTION
        }
        dataStore.edit { prefs ->
            val value = action?.toStorageValue()
            if (value == null) {
                prefs.remove(key)
            } else {
                prefs[key] = value
            }
        }
    }

    suspend fun setAppHidden(appKey: String, hidden: Boolean) {
        if (appKey.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_APP_KEYS] ?: emptySet()
            val updated = if (hidden) current + appKey else current - appKey
            if (updated.isEmpty()) {
                prefs.remove(HIDDEN_APP_KEYS)
            } else {
                prefs[HIDDEN_APP_KEYS] = updated
            }
        }
    }

    /** Saves [label] as the name of [appKey]; a blank label restores the system name. */
    suspend fun setCustomAppLabel(appKey: String, label: String?) {
        if (appKey.isBlank()) return
        val clean = label?.let(::sanitizeCustomAppLabel).orEmpty()
        dataStore.edit { prefs ->
            val current = decodeCustomAppLabels(prefs[CUSTOM_APP_LABELS] ?: emptySet())
            val updated = if (clean.isEmpty()) current - appKey else current + (appKey to clean)
            if (updated.isEmpty()) {
                prefs.remove(CUSTOM_APP_LABELS)
            } else {
                prefs[CUSTOM_APP_LABELS] = encodeCustomAppLabels(updated)
            }
        }
    }

    /** Saves the icon picked for [appKey]; null goes back to the icon pack default. */
    suspend fun setCustomAppIcon(appKey: String, overrideId: String?) {
        if (appKey.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodeAppKeyValues(prefs[CUSTOM_APP_ICONS] ?: emptySet())
            val updated = if (overrideId.isNullOrBlank()) current - appKey else current + (appKey to overrideId)
            if (updated.isEmpty()) {
                prefs.remove(CUSTOM_APP_ICONS)
            } else {
                prefs[CUSTOM_APP_ICONS] = encodeAppKeyValues(updated)
            }
        }
    }

    suspend fun setShowHomeWidgets(show: Boolean) {
        dataStore.edit { it[SHOW_HOME_WIDGETS] = show }
    }

    suspend fun setShowQuickChips(show: Boolean) {
        dataStore.edit { it[SHOW_QUICK_CHIPS] = show }
    }

    suspend fun setQuickChips(chips: List<QuickChip>) {
        dataStore.edit { it[QUICK_CHIPS_RAW] = serializeQuickChips(chips) }
    }

    suspend fun setQuickChipsStyle(
        placement: QuickChipsPlacement,
        shape: QuickChipsShape,
        alignment: QuickChipsAlignment,
        displayMode: QuickChipsDisplayMode = QuickChipsDisplayMode.DEFAULT,
    ) {
        dataStore.edit { prefs ->
            prefs[QUICK_CHIPS_PLACEMENT] = placement.id
            prefs[QUICK_CHIPS_SHAPE] = shape.id
            prefs[QUICK_CHIPS_ALIGNMENT] = alignment.id
            prefs[QUICK_CHIPS_DISPLAY_MODE] = displayMode.id
        }
    }

    suspend fun setShowQuickButton(show: Boolean) {
        dataStore.edit { it[SHOW_QUICK_BUTTON] = show }
    }

    suspend fun setQuickButtonTapAction(action: QuickButtonAction) {
        dataStore.edit { it[QUICK_BUTTON_TAP_ACTION] = action.toStorageValue() }
    }

    suspend fun setQuickButtonSwipeUpAction(action: QuickButtonAction) {
        dataStore.edit { it[QUICK_BUTTON_SWIPE_UP_ACTION] = action.toStorageValue() }
    }

    suspend fun setQuickButtonLongPressAction(action: QuickButtonAction) {
        dataStore.edit { it[QUICK_BUTTON_LONG_PRESS_ACTION] = action.toStorageValue() }
    }

    suspend fun setAssistantAppKey(appKey: String?) {
        val clean = appKey?.trim()?.takeIf { it.isNotEmpty() && it.contains('|') }
        dataStore.edit { prefs ->
            if (clean == null) prefs.remove(ASSISTANT_APP_KEY) else prefs[ASSISTANT_APP_KEY] = clean
        }
    }

    val weatherSnapshot: Flow<WeatherSnapshot?> = dataStore.data
        .map { p ->
            if (p[SHOW_WEATHER] == true) deserializeWeatherSnapshot(p[WEATHER_SNAPSHOT_RAW]) else null
        }
        .distinctUntilChanged()

    suspend fun isWeatherEnabledOnce(): Boolean =
        dataStore.data.first()[SHOW_WEATHER] ?: false

    suspend fun setShowWeather(show: Boolean) {
        dataStore.edit { prefs ->
            prefs[SHOW_WEATHER] = show
            if (!show) prefs.remove(WEATHER_SNAPSHOT_RAW)
        }
    }

    suspend fun setWeatherTempUnit(unit: WeatherTempUnit) {
        dataStore.edit { it[WEATHER_TEMP_UNIT] = unit.id }
    }

    suspend fun setWeatherAppKey(appKey: String?) {
        val clean = appKey?.trim()?.takeIf { it.isNotEmpty() && it.contains('|') }
        dataStore.edit { prefs ->
            if (clean == null) prefs.remove(WEATHER_APP_KEY) else prefs[WEATHER_APP_KEY] = clean
        }
    }

    suspend fun setWeatherSnapshot(snapshot: WeatherSnapshot?) {
        dataStore.edit { prefs ->
            if (snapshot == null) {
                prefs.remove(WEATHER_SNAPSHOT_RAW)
            } else {
                prefs[WEATHER_SNAPSHOT_RAW] = serializeWeatherSnapshot(snapshot)
            }
        }
    }

    suspend fun setHeaderSystemMetrics(metrics: List<SystemInfoMetric>) {
        dataStore.edit { prefs ->
            prefs[HEADER_SYSTEM_METRICS] = SystemInfoMetric.encodeEnabled(metrics)
        }
    }

    suspend fun setHeaderActiveSystemMetric(metric: SystemInfoMetric) {
        dataStore.edit { prefs ->
            prefs[HEADER_ACTIVE_SYSTEM_METRIC] = metric.id
        }
    }

    suspend fun setCalendarAppKey(appKey: String?) {
        val clean = appKey?.trim()?.takeIf { it.isNotEmpty() && it.contains('|') }
        dataStore.edit { prefs ->
            if (clean == null) prefs.remove(CALENDAR_APP_KEY) else prefs[CALENDAR_APP_KEY] = clean
        }
    }

    suspend fun setHubPackageMuted(packageName: String, muted: Boolean) {
        if (packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[MUTED_HUB_PACKAGES] ?: emptySet()
            val updated = if (muted) current + packageName else current - packageName
            if (updated.isEmpty()) {
                prefs.remove(MUTED_HUB_PACKAGES)
            } else {
                prefs[MUTED_HUB_PACKAGES] = updated
            }
        }
    }

    suspend fun setCalendarHidden(calendarId: Long, hidden: Boolean) {
        val key = calendarId.toString()
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_CALENDAR_IDS] ?: emptySet()
            val updated = if (hidden) current + key else current - key
            if (updated.isEmpty()) {
                prefs.remove(HIDDEN_CALENDAR_IDS)
            } else {
                prefs[HIDDEN_CALENDAR_IDS] = updated
            }
        }
    }

    suspend fun setHiddenCalendarIds(ids: Set<Long>) {
        dataStore.edit { prefs ->
            if (ids.isEmpty()) {
                prefs.remove(HIDDEN_CALENDAR_IDS)
            } else {
                prefs[HIDDEN_CALENDAR_IDS] = ids.mapTo(HashSet()) { it.toString() }
            }
        }
    }

    suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { prefs ->
            prefs[FAVORITES_DISPLAY_MODE] = mode.id
            prefs[SHOW_FAVORITE_LABELS] = mode.showLabel
        }
    }

    suspend fun setDrawerDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { it[DRAWER_DISPLAY_MODE] = mode.id }
    }

    suspend fun setSearchDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { it[SEARCH_DISPLAY_MODE] = mode.id }
    }

    suspend fun setFavoritesSpacing(spacing: FavoritesSpacing) {
        dataStore.edit { it[FAVORITES_SPACING] = spacing.id }
    }

    suspend fun setShowFavoritesOnHome(show: Boolean) {
        dataStore.edit { it[SHOW_FAVORITES_ON_HOME] = show }
    }

    suspend fun setDrawerFoldersMode(mode: DrawerFoldersMode) {
        dataStore.edit { it[DRAWER_FOLDERS_MODE] = mode.id }
    }

    suspend fun setFolderIconStyle(style: FolderIconStyle) {
        dataStore.edit { it[FOLDER_ICON_STYLE] = style.id }
    }

    suspend fun setFolderOpenStyle(style: FolderOpenStyle) {
        dataStore.edit { it[FOLDER_OPEN_STYLE] = style.id }
    }

    suspend fun setShowFavoriteLabels(show: Boolean) {
        setFavoritesDisplayMode(if (show) FavoritesDisplayMode.DEFAULT else FavoritesDisplayMode.ICONS_ONLY)
    }

    suspend fun setHomeWidgets(widgets: List<StoredHomeWidget>) {
        dataStore.edit { prefs ->
            val serialized = serializeStoredHomeWidgets(widgets)
            if (serialized.isEmpty()) {
                prefs.remove(HOME_WIDGETS_RAW)
            } else {
                prefs[HOME_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun addHomeWidget(widget: StoredHomeWidget) {
        if (widget.appWidgetId <= 0 || widget.packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW])
            if (current.any { it.appWidgetId == widget.appWidgetId } || current.size >= MAX_HOME_WIDGETS) {
                return@edit
            }
            prefs[HOME_WIDGETS_RAW] = serializeStoredHomeWidgets(current + widget)
        }
    }

    suspend fun removeHomeWidget(appWidgetId: Int) {
        dataStore.edit { prefs ->
            val updated = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW])
                .filterNot { it.appWidgetId == appWidgetId }
            val serialized = serializeStoredHomeWidgets(updated)
            if (serialized.isEmpty()) {
                prefs.remove(HOME_WIDGETS_RAW)
            } else {
                prefs[HOME_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun setOverlayWidgets(widgets: List<StoredOverlayWidget>) {
        dataStore.edit { prefs ->
            val serialized = serializeStoredOverlayWidgets(widgets)
            if (serialized.isEmpty()) {
                prefs.remove(OVERLAY_WIDGETS_RAW)
            } else {
                prefs[OVERLAY_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun addOverlayWidget(widget: StoredOverlayWidget) {
        if (widget.appWidgetId <= 0 || widget.packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = parseStoredOverlayWidgets(prefs[OVERLAY_WIDGETS_RAW])
            if (current.any { it.appWidgetId == widget.appWidgetId } || current.size >= MAX_OVERLAY_WIDGETS) {
                return@edit
            }
            prefs[OVERLAY_WIDGETS_RAW] = serializeStoredOverlayWidgets(current + widget)
        }
    }

    suspend fun removeOverlayWidget(appWidgetId: Int) {
        dataStore.edit { prefs ->
            val updated = parseStoredOverlayWidgets(prefs[OVERLAY_WIDGETS_RAW])
                .filterNot { it.appWidgetId == appWidgetId }
            val serialized = serializeStoredOverlayWidgets(updated)
            if (serialized.isEmpty()) {
                prefs.remove(OVERLAY_WIDGETS_RAW)
            } else {
                prefs[OVERLAY_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun setOverlayWidgetHeight(appWidgetId: Int, height: WidgetOverlayHeight) {
        dataStore.edit { prefs ->
            val current = parseStoredOverlayWidgets(prefs[OVERLAY_WIDGETS_RAW])
            val updated = current.map { widget ->
                if (widget.appWidgetId == appWidgetId) widget.copy(height = height) else widget
            }
            if (updated != current) {
                prefs[OVERLAY_WIDGETS_RAW] = serializeStoredOverlayWidgets(updated)
            }
        }
    }

    suspend fun setWidgetCarouselHeight(heightId: String) {
        dataStore.edit { it[WIDGET_CAROUSEL_HEIGHT] = WidgetCarouselHeight.fromId(heightId).id }
    }

    suspend fun setWidgetMonochromeTheme(enabled: Boolean) {
        dataStore.edit { it[WIDGET_MONOCHROME_THEME] = enabled }
    }

    suspend fun setWidgetCornerRadiusDp(radiusDp: Int) {
        dataStore.edit { it[WIDGET_CORNER_RADIUS_DP] = clampWidgetCornerRadiusDp(radiusDp) }
    }

    suspend fun setRecentInstallsClearedAtMs(timestampMs: Long) {
        val clamped = timestampMs.coerceAtLeast(0L)
        dataStore.edit { prefs ->
            if (clamped == 0L) {
                prefs.remove(RECENT_INSTALLS_CLEARED_AT_MS)
            } else {
                prefs[RECENT_INSTALLS_CLEARED_AT_MS] = clamped
            }
        }
    }

    suspend fun setMindfulDelayEnabled(enabled: Boolean) {
        dataStore.edit { it[MINDFUL_DELAY_ENABLED] = enabled }
    }

    suspend fun setMindfulDelaySeconds(seconds: Int) {
        dataStore.edit { it[MINDFUL_DELAY_SECONDS] = clampMindfulDelaySeconds(seconds) }
    }

    suspend fun setMindfulDelayAppKeys(appKeys: Set<String>) {
        dataStore.edit { prefs ->
            if (appKeys.isEmpty()) {
                prefs.remove(MINDFUL_DELAY_APP_KEYS)
            } else {
                prefs[MINDFUL_DELAY_APP_KEYS] = appKeys
            }
        }
    }

    suspend fun setShowDate(enabled: Boolean) {
        dataStore.edit { it[SHOW_DATE] = enabled }
    }

    suspend fun setShowNextAlarm(enabled: Boolean) {
        dataStore.edit { it[SHOW_NEXT_ALARM] = enabled }
    }

    suspend fun setStandbyShowDate(enabled: Boolean) {
        dataStore.edit { it[STANDBY_SHOW_DATE] = enabled }
    }

    suspend fun setStandbyShowNextAlarm(enabled: Boolean) {
        dataStore.edit { it[STANDBY_SHOW_NEXT_ALARM] = enabled }
    }

    suspend fun setStandbySystemMetrics(metrics: List<SystemInfoMetric>) {
        dataStore.edit { it[STANDBY_SYSTEM_METRICS] = SystemInfoMetric.encodeEnabled(metrics) }
    }

    suspend fun setStandbyShowTimeline(enabled: Boolean) {
        dataStore.edit { it[STANDBY_SHOW_TIMELINE] = enabled }
    }

    suspend fun setStandbyShowMedia(enabled: Boolean) {
        dataStore.edit { it[STANDBY_SHOW_MEDIA] = enabled }
    }

    suspend fun setStandbyNightMode(mode: StandbyNightMode) {
        dataStore.edit { it[STANDBY_NIGHT_MODE] = mode.id }
    }

    suspend fun setStandbyHideTimelineWhenLocked(enabled: Boolean) {
        dataStore.edit { it[STANDBY_HIDE_TIMELINE_WHEN_LOCKED] = enabled }
    }

    suspend fun setAppMindfulDelay(appKey: String, enabled: Boolean) {
        val clean = appKey.trim()
        val split = clean.lastIndexOf('|')
        if (split <= 0 || split >= clean.lastIndex) return
        if (clean.substring(0, split).isBlank() || clean.substring(split + 1).isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[MINDFUL_DELAY_APP_KEYS] ?: emptySet()
            val updated = if (enabled) current + clean else current - clean
            if (updated.isEmpty()) {
                prefs.remove(MINDFUL_DELAY_APP_KEYS)
            } else {
                prefs[MINDFUL_DELAY_APP_KEYS] = updated
            }
        }
    }

    /** The stored values as they are now, for a backup. */
    suspend fun snapshot(): Preferences = dataStore.data.first()

    /**
     * Restores a backup in one edit: every key in [ownedKeys] is cleared, then [values] are written,
     * so settings the backup does not set go back to their defaults.
     */
    suspend fun replaceValues(
        ownedKeys: Collection<Preferences.Key<*>>,
        values: Map<Preferences.Key<*>, Any>,
    ) {
        dataStore.edit { prefs ->
            ownedKeys.forEach { prefs -= it }
            values.forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                prefs[key as Preferences.Key<Any>] = value
            }
        }
    }
}
