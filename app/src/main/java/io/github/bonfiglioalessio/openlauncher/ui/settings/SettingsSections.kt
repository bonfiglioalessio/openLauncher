package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.ui.home.widgetHeightLabelRes
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import kotlin.math.roundToInt

@Composable
internal fun SettingsHubContent(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
) {
    SettingsCategory.entries.forEach { category ->
        SettingsCategoryRow(
            iconRes = category.iconRes,
            title = stringResource(category.titleRes),
            subtitle = stringResource(category.subtitleRes),
            showAttentionDot = category.needsAttention(
                notifAccessMissing = notifAccessMissing,
                accessibilityMissing = accessibilityMissing,
                contactsPermissionMissing = contactsPermissionMissing,
            ),
            onClick = { onSelectCategory(category) },
        )
    }
    SettingsFooter()
}

@Composable
internal fun AppearanceSettingsContent(
    homePrefs: HomePrefs,
    themeMode: ThemeMode,
    selectedPackLabel: String,
    selectedClockStyle: ClockStyle,
    selectedClockFontLabel: String,
    selectedClockFormat: ClockFormat,
    onOpenThemeDialog: () -> Unit,
    onOpenIconPackDialog: () -> Unit,
    onOpenClockDialog: () -> Unit,
    onTextScaleChangeFinished: (Int) -> Unit,
    onSeparateTextSizesChange: (Boolean) -> Unit,
    onHomeTextSpChangeFinished: (Int) -> Unit,
    onDrawerTextSpChangeFinished: (Int) -> Unit,
    onWallpaperDimChangeFinished: (Int) -> Unit,
    onHideStatusBarChange: (Boolean) -> Unit,
    onHideNavBarChange: (Boolean) -> Unit,
) {
    var textScaleSlider by remember(homePrefs.textSizeScale) {
        mutableFloatStateOf(homePrefs.textSizeScale)
    }
    var homeTextSpSlider by remember(homePrefs.homeTextSizeSp) {
        mutableFloatStateOf(homePrefs.homeTextSizeSp.toFloat())
    }
    var drawerTextSpSlider by remember(homePrefs.drawerTextSizeSp) {
        mutableFloatStateOf(homePrefs.drawerTextSizeSp.toFloat())
    }
    var wallpaperDimSlider by remember(homePrefs.wallpaperDimPercent) {
        mutableFloatStateOf(homePrefs.wallpaperDimPercent.toFloat())
    }

    SectionHeader(stringResource(R.string.settings_subsection_style))
    SettingsAction(
        title = stringResource(R.string.settings_theme),
        subtitle = themeModeLabel(themeMode),
        onClick = onOpenThemeDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_icon_pack),
        subtitle = selectedPackLabel,
        onClick = onOpenIconPackDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_clock_title),
        subtitle = if (homePrefs.showClock) {
            "${stringResource(selectedClockStyle.labelRes)} · $selectedClockFontLabel · ${
                stringResource(selectedClockFormat.labelRes)
            }"
        } else {
            stringResource(R.string.clock_hidden)
        },
        onClick = onOpenClockDialog,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_subsection_text))
    SettingsSliderRow(
        title = stringResource(R.string.settings_text_size),
        valueLabel = "${(textScaleSlider * 100).roundToInt()}%",
        value = textScaleSlider,
        onValueChange = { textScaleSlider = it },
        onValueChangeFinished = { onTextScaleChangeFinished((textScaleSlider * 100).roundToInt()) },
        valueRange = MIN_TEXT_SCALE_PERCENT / 100f..MAX_TEXT_SCALE_PERCENT / 100f,
        steps = (MAX_TEXT_SCALE_PERCENT - MIN_TEXT_SCALE_PERCENT) / 5 - 1,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_separate_text_sizes),
        subtitle = stringResource(R.string.settings_separate_text_sizes_desc),
        checked = homePrefs.separateTextSizes,
        onCheckedChange = onSeparateTextSizesChange,
    )
    if (homePrefs.separateTextSizes) {
        TextSizeSpSlider(
            title = stringResource(R.string.settings_home_text_size),
            value = homeTextSpSlider,
            onValueChange = { homeTextSpSlider = it },
            onValueChangeFinished = { onHomeTextSpChangeFinished(homeTextSpSlider.roundToInt()) },
        )
        TextSizeSpSlider(
            title = stringResource(R.string.settings_drawer_text_size),
            value = drawerTextSpSlider,
            onValueChange = { drawerTextSpSlider = it },
            onValueChangeFinished = { onDrawerTextSpChangeFinished(drawerTextSpSlider.roundToInt()) },
        )
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_subsection_screen))
    val dimRounded = wallpaperDimSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_wallpaper_dim),
        valueLabel = if (dimRounded == 0) stringResource(R.string.settings_off) else "$dimRounded%",
        subtitle = stringResource(R.string.settings_wallpaper_dim_desc),
        value = wallpaperDimSlider,
        onValueChange = { wallpaperDimSlider = it },
        onValueChangeFinished = { onWallpaperDimChangeFinished(wallpaperDimSlider.roundToInt()) },
        valueRange = 0f..70f,
        steps = 13,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_hide_status_bar),
        subtitle = stringResource(R.string.settings_hide_status_bar_desc),
        checked = homePrefs.hideStatusBar,
        onCheckedChange = onHideStatusBarChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_hide_nav_bar),
        subtitle = stringResource(R.string.settings_hide_nav_bar_desc),
        checked = homePrefs.hideNavBar,
        onCheckedChange = onHideNavBarChange,
    )
}

