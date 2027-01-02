package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.LocalWidgetActionController
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_SEARCH_FILE_FOLDERS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService
import io.github.bonfiglioalessio.openlauncher.ui.components.AccessibilityDisclosureDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.CalendarPickerSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.HeaderSystemMetricsSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalIconPackKey
import io.github.bonfiglioalessio.openlauncher.ui.components.NiagaraBottomSheet
import io.github.bonfiglioalessio.openlauncher.ui.components.ScheduleTimePickerDialog
import io.github.bonfiglioalessio.openlauncher.ui.home.EditFavoritesSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditQuickChipsSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.EditWidgetsSheet
import io.github.bonfiglioalessio.openlauncher.ui.home.PickFavoriteAppsSheet
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import io.github.bonfiglioalessio.openlauncher.util.PROJECT_SUPPORT_URL

/** Shows the sheet or dialog [SettingsUi.sheet] names, over whichever Settings page is open. */
@Composable
internal fun SettingsSheetsHost(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val context = LocalContext.current
    val widgetController = LocalWidgetActionController.current

    // Kept across openings, so the widget editor lists the last known widgets while it reloads.
    var widgetProviders by remember { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetPrivateProfileSerials by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingWidgetProviders by remember { mutableStateOf(false) }
    val editingWidgets = ui.sheet == SettingsSheet.EditWidgets
    LaunchedEffect(editingWidgets) {
        if (editingWidgets) {
            isLoadingWidgetProviders = true
            val (privateSerials, providers) = ui.viewModel.loadWidgetProvidersWithPrivateSerials()
            widgetPrivateProfileSerials = privateSerials
            widgetProviders = providers
            isLoadingWidgetProviders = false
        }
    }

    when (val sheet = ui.sheet) {
        null -> Unit

        SettingsSheet.EditFavorites -> {
            val folderFallbackName = stringResource(R.string.folder_default_name)
            AppSheet(ui, sheetGesturesEnabled = false) {
                EditFavoritesSheet(
                    favorites = ui.favorites,
                    folders = ui.folders.filter { it.isOnHome },
                    folderAppsByFolderId = ui.folderAppsByFolderId,
                    shortcuts = ui.homeShortcuts,
                    allApps = ui.appList,
                    resolveApp = { fav ->
                        val serial = fav.userHandleString.toLongOrNull() ?: 0L
                        ui.appList.firstOrNull {
                            it.packageName == fav.packageName && it.userSerialNumber == serial
                        } ?: ui.appList.firstOrNull { it.packageName == fav.packageName }
                    },
                    onSave = { draft ->
                        ui.viewModel.saveHomeLayout(draft, folderFallbackName)
                        ui.closeSheet()
                    },
                    onDismiss = ui::closeSheet,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SettingsSheet.EditQuickChips -> AppSheet(ui, sheetGesturesEnabled = false) {
            EditQuickChipsSheet(
                currentChips = prefs.quickChips,
                allApps = ui.appList,
                showQuickChips = prefs.showQuickChips,
                onToggleShowQuickChips = { enabled -> ui.save { setShowQuickChips(enabled) } },
                placement = prefs.resolvedQuickChipsPlacement,
                shape = prefs.resolvedQuickChipsShape,
                alignment = prefs.resolvedQuickChipsAlignment,
                displayMode = prefs.resolvedQuickChipsDisplayMode,
                onSaveStyle = { p, s, a, d -> ui.save { setQuickChipsStyle(p, s, a, d) } },
                onSave = { updated ->
                    ui.viewModel.saveQuickChips(updated)
                    ui.closeSheet()
                },
                onDismiss = ui::closeSheet,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsSheet.EditQuickButton -> AppSheet(ui) {
            EditQuickButtonSheet(
                showQuickButton = prefs.showQuickButton,
                tapAction = prefs.resolvedQuickButtonTap,
                swipeUpAction = prefs.resolvedQuickButtonSwipeUp,
                longPressAction = prefs.resolvedQuickButtonLongPress,
                apps = ui.persistableApps,
                isAccessibilityEnabled = ui.permissions.accessibility,
                onShowQuickButtonChange = { enabled -> ui.save { setShowQuickButton(enabled) } },
                onTapActionChange = { action ->
                    if (!ui.launchesPrivateSpaceApp(action)) ui.save { setQuickButtonTapAction(action) }
                },
                onSwipeUpActionChange = { action ->
                    if (!ui.launchesPrivateSpaceApp(action)) ui.save { setQuickButtonSwipeUpAction(action) }
                },
                onLongPressActionChange = { action ->
                    if (!ui.launchesPrivateSpaceApp(action)) ui.save { setQuickButtonLongPressAction(action) }
                },
                onOpenAccessibilityDisclosure = { ui.open(SettingsSheet.AccessibilityDisclosure) },
                onDismiss = ui::closeSheet,
            )
        }

        SettingsSheet.EditWidgets -> AppSheet(ui, sheetGesturesEnabled = false) {
            EditWidgetsSheet(
                activeWidgets = prefs.homeWidgets,
                carouselHeight = WidgetCarouselHeight.fromId(prefs.widgetCarouselHeight),
                monochromeTheme = prefs.widgetMonochromeTheme,
                onMonochromeThemeChange = { enabled -> ui.save { setWidgetMonochromeTheme(enabled) } },
                cornerRadiusDp = prefs.widgetCornerRadiusDp,
                onCornerRadiusChange = { radiusDp -> ui.save { setWidgetCornerRadiusDp(radiusDp) } },
                hostManager = ui.viewModel.widgetHostManager,
                allApps = ui.appList,
                providers = widgetProviders,
                isLoadingProviders = isLoadingWidgetProviders,
                privateProfileSerials = widgetPrivateProfileSerials,
                onHeightChange = { preset -> ui.save { setWidgetCarouselHeight(preset.id) } },
                onReorder = ui.viewModel::reorderHomeWidgets,
                onReconfigure = { id -> widgetController?.reconfigureWidget(id) },
                onRemove = ui.viewModel::removeHomeWidget,
                onAddWidget = { item -> widgetController?.addWidget(item) },
                onDismiss = ui::closeSheet,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsSheet.HiddenApps -> HiddenAppsSheet(
            iconPackPackage = prefs.iconPackPackage,
            hiddenApps = ui.hiddenApps,
            onShowApp = { app -> ui.save { setAppHidden(app.appKey, false) } },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.CustomizedApps -> CustomizedAppsSheet(
            iconPackPackage = prefs.iconPackPackage,
            apps = ui.customizedApps,
            onReset = ui.viewModel::resetAppCustomization,
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.MutedHubApps -> MutedHubAppsSheet(
            iconPackPackage = prefs.iconPackPackage,
            mutedPackages = prefs.mutedHubPackages,
            apps = ui.persistableApps,
            onUnmute = { pkg -> ui.save { setHubPackageMuted(pkg, false) } },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.MindfulDelayApps -> AppSheet(ui, sheetGesturesEnabled = false) {
            val initialSelectedKeys = remember(prefs.mindfulDelayAppKeys) { prefs.mindfulDelayAppKeys }
            PickFavoriteAppsSheet(
                allApps = ui.appList,
                initialSelectedKeys = initialSelectedKeys,
                title = stringResource(R.string.mindful_delay_picker_title),
                includePausedProfiles = true,
                selectedFirst = true,
                onSave = { selected ->
                    ui.viewModel.saveMindfulDelayApps(selected)
                    ui.closeSheet()
                },
                onDismiss = ui::closeSheet,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Losing the permission while the picker is open leaves nothing to pick from.
        SettingsSheet.CalendarPicker -> if (ui.permissions.calendar) {
            CalendarPickerSheet(
                calendars = ui.calendars,
                hiddenCalendarIds = prefs.hiddenCalendarIds,
                onToggleCalendar = { calendarId, shown ->
                    ui.save { setCalendarHidden(calendarId, hidden = !shown) }
                },
                onSetHiddenCalendarIds = { ids -> ui.save { setHiddenCalendarIds(ids) } },
                onDismiss = ui::closeSheet,
            )
        }

        SettingsSheet.IconPack -> IconPackPickerSheet(
            selectedPackage = prefs.iconPackPackage,
            installedIconPacks = ui.installedIconPacks,
            onSelect = { pkg ->
                ui.save { setIconPackPackage(pkg) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.ClockFont -> ClockFontPickerSheet(
            selectedStyle = ui.clockStyle,
            selectedPresetId = prefs.clockFontPreset,
            selectedWeightId = prefs.clockFontWeight,
            customFontName = prefs.clockFontCustomName,
            appFontPreset = prefs.appFontPreset,
            appFontLabel = appFontLabel(ui),
            appFontVersion = ui.appFontVersion,
            onSelectPreset = { preset -> ui.save { setClockFont(preset.id) } },
            onSelectCustom = {
                val customName = prefs.clockFontCustomName
                ui.save { setClockFont(ClockFontPreset.CUSTOM.id, customName) }
            },
            onImportFont = ui::importClockFont,
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.StandbyMetrics -> NiagaraBottomSheet(onDismiss = ui::closeSheet) {
            HeaderSystemMetricsSheet(
                enabledMetrics = prefs.standbySystemMetrics,
                description = stringResource(R.string.standby_system_info_desc),
                onToggleMetric = { metric, enabled ->
                    val updated = if (enabled) {
                        prefs.standbySystemMetrics + metric
                    } else {
                        prefs.standbySystemMetrics - metric
                    }
                    ui.save { setStandbySystemMetrics(updated) }
                },
            )
        }

        SettingsSheet.SystemMetrics -> NiagaraBottomSheet(onDismiss = ui::closeSheet) {
            HeaderSystemMetricsSheet(
                enabledMetrics = prefs.headerSystemMetrics,
                onToggleMetric = { metric, enabled ->
                    val updated = if (enabled) {
                        SystemInfoMetric.entries.filter { it == metric || it in prefs.headerSystemMetrics }
                    } else {
                        prefs.headerSystemMetrics.filterNot { it == metric }
                    }
                    ui.save { setHeaderSystemMetrics(updated) }
                },
            )
        }

        SettingsSheet.AppFont -> AppFontPickerSheet(
            selectedPresetId = prefs.appFontPreset,
            customFontName = prefs.appFontCustomName,
            customFontVersion = ui.appFontVersion,
            onSelectPreset = { preset -> ui.save { setAppFont(preset.id) } },
            onSelectCustom = {
                val customName = prefs.appFontCustomName
                ui.save { setAppFont(AppFontPreset.CUSTOM.id, customName) }
            },
            onImportFont = ui::importAppFont,
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.InlineNotifications -> InlineNotificationsSheet(
            favorites = prefs.inlineNotificationsFavorites,
            folders = prefs.inlineNotificationsFolders,
            appList = prefs.inlineNotificationsAppList,
            onFavoritesChange = { enabled -> ui.save { setInlineNotificationsFavorites(enabled) } },
            onFoldersChange = { enabled -> ui.save { setInlineNotificationsFolders(enabled) } },
            onAppListChange = { enabled -> ui.save { setInlineNotificationsAppList(enabled) } },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.BottomBar -> BottomBarPickerSheet(
            selectedMode = ui.bottomBarMode,
            onSelect = { mode ->
                ui.save { setBottomBarMode(mode.id) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.FavoritesDisplayMode -> FavoritesDisplayModePickerSheet(
            selectedMode = prefs.resolvedFavoritesDisplayMode,
            onSelect = { mode ->
                ui.save { setFavoritesDisplayMode(mode) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.DrawerDisplayMode -> FavoritesDisplayModePickerSheet(
            title = stringResource(Setting.DRAWER_DISPLAY_MODE.titleRes),
            selectedMode = prefs.resolvedDrawerDisplayMode,
            onSelect = { mode ->
                ui.save { setDrawerDisplayMode(mode) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.SearchDisplayMode -> FavoritesDisplayModePickerSheet(
            title = stringResource(Setting.SEARCH_DISPLAY_MODE.titleRes),
            selectedMode = prefs.resolvedSearchDisplayMode,
            onSelect = { mode ->
                ui.save { setSearchDisplayMode(mode) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.FavoritesSpacing -> FavoritesSpacingPickerSheet(
            selectedSpacing = prefs.resolvedFavoritesSpacing,
            onSelect = { spacing ->
                ui.save { setFavoritesSpacing(spacing) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.MediaWidgetStyle -> MediaWidgetStylePickerSheet(
            selectedStyle = prefs.resolvedMediaWidgetStyle,
            selectedHeight = prefs.resolvedMediaWidgetHeight,
            onSelectStyle = { style ->
                ui.save { setMediaWidgetStyle(style) }
                if (style == MediaWidgetStyle.DEFAULT) ui.closeSheet()
            },
            onSelectHeight = { height -> ui.save { setMediaWidgetHeight(height) } },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.DrawerFoldersMode -> DrawerFoldersModePickerSheet(
            selectedMode = prefs.resolvedDrawerFoldersMode,
            onSelect = { mode ->
                ui.save { setDrawerFoldersMode(mode) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.FolderIconStyle -> FolderIconStylePickerSheet(
            selectedStyle = prefs.resolvedFolderIconStyle,
            onSelect = { style ->
                ui.save { setFolderIconStyle(style) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.FolderOpenStyle -> FolderOpenStylePickerSheet(
            selectedStyle = prefs.resolvedFolderOpenStyle,
            onSelect = { style ->
                ui.save { setFolderOpenStyle(style) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.NotificationBadgeStyle -> NotificationBadgeStylePickerSheet(
            selectedStyle = prefs.resolvedNotificationBadgeStyle,
            onSelect = { style ->
                ui.save { setNotificationBadgeStyle(style) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.Theme -> ThemePickerSheet(
            selectedMode = ui.themeMode,
            onSelect = { mode ->
                ui.save { setThemeMode(mode) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.WallpaperBlur -> WallpaperBlurPickerSheet(
            selectedMode = prefs.resolvedWallpaperBlurMode,
            onSelect = { mode ->
                ui.save { setWallpaperBlurMode(mode) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        is SettingsSheet.NightDimTime -> {
            val setting = when (sheet.target) {
                NightDimTimeTarget.START -> Setting.WALLPAPER_NIGHT_DIM_START
                NightDimTimeTarget.END -> Setting.WALLPAPER_NIGHT_DIM_END
            }
            val initialMinutes = when (sheet.target) {
                NightDimTimeTarget.START -> prefs.wallpaperNightDimStartMinutes
                NightDimTimeTarget.END -> prefs.wallpaperNightDimEndMinutes
            }
            val clockFormat = ui.clockFormat
            val use24h = remember(clockFormat, context) { clockFormat.is24Hour(context) }
            ScheduleTimePickerDialog(
                initialHour = initialMinutes / 60,
                initialMinute = initialMinutes % 60,
                use24h = use24h,
                title = stringResource(setting.titleRes),
                onDismiss = ui::closeSheet,
                onTimeSelected = { hour, minute ->
                    val minutes = hour * 60 + minute
                    ui.save {
                        when (sheet.target) {
                            NightDimTimeTarget.START -> setWallpaperNightDimStartMinutes(minutes)
                            NightDimTimeTarget.END -> setWallpaperNightDimEndMinutes(minutes)
                        }
                    }
                },
            )
        }

        SettingsSheet.SearchEngine -> SearchEnginePickerSheet(
            selectedEngine = ui.webSearchEngine,
            onSelect = { engine ->
                ui.save { setWebSearchEngine(engine.id) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.AssistantSearchEngine -> AssistantSearchEnginePickerSheet(
            selectedEngine = ui.assistantSearchEngine,
            onSelect = { engine ->
                ui.save { setAssistantSearchEngine(engine.id) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        is SettingsSheet.Swipe -> AppSheet(ui) {
            QuickButtonActionPickerContent(
                title = stringResource(sheet.direction.setting.titleRes),
                selectedAction = prefs.resolvedSwipe(sheet.direction),
                includeEditQuickButton = false,
                // Private Space apps are never persisted (gesture bindings live in prefs).
                apps = ui.persistableApps,
                onBack = null,
                onSelect = { chosen ->
                    ui.save { setHomeSwipeAction(sheet.direction, chosen) }
                    if (chosen.requiresAccessibility && !ui.permissions.accessibility) {
                        ui.open(SettingsSheet.AccessibilityDisclosure)
                    } else {
                        ui.closeSheet()
                    }
                },
            )
        }

        SettingsSheet.AssistantApp -> AssistantProviderPickerSheet(
            selectedEngine = ui.assistantSearchEngine,
            selectedCustomAppKey = prefs.assistantAppKey,
            apps = ui.appList,
            onSelectProvider = { engine ->
                ui.save {
                    setAssistantSearchEngine(engine.id)
                    setAssistantAppKey(null)
                }
                ui.closeSheet()
            },
            onSelectOtherApp = { ui.open(SettingsSheet.AssistantOtherApp) },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.AssistantOtherApp -> DefaultAppSheet(
            ui = ui,
            setting = Setting.ASSISTANT_APP,
            selectedAppKey = prefs.assistantAppKey,
            onSelect = { appKey -> ui.save { setAssistantAppKey(appKey) } },
        )

        SettingsSheet.CalendarApp -> DefaultAppSheet(
            ui = ui,
            setting = Setting.CALENDAR_APP,
            selectedAppKey = prefs.calendarAppKey,
            onSelect = { appKey -> ui.save { setCalendarAppKey(appKey) } },
        )

        SettingsSheet.ClockApp -> DefaultAppSheet(
            ui = ui,
            setting = Setting.CLOCK_APP,
            selectedAppKey = prefs.clockAppKey,
            onSelect = { appKey -> ui.save { setClockAppKey(appKey) } },
        )

        SettingsSheet.WeatherTempUnit -> WeatherTempUnitPickerSheet(
            selectedUnit = prefs.resolvedWeatherTempUnit,
            onSelect = { unit ->
                ui.save { setWeatherTempUnit(unit) }
                ui.closeSheet()
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.WeatherApp -> DefaultAppSheet(
            ui = ui,
            setting = Setting.WEATHER_APP,
            selectedAppKey = prefs.weatherAppKey,
            onSelect = { appKey -> ui.save { setWeatherAppKey(appKey) } },
        )

        SettingsSheet.Language -> LanguagePickerSheet(
            selectedTag = ui.languageTag,
            systemLabel = stringResource(R.string.settings_language_system),
            languageTags = ui.languageTags,
            onSelect = ui::applyLanguage,
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.ExportBackup -> ExportBackupDialog(
            includeTodos = ui.exportIncludeTodos,
            onIncludeTodosChange = { ui.exportIncludeTodos = it },
            onConfirm = ui::exportBackup,
            onDismiss = ui::closeSheet,
        )

        is SettingsSheet.RestoreBackup -> {
            val folderFallbackName = stringResource(R.string.folder_default_name)
            RestoreBackupDialog(
                replacesTodos = sheet.backup.todos != null,
                onConfirm = { ui.restoreBackup(sheet.backup, folderFallbackName) },
                onDismiss = ui::closeSheet,
            )
        }

        SettingsSheet.AccessibilityDisclosure -> AccessibilityDisclosureDialog(
            onConfirm = {
                ui.closeSheet()
                ScreenLockAccessibilityService.openSettings(context)
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.Support -> SupportOpenLauncherSheet(
            onOpenSupportPage = {
                ui.closeSheet()
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_SUPPORT_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            onDismiss = ui::closeSheet,
        )

        SettingsSheet.SearchFiles -> SearchFilesSheet(
            folders = ui.searchFileFolders,
            maxFolders = MAX_SEARCH_FILE_FOLDERS,
            onAddFolder = ui::addSearchFolder,
            onRemoveFolder = { uri -> ui.viewModel.removeSearchFileFolder(uri) },
            onDismiss = ui::closeSheet,
        )
    }
}

/** A bottom sheet whose content draws app icons, so it follows the chosen icon pack. */
@Composable
private fun AppSheet(
    ui: SettingsUi,
    sheetGesturesEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    NiagaraBottomSheet(
        onDismiss = ui::closeSheet,
        sheetGesturesEnabled = sheetGesturesEnabled,
    ) {
        CompositionLocalProvider(LocalIconPackKey provides ui.homePrefs.iconPackPackage) {
            content()
        }
    }
}

/** Picks the app [setting] opens, or none to follow the system default. */
@Composable
private fun DefaultAppSheet(
    ui: SettingsUi,
    setting: Setting,
    selectedAppKey: String?,
    onSelect: (String?) -> Unit,
) {
    AppSheet(ui) {
        DefaultAppPickerSheet(
            title = stringResource(setting.titleRes),
            description = setting.descriptionRes?.let { stringResource(it) },
            selectedAppKey = selectedAppKey,
            apps = ui.persistableApps,
            onSelect = { appKey ->
                if (!ui.isPrivateSpaceApp(appKey)) onSelect(appKey)
                ui.closeSheet()
            },
        )
    }
}

/** Private Space apps are never persisted, so an action that launches one is not saved. */
private fun SettingsUi.launchesPrivateSpaceApp(action: QuickButtonAction): Boolean =
    action is QuickButtonAction.LaunchApp && isPrivateSpaceApp(action.appKey)
