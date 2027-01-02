package io.github.bonfiglioalessio.openlauncher.data.backup

import androidx.datastore.preferences.core.Preferences
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TIME_OF_DAY_MINUTES
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TIME_OF_DAY_MINUTES
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_NIGHT_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.ui.home.MAX_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.ui.home.MIN_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.FavoritesSpacing
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.normalizeCustomWebSearchUrl

/**
 * Plain settings a backup carries, named after their DataStore keys. Settings that point at
 * apps (hidden apps, names, quick chips, gestures) are handled apart because their app keys
 * must be remapped. Widgets, the imported font file, search history, device-local hidden
 * calendar IDs (`HIDDEN_CALENDAR_IDS`), device-local SAF folder grants
 * (`SEARCH_FILE_FOLDERS`), and device-local recent-installs clear time
 * (`RECENT_INSTALLS_CLEARED_AT_MS`) are never included.
 */
sealed class BackupSetting(val name: String) {
    class Flag(val key: Preferences.Key<Boolean>) : BackupSetting(key.name)

    class Number(val key: Preferences.Key<Int>, val range: IntRange) : BackupSetting(key.name)

    /** [normalize] returns the stored id, or null for a value this build does not know. */
    class Choice(
        val key: Preferences.Key<String>,
        val normalize: (String) -> String?,
    ) : BackupSetting(key.name)