@Composable
internal fun HomeSettingsContent(
    homePrefs: HomePrefs,
    homeItemsCount: Int,
    notifAccessMissing: Boolean,
    isCalendarGranted: Boolean,
    onOpenEditFavorites: () -> Unit,
    onOpenFavoritesDisplayModeDialog: () -> Unit,
    onShowFavoritesOnHomeChange: (Boolean) -> Unit,
    onOpenDrawerFoldersModeDialog: () -> Unit,
    onOpenFolderIconStyleDialog: () -> Unit,
    onOpenFolderOpenStyleDialog: () -> Unit,
    onShowHomeWidgetsChange: (Boolean) -> Unit,
    onOpenEditWidgets: () -> Unit,
    onOpenEditQuickChips: () -> Unit,
    onShowMediaWidgetChange: (Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onOpenNotifAccess: () -> Unit,
    onShowNotificationPreviewsChange: (Boolean) -> Unit,
    onOpenInlineNotificationsDialog: () -> Unit,
) {
    SectionHeader(stringResource(R.string.settings_section_favorites))
    SettingsToggle(
        title = stringResource(R.string.settings_show_favorites_on_home),
        subtitle = stringResource(R.string.settings_show_favorites_on_home_desc),
        checked = homePrefs.showFavoritesOnHome,
        onCheckedChange = onShowFavoritesOnHomeChange,
    )
    SettingsAction(
        title = stringResource(R.string.settings_manage_favorites),
        subtitle = pluralStringResource(
            R.plurals.settings_favorites_count,
            homeItemsCount,
            homeItemsCount,
        ),
        onClick = onOpenEditFavorites,
    )
    SettingsAction(
        title = stringResource(R.string.settings_favorites_display_mode),
        subtitle = favoritesDisplayModeLabel(homePrefs.resolvedFavoritesDisplayMode),
        onClick = onOpenFavoritesDisplayModeDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_drawer_folders),
        subtitle = drawerFoldersModeLabel(homePrefs.resolvedDrawerFoldersMode),
        onClick = onOpenDrawerFoldersModeDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_folder_icon_style),
        subtitle = folderIconStyleLabel(homePrefs.resolvedFolderIconStyle),
        onClick = onOpenFolderIconStyleDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_folder_open_style),
        subtitle = folderOpenStyleLabel(homePrefs.resolvedFolderOpenStyle),
        onClick = onOpenFolderOpenStyleDialog,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_home_widgets))
    SettingsToggle(
        title = stringResource(R.string.settings_show_home_widgets),
        subtitle = stringResource(R.string.settings_show_home_widgets_desc),
        checked = homePrefs.showHomeWidgets,
        onCheckedChange = onShowHomeWidgetsChange,
    )
    if (homePrefs.showHomeWidgets) {
        SettingsAction(
            title = stringResource(R.string.settings_calendar_access),
            subtitle = stringResource(
                if (isCalendarGranted) R.string.settings_calendar_granted else R.string.settings_calendar_not_granted,
            ),
            onClick = {
                if (!isCalendarGranted) {
                    onRequestCalendarAccess()
                }
            },
        )
    }
    val carouselHeightPreset = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight)
    val carouselHeightLabel = stringResource(widgetHeightLabelRes(carouselHeightPreset))
    SettingsAction(
        title = stringResource(R.string.settings_widget_carousel),
        subtitle = if (homePrefs.homeWidgets.isEmpty()) {
            stringResource(R.string.settings_widget_carousel_empty)
        } else {
            pluralStringResource(
                R.plurals.settings_widget_carousel_summary,
                homePrefs.homeWidgets.size,
                homePrefs.homeWidgets.size,
                carouselHeightLabel,
            )
        },
        onClick = onOpenEditWidgets,
    )
    SettingsAction(
        title = stringResource(R.string.settings_quick_chips_title),
        subtitle = if (!homePrefs.showQuickChips) {
            stringResource(R.string.settings_off)
        } else {
            pluralStringResource(
                R.plurals.settings_quick_chips_on_summary,
                homePrefs.quickChips.size,
                homePrefs.quickChips.size,
            )
        },
        onClick = onOpenEditQuickChips,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_media_widget),
        subtitle = stringResource(R.string.settings_media_widget_desc),
        checked = homePrefs.showMediaWidget,
        onCheckedChange = onShowMediaWidgetChange,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_notifications))
    if (notifAccessMissing) {
        SettingsAction(
            title = stringResource(R.string.settings_enable_notif_access),
            subtitle = stringResource(R.string.settings_enable_notif_access_hub_desc),
            onClick = onOpenNotifAccess,
        )
    }
    SettingsToggle(
        title = stringResource(R.string.settings_notif_badges),
        subtitle = stringResource(R.string.settings_notif_badges_desc),
        checked = homePrefs.showNotificationPreviews,
        onCheckedChange = onShowNotificationPreviewsChange,
    )
    SettingsAction(
        title = stringResource(R.string.settings_inline_notif_title),
        subtitle = formatInlineNotificationsSummary(
            favorites = homePrefs.inlineNotificationsFavorites,
            folders = homePrefs.inlineNotificationsFolders,
            appList = homePrefs.inlineNotificationsAppList,
            favoritesLabel = stringResource(R.string.settings_inline_notif_favorites),
            foldersLabel = stringResource(R.string.settings_inline_notif_folders),
            appListLabel = stringResource(R.string.settings_inline_notif_app_list),
            offLabel = stringResource(R.string.settings_off),
        ),
        onClick = onOpenInlineNotificationsDialog,
    )
}

