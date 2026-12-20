package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockTimeText
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.IconPackInfo
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.customFontFile
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import kotlin.math.roundToInt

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
internal fun ClockSettingsSheet(
    showClock: Boolean,
    clockPositionPercent: Int,
    selectedStyle: ClockStyle,
    selectedFormat: ClockFormat,
    selectedPresetId: String,
    currentClockFontSpec: ClockFontSpec,
    customFontName: String?,
    onShowClockChange: (Boolean) -> Unit,
    onClockPositionChangeFinished: (Int) -> Unit,
    onSelectStyle: (ClockStyle) -> Unit,
    onSelectFormat: (ClockFormat) -> Unit,
    onSelectPreset: (ClockFontPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onImportFont: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hasImportedCustom = remember(customFontName) {
        customFontFile(context).isFile
    }
    var clockPosSlider by remember(clockPositionPercent) {
        mutableFloatStateOf(clockPositionPercent.toFloat())
    }
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.settings_clock_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SheetToggleRow(
                title = stringResource(R.string.settings_show_clock),
                subtitle = stringResource(R.string.settings_show_clock_desc),
                checked = showClock,
                onCheckedChange = onShowClockChange,
            )
            if (showClock) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ClockTimeText(
                        hours = if (selectedFormat.is24Hour(context)) "13" else "1",
                        minutes = "45",
                        fontSpec = currentClockFontSpec,
                        style = selectedStyle,
                        scale = 0.72f,
                        clockFontPreset = selectedPresetId,
                        clockFontCustomName = customFontName,
                    )
                }

                HorizontalDivider(
                    color = SheetInk.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                SheetSliderRow(
                    title = stringResource(R.string.settings_clock_position),
                    valueLabel = "${clockPosSlider.roundToInt()}%",
                    subtitle = stringResource(R.string.settings_clock_position_desc),
                    value = clockPosSlider,
                    onValueChange = { clockPosSlider = it },
                    onValueChangeFinished = { onClockPositionChangeFinished(clockPosSlider.roundToInt()) },
                    valueRange = MIN_CLOCK_POSITION_PERCENT.toFloat()..MAX_CLOCK_POSITION_PERCENT.toFloat(),
                    steps = 19,
                )

                HorizontalDivider(
                    color = SheetInk.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                SheetSectionHeader(stringResource(R.string.settings_clock_style))
                ClockStyle.entries.forEach { style ->
                    PickerOptionRow(
                        title = stringResource(style.labelRes),
                        subtitle = stringResource(style.subtitleRes),
                        selected = selectedStyle == style,
                        trailingContent = {
                            ClockTimeText(
                                hours = "12",
                                minutes = "39",
                                fontSpec = currentClockFontSpec,
                                style = style,
                                scale = 0.36f,
                                clockFontPreset = selectedPresetId,
                                clockFontCustomName = customFontName,
                            )
                        },
                        onClick = { onSelectStyle(style) },
                    )
                }

                HorizontalDivider(
                    color = SheetInk.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                SheetSectionHeader(stringResource(R.string.settings_clock_font))
                ClockFontPreset.entries
                    .filterNot { it == ClockFontPreset.CUSTOM }
                    .forEach { preset ->
                        val previewSpec = remember(preset) {
                            resolveClockFontSpec(context, preset.id)
                        }
                        PickerOptionRow(
                            title = preset.label,
                            selected = selectedPresetId == preset.id,
                            trailingContent = {
                                ClockTimeText(
                                    hours = "12",
                                    minutes = "39",
                                    fontSpec = previewSpec,
                                    style = selectedStyle,
                                    scale = 0.36f,
                                    clockFontPreset = preset.id,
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

                HorizontalDivider(
                    color = SheetInk.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                SheetSectionHeader(stringResource(R.string.settings_clock_format))
                ClockFormat.entries.forEach { format ->
                    val example = if (format.is24Hour(context)) "13:45" else "1:45"
                    PickerOptionRow(
                        title = stringResource(format.labelRes),
                        subtitle = if (format == ClockFormat.SYSTEM) {
                            stringResource(R.string.clock_format_system_desc, example)
                        } else {
                            example
                        },
                        selected = selectedFormat == format,
                        onClick = { onSelectFormat(format) },
                    )
                }
            }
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
) {
    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_favorites_display_mode),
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
internal fun SearchEnginePickerSheet(
    selectedEngine: WebSearchEngine,
    onSelect: (WebSearchEngine) -> Unit,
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
                text = stringResource(R.string.settings_web_search_engine),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            Spacer(modifier = Modifier.height(10.dp))
            WebSearchEngine.entries.forEach { engine ->
                PickerOptionRow(
                    title = engine.label,
                    selected = selectedEngine == engine,
                    onClick = { onSelect(engine) },
                )
            }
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
