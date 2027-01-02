package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.Preferences
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.ui.home.LARGE_SCREEN_SW_DP
import io.github.bonfiglioalessio.openlauncher.ui.home.rotationLockIsEnforced
import io.github.bonfiglioalessio.openlauncher.ui.theme.supportsDynamicColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.supportsWallpaperBlur

/** Where a [Setting] row lives: directly on a page, or under one of its section headers. */
internal sealed interface SettingsPlace {
    val page: SettingsPage
}

/** A screen of Settings. [parent] is the page that links to it; the hub has none. */
internal enum class SettingsPage(
    @param:StringRes val titleRes: Int,
    val parent: SettingsPage?,
) : SettingsPlace {
    HUB(R.string.settings, null),
    APPEARANCE(R.string.settings_section_appearance, HUB),
    HOME(R.string.settings_category_home, HUB),
    CLOCK(R.string.settings_clock_title, HOME),
    GESTURES(R.string.settings_category_gestures, HUB),
    APP_LIST(R.string.settings_category_app_list, HUB),
    SEARCH(R.string.settings_subsection_search, HUB),
    NOTIFICATIONS(R.string.settings_category_notifications, HUB),
    STANDBY(R.string.settings_standby_title, HUB),
    SYSTEM_AND_BACKUP(R.string.settings_category_system_backup, HUB),
    ;

    override val page: SettingsPage get() = this

    /** Steps from the hub: a deeper page slides in from the right, a shallower one from the left. */
    val depth: Int get() = generateSequence(parent) { it.parent }.count()
}

/** A titled group of rows on a [page]. */
internal enum class SettingsSection(
    @param:StringRes val titleRes: Int,
    override val page: SettingsPage,
) : SettingsPlace {
    STYLE(R.string.settings_subsection_style, SettingsPage.APPEARANCE),
    TEXT(R.string.settings_subsection_text, SettingsPage.APPEARANCE),
    SCREEN(R.string.settings_subsection_screen, SettingsPage.APPEARANCE),
    FOLDERS(R.string.settings_subsection_folders, SettingsPage.APPEARANCE),
    HOME_WIDGETS(R.string.settings_section_home_widgets, SettingsPage.HOME),
    FAVORITES(R.string.settings_section_favorites, SettingsPage.HOME),
    SYSTEM_BARS(R.string.settings_subsection_system_bars, SettingsPage.HOME),
    WIDE(R.string.settings_subsection_wide, SettingsPage.HOME),
    COMPLICATIONS(R.string.settings_subsection_complications, SettingsPage.CLOCK),
    GESTURES(R.string.settings_section_gestures, SettingsPage.GESTURES),
    QUICK_ACTIONS(R.string.settings_subsection_quick_actions, SettingsPage.GESTURES),
    ALPHABET(R.string.settings_subsection_alphabet, SettingsPage.APP_LIST),
    NOTIFICATIONS(R.string.settings_section_notifications, SettingsPage.NOTIFICATIONS),
    FOCUS(R.string.settings_section_focus, SettingsPage.NOTIFICATIONS),
    BACKUP(R.string.settings_section_backup, SettingsPage.SYSTEM_AND_BACKUP),
    SYSTEM(R.string.settings_section_system, SettingsPage.SYSTEM_AND_BACKUP),
    PERMISSIONS(R.string.settings_subsection_permissions, SettingsPage.SYSTEM_AND_BACKUP),
}

/** What a row needs to know about the device to tell whether it exists here. */
internal data class SettingsEnvironment(
    val sdkInt: Int,
    val smallestScreenWidthDp: Int,
    val screenWidthDp: Int,
) {
    /** Tablets, unfolded foldables and landscape phones get the wide-screen layout options. */
    val isWide: Boolean
        get() = smallestScreenWidthDp >= LARGE_SCREEN_SW_DP || screenWidthDp >= LARGE_SCREEN_SW_DP
}

/**
 * Every row of Settings, in the order it is shown. A row takes its title (and its description,
 * when that never changes) from here, so nothing can be added to a page without being listed:
 * this is what a deep link (`settings?focus=<id>`) points at.
 *
 * [parent] is the row to show instead while this one is hidden, usually the switch that reveals
 * it. [prefKeys] are the DataStore keys the row, or the editor it opens, writes.
 * [keywordsRes] are comma-separated words people may search it by that its texts do not say.
 * The prompts for a missing grant are not [isSearchable]: they come and go, and the Permissions
 * section always lists the same grants.
 */