    companion object {
        val all: List<BackupSetting> = listOf(
            Flag(PrefsRepository.HIDE_STATUS_BAR),
            Flag(PrefsRepository.HIDE_NAV_BAR),
            Flag(PrefsRepository.LEFT_HAND_MODE),
            Flag(PrefsRepository.ALPHABET_ON_BOTH_SIDES),
            Flag(PrefsRepository.ALPHABET_RIGHT_SIDE_ONLY),
            Number(PrefsRepository.ALPHABET_EDGE_SIZE_DP, 16..64),
            Flag(PrefsRepository.ALLOW_HOME_ROTATION),
            Flag(PrefsRepository.TWO_COLUMN_LAYOUT),
            Flag(PrefsRepository.SHOW_MEDIA_WIDGET),
            Choice(PrefsRepository.MEDIA_WIDGET_STYLE) { id ->
                MediaWidgetStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.MEDIA_WIDGET_HEIGHT) { id ->
                MediaWidgetHeight.entries.idOrNull(id) { it.id }
            },
            Flag(PrefsRepository.SHOW_NOTIFICATION_PREVIEWS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FAVORITES),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FOLDERS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_APP_LIST),
            Flag(PrefsRepository.DOUBLE_TAP_TO_LOCK),
            Flag(PrefsRepository.SHOW_ALPHABET_ON_HOME),
            Flag(PrefsRepository.SHOW_HOME_WIDGETS),
            Flag(PrefsRepository.SHOW_QUICK_CHIPS),
            Flag(PrefsRepository.SHOW_QUICK_BUTTON),
            Flag(PrefsRepository.SHOW_FAVORITE_LABELS),
            Flag(PrefsRepository.SHOW_FAVORITES_ON_HOME),
            Flag(PrefsRepository.WIDGET_MONOCHROME_THEME),
            Flag(PrefsRepository.SEPARATE_TEXT_SIZES),
            Flag(PrefsRepository.SEARCH_WEB),
            Flag(PrefsRepository.SEARCH_ASSISTANT),
            Flag(PrefsRepository.SEARCH_CONTACTS),
            Flag(PrefsRepository.SHOW_CLOCK),
            Flag(PrefsRepository.SHOW_DATE),
            Flag(PrefsRepository.SHOW_NEXT_ALARM),
            Flag(PrefsRepository.SHOW_WEATHER),
            Flag(PrefsRepository.DYNAMIC_COLOR),
            Flag(PrefsRepository.GLASS_CONTROLS),
            Flag(PrefsRepository.MINDFUL_DELAY_ENABLED),
            Flag(PrefsRepository.STANDBY_SHOW_DATE),
            Flag(PrefsRepository.STANDBY_SHOW_NEXT_ALARM),
            Flag(PrefsRepository.STANDBY_SHOW_TIMELINE),
            Flag(PrefsRepository.STANDBY_SHOW_MEDIA),
            Flag(PrefsRepository.STANDBY_HIDE_TIMELINE_WHEN_LOCKED),
            Number(PrefsRepository.MINDFUL_DELAY_SECONDS, MIN_MINDFUL_DELAY_SECONDS..MAX_MINDFUL_DELAY_SECONDS),
            Number(PrefsRepository.TEXT_SIZE_SCALE, MIN_TEXT_SCALE_PERCENT..MAX_TEXT_SCALE_PERCENT),
            Number(PrefsRepository.HOME_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.DRAWER_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.HOME_ICON_SIZE_DP, MIN_ICON_SIZE_DP..MAX_ICON_SIZE_DP),
            Number(PrefsRepository.DRAWER_ICON_SIZE_DP, MIN_ICON_SIZE_DP..MAX_ICON_SIZE_DP),
            Number(
                PrefsRepository.WALLPAPER_DIM_PERCENT,
                MIN_WALLPAPER_DIM_PERCENT..MAX_WALLPAPER_DIM_PERCENT,
            ),
            Choice(PrefsRepository.WALLPAPER_BLUR_MODE) { id ->
                WallpaperBlurMode.entries.idOrNull(id) { it.id }
            },
            Number(
                PrefsRepository.WALLPAPER_BLUR_LEVEL,
                MIN_WALLPAPER_BLUR_LEVEL..MAX_WALLPAPER_BLUR_LEVEL,
            ),
            Flag(PrefsRepository.WALLPAPER_NIGHT_DIM_ENABLED),
            Number(
                PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT,
                MIN_WALLPAPER_NIGHT_DIM_PERCENT..MAX_WALLPAPER_DIM_PERCENT,
            ),
            Number(
                PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES,
                MIN_TIME_OF_DAY_MINUTES..MAX_TIME_OF_DAY_MINUTES,
            ),
            Number(
                PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES,
                MIN_TIME_OF_DAY_MINUTES..MAX_TIME_OF_DAY_MINUTES,
            ),
            Number(PrefsRepository.LIST_SIDE_PADDING_DP, MIN_LIST_SIDE_PADDING_DP..MAX_LIST_SIDE_PADDING_DP),
            Number(PrefsRepository.ALPHABET_RAIL_POSITION_PERCENT, 0..100),
            Number(
                PrefsRepository.HOME_SIDE_PADDING_OFFSET_DP,
                PrefsRepository.HOME_SIDE_PADDING_OFFSET_MIN_DP..PrefsRepository.HOME_SIDE_PADDING_OFFSET_MAX_DP,
            ),
            Number(
                PrefsRepository.CLOCK_POSITION_PERCENT,
                MIN_CLOCK_POSITION_PERCENT..MAX_CLOCK_POSITION_PERCENT,
            ),
            Number(PrefsRepository.WIDGET_CORNER_RADIUS_DP, WIDGET_CORNER_RADIUS_AUTO..MAX_WIDGET_CORNER_RADIUS_DP),
            Choice(PrefsRepository.THEME_MODE) { id -> ThemeMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_STYLE) { id -> ClockStyle.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FORMAT) { id -> ClockFormat.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FONT_PRESET) { id ->
                when (id) {
                    ClockFontPreset.LEGACY_JOSEFIN_BOLD_ID,
                    ClockFontPreset.LEGACY_JOSEFIN_LIGHT_ID,
                    -> ClockFontPreset.JOSEFIN_SANS.id
                    else -> ClockFontPreset.entries.idOrNull(id) { it.id }
                }
            },
            Choice(PrefsRepository.CLOCK_FONT_WEIGHT) { id ->
                ClockFontWeight.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.APP_FONT_PRESET) { id -> AppFontPreset.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.BOTTOM_BAR_MODE) { id -> BottomBarMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WEB_SEARCH_ENGINE) { id -> WebSearchEngine.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CUSTOM_WEB_SEARCH_URL) { id -> normalizeCustomWebSearchUrl(id) },
            Choice(PrefsRepository.ASSISTANT_SEARCH_ENGINE) { id ->
                AssistantSearchEngine.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.WIDGET_CAROUSEL_HEIGHT) { id ->
                WidgetCarouselHeight.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FAVORITES_DISPLAY_MODE) { id ->
                FavoritesDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.DRAWER_DISPLAY_MODE) { id ->
                FavoritesDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.SEARCH_DISPLAY_MODE) { id ->
                FavoritesDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FAVORITES_SPACING) { id ->
                FavoritesSpacing.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.DRAWER_FOLDERS_MODE) { id ->
                DrawerFoldersMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FOLDER_ICON_STYLE) { id ->
                FolderIconStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FOLDER_OPEN_STYLE) { id ->
                FolderOpenStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.NOTIFICATION_BADGE_STYLE) { id ->
                NotificationBadgeStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.QUICK_CHIPS_PLACEMENT) { id ->
                QuickChipsPlacement.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.QUICK_CHIPS_SHAPE) { id ->
                QuickChipsShape.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.QUICK_CHIPS_ALIGNMENT) { id ->
                QuickChipsAlignment.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.QUICK_CHIPS_DISPLAY_MODE) { id ->
                QuickChipsDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.WEATHER_TEMP_UNIT) { id ->
                WeatherTempUnit.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.STANDBY_NIGHT_MODE) { id ->
                StandbyNightMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.STANDBY_SYSTEM_METRICS) { raw ->
                SystemInfoMetric.normalizeEnabledForBackup(raw)
            },
            Choice(PrefsRepository.HEADER_SYSTEM_METRICS) { raw ->
                SystemInfoMetric.normalizeEnabledForBackup(raw)
            },
            Choice(PrefsRepository.HEADER_ACTIVE_SYSTEM_METRIC) { id ->
                SystemInfoMetric.fromId(id)?.id
            },
            Choice(PrefsRepository.ICON_PACK_PACKAGE) { id ->
                id.trim().takeIf { it == BUILTIN_OUTLINE_ICON_PACK || isPlausiblePackageName(it) }
            },
        )
    }
}

private inline fun <T> List<T>.idOrNull(value: String, id: (T) -> String): String? =
    firstOrNull { id(it) == value }?.let(id)
