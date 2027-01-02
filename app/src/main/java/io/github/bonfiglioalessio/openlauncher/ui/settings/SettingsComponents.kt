package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.ICON_SIZE_STEP_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_ICON_SIZE_DP
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.clampWallpaperBlurLevel
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.FavoritesSpacing
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import kotlin.math.roundToInt

@Composable
internal fun PickerOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = SheetInk,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = if (selected) "✓" else "",
            style = MaterialTheme.typography.bodyLarge,
            color = SheetInk,
        )
    }
}

@Composable
internal fun HiddenAppRow(
    app: AppInfo,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showLabel = stringResource(R.string.show_in_drawer)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = showLabel, onClick = onShow)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app = app, size = 32.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = app.appLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (app.isWorkProfile) {
                Text(
                    text = stringResource(R.string.work_section_title),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_visibility),
            contentDescription = null,
            tint = SheetInk.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.action_back),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SettingsCategoryRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAttentionDot: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showAttentionDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.error, CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Slider row of [setting]; [subtitle] defaults to its catalog description, when it has one. */
@Composable
internal fun SettingsSliderRow(
    setting: Setting,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = setting.descriptionRes?.let { stringResource(it) },
) {
    Column(
        modifier = modifier
            .settingAnchor(rememberSettingAnchor(setting))
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(setting.titleRes),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
internal fun SectionHeader(
    section: SettingsSection,
    modifier: Modifier = Modifier,
) {
    HeaderText(title = stringResource(section.titleRes), modifier = modifier)
}

/** A setting whose control is drawn under its title: a grid of styles, a row of choices. */
@Composable
internal fun SettingBlock(
    setting: Setting,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.settingAnchor(rememberSettingAnchor(setting))) {
        HeaderText(title = stringResource(setting.titleRes))
        content()
    }
}

@Composable
private fun HeaderText(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

/** Line between two sections of a settings page. */
@Composable
internal fun SectionDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
}

/** The catalog description of [setting], or an empty text for rows that build their own. */
@Composable
@ReadOnlyComposable
internal fun settingDescription(setting: Setting): String =
    setting.descriptionRes?.let { stringResource(it) }.orEmpty()

/** Switch row of [setting]; [subtitle] defaults to its catalog description. */
@Composable
internal fun SettingsToggle(
    setting: Setting,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = settingDescription(setting),
) {
    Row(
        modifier = modifier
            .settingAnchor(rememberSettingAnchor(setting))
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = stringResource(setting.titleRes), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Slider for an app-name size in sp, previewing the size in its own label. */
@Composable
internal fun TextSizeSpSlider(
    setting: Setting,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sp = value.roundToInt()
    Column(
        modifier = modifier
            .settingAnchor(rememberSettingAnchor(setting))
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(setting.titleRes),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.settings_text_size_sp_value, sp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = sp.sp, lineHeight = (sp + 6).sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = MIN_AREA_TEXT_SP.toFloat()..MAX_AREA_TEXT_SP.toFloat(),
            steps = MAX_AREA_TEXT_SP - MIN_AREA_TEXT_SP - 1,
        )
    }
}

/** Slider for an app icon size in dp, with a sample icon drawn at the picked size. */
@Composable
internal fun IconSizeSlider(
    setting: Setting,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dp = value.roundToInt()
    Column(
        modifier = modifier
            .settingAnchor(rememberSettingAnchor(setting))
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Row(
            // As tall as the largest sample, so the slider stays put under the finger.
            modifier = Modifier.fillMaxWidth().heightIn(min = MAX_ICON_SIZE_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(setting.titleRes),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_apps),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(dp.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "$dp dp",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = MIN_ICON_SIZE_DP.toFloat()..MAX_ICON_SIZE_DP.toFloat(),
            steps = (MAX_ICON_SIZE_DP - MIN_ICON_SIZE_DP) / ICON_SIZE_STEP_DP - 1,
        )
    }
}

/**
 * Tappable row of [setting]. [subtitle] defaults to its catalog description; [title] is only
 * passed by a row whose wording follows its state.
 */
@Composable
internal fun SettingsAction(
    setting: Setting,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(setting.titleRes),
    subtitle: String = settingDescription(setting),
) {
    Column(
        modifier = modifier
            .settingAnchor(rememberSettingAnchor(setting))
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
}

@Composable
internal fun wallpaperBlurModeLabel(mode: WallpaperBlurMode): String = when (mode) {
    WallpaperBlurMode.OFF -> stringResource(R.string.settings_off)
    WallpaperBlurMode.OVERLAYS -> stringResource(R.string.wallpaper_blur_overlays)
    WallpaperBlurMode.ALWAYS -> stringResource(R.string.wallpaper_blur_always)
}

@Composable
internal fun wallpaperBlurLevelLabel(level: Int): String = when (clampWallpaperBlurLevel(level)) {
    1 -> stringResource(R.string.wallpaper_blur_level_low)
    2 -> stringResource(R.string.wallpaper_blur_level_medium)
    else -> stringResource(R.string.wallpaper_blur_level_high)
}

@Composable
internal fun favoritesDisplayModeLabel(mode: FavoritesDisplayMode): String = when (mode) {
    FavoritesDisplayMode.DEFAULT -> stringResource(R.string.favorites_display_default)
    FavoritesDisplayMode.ICONS_ONLY -> stringResource(R.string.favorites_display_icons_only)
    FavoritesDisplayMode.NAMES_ONLY -> stringResource(R.string.favorites_display_names_only)
}

@Composable
internal fun favoritesDisplayModeDesc(mode: FavoritesDisplayMode): String = when (mode) {
    FavoritesDisplayMode.DEFAULT -> stringResource(R.string.favorites_display_default_desc)
    FavoritesDisplayMode.ICONS_ONLY -> stringResource(R.string.favorites_display_icons_only_desc)
    FavoritesDisplayMode.NAMES_ONLY -> stringResource(R.string.favorites_display_names_only_desc)
}

@Composable
internal fun mediaWidgetStyleLabel(style: MediaWidgetStyle): String = when (style) {
    MediaWidgetStyle.DEFAULT -> stringResource(R.string.settings_media_widget_style_default)
    MediaWidgetStyle.EXPANDED -> stringResource(R.string.settings_media_widget_style_expanded)
}

@Composable
internal fun mediaWidgetStyleDesc(style: MediaWidgetStyle): String = when (style) {
    MediaWidgetStyle.DEFAULT -> stringResource(R.string.settings_media_widget_style_default_desc)
    MediaWidgetStyle.EXPANDED -> stringResource(R.string.settings_media_widget_style_expanded_desc)
}

@Composable
internal fun mediaWidgetHeightLabel(height: MediaWidgetHeight): String = when (height) {
    MediaWidgetHeight.COMPACT -> stringResource(R.string.widget_height_compact)
    MediaWidgetHeight.MEDIUM -> stringResource(R.string.widget_height_medium)
    MediaWidgetHeight.LARGE -> stringResource(R.string.widget_height_large)
}

@Composable
internal fun favoritesSpacingLabel(spacing: FavoritesSpacing): String = when (spacing) {
    FavoritesSpacing.COMPACT -> stringResource(R.string.favorites_spacing_compact)
    FavoritesSpacing.DEFAULT -> stringResource(R.string.favorites_spacing_default)
    FavoritesSpacing.RELAXED -> stringResource(R.string.favorites_spacing_relaxed)
}

@Composable
internal fun favoritesSpacingDesc(spacing: FavoritesSpacing): String = when (spacing) {
    FavoritesSpacing.COMPACT -> stringResource(R.string.favorites_spacing_compact_desc)
    FavoritesSpacing.DEFAULT -> stringResource(R.string.favorites_spacing_default_desc)
    FavoritesSpacing.RELAXED -> stringResource(R.string.favorites_spacing_relaxed_desc)
}

@Composable
internal fun weatherTempUnitLabel(unit: WeatherTempUnit): String = when (unit) {
    WeatherTempUnit.AUTO -> stringResource(R.string.weather_unit_auto)
    WeatherTempUnit.CELSIUS -> stringResource(R.string.weather_unit_celsius)
    WeatherTempUnit.FAHRENHEIT -> stringResource(R.string.weather_unit_fahrenheit)
}

@Composable
internal fun folderIconStyleLabel(style: FolderIconStyle): String = when (style) {
    FolderIconStyle.CARD -> stringResource(R.string.folder_icon_style_card)
    FolderIconStyle.BARE -> stringResource(R.string.folder_icon_style_bare)
}

@Composable
internal fun folderIconStyleDesc(style: FolderIconStyle): String = when (style) {
    FolderIconStyle.CARD -> stringResource(R.string.folder_icon_style_card_desc)
    FolderIconStyle.BARE -> stringResource(R.string.folder_icon_style_bare_desc)
}

@Composable
internal fun folderOpenStyleLabel(style: FolderOpenStyle): String = when (style) {
    FolderOpenStyle.BOTTOM_SHEET -> stringResource(R.string.folder_open_style_bottom_sheet)
    FolderOpenStyle.FLOATING_SHEET -> stringResource(R.string.folder_open_style_floating_sheet)
    FolderOpenStyle.POPUP -> stringResource(R.string.folder_open_style_popup)
    FolderOpenStyle.FULL_PAGE -> stringResource(R.string.folder_open_style_full_page)
}

@Composable
internal fun folderOpenStyleDesc(style: FolderOpenStyle): String = when (style) {
    FolderOpenStyle.BOTTOM_SHEET -> stringResource(R.string.folder_open_style_bottom_sheet_desc)
    FolderOpenStyle.FLOATING_SHEET -> stringResource(R.string.folder_open_style_floating_sheet_desc)
    FolderOpenStyle.POPUP -> stringResource(R.string.folder_open_style_popup_desc)
    FolderOpenStyle.FULL_PAGE -> stringResource(R.string.folder_open_style_full_page_desc)
}

@Composable
internal fun notificationBadgeStyleLabel(style: NotificationBadgeStyle): String = when (style) {
    NotificationBadgeStyle.COUNT -> stringResource(R.string.notif_badge_style_count)
    NotificationBadgeStyle.DOT -> stringResource(R.string.notif_badge_style_dot)
}

@Composable
internal fun notificationBadgeStyleDesc(style: NotificationBadgeStyle): String = when (style) {
    NotificationBadgeStyle.COUNT -> stringResource(R.string.notif_badge_style_count_desc)
    NotificationBadgeStyle.DOT -> stringResource(R.string.notif_badge_style_dot_desc)
}

@Composable
internal fun drawerFoldersModeLabel(mode: DrawerFoldersMode): String = when (mode) {
    DrawerFoldersMode.SORTED -> stringResource(R.string.drawer_folders_sorted)
    DrawerFoldersMode.SECTION -> stringResource(R.string.drawer_folders_section)
}

@Composable
internal fun drawerFoldersModeDesc(mode: DrawerFoldersMode): String = when (mode) {
    DrawerFoldersMode.SORTED -> stringResource(R.string.drawer_folders_sorted_desc)
    DrawerFoldersMode.SECTION -> stringResource(R.string.drawer_folders_section_desc)
}

@Composable
internal fun SheetSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = SheetInk.copy(alpha = 0.62f),
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
internal fun SheetToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun SheetSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.62f),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

internal fun formatInlineNotificationsSummary(
    favorites: Boolean,
    folders: Boolean,
    appList: Boolean,
    favoritesLabel: String,
    foldersLabel: String,
    appListLabel: String,
    offLabel: String,
): String {
    val enabled = buildList {
        if (favorites) add(favoritesLabel)
        if (folders) add(foldersLabel)
        if (appList) add(appListLabel)
    }
    return if (enabled.isEmpty()) offLabel else enabled.joinToString(", ")
}
