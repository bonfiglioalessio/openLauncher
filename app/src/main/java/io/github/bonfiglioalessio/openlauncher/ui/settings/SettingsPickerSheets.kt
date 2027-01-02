package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFolderInfo
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockTimeText
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.theme.JosefinSans
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.WorkSans
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.FavoritesSpacing
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.IconPackInfo
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.CustomWebSearchUrlError
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.customWebSearchDisplayName
import io.github.bonfiglioalessio.openlauncher.util.validateCustomWebSearchUrl
import io.github.bonfiglioalessio.openlauncher.util.customAppFontFile
import io.github.bonfiglioalessio.openlauncher.util.customFontFile
import io.github.bonfiglioalessio.openlauncher.util.resolveAppFontFamily
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec

@Composable
internal fun HiddenAppsSheet(
    iconPackPackage: String?,
    hiddenApps: List<AppInfo>,
    onShowApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        CompositionLocalProvider(LocalIconPackKey provides iconPackPackage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.settings_hidden_apps),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_hidden_apps_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (hiddenApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_hidden_apps_none),
                        style = MaterialTheme.typography.bodyLarge,
                        color = SheetInk.copy(alpha = 0.62f),
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                }
                hiddenApps.forEach { app ->
                    HiddenAppRow(
                        app = app,
                        onShow = { onShowApp(app) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun IconPackPickerSheet(
    selectedPackage: String?,
    installedIconPacks: List<IconPackInfo>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_icon_pack),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = stringResource(R.string.icon_pack_system_default),
                selected = selectedPackage == null,
                onClick = { onSelect(null) },
            )
            PickerOptionRow(
                title = stringResource(R.string.icon_pack_builtin_outline),
                subtitle = stringResource(R.string.icon_pack_builtin_outline_desc),
                selected = selectedPackage == BUILTIN_OUTLINE_ICON_PACK,
                onClick = { onSelect(BUILTIN_OUTLINE_ICON_PACK) },
            )
            if (installedIconPacks.isEmpty()) {
                Text(
                    text = stringResource(R.string.icon_pack_external_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            } else {
                installedIconPacks.forEach { pack ->
                    PickerOptionRow(
                        title = pack.label,
                        selected = selectedPackage == pack.packageName,
                        onClick = { onSelect(pack.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ClockFontPickerSheet(
    selectedStyle: ClockStyle,
    selectedPresetId: String,
    selectedWeightId: String,
    customFontName: String?,
    appFontPreset: String,
    appFontLabel: String,
    appFontVersion: Int,
    onSelectPreset: (ClockFontPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onImportFont: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hasImportedCustom = remember(customFontName) {
        customFontFile(context).isFile
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_clock_font),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ClockFontPreset.entries
                .filterNot { it == ClockFontPreset.CUSTOM }
                .forEach { preset ->
                    val previewSpec = remember(preset, appFontPreset, appFontVersion, selectedWeightId) {
                        resolveClockFontSpec(context, preset.id, appFontPreset, selectedWeightId)
                    }
                    val title = preset.labelRes?.let { stringResource(it) } ?: preset.label
                    val subtitle = if (preset == ClockFontPreset.FOLLOW_APP) appFontLabel else null
                    PickerOptionRow(
                        title = title,
                        subtitle = subtitle,
                        selected = ClockFontPreset.fromId(selectedPresetId) == preset,
                        trailingContent = {
                            ClockTimeText(
                                hours = "12",
                                minutes = "39",
                                fontSpec = previewSpec,
                                style = selectedStyle,
                                scale = 0.36f,
                                clockFontPreset = preset.id,
                                clockFontWeight = selectedWeightId,
                                appFontPreset = appFontPreset,
                                appFontVersion = appFontVersion,
                            )
                        },
                        onClick = { onSelectPreset(preset) },
                    )
                }
            if (hasImportedCustom) {
                val customPreviewSpec = remember(customFontName) {
                    resolveClockFontSpec(context, ClockFontPreset.CUSTOM.id)
                }
                PickerOptionRow(
                    title = stringResource(
                        R.string.clock_font_custom_named,
                        customFontName ?: "font.ttf",
                    ),
                    selected = selectedPresetId == ClockFontPreset.CUSTOM.id,
                    trailingContent = {
                        ClockTimeText(
                            hours = "12",
                            minutes = "39",
                            fontSpec = customPreviewSpec,
                            style = selectedStyle,
                            scale = 0.36f,
                            clockFontPreset = ClockFontPreset.CUSTOM.id,
                            clockFontCustomName = customFontName,
                        )
                    },
                    onClick = onSelectCustom,
                )
            }
            Text(
                text = stringResource(R.string.clock_font_import),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = SheetInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onImportFont)
                    .padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
    }
}

@Composable
internal fun InlineNotificationsSheet(
    favorites: Boolean,
    folders: Boolean,
    appList: Boolean,
    onFavoritesChange: (Boolean) -> Unit,
    onFoldersChange: (Boolean) -> Unit,
    onAppListChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_inline_notif_where),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_inline_notif_where_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            SheetToggleRow(
                title = stringResource(R.string.settings_inline_notif_favorites),
                subtitle = stringResource(R.string.settings_inline_notif_favorites_desc),
                checked = favorites,
                onCheckedChange = onFavoritesChange,
            )
            SheetToggleRow(
                title = stringResource(R.string.settings_inline_notif_folders),
                subtitle = stringResource(R.string.settings_inline_notif_folders_desc),
                checked = folders,
                onCheckedChange = onFoldersChange,
            )
            SheetToggleRow(
                title = stringResource(R.string.settings_inline_notif_app_list),
                subtitle = stringResource(R.string.settings_inline_notif_app_list_desc),
                checked = appList,
                onCheckedChange = onAppListChange,
            )
        }
    }
}

@Composable
internal fun BottomBarPickerSheet(
    selectedMode: BottomBarMode,
    onSelect: (BottomBarMode) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_bottom_bar),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = stringResource(R.string.bottom_bar_off),
                selected = selectedMode == BottomBarMode.NONE,
                onClick = { onSelect(BottomBarMode.NONE) },
            )
            PickerOptionRow(
                title = stringResource(R.string.bottom_bar_search),
                subtitle = stringResource(R.string.bottom_bar_search_desc),
                selected = selectedMode == BottomBarMode.SEARCH,
                onClick = { onSelect(BottomBarMode.SEARCH) },
            )
            PickerOptionRow(
                title = stringResource(R.string.bottom_bar_gemini),
                subtitle = stringResource(R.string.bottom_bar_gemini_desc),
                selected = selectedMode == BottomBarMode.GEMINI,
                onClick = { onSelect(BottomBarMode.GEMINI) },
            )
        }
    }
}

@Composable
internal fun FolderIconStylePickerSheet(
    selectedStyle: FolderIconStyle,
    onSelect: (FolderIconStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_folder_icon_style),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FolderIconStyle.entries.forEach { style ->
                PickerOptionRow(
                    title = folderIconStyleLabel(style),
                    subtitle = folderIconStyleDesc(style),
                    selected = selectedStyle == style,
                    onClick = { onSelect(style) },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun FolderOpenStylePickerSheet(
    selectedStyle: FolderOpenStyle,
    onSelect: (FolderOpenStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_folder_open_style),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FolderOpenStyle.entries.forEach { style ->
                PickerOptionRow(
                    title = folderOpenStyleLabel(style),
                    subtitle = folderOpenStyleDesc(style),
                    selected = selectedStyle == style,
                    onClick = { onSelect(style) },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun NotificationBadgeStylePickerSheet(
    selectedStyle: NotificationBadgeStyle,
    onSelect: (NotificationBadgeStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_notif_badge_style),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            NotificationBadgeStyle.entries.forEach { style ->
                PickerOptionRow(
                    title = notificationBadgeStyleLabel(style),
                    subtitle = notificationBadgeStyleDesc(style),
                    selected = selectedStyle == style,
                    onClick = { onSelect(style) },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun DrawerFoldersModePickerSheet(
    selectedMode: DrawerFoldersMode,
    onSelect: (DrawerFoldersMode) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_drawer_folders),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            DrawerFoldersMode.entries.forEach { mode ->
                PickerOptionRow(
                    title = drawerFoldersModeLabel(mode),
                    subtitle = drawerFoldersModeDesc(mode),
                    selected = selectedMode == mode,
                    onClick = { onSelect(mode) },
                )
            }
        }
    }
}

@Composable
internal fun FavoritesDisplayModePickerSheet(
    selectedMode: FavoritesDisplayMode,
    onSelect: (FavoritesDisplayMode) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.settings_favorites_display_mode),
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FavoritesDisplayMode.entries.forEach { mode ->
                PickerOptionRow(
                    title = favoritesDisplayModeLabel(mode),
                    subtitle = favoritesDisplayModeDesc(mode),
                    selected = selectedMode == mode,
                    onClick = { onSelect(mode) },
                )
            }
        }
    }
}

@Composable
internal fun MediaWidgetStylePickerSheet(
    selectedStyle: MediaWidgetStyle,
    selectedHeight: MediaWidgetHeight,
    onSelectStyle: (MediaWidgetStyle) -> Unit,
    onSelectHeight: (MediaWidgetHeight) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_media_widget_style),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            MediaWidgetStyle.entries.forEach { style ->
                PickerOptionRow(
                    title = mediaWidgetStyleLabel(style),
                    subtitle = mediaWidgetStyleDesc(style),
                    selected = selectedStyle == style,
                    onClick = { onSelectStyle(style) },
                )
            }
            if (selectedStyle == MediaWidgetStyle.EXPANDED) {
                HorizontalDivider(
                    color = SheetInk.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                SheetSectionHeader(stringResource(R.string.folder_widget_height))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MediaWidgetHeight.entries.forEach { height ->
                        val selected = height == selectedHeight
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(
                                    if (selected) SheetInk.copy(alpha = 0.22f)
                                    else SheetInk.copy(alpha = 0.07f),
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) {
                                        SheetInk.copy(alpha = 0.55f)
                                    } else {
                                        SheetInk.copy(alpha = 0.14f)
                                    },
                                    shape = shape,
                                )
                                .clickable { onSelectHeight(height) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mediaWidgetHeightLabel(height),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = SheetInk,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
internal fun FavoritesSpacingPickerSheet(
    selectedSpacing: FavoritesSpacing,
    onSelect: (FavoritesSpacing) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_favorites_spacing),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FavoritesSpacing.entries.forEach { spacing ->
                PickerOptionRow(
                    title = favoritesSpacingLabel(spacing),
                    subtitle = favoritesSpacingDesc(spacing),
                    selected = selectedSpacing == spacing,
                    onClick = { onSelect(spacing) },
                )
            }
        }
    }
}

@Composable
internal fun WeatherTempUnitPickerSheet(
    selectedUnit: WeatherTempUnit,
    onSelect: (WeatherTempUnit) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_weather_unit),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            WeatherTempUnit.entries.forEach { unit ->
                PickerOptionRow(
                    title = weatherTempUnitLabel(unit),
                    selected = selectedUnit == unit,
                    onClick = { onSelect(unit) },
                )
            }
        }
    }
}

@Composable
internal fun ThemePickerSheet(
    selectedMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ThemeMode.entries.forEach { mode ->
                PickerOptionRow(
                    title = themeModeLabel(mode),
                    selected = selectedMode == mode,
                    onClick = { onSelect(mode) },
                )
            }
            Text(
                text = stringResource(R.string.settings_theme_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.62f),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
internal fun WallpaperBlurPickerSheet(
    selectedMode: WallpaperBlurMode,
    onSelect: (WallpaperBlurMode) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_wallpaper_blur),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            WallpaperBlurMode.entries.forEach { mode ->
                PickerOptionRow(
                    title = wallpaperBlurModeLabel(mode),
                    selected = selectedMode == mode,
                    onClick = { onSelect(mode) },
                )
            }
            Text(
                text = stringResource(R.string.settings_wallpaper_blur_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.62f),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
internal fun SearchEnginePickerSheet(
    selectedEngine: WebSearchEngine,
    customUrlTemplate: String?,
    onSelect: (WebSearchEngine) -> Unit,
    onSaveCustomUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var editingCustom by remember { mutableStateOf(false) }
    var customInput by remember(customUrlTemplate) { mutableStateOf(customUrlTemplate.orEmpty()) }
    var customError by remember { mutableStateOf<CustomWebSearchUrlError?>(null) }
    val customDisplayName = customWebSearchDisplayName(customUrlTemplate)
    val openCustomEditor: () -> Unit = {
        customInput = customUrlTemplate.orEmpty()
        customError = null
        editingCustom = true
    }
    val saveCustom = {
        val error = validateCustomWebSearchUrl(customInput)
        if (error != null) {
            customError = error
        } else {
            onSaveCustomUrl(customInput)
        }
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (editingCustom) {
                Text(
                    text = stringResource(R.string.settings_custom_search_engine),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_custom_search_engine_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_custom_search_url_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicTextField(
                    value = customInput,
                    onValueChange = {
                        customInput = it
                        if (customError != null) customError = null
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                    cursorBrush = SolidColor(SheetInk),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { saveCustom() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SheetInk.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_custom_search_engine_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
                customError?.let { error ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = customWebSearchUrlErrorMessage(error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            customError = null
                            editingCustom = false
                        },
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = saveCustom) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.settings_web_search_engine),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
                Spacer(modifier = Modifier.height(10.dp))
                WebSearchEngine.entries
                    .filterNot { it == WebSearchEngine.CUSTOM }
                    .forEach { engine ->
                        PickerOptionRow(
                            title = engine.label,
                            selected = selectedEngine == engine,
                            onClick = { onSelect(engine) },
                        )
                    }
                PickerOptionRow(
                    title = stringResource(R.string.settings_custom_search_engine),
                    subtitle = customDisplayName
                        ?: stringResource(R.string.settings_custom_search_engine_not_set),
                    selected = selectedEngine == WebSearchEngine.CUSTOM,
                    onClick = {
                        if (customDisplayName != null) {
                            onSelect(WebSearchEngine.CUSTOM)
                        } else {
                            openCustomEditor()
                        }
                    },
                    trailingContent = {
                        IconButton(onClick = openCustomEditor) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.settings_custom_search_edit),
                                tint = SheetInk.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun customWebSearchUrlErrorMessage(error: CustomWebSearchUrlError): String = when (error) {
    CustomWebSearchUrlError.BLANK -> stringResource(R.string.settings_custom_search_url_required)
    CustomWebSearchUrlError.TOO_LONG -> stringResource(R.string.settings_custom_search_url_too_long)
    CustomWebSearchUrlError.MISSING_PLACEHOLDER,
    CustomWebSearchUrlError.MIXED_PLACEHOLDERS,
    CustomWebSearchUrlError.MULTIPLE_PLACEHOLDERS,
    -> stringResource(R.string.settings_custom_search_url_placeholder)
    CustomWebSearchUrlError.INVALID_SCHEME,
    CustomWebSearchUrlError.MALFORMED,
    -> stringResource(R.string.settings_custom_search_url_invalid)
}

@Composable
internal fun AssistantSearchEnginePickerSheet(
    selectedEngine: AssistantSearchEngine,
    onSelect: (AssistantSearchEngine) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_assistant_search_engine),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            AssistantSearchEngine.entries.forEach { engine ->
                PickerOptionRow(
                    title = engine.label,
                    selected = selectedEngine == engine,
                    onClick = { onSelect(engine) },
                )
            }
            Text(
                text = stringResource(R.string.settings_assistant_search_engine_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.62f),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
internal fun AssistantProviderPickerSheet(
    selectedEngine: AssistantSearchEngine,
    selectedCustomAppKey: String?,
    apps: List<AppInfo>,
    onSelectProvider: (AssistantSearchEngine) -> Unit,
    onSelectOtherApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val customApp = remember(selectedCustomAppKey, apps) {
        selectedCustomAppKey?.let { key -> apps.firstOrNull { it.appKey == key } }
    }
    val matchedProvider = remember(customApp) {
        customApp?.let { AssistantSearchEngine.fromPackage(it.packageName) }
    }
    val customSelected = selectedCustomAppKey != null && matchedProvider == null

    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_assistant_app),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            AssistantSearchEngine.entries.forEach { engine ->
                val installed = remember(engine, apps) { engine.resolveInstalledApp(apps) }
                val isSelected = if (selectedCustomAppKey == null) {
                    selectedEngine == engine
                } else {
                    matchedProvider == engine
                }
                PickerOptionRow(
                    title = engine.label,
                    subtitle = if (installed == null) stringResource(R.string.assistant_provider_web) else null,
                    selected = isSelected,
                    onClick = { onSelectProvider(engine) },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = SheetInk.copy(alpha = 0.10f),
            )
            PickerOptionRow(
                title = stringResource(R.string.assistant_provider_other_app),
                subtitle = if (customSelected) {
                    customApp?.appLabel ?: selectedCustomAppKey.substringBefore('|')
                } else {
                    null
                },
                selected = customSelected,
                onClick = onSelectOtherApp,
            )
        }
    }
}

@Composable
internal fun LanguagePickerSheet(
    selectedTag: String,
    systemLabel: String,
    languageTags: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PickerOptionRow(
                title = systemLabel,
                subtitle = stringResource(R.string.settings_language_system_desc),
                selected = selectedTag == AppLocale.SYSTEM,
                onClick = { onSelect(AppLocale.SYSTEM) },
            )
            languageTags.forEach { tag ->
                PickerOptionRow(
                    title = AppLocale.languageName(tag),
                    selected = selectedTag == tag,
                    onClick = { onSelect(tag) },
                )
            }
        }
    }
}

@Composable
internal fun AppFontPickerSheet(
    selectedPresetId: String,
    customFontName: String?,
    customFontVersion: Int,
    onSelectPreset: (AppFontPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onImportFont: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hasImportedCustom = remember(customFontName, customFontVersion) {
        customAppFontFile(context).isFile
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_app_font),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            AppFontPreset.entries
                .filterNot { it == AppFontPreset.CUSTOM }
                .forEach { preset ->
                    val title = preset.labelRes?.let { stringResource(it) } ?: preset.fixedLabel.orEmpty()
                    val subtitle = when (preset) {
                        AppFontPreset.DEFAULT -> "Josefin Sans & Work Sans"
                        AppFontPreset.SYSTEM -> stringResource(R.string.app_font_system_desc)
                        else -> null
                    }
                    val previewFamily = remember(preset) {
                        resolveAppFontFamily(context, preset)
                    }
                    PickerOptionRow(
                        title = title,
                        subtitle = subtitle,
                        selected = selectedPresetId == preset.id,
                        trailingContent = {
                            if (preset == AppFontPreset.DEFAULT) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                fontFamily = JosefinSans,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        ) {
                                            append("A")
                                        }
                                        withStyle(
                                            SpanStyle(
                                                fontFamily = WorkSans,
                                                fontWeight = FontWeight.Normal,
                                            ),
                                        ) {
                                            append("a")
                                        }
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SheetInk.copy(alpha = 0.72f),
                                )
                            } else {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = previewFamily,
                                    ),
                                    color = SheetInk.copy(alpha = 0.72f),
                                )
                            }
                        },
                        onClick = { onSelectPreset(preset) },
                    )
                }
            if (hasImportedCustom) {
                val customPreviewFamily = remember(customFontName, customFontVersion) {
                    resolveAppFontFamily(context, AppFontPreset.CUSTOM)
                }
                PickerOptionRow(
                    title = stringResource(
                        R.string.clock_font_custom_named,
                        customFontName ?: "font.ttf",
                    ),
                    selected = selectedPresetId == AppFontPreset.CUSTOM.id,
                    trailingContent = {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = customPreviewFamily,
                            ),
                            color = SheetInk.copy(alpha = 0.72f),
                        )
                    },
                    onClick = onSelectCustom,
                )
            }
            Text(
                text = stringResource(R.string.clock_font_import),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = SheetInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onImportFont)
                    .padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
    }
}

@Composable
internal fun SupportOpenLauncherSheet(
    onOpenSupportPage: () -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_favorite),
                    contentDescription = null,
                    tint = SheetInk,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.settings_support_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SheetInk,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_support_body),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.78f),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onOpenSupportPage,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_support_open_page))
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_open_in_new),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.accessibility_disclosure_decline),
                    color = SheetInk.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
internal fun SearchFilesSheet(
    folders: List<SearchFolderInfo>,
    maxFolders: Int,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_search_files),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_search_files_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SheetInk.copy(alpha = 0.62f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (folders.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_search_files_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SheetInk.copy(alpha = 0.62f),
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                )
            } else {
                folders.forEach { folder ->
                    val subtitle = when {
                        !folder.hasAccess -> stringResource(R.string.settings_search_files_access_lost)
                        else -> folder.pathHint?.takeIf { it != folder.label }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_folder),
                            contentDescription = null,
                            tint = if (folder.hasAccess) SheetInk else SheetInk.copy(alpha = 0.45f),
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (folder.hasAccess) SheetInk else SheetInk.copy(alpha = 0.62f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subtitle != null) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SheetInk.copy(alpha = 0.62f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = { onRemoveFolder(folder.uri) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.action_remove),
                                tint = SheetInk.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onAddFolder,
                enabled = folders.size < maxFolders,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_search_files_add_folder))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