internal enum class Setting(
    val place: SettingsPlace,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int? = null,
    val parent: Setting? = null,
    val prefKeys: List<Preferences.Key<*>> = emptyList(),
    @param:StringRes val keywordsRes: Int? = null,
    val isSearchable: Boolean = true,
    val isAvailable: (SettingsEnvironment) -> Boolean = { true },
) {
    // Appearance
    THEME(
        SettingsSection.STYLE,
        R.string.settings_theme,
        prefKeys = listOf(PrefsRepository.THEME_MODE),
        keywordsRes = R.string.settings_keywords_theme,
    ),
    DYNAMIC_COLOR(
        SettingsSection.STYLE,
        R.string.settings_dynamic_color,
        R.string.settings_dynamic_color_desc,
        prefKeys = listOf(PrefsRepository.DYNAMIC_COLOR),
        isAvailable = { supportsDynamicColor(it.sdkInt) },
    ),
    GLASS_CONTROLS(
        SettingsSection.STYLE,
        R.string.settings_glass_controls,
        R.string.settings_glass_controls_desc,
        prefKeys = listOf(PrefsRepository.GLASS_CONTROLS),
        keywordsRes = R.string.settings_keywords_glass_controls,
    ),
    ICON_PACK(
        SettingsSection.STYLE,
        R.string.settings_icon_pack,
        prefKeys = listOf(PrefsRepository.ICON_PACK_PACKAGE),
        keywordsRes = R.string.settings_keywords_icons,
    ),
    HOME_ICON_SIZE(
        SettingsSection.STYLE,
        R.string.settings_home_icon_size,
        prefKeys = listOf(PrefsRepository.HOME_ICON_SIZE_DP),
        keywordsRes = R.string.settings_keywords_text_size,
    ),
    DRAWER_ICON_SIZE(
        SettingsSection.STYLE,
        R.string.settings_drawer_icon_size,
        prefKeys = listOf(PrefsRepository.DRAWER_ICON_SIZE_DP),
        keywordsRes = R.string.settings_keywords_text_size,
    ),
    APP_FONT(
        SettingsSection.TEXT,
        R.string.settings_app_font,
        prefKeys = listOf(PrefsRepository.APP_FONT_PRESET, PrefsRepository.APP_FONT_CUSTOM_NAME),
        keywordsRes = R.string.settings_keywords_font,
    ),
    TEXT_SIZE(
        SettingsSection.TEXT,
        R.string.settings_text_size,
        prefKeys = listOf(PrefsRepository.TEXT_SIZE_SCALE),
        keywordsRes = R.string.settings_keywords_text_size,
    ),
    SEPARATE_TEXT_SIZES(
        SettingsSection.TEXT,
        R.string.settings_separate_text_sizes,
        R.string.settings_separate_text_sizes_desc,
        prefKeys = listOf(PrefsRepository.SEPARATE_TEXT_SIZES),
    ),
    HOME_TEXT_SIZE(
        SettingsSection.TEXT,
        R.string.settings_home_text_size,
        parent = SEPARATE_TEXT_SIZES,
        prefKeys = listOf(PrefsRepository.HOME_TEXT_SIZE_SP),
    ),
    DRAWER_TEXT_SIZE(
        SettingsSection.TEXT,
        R.string.settings_drawer_text_size,
        parent = SEPARATE_TEXT_SIZES,
        prefKeys = listOf(PrefsRepository.DRAWER_TEXT_SIZE_SP),
    ),
    WALLPAPER(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper,
        R.string.settings_wallpaper_desc,
        keywordsRes = R.string.settings_keywords_wallpaper,
    ),
    WALLPAPER_DIM(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_dim,
        R.string.settings_wallpaper_dim_desc,
        prefKeys = listOf(PrefsRepository.WALLPAPER_DIM_PERCENT),
    ),
    WALLPAPER_NIGHT_DIM(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_night_dim,
        R.string.settings_wallpaper_night_dim_desc,
        prefKeys = listOf(PrefsRepository.WALLPAPER_NIGHT_DIM_ENABLED),
    ),
    WALLPAPER_NIGHT_DIM_LEVEL(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_night_dim_level,
        parent = WALLPAPER_NIGHT_DIM,
        prefKeys = listOf(PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT),
    ),
    WALLPAPER_NIGHT_DIM_START(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_night_dim_start,
        parent = WALLPAPER_NIGHT_DIM,
        prefKeys = listOf(PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES),
    ),
    WALLPAPER_NIGHT_DIM_END(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_night_dim_end,
        parent = WALLPAPER_NIGHT_DIM,
        prefKeys = listOf(PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES),
    ),
    WALLPAPER_BLUR(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_blur,
        prefKeys = listOf(PrefsRepository.WALLPAPER_BLUR_MODE),
        keywordsRes = R.string.settings_keywords_wallpaper_blur,
        isAvailable = { supportsWallpaperBlur(it.sdkInt) },
    ),
    WALLPAPER_BLUR_LEVEL(
        SettingsSection.SCREEN,
        R.string.settings_wallpaper_blur_level,
        parent = WALLPAPER_BLUR,
        prefKeys = listOf(PrefsRepository.WALLPAPER_BLUR_LEVEL),
        isAvailable = { supportsWallpaperBlur(it.sdkInt) },
    ),
    LEFT_PADDING(
        SettingsSection.SCREEN,
        R.string.settings_left_padding,
        R.string.settings_left_padding_desc,
        prefKeys = listOf(PrefsRepository.LIST_SIDE_PADDING_DP),
        keywordsRes = R.string.settings_keywords_margin,
    ),
    FOLDER_ICON_STYLE(
        SettingsSection.FOLDERS,
        R.string.settings_folder_icon_style,
        prefKeys = listOf(PrefsRepository.FOLDER_ICON_STYLE),
    ),
    FOLDER_OPEN_STYLE(
        SettingsSection.FOLDERS,
        R.string.settings_folder_open_style,
        prefKeys = listOf(PrefsRepository.FOLDER_OPEN_STYLE),
    ),

    // Home
    CLOCK(SettingsPage.HOME, R.string.settings_clock_title),
    SHOW_HOME_WIDGETS(
        SettingsSection.HOME_WIDGETS,
        R.string.settings_show_home_widgets,
        R.string.settings_show_home_widgets_desc,
        prefKeys = listOf(PrefsRepository.SHOW_HOME_WIDGETS),
        keywordsRes = R.string.settings_keywords_agenda,
    ),
    CALENDARS(
        SettingsSection.HOME_WIDGETS,
        R.string.settings_calendars_title,
        prefKeys = listOf(PrefsRepository.HIDDEN_CALENDAR_IDS),
    ),
    CALENDAR_APP(
        SettingsSection.HOME_WIDGETS,
        R.string.settings_calendar_app,
        prefKeys = listOf(PrefsRepository.CALENDAR_APP_KEY),
    ),
    WIDGET_CAROUSEL(
        SettingsSection.HOME_WIDGETS,
        R.string.settings_widget_carousel,
        prefKeys = listOf(
            PrefsRepository.HOME_WIDGETS_RAW,
            PrefsRepository.WIDGET_CAROUSEL_HEIGHT,
            PrefsRepository.WIDGET_MONOCHROME_THEME,
            PrefsRepository.WIDGET_CORNER_RADIUS_DP,
        ),
    ),
    WIDGETS_PAGE(
        SettingsSection.HOME_WIDGETS,
        R.string.settings_widgets_page,
        prefKeys = listOf(PrefsRepository.OVERLAY_WIDGETS_RAW),
    ),
    SHOW_FAVORITES_ON_HOME(
        SettingsSection.FAVORITES,
        R.string.settings_show_favorites_on_home,
        R.string.settings_show_favorites_on_home_desc,
        prefKeys = listOf(PrefsRepository.SHOW_FAVORITES_ON_HOME),
    ),
    MANAGE_FAVORITES(SettingsSection.FAVORITES, R.string.settings_manage_favorites),
    FAVORITES_DISPLAY_MODE(
        SettingsSection.FAVORITES,
        R.string.settings_favorites_display_mode,
        // The older "show labels" switch is still read while no display mode has been chosen.
        prefKeys = listOf(PrefsRepository.FAVORITES_DISPLAY_MODE, PrefsRepository.SHOW_FAVORITE_LABELS),
    ),
    FAVORITES_SPACING(
        SettingsSection.FAVORITES,
        R.string.settings_favorites_spacing,
        prefKeys = listOf(PrefsRepository.FAVORITES_SPACING),
    ),
    MEDIA_WIDGET(
        SettingsPage.HOME,
        R.string.settings_media_widget,
        R.string.settings_media_widget_desc,
        prefKeys = listOf(PrefsRepository.SHOW_MEDIA_WIDGET),
        keywordsRes = R.string.settings_keywords_media,
    ),
    MEDIA_WIDGET_STYLE(
        SettingsPage.HOME,
        R.string.settings_media_widget_style,
        parent = MEDIA_WIDGET,
        prefKeys = listOf(PrefsRepository.MEDIA_WIDGET_STYLE, PrefsRepository.MEDIA_WIDGET_HEIGHT),
    ),
    HIDE_STATUS_BAR(
        SettingsSection.SYSTEM_BARS,
        R.string.settings_hide_status_bar,
        R.string.settings_hide_status_bar_desc,
        prefKeys = listOf(PrefsRepository.HIDE_STATUS_BAR),
        keywordsRes = R.string.settings_keywords_fullscreen,
    ),
    HIDE_NAV_BAR(
        SettingsSection.SYSTEM_BARS,
        R.string.settings_hide_nav_bar,
        R.string.settings_hide_nav_bar_desc,
        prefKeys = listOf(PrefsRepository.HIDE_NAV_BAR),
        keywordsRes = R.string.settings_keywords_fullscreen,
    ),
    ALLOW_ROTATION(
        SettingsSection.WIDE,
        R.string.settings_allow_rotation,
        R.string.settings_allow_rotation_desc,
        prefKeys = listOf(PrefsRepository.ALLOW_HOME_ROTATION),
        isAvailable = { rotationLockIsEnforced(it.smallestScreenWidthDp, it.sdkInt) },
    ),
    TWO_COLUMN(
        SettingsSection.WIDE,
        R.string.settings_two_column,
        R.string.settings_two_column_desc,
        prefKeys = listOf(PrefsRepository.TWO_COLUMN_LAYOUT),
        isAvailable = { it.isWide },
        keywordsRes = R.string.settings_keywords_tablet,
    ),
    HOME_SIDE_PADDING(
        SettingsSection.WIDE,
        R.string.settings_home_side_padding,
        R.string.settings_home_side_padding_desc,
        prefKeys = listOf(PrefsRepository.HOME_SIDE_PADDING_OFFSET_DP),
        isAvailable = { it.isWide },
    ),

    // Home → Clock
    SHOW_CLOCK(
        SettingsPage.CLOCK,
        R.string.settings_show_clock,
        R.string.settings_show_clock_desc,
        prefKeys = listOf(PrefsRepository.SHOW_CLOCK),
    ),
    CLOCK_STYLE(
        SettingsPage.CLOCK,
        R.string.settings_clock_style,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.CLOCK_STYLE),
    ),
    CLOCK_FONT(
        SettingsPage.CLOCK,
        R.string.settings_clock_font,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.CLOCK_FONT_PRESET, PrefsRepository.CLOCK_FONT_CUSTOM_NAME),
        keywordsRes = R.string.settings_keywords_font,
    ),
    CLOCK_FONT_WEIGHT(
        SettingsPage.CLOCK,
        R.string.settings_clock_font_weight,
        parent = CLOCK_FONT,
        prefKeys = listOf(PrefsRepository.CLOCK_FONT_WEIGHT),
    ),
    CLOCK_FORMAT(
        SettingsPage.CLOCK,
        R.string.settings_clock_format,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.CLOCK_FORMAT),
        keywordsRes = R.string.settings_keywords_clock_format,
    ),
    CLOCK_POSITION(
        SettingsPage.CLOCK,
        R.string.settings_clock_position,
        R.string.settings_clock_position_desc,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.CLOCK_POSITION_PERCENT),
    ),
    SHOW_DATE(
        SettingsSection.COMPLICATIONS,
        R.string.standby_show_date,
        R.string.standby_show_date_desc,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.SHOW_DATE),
    ),
    CLOCK_SYSTEM_INFO(
        SettingsSection.COMPLICATIONS,
        R.string.settings_clock_system_info,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.HEADER_SYSTEM_METRICS),
        keywordsRes = R.string.settings_keywords_system_info,
    ),
    SHOW_NEXT_ALARM(
        SettingsSection.COMPLICATIONS,
        R.string.settings_clock_show_next_alarm,
        R.string.settings_clock_show_next_alarm_desc,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.SHOW_NEXT_ALARM),
        keywordsRes = R.string.settings_keywords_alarm,
    ),
    CLOCK_APP(
        SettingsSection.COMPLICATIONS,
        R.string.settings_clock_app,
        R.string.settings_clock_app_desc,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.CLOCK_APP_KEY),
        keywordsRes = R.string.settings_keywords_alarm,
    ),
    WEATHER(
        SettingsSection.COMPLICATIONS,
        R.string.settings_show_weather,
        R.string.settings_show_weather_desc,
        parent = SHOW_CLOCK,
        prefKeys = listOf(PrefsRepository.SHOW_WEATHER),
        keywordsRes = R.string.settings_keywords_weather,
    ),
    WEATHER_UNIT(
        SettingsSection.COMPLICATIONS,
        R.string.settings_weather_unit,
        parent = WEATHER,
        prefKeys = listOf(PrefsRepository.WEATHER_TEMP_UNIT),
        keywordsRes = R.string.settings_keywords_weather_unit,
    ),
    WEATHER_APP(
        SettingsSection.COMPLICATIONS,
        R.string.settings_weather_app,
        R.string.settings_weather_app_desc,
        parent = WEATHER,
        prefKeys = listOf(PrefsRepository.WEATHER_APP_KEY),
    ),

    // Gestures & quick actions
    SWIPE_UP(
        SettingsSection.GESTURES,
        R.string.settings_swipe_up,
        prefKeys = listOf(PrefsRepository.SWIPE_UP_ACTION),
        keywordsRes = R.string.settings_keywords_gesture,
    ),
    SWIPE_DOWN(
        SettingsSection.GESTURES,
        R.string.settings_swipe_down,
        prefKeys = listOf(PrefsRepository.SWIPE_DOWN_ACTION),
        keywordsRes = R.string.settings_keywords_gesture,
    ),
    SWIPE_LEFT(
        SettingsSection.GESTURES,
        R.string.settings_swipe_left,
        prefKeys = listOf(PrefsRepository.SWIPE_LEFT_ACTION),
        keywordsRes = R.string.settings_keywords_gesture,
    ),
    SWIPE_RIGHT(
        SettingsSection.GESTURES,
        R.string.settings_swipe_right,
        prefKeys = listOf(PrefsRepository.SWIPE_RIGHT_ACTION),
        keywordsRes = R.string.settings_keywords_gesture,
    ),
    DOUBLE_TAP_LOCK(
        SettingsSection.GESTURES,
        R.string.settings_double_tap_lock,
        R.string.settings_double_tap_lock_desc,
        prefKeys = listOf(PrefsRepository.DOUBLE_TAP_TO_LOCK),
        isAvailable = { it.sdkInt >= Build.VERSION_CODES.P },
        keywordsRes = R.string.settings_keywords_screen_off,
    ),
    ENABLE_ACCESSIBILITY(
        SettingsSection.GESTURES,
        R.string.settings_enable_accessibility,
        R.string.settings_enable_accessibility_desc,
        parent = DOUBLE_TAP_LOCK,
        isAvailable = { it.sdkInt >= Build.VERSION_CODES.P },
        isSearchable = false,
    ),
    QUICK_BUTTON(
        SettingsSection.QUICK_ACTIONS,
        R.string.settings_quick_button_title,
        prefKeys = listOf(
            PrefsRepository.SHOW_QUICK_BUTTON,
            PrefsRepository.QUICK_BUTTON_TAP_ACTION,
            PrefsRepository.QUICK_BUTTON_SWIPE_UP_ACTION,
            PrefsRepository.QUICK_BUTTON_LONG_PRESS_ACTION,
        ),
    ),
    QUICK_CHIPS(
        SettingsSection.QUICK_ACTIONS,
        R.string.settings_quick_chips_title,
        prefKeys = listOf(
            PrefsRepository.SHOW_QUICK_CHIPS,
            PrefsRepository.QUICK_CHIPS_RAW,
            PrefsRepository.QUICK_CHIPS_PLACEMENT,
            PrefsRepository.QUICK_CHIPS_SHAPE,
            PrefsRepository.QUICK_CHIPS_ALIGNMENT,
            PrefsRepository.QUICK_CHIPS_DISPLAY_MODE,
        ),
        keywordsRes = R.string.settings_keywords_chips,
    ),
    BOTTOM_BAR(
        SettingsSection.QUICK_ACTIONS,
        R.string.settings_bottom_bar,
        prefKeys = listOf(PrefsRepository.BOTTOM_BAR_MODE),
        keywordsRes = R.string.settings_keywords_dock,
    ),
    ASSISTANT_APP(
        SettingsSection.QUICK_ACTIONS,
        R.string.settings_assistant_app,
        parent = BOTTOM_BAR,
        prefKeys = listOf(PrefsRepository.ASSISTANT_APP_KEY, PrefsRepository.ASSISTANT_SEARCH_ENGINE),
        keywordsRes = R.string.settings_keywords_assistant,
    ),

    // App list
    HIDDEN_APPS(
        SettingsPage.APP_LIST,
        R.string.settings_hidden_apps,
        prefKeys = listOf(PrefsRepository.HIDDEN_APP_KEYS),
        keywordsRes = R.string.settings_keywords_hidden,
    ),
    CUSTOMIZED_APPS(
        SettingsPage.APP_LIST,
        R.string.settings_customized_apps,
        prefKeys = listOf(PrefsRepository.CUSTOM_APP_LABELS, PrefsRepository.CUSTOM_APP_ICONS),
        keywordsRes = R.string.settings_keywords_rename,
    ),
    DRAWER_DISPLAY_MODE(
        SettingsPage.APP_LIST,
        R.string.settings_drawer_display_mode,
        prefKeys = listOf(PrefsRepository.DRAWER_DISPLAY_MODE),
    ),
    DRAWER_FOLDERS(
        SettingsPage.APP_LIST,
        R.string.settings_drawer_folders,
        prefKeys = listOf(PrefsRepository.DRAWER_FOLDERS_MODE),
    ),
    LEFT_HAND_MODE(
        SettingsSection.ALPHABET,
        R.string.settings_left_hand_mode,
        R.string.settings_left_hand_mode_desc,
        prefKeys = listOf(PrefsRepository.LEFT_HAND_MODE),
    ),
    ALPHABET_BOTH_SIDES(
        SettingsSection.ALPHABET,
        R.string.settings_alphabet_both_sides,
        R.string.settings_alphabet_both_sides_desc,
        prefKeys = listOf(PrefsRepository.ALPHABET_ON_BOTH_SIDES),
    ),
    ALPHABET_RIGHT_ONLY(
        SettingsSection.ALPHABET,
        R.string.settings_alphabet_right_only,
        R.string.settings_alphabet_right_only_desc,
        parent = ALPHABET_BOTH_SIDES,
        prefKeys = listOf(PrefsRepository.ALPHABET_RIGHT_SIDE_ONLY),
    ),
    SHOW_ALPHABET_HOME(
        SettingsSection.ALPHABET,
        R.string.settings_show_alphabet_home,
        R.string.settings_show_alphabet_home_desc,
        prefKeys = listOf(PrefsRepository.SHOW_ALPHABET_ON_HOME),
    ),
    ALPHABET_POSITION(
        SettingsSection.ALPHABET,
        R.string.settings_alphabet_position,
        R.string.settings_alphabet_position_desc,
        prefKeys = listOf(PrefsRepository.ALPHABET_RAIL_POSITION_PERCENT),
        keywordsRes = R.string.settings_keywords_alphabet,
    ),
    ALPHABET_EDGE_SIZE(
        SettingsSection.ALPHABET,
        R.string.settings_alphabet_edge_size,
        R.string.settings_alphabet_edge_size_desc,
        prefKeys = listOf(PrefsRepository.ALPHABET_EDGE_SIZE_DP),
    ),

    // Search
    SEARCH_WEB(
        SettingsPage.SEARCH,
        R.string.settings_search_web,
        R.string.settings_search_web_desc,
        prefKeys = listOf(PrefsRepository.SEARCH_WEB),
    ),
    WEB_SEARCH_ENGINE(
        SettingsPage.SEARCH,
        R.string.settings_web_search_engine,
        parent = SEARCH_WEB,
        prefKeys = listOf(PrefsRepository.WEB_SEARCH_ENGINE),
        keywordsRes = R.string.settings_keywords_browser,
    ),
    SEARCH_ASSISTANT(
        SettingsPage.SEARCH,
        R.string.settings_search_assistant,
        R.string.settings_search_assistant_desc,
        prefKeys = listOf(PrefsRepository.SEARCH_ASSISTANT),
    ),
    ASSISTANT_SEARCH_ENGINE(
        SettingsPage.SEARCH,
        R.string.settings_assistant_search_engine,
        parent = SEARCH_ASSISTANT,
        prefKeys = listOf(PrefsRepository.ASSISTANT_SEARCH_ENGINE),
        keywordsRes = R.string.settings_keywords_assistant,
    ),
    SEARCH_CONTACTS(
        SettingsPage.SEARCH,
        R.string.settings_search_contacts,
        R.string.settings_search_contacts_desc,
        prefKeys = listOf(PrefsRepository.SEARCH_CONTACTS),
    ),
    SEARCH_FILES(
        SettingsPage.SEARCH,
        R.string.settings_search_files,
        R.string.settings_search_files_desc,
        prefKeys = listOf(PrefsRepository.SEARCH_FILE_FOLDERS),
    ),
    SEARCH_DISPLAY_MODE(
        SettingsPage.SEARCH,
        R.string.settings_search_display_mode,
        prefKeys = listOf(PrefsRepository.SEARCH_DISPLAY_MODE),
    ),

    // Notifications & Focus
    NOTIFICATION_ACCESS(
        SettingsSection.NOTIFICATIONS,
        R.string.settings_enable_notif_access,
        R.string.settings_enable_notif_access_hub_desc,
        isSearchable = false,
    ),
    NOTIFICATION_BADGES(
        SettingsSection.NOTIFICATIONS,
        R.string.settings_notif_badges,
        R.string.settings_notif_badges_desc,
        prefKeys = listOf(PrefsRepository.SHOW_NOTIFICATION_PREVIEWS),
        keywordsRes = R.string.settings_keywords_badges,
    ),
    NOTIFICATION_BADGE_STYLE(
        SettingsSection.NOTIFICATIONS,
        R.string.settings_notif_badge_style,
        parent = NOTIFICATION_BADGES,
        prefKeys = listOf(PrefsRepository.NOTIFICATION_BADGE_STYLE),
    ),
    INLINE_NOTIFICATIONS(
        SettingsSection.NOTIFICATIONS,
        R.string.settings_inline_notif_title,
        prefKeys = listOf(
            PrefsRepository.INLINE_NOTIFICATIONS_FAVORITES,
            PrefsRepository.INLINE_NOTIFICATIONS_FOLDERS,
            PrefsRepository.INLINE_NOTIFICATIONS_APP_LIST,
        ),
    ),
    MUTED_HUB_APPS(
        SettingsSection.NOTIFICATIONS,
        R.string.settings_muted_hub_apps,
        prefKeys = listOf(PrefsRepository.MUTED_HUB_PACKAGES),
    ),
    SYSTEM_NOTIFICATIONS(
        SettingsSection.NOTIFICATIONS,
        R.string.settings_system_notifications,
        R.string.settings_opens_system_settings,
    ),
    MINDFUL_DELAY(
        SettingsSection.FOCUS,
        R.string.settings_mindful_delay,
        R.string.settings_mindful_delay_desc,
        prefKeys = listOf(PrefsRepository.MINDFUL_DELAY_ENABLED),
        keywordsRes = R.string.settings_keywords_mindful,
    ),
    MINDFUL_DELAY_DURATION(
        SettingsSection.FOCUS,
        R.string.settings_mindful_delay_duration,
        parent = MINDFUL_DELAY,
        prefKeys = listOf(PrefsRepository.MINDFUL_DELAY_SECONDS),
    ),
    MINDFUL_DELAY_APPS(
        SettingsSection.FOCUS,
        R.string.settings_mindful_delay_apps,
        parent = MINDFUL_DELAY,
        prefKeys = listOf(PrefsRepository.MINDFUL_DELAY_APP_KEYS),
    ),

    // StandBy
    STANDBY_SCREENSAVER(
        SettingsPage.STANDBY,
        R.string.standby_set_screensaver,
        R.string.standby_set_screensaver_desc,
        keywordsRes = R.string.settings_keywords_standby,
    ),
    STANDBY_PREVIEW(SettingsPage.STANDBY, R.string.standby_preview, R.string.standby_preview_desc),
    STANDBY_NIGHT_MODE(
        SettingsPage.STANDBY,
        R.string.standby_night_mode,
        prefKeys = listOf(PrefsRepository.STANDBY_NIGHT_MODE),
    ),
    STANDBY_SHOW_DATE(
        SettingsPage.STANDBY,
        R.string.standby_show_date,
        R.string.standby_show_date_desc,
        prefKeys = listOf(PrefsRepository.STANDBY_SHOW_DATE),
    ),
    STANDBY_SHOW_NEXT_ALARM(
        SettingsPage.STANDBY,
        R.string.settings_clock_show_next_alarm,
        R.string.settings_clock_show_next_alarm_desc,
        prefKeys = listOf(PrefsRepository.STANDBY_SHOW_NEXT_ALARM),
        keywordsRes = R.string.settings_keywords_alarm,
    ),
    STANDBY_SYSTEM_INFO(
        SettingsPage.STANDBY,
        R.string.settings_clock_system_info,
        prefKeys = listOf(PrefsRepository.STANDBY_SYSTEM_METRICS),
        keywordsRes = R.string.settings_keywords_system_info,
    ),
    STANDBY_SHOW_TIMELINE(
        SettingsPage.STANDBY,
        R.string.standby_show_timeline,
        R.string.standby_show_timeline_desc,
        prefKeys = listOf(PrefsRepository.STANDBY_SHOW_TIMELINE),
    ),
    STANDBY_HIDE_TIMELINE_LOCKED(
        SettingsPage.STANDBY,
        R.string.standby_hide_timeline_locked,
        R.string.standby_hide_timeline_locked_desc,
        parent = STANDBY_SHOW_TIMELINE,
        prefKeys = listOf(PrefsRepository.STANDBY_HIDE_TIMELINE_WHEN_LOCKED),
    ),
    STANDBY_SHOW_MEDIA(
        SettingsPage.STANDBY,
        R.string.standby_show_media,
        R.string.standby_show_media_desc,
        prefKeys = listOf(PrefsRepository.STANDBY_SHOW_MEDIA),
    ),
    STANDBY_CLOCK_STYLE(
        SettingsPage.STANDBY,
        R.string.standby_clock_style_action,
        R.string.standby_clock_style_action_desc,
    ),

    // System & Backup
    BACKUP_EXPORT(
        SettingsSection.BACKUP,
        R.string.settings_backup_export,
        R.string.settings_backup_export_desc,
        keywordsRes = R.string.settings_keywords_backup,
    ),
    BACKUP_IMPORT(
        SettingsSection.BACKUP,
        R.string.settings_backup_import,
        R.string.settings_backup_import_desc,
        keywordsRes = R.string.settings_keywords_restore,
    ),
    REFRESH_APPS(
        SettingsSection.SYSTEM,
        R.string.settings_refresh_apps,
        R.string.settings_refresh_apps_desc,
    ),
    DEFAULT_LAUNCHER(
        SettingsSection.SYSTEM,
        R.string.settings_default_launcher,
        R.string.settings_default_launcher_desc,
        keywordsRes = R.string.settings_keywords_launcher,
    ),
    LANGUAGE(
        SettingsSection.SYSTEM,
        R.string.settings_language,
        keywordsRes = R.string.settings_keywords_language,
    ),
    LOCK_SCREEN(
        SettingsSection.SYSTEM,
        R.string.settings_lock_screen,
        R.string.settings_opens_system_settings,
    ),
    PERMISSION_NOTIFICATIONS(
        SettingsSection.PERMISSIONS,
        R.string.settings_permission_notifications,
    ),
    PERMISSION_ACCESSIBILITY(
        SettingsSection.PERMISSIONS,
        R.string.settings_permission_accessibility,
        isAvailable = { it.sdkInt >= Build.VERSION_CODES.P },
    ),
    PERMISSION_CONTACTS(
        SettingsSection.PERMISSIONS,
        R.string.settings_permission_contacts,
    ),
    PERMISSION_CALENDAR(
        SettingsSection.PERMISSIONS,
        R.string.settings_permission_calendar,
    ),
    ;

    /** Stable name used in the `settings?focus=<id>` route. */
    val id: String get() = name.lowercase()

    val page: SettingsPage get() = place.page

    val section: SettingsSection? get() = place as? SettingsSection

    companion object {
        fun fromId(id: String?): Setting? = entries.firstOrNull { it.id == id }

        /**
         * Backed-up settings that no Settings row writes: the system info shown in the Home
         * header is picked by tapping it.
         */
        val backupKeysWithoutRow: Set<String> = setOf(PrefsRepository.HEADER_ACTIVE_SYSTEM_METRIC.name)
    }
}

/** The Gestures row that sets what swiping in [this] direction on Home does. */
internal val HomeSwipeDirection.setting: Setting
    get() = when (this) {
        HomeSwipeDirection.UP -> Setting.SWIPE_UP
        HomeSwipeDirection.DOWN -> Setting.SWIPE_DOWN
        HomeSwipeDirection.LEFT -> Setting.SWIPE_LEFT
        HomeSwipeDirection.RIGHT -> Setting.SWIPE_RIGHT
    }