@Composable
internal fun NavigationAndSearchSettingsContent(
    homePrefs: HomePrefs,
    selectedBottomBarMode: BottomBarMode,
    selectedWebSearchEngine: WebSearchEngine,
    isContactsGranted: Boolean,
    swipeRightSubtitle: String,
    swipeLeftSubtitle: String,
    quickButtonSubtitle: String,
    isAccessibilityEnabled: Boolean,
    accessibilityMissing: Boolean,
    hiddenAppsCount: Int,
    onOpenBottomBarDialog: () -> Unit,
    onOpenSearchEngineDialog: () -> Unit,
    onSearchContactsChange: (Boolean) -> Unit,
    onEditSwipeRight: () -> Unit,
    onEditSwipeLeft: () -> Unit,
    onOpenEditQuickButton: () -> Unit,
    onDoubleTapToLockChange: (Boolean) -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onLeftHandModeChange: (Boolean) -> Unit,
    onAlphabetOnBothSidesChange: (Boolean) -> Unit,
    onShowAlphabetOnHomeChange: (Boolean) -> Unit,
    onAlphabetPosChangeFinished: (Int) -> Unit,
) {
    var alphabetPosSlider by remember(homePrefs.alphabetRailPositionPercent) {
        mutableFloatStateOf(homePrefs.alphabetRailPositionPercent.toFloat())
    }

    SectionHeader(stringResource(R.string.settings_subsection_search))
    SettingsAction(
        title = stringResource(R.string.settings_bottom_bar),
        subtitle = when (selectedBottomBarMode) {
            BottomBarMode.NONE -> stringResource(R.string.bottom_bar_off)
            BottomBarMode.SEARCH -> stringResource(R.string.bottom_bar_search)
            BottomBarMode.GEMINI -> stringResource(R.string.bottom_bar_gemini)
        },
        onClick = onOpenBottomBarDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_web_search_engine),
        subtitle = selectedWebSearchEngine.label,
        onClick = onOpenSearchEngineDialog,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_search_contacts),
        subtitle = stringResource(
            if (homePrefs.searchContacts && !isContactsGranted) {
                R.string.settings_search_contacts_needs_permission
            } else {
                R.string.settings_search_contacts_desc
            },
        ),
        checked = homePrefs.searchContacts && isContactsGranted,
        onCheckedChange = onSearchContactsChange,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_gestures))
    SettingsAction(
        title = stringResource(R.string.settings_swipe_right),
        subtitle = swipeRightSubtitle,
        onClick = onEditSwipeRight,
    )
    SettingsAction(
        title = stringResource(R.string.settings_swipe_left),
        subtitle = swipeLeftSubtitle,
        onClick = onEditSwipeLeft,
    )
    SettingsAction(
        title = stringResource(R.string.settings_quick_button_title),
        subtitle = quickButtonSubtitle,
        onClick = onOpenEditQuickButton,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        SettingsToggle(
            title = stringResource(R.string.settings_double_tap_lock),
            subtitle = stringResource(R.string.settings_double_tap_lock_desc),
            checked = homePrefs.doubleTapToLock,
            onCheckedChange = onDoubleTapToLockChange,
        )
        if (accessibilityMissing && !isAccessibilityEnabled) {
            SettingsAction(
                title = stringResource(R.string.settings_enable_accessibility),
                subtitle = stringResource(R.string.settings_enable_accessibility_desc),
                onClick = onOpenAccessibilityDisclosure,
            )
        }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_drawer))
    SettingsAction(
        title = stringResource(R.string.settings_hidden_apps),
        subtitle = if (hiddenAppsCount == 0) {
            stringResource(R.string.settings_hidden_apps_none)
        } else {
            pluralStringResource(
                R.plurals.settings_hidden_apps_count,
                hiddenAppsCount,
                hiddenAppsCount,
            )
        },
        onClick = onOpenHiddenApps,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_left_hand_mode),
        subtitle = stringResource(R.string.settings_left_hand_mode_desc),
        checked = homePrefs.leftHandMode,
        onCheckedChange = onLeftHandModeChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_alphabet_both_sides),
        subtitle = stringResource(R.string.settings_alphabet_both_sides_desc),
        checked = homePrefs.alphabetOnBothSides,
        onCheckedChange = onAlphabetOnBothSidesChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_show_alphabet_home),
        subtitle = stringResource(R.string.settings_show_alphabet_home_desc),
        checked = homePrefs.showAlphabetOnHome,
        onCheckedChange = onShowAlphabetOnHomeChange,
    )
    val posRounded = alphabetPosSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_alphabet_position),
        valueLabel = "$posRounded%",
        subtitle = stringResource(R.string.settings_alphabet_position_desc),
        value = alphabetPosSlider,
        onValueChange = { alphabetPosSlider = it },
        onValueChangeFinished = { onAlphabetPosChangeFinished(alphabetPosSlider.roundToInt()) },
        valueRange = 0f..100f,
        steps = 19,
    )
}

@Composable
internal fun SystemAndBackupSettingsContent(
    selectedLanguageLabel: String,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenLanguageDialog: () -> Unit,
) {
    SectionHeader(stringResource(R.string.settings_section_backup))
    SettingsAction(
        title = stringResource(R.string.settings_backup_export),
        subtitle = stringResource(R.string.settings_backup_export_desc),
        onClick = onExportBackup,
    )
    SettingsAction(
        title = stringResource(R.string.settings_backup_import),
        subtitle = stringResource(R.string.settings_backup_import_desc),
        onClick = onImportBackup,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_system))
    SettingsAction(
        title = stringResource(R.string.settings_refresh_apps),
        subtitle = stringResource(R.string.settings_refresh_apps_desc),
        onClick = onRefreshApps,
    )
    SettingsAction(
        title = stringResource(R.string.settings_default_launcher),
        subtitle = stringResource(R.string.settings_default_launcher_desc),
        onClick = onOpenDefaultLauncher,
    )
    SettingsAction(
        title = stringResource(R.string.settings_language),
        subtitle = selectedLanguageLabel,
        onClick = onOpenLanguageDialog,
    )
}

@Composable
internal fun SettingsFooter() {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0.0" }
    }
    Spacer(modifier = Modifier.height(28.dp))
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
    Spacer(modifier = Modifier.height(20.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(
                R.string.settings_footer_version,
                stringResource(R.string.app_name),
                appVersion,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_footer_license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_footer_repo),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/bonfiglioalessio/openLauncher"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Text(
            text = stringResource(R.string.settings_footer_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://bonfiglioalessio.github.io/openLauncher/privacy-policy.html"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
