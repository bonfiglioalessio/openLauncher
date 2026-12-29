package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_MINDFUL_DELAY_SECONDS
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_NIGHT_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.formatTimeOfDayMinutes
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockTimeText
import io.github.bonfiglioalessio.openlauncher.ui.standby.StandbySettingsPreviewCard
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.home.MAX_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.ui.home.MIN_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.ui.home.widgetHeightLabelRes
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.supportsDynamicColor
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.IssueEnvironment
import io.github.bonfiglioalessio.openlauncher.util.PROJECT_PRIVACY_POLICY_URL
import io.github.bonfiglioalessio.openlauncher.util.PROJECT_REPO_URL
import io.github.bonfiglioalessio.openlauncher.util.issueAndroidVersion
import io.github.bonfiglioalessio.openlauncher.util.issueDeviceName
import io.github.bonfiglioalessio.openlauncher.util.issueReportedSettings
import io.github.bonfiglioalessio.openlauncher.util.showToast
import io.github.bonfiglioalessio.openlauncher.util.toBugReportUrl
import io.github.bonfiglioalessio.openlauncher.util.toMarkdown
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.supportsClockFontWeight
import kotlin.math.roundToInt

@Composable
internal fun SettingsHubContent(
    homePrefs: HomePrefs,
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenSupport: () -> Unit,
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
    SettingsFooter(homePrefs, onOpenSupport)
}

@Composable
internal fun AppearanceSettingsContent(
    homePrefs: HomePrefs,
    themeMode: ThemeMode,
    selectedPackLabel: String,
    selectedClockStyle: ClockStyle,
    selectedClockFontLabel: String,
    selectedClockFormat: ClockFormat,
    selectedAppFontLabel: String,
    onOpenThemeDialog: () -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOpenIconPackDialog: () -> Unit,
    onOpenClockDialog: () -> Unit,
    onOpenStandbyDialog: () -> Unit,
    onOpenAppFontDialog: () -> Unit,
    onTextScaleChangeFinished: (Int) -> Unit,
    onSeparateTextSizesChange: (Boolean) -> Unit,
    onHomeTextSpChangeFinished: (Int) -> Unit,
    onDrawerTextSpChangeFinished: (Int) -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenLockScreenSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onWallpaperDimChangeFinished: (Int) -> Unit,
    onWallpaperNightDimEnabledChange: (Boolean) -> Unit,
    onWallpaperNightDimPercentChangeFinished: (Int) -> Unit,
    onEditWallpaperNightDimStart: () -> Unit,
    onEditWallpaperNightDimEnd: () -> Unit,
    onSidePaddingChangeFinished: (Int) -> Unit,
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
    var wallpaperNightDimSlider by remember(homePrefs.wallpaperNightDimPercent) {
        mutableFloatStateOf(homePrefs.wallpaperNightDimPercent.toFloat())
    }
    var sidePaddingSlider by remember(homePrefs.listSidePaddingDp) {
        mutableFloatStateOf(homePrefs.listSidePaddingDp.toFloat())
    }

    SectionHeader(stringResource(R.string.settings_subsection_style))
    SettingsAction(
        title = stringResource(R.string.settings_theme),
        subtitle = themeModeLabel(themeMode),
        onClick = onOpenThemeDialog,
    )
    if (supportsDynamicColor()) {
        SettingsToggle(
            title = stringResource(R.string.settings_dynamic_color),
            subtitle = stringResource(R.string.settings_dynamic_color_desc),
            checked = homePrefs.dynamicColor,
            onCheckedChange = onDynamicColorChange,
        )
    }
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
    val standbyLayoutLabel = stringResource(
        if (homePrefs.standbyShowTimeline) {
            R.string.settings_standby_summary_timeline
        } else {
            R.string.settings_standby_summary_clock_only
        },
    )
    val standbyNightLabel = stringResource(homePrefs.resolvedStandbyNightMode.labelRes)
    SettingsAction(
        title = stringResource(R.string.settings_standby_title),
        subtitle = stringResource(R.string.settings_standby_summary, standbyLayoutLabel, standbyNightLabel),
        onClick = onOpenStandbyDialog,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_subsection_text))
    SettingsAction(
        title = stringResource(R.string.settings_app_font),
        subtitle = selectedAppFontLabel,
        onClick = onOpenAppFontDialog,
    )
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
    SettingsAction(
        title = stringResource(R.string.settings_wallpaper),
        subtitle = stringResource(R.string.settings_wallpaper_desc),
        onClick = onOpenWallpaperPicker,
    )
    val dimRounded = wallpaperDimSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_wallpaper_dim),
        valueLabel = if (dimRounded == 0) stringResource(R.string.settings_off) else "$dimRounded%",
        subtitle = stringResource(R.string.settings_wallpaper_dim_desc),
        value = wallpaperDimSlider,
        onValueChange = { wallpaperDimSlider = it },
        onValueChangeFinished = { onWallpaperDimChangeFinished(wallpaperDimSlider.roundToInt()) },
        valueRange = MIN_WALLPAPER_DIM_PERCENT.toFloat()..MAX_WALLPAPER_DIM_PERCENT.toFloat(),
        steps = 13,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_wallpaper_night_dim),
        subtitle = stringResource(R.string.settings_wallpaper_night_dim_desc),
        checked = homePrefs.wallpaperNightDimEnabled,
        onCheckedChange = onWallpaperNightDimEnabledChange,
    )
    if (homePrefs.wallpaperNightDimEnabled) {
        val nightDimRounded = wallpaperNightDimSlider.roundToInt()
        SettingsSliderRow(
            title = stringResource(R.string.settings_wallpaper_night_dim_level),
            valueLabel = "$nightDimRounded%",
            value = wallpaperNightDimSlider,
            onValueChange = { wallpaperNightDimSlider = it },
            onValueChangeFinished = {
                onWallpaperNightDimPercentChangeFinished(wallpaperNightDimSlider.roundToInt())
            },
            valueRange = MIN_WALLPAPER_NIGHT_DIM_PERCENT.toFloat()..MAX_WALLPAPER_DIM_PERCENT.toFloat(),
            steps = (MAX_WALLPAPER_DIM_PERCENT - MIN_WALLPAPER_NIGHT_DIM_PERCENT) / 5 - 1,
        )
        val context = LocalContext.current
        val appLocale = LocalAppLocale.current
        val use24h = remember(selectedClockFormat, context) { selectedClockFormat.is24Hour(context) }
        val startLabel = remember(homePrefs.wallpaperNightDimStartMinutes, use24h, appLocale) {
            formatTimeOfDayMinutes(homePrefs.wallpaperNightDimStartMinutes, use24h, appLocale)
        }
        val endLabel = remember(homePrefs.wallpaperNightDimEndMinutes, use24h, appLocale) {
            formatTimeOfDayMinutes(homePrefs.wallpaperNightDimEndMinutes, use24h, appLocale)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NightDimTimeCard(
                label = stringResource(R.string.settings_wallpaper_night_dim_start),
                timeText = startLabel,
                onClick = onEditWallpaperNightDimStart,
                modifier = Modifier.weight(1f),
            )
            NightDimTimeCard(
                label = stringResource(R.string.settings_wallpaper_night_dim_end),
                timeText = endLabel,
                onClick = onEditWallpaperNightDimEnd,
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    val sidePaddingRounded = sidePaddingSlider.roundToInt()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(14.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp),
                    ),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(sidePaddingRounded.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(88.dp)
                                .height(8.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(68.dp)
                                .height(8.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                    }
                }
            }
        }
    }
    SettingsSliderRow(
        title = stringResource(R.string.settings_left_padding),
        valueLabel = "$sidePaddingRounded dp",
        subtitle = stringResource(R.string.settings_left_padding_desc),
        value = sidePaddingSlider,
        onValueChange = { sidePaddingSlider = it },
        onValueChangeFinished = { onSidePaddingChangeFinished(sidePaddingSlider.roundToInt()) },
        valueRange = MIN_LIST_SIDE_PADDING_DP.toFloat()..MAX_LIST_SIDE_PADDING_DP.toFloat(),
        steps = (MAX_LIST_SIDE_PADDING_DP - MIN_LIST_SIDE_PADDING_DP) / 2 - 1,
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

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_subsection_system_settings))
    SettingsAction(
        title = stringResource(R.string.settings_lock_screen),
        subtitle = stringResource(R.string.settings_opens_system_settings),
        onClick = onOpenLockScreenSettings,
    )
    SettingsAction(
        title = stringResource(R.string.settings_system_notifications),
        subtitle = stringResource(R.string.settings_opens_system_settings),
        onClick = onOpenNotificationSettings,
    )
}

@Composable
internal fun ClockSettingsContent(
    homePrefs: HomePrefs,
    selectedClockStyle: ClockStyle,
    selectedClockFormat: ClockFormat,
    selectedClockFontWeight: ClockFontWeight,
    currentClockFontSpec: ClockFontSpec,
    selectedClockFontLabel: String,
    onShowClockChange: (Boolean) -> Unit,
    onSelectStyle: (ClockStyle) -> Unit,
    onOpenClockFontDialog: () -> Unit,
    onSelectWeight: (ClockFontWeight) -> Unit,
    onSelectFormat: (ClockFormat) -> Unit,
    onClockPositionChangeFinished: (Int) -> Unit,
    onOpenSystemMetricsDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isLight = LocalSheetColors.current.isLight
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val clockOverlayText = remember(isLight, onSurfaceColor) {
        if (isLight) {
            OverlayTextColors(
                text = onSurfaceColor,
                textDim = onSurfaceColor.copy(alpha = 0.74f),
                shadow = null,
                isDarkText = true,
            )
        } else {
            WallpaperOverlayText
        }
    }
    var clockPosSlider by remember(homePrefs.clockPositionPercent) {
        mutableFloatStateOf(homePrefs.clockPositionPercent.toFloat())
    }

    CompositionLocalProvider(LocalOverlayText provides clockOverlayText) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            if (homePrefs.showClock) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 108.dp)
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ClockTimeText(
                            hours = if (selectedClockFormat.is24Hour(context)) "13" else "1",
                            minutes = "45",
                            fontSpec = currentClockFontSpec,
                            style = selectedClockStyle,
                            scale = 0.72f,
                            clockFontPreset = homePrefs.clockFontPreset,
                            clockFontWeight = homePrefs.clockFontWeight,
                            clockFontCustomName = homePrefs.clockFontCustomName,
                            appFontPreset = homePrefs.appFontPreset,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
            ) {
                SettingsToggle(
                    title = stringResource(R.string.settings_show_clock),
                    subtitle = stringResource(R.string.settings_show_clock_desc),
                    checked = homePrefs.showClock,
                    onCheckedChange = onShowClockChange,
                )

                if (homePrefs.showClock) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    SectionHeader(stringResource(R.string.settings_clock_style))
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClockStyle.entries.chunked(2).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowStyles.forEach { style ->
                                    val selected = selectedClockStyle == style
                                    Surface(
                                        onClick = { onSelectStyle(style) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            },
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(96.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                ClockTimeText(
                                                    hours = "12",
                                                    minutes = "39",
                                                    fontSpec = currentClockFontSpec,
                                                    style = style,
                                                    scale = 0.32f,
                                                    clockFontPreset = homePrefs.clockFontPreset,
                                                    clockFontCustomName = homePrefs.clockFontCustomName,
                                                    appFontPreset = homePrefs.appFontPreset,
                                                )
                                            }
                                            Text(
                                                text = stringResource(style.labelRes),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    SettingsAction(
                        title = stringResource(R.string.settings_clock_font),
                        subtitle = selectedClockFontLabel,
                        onClick = onOpenClockFontDialog,
                    )

                    if (supportsClockFontWeight(homePrefs.clockFontPreset, homePrefs.appFontPreset)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeader(stringResource(R.string.settings_clock_font_weight))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ClockFontWeight.entries.forEach { weight ->
                                val selected = selectedClockFontWeight == weight
                                Surface(
                                    onClick = { onSelectWeight(weight) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = if (selected) {
                                        null
                                    } else {
                                        BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(weight.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = weight.fontWeight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    SectionHeader(stringResource(R.string.settings_clock_format))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ClockFormat.entries.forEach { format ->
                            val selected = selectedClockFormat == format
                            val example = if (format.is24Hour(context)) "13:45" else "1:45"
                            Surface(
                                onClick = { onSelectFormat(format) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = if (selected) {
                                    null
                                } else {
                                    BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = stringResource(format.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = example,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LocalContentColor.current.copy(alpha = 0.72f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    SettingsSliderRow(
                        title = stringResource(R.string.settings_clock_position),
                        valueLabel = "${clockPosSlider.roundToInt()}%",
                        subtitle = stringResource(R.string.settings_clock_position_desc),
                        value = clockPosSlider,
                        onValueChange = { clockPosSlider = it },
                        onValueChangeFinished = {
                            onClockPositionChangeFinished(clockPosSlider.roundToInt())
                        },
                        valueRange = MIN_CLOCK_POSITION_PERCENT.toFloat()..MAX_CLOCK_POSITION_PERCENT.toFloat(),
                        steps = 19,
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    val systemInfoSummary = if (homePrefs.headerSystemMetrics.isEmpty()) {
                        stringResource(R.string.settings_clock_system_info_off)
                    } else {
                        homePrefs.headerSystemMetrics
                            .map { stringResource(it.labelRes) }
                            .joinToString(", ")
                    }
                    SettingsAction(
                        title = stringResource(R.string.settings_clock_system_info),
                        subtitle = systemInfoSummary,
                        onClick = onOpenSystemMetricsDialog,
                    )
                }
            }
        }
    }
}

@Composable
internal fun StandbySettingsContent(
    homePrefs: HomePrefs,
    selectedClockStyle: ClockStyle,
    selectedClockFormat: ClockFormat,
    currentClockFontSpec: ClockFontSpec,
    onOpenSystemDreamSettings: () -> Unit,
    onOpenPreview: () -> Unit,
    onSelectNightMode: (StandbyNightMode) -> Unit,
    onShowDateChange: (Boolean) -> Unit,
    onOpenSystemMetrics: () -> Unit,
    onShowTimelineChange: (Boolean) -> Unit,
    onHideTimelineWhenLockedChange: (Boolean) -> Unit,
    onShowMediaChange: (Boolean) -> Unit,
    onOpenClockSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedNightMode = homePrefs.resolvedStandbyNightMode
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        StandbySettingsPreviewCard(
            homePrefs = homePrefs,
            selectedClockStyle = selectedClockStyle,
            selectedClockFormat = selectedClockFormat,
            currentClockFontSpec = currentClockFontSpec,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            Surface(
                onClick = onOpenSystemDreamSettings,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.standby_set_screensaver),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = stringResource(R.string.standby_set_screensaver_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_open_in_new),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.standby_low_light_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )

            SettingsAction(
                title = stringResource(R.string.standby_preview),
                subtitle = stringResource(R.string.standby_preview_desc),
                onClick = onOpenPreview,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.standby_night_mode))
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StandbyNightMode.entries.forEach { mode ->
                    val selected = selectedNightMode == mode
                    Surface(
                        onClick = { onSelectNightMode(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        border = if (selected) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(mode.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(selectedNightMode.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SettingsToggle(
                title = stringResource(R.string.standby_show_date),
                subtitle = stringResource(R.string.standby_show_date_desc),
                checked = homePrefs.standbyShowDate,
                onCheckedChange = onShowDateChange,
            )
            SettingsAction(
                title = stringResource(R.string.settings_clock_system_info),
                subtitle = homePrefs.standbySystemMetrics
                    .map { stringResource(it.labelRes) }
                    .joinToString(", ")
                    .ifEmpty { stringResource(R.string.settings_clock_system_info_off) },
                onClick = onOpenSystemMetrics,
            )
            SettingsToggle(
                title = stringResource(R.string.standby_show_timeline),
                subtitle = stringResource(R.string.standby_show_timeline_desc),
                checked = homePrefs.standbyShowTimeline,
                onCheckedChange = onShowTimelineChange,
            )
            if (homePrefs.standbyShowTimeline) {
                SettingsToggle(
                    title = stringResource(R.string.standby_hide_timeline_locked),
                    subtitle = stringResource(R.string.standby_hide_timeline_locked_desc),
                    checked = homePrefs.standbyHideTimelineWhenLocked,
                    onCheckedChange = onHideTimelineWhenLockedChange,
                )
            }
            SettingsToggle(
                title = stringResource(R.string.standby_show_media),
                subtitle = stringResource(R.string.standby_show_media_desc),
                checked = homePrefs.standbyShowMedia,
                onCheckedChange = onShowMediaChange,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SettingsAction(
                title = stringResource(R.string.standby_clock_style_action),
                subtitle = stringResource(R.string.standby_clock_style_action_desc),
                onClick = onOpenClockSettings,
            )
        }
    }
}

@Composable
internal fun HomeSettingsContent(
    homePrefs: HomePrefs,
    focusWeather: Boolean = false,
    homeItemsCount: Int,
    notifAccessMissing: Boolean,
    isCalendarGranted: Boolean,
    shownCalendarCount: Int,
    totalCalendarCount: Int,
    onOpenEditFavorites: () -> Unit,
    onOpenFavoritesDisplayModeDialog: () -> Unit,
    onOpenFavoritesSpacingDialog: () -> Unit,
    onShowFavoritesOnHomeChange: (Boolean) -> Unit,
    onOpenDrawerFoldersModeDialog: () -> Unit,
    onOpenFolderIconStyleDialog: () -> Unit,
    onOpenFolderOpenStyleDialog: () -> Unit,
    onShowHomeWidgetsChange: (Boolean) -> Unit,
    onOpenEditWidgets: () -> Unit,
    onOpenEditQuickChips: () -> Unit,
    onShowMediaWidgetChange: (Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onOpenCalendarPicker: () -> Unit,
    calendarAppSubtitle: String,
    onOpenCalendarAppPicker: () -> Unit,
    weatherSubtitle: String,
    weatherAppSubtitle: String,
    onShowWeatherChange: (Boolean) -> Unit,
    onOpenWeatherTempUnitDialog: () -> Unit,
    onOpenWeatherAppPicker: () -> Unit,
    onOpenNotifAccess: () -> Unit,
    onShowNotificationPreviewsChange: (Boolean) -> Unit,
    onOpenNotificationBadgeStyleDialog: () -> Unit,
    onOpenInlineNotificationsDialog: () -> Unit,
    mindfulDelayAppsCount: Int,
    onMindfulDelayEnabledChange: (Boolean) -> Unit,
    onMindfulDelaySecondsChangeFinished: (Int) -> Unit,
    onOpenMindfulDelayAppsPicker: () -> Unit,
) {
    val weatherBringIntoView = remember { BringIntoViewRequester() }
    var mindfulDelaySlider by remember(homePrefs.mindfulDelaySeconds) {
        mutableFloatStateOf(homePrefs.mindfulDelaySeconds.toFloat())
    }
    LaunchedEffect(focusWeather) {
        if (focusWeather) {
            delay(150)
            weatherBringIntoView.bringIntoView()
        }
    }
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
        title = stringResource(R.string.settings_favorites_spacing),
        subtitle = favoritesSpacingLabel(homePrefs.resolvedFavoritesSpacing),
        onClick = onOpenFavoritesSpacingDialog,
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
    if (!isCalendarGranted) {
        SettingsAction(
            title = stringResource(R.string.settings_calendar_access),
            subtitle = stringResource(R.string.settings_calendar_not_granted),
            onClick = onRequestCalendarAccess,
        )
    } else {
        SettingsAction(
            title = stringResource(R.string.settings_calendars_title),
            subtitle = when {
                totalCalendarCount == 0 -> stringResource(R.string.settings_calendar_granted)
                shownCalendarCount == totalCalendarCount -> pluralStringResource(
                    R.plurals.settings_calendars_all,
                    totalCalendarCount,
                    totalCalendarCount,
                )
                shownCalendarCount == 0 -> stringResource(R.string.settings_calendars_none_selected)
                else -> stringResource(
                    R.string.settings_calendars_partial,
                    shownCalendarCount,
                    totalCalendarCount,
                )
            },
            onClick = onOpenCalendarPicker,
        )
    }
    SettingsAction(
        title = stringResource(R.string.settings_calendar_app),
        subtitle = calendarAppSubtitle,
        onClick = onOpenCalendarAppPicker,
    )
    Column(modifier = Modifier.bringIntoViewRequester(weatherBringIntoView)) {
        SettingsToggle(
            title = stringResource(R.string.settings_show_weather),
            subtitle = weatherSubtitle,
            checked = homePrefs.showWeather,
            onCheckedChange = onShowWeatherChange,
        )
        if (homePrefs.showWeather) {
            SettingsAction(
                title = stringResource(R.string.settings_weather_unit),
                subtitle = weatherTempUnitLabel(homePrefs.resolvedWeatherTempUnit),
                onClick = onOpenWeatherTempUnitDialog,
            )
            SettingsAction(
                title = stringResource(R.string.settings_weather_app),
                subtitle = weatherAppSubtitle,
                onClick = onOpenWeatherAppPicker,
            )
        }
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
    val hasAnyBadgeSurface = homePrefs.showNotificationPreviews ||
        homePrefs.anyInlineNotifications ||
        (homePrefs.showQuickChips && homePrefs.quickChips.any { it == QuickChip.Action(QuickChipAction.HUB) })
    if (hasAnyBadgeSurface) {
        SettingsAction(
            title = stringResource(R.string.settings_notif_badge_style),
            subtitle = notificationBadgeStyleLabel(homePrefs.resolvedNotificationBadgeStyle),
            onClick = onOpenNotificationBadgeStyleDialog,
        )
    }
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

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_focus))
    SettingsToggle(
        title = stringResource(R.string.settings_mindful_delay),
        subtitle = stringResource(R.string.settings_mindful_delay_desc),
        checked = homePrefs.mindfulDelayEnabled,
        onCheckedChange = onMindfulDelayEnabledChange,
    )
    if (homePrefs.mindfulDelayEnabled) {
        val secondsRounded = mindfulDelaySlider.roundToInt()
        SettingsSliderRow(
            title = stringResource(R.string.settings_mindful_delay_duration),
            valueLabel = stringResource(R.string.settings_mindful_delay_duration_value, secondsRounded),
            value = mindfulDelaySlider,
            onValueChange = { mindfulDelaySlider = it },
            onValueChangeFinished = {
                onMindfulDelaySecondsChangeFinished(mindfulDelaySlider.roundToInt())
            },
            valueRange = MIN_MINDFUL_DELAY_SECONDS.toFloat()..MAX_MINDFUL_DELAY_SECONDS.toFloat(),
            steps = MAX_MINDFUL_DELAY_SECONDS - MIN_MINDFUL_DELAY_SECONDS - 1,
        )
        SettingsAction(
            title = stringResource(R.string.settings_mindful_delay_apps),
            subtitle = if (mindfulDelayAppsCount == 0) {
                stringResource(R.string.settings_mindful_delay_apps_none)
            } else {
                pluralStringResource(
                    R.plurals.settings_mindful_delay_apps_count,
                    mindfulDelayAppsCount,
                    mindfulDelayAppsCount,
                )
            },
            onClick = onOpenMindfulDelayAppsPicker,
        )
    }
}

@StringRes
internal fun homeSwipeTitleRes(direction: HomeSwipeDirection): Int = when (direction) {
    HomeSwipeDirection.UP -> R.string.settings_swipe_up
    HomeSwipeDirection.DOWN -> R.string.settings_swipe_down
    HomeSwipeDirection.LEFT -> R.string.settings_swipe_left
    HomeSwipeDirection.RIGHT -> R.string.settings_swipe_right
}

@Composable
internal fun NavigationAndSearchSettingsContent(
    homePrefs: HomePrefs,
    selectedBottomBarMode: BottomBarMode,
    selectedWebSearchEngine: WebSearchEngine,
    selectedAssistantSearchEngine: AssistantSearchEngine,
    isContactsGranted: Boolean,
    searchFileFoldersCount: Int,
    quickButtonSubtitle: String,
    isAccessibilityEnabled: Boolean,
    accessibilityMissing: Boolean,
    hiddenAppsCount: Int,
    onOpenBottomBarDialog: () -> Unit,
    assistantAppSubtitle: String,
    onOpenAssistantAppPicker: () -> Unit,
    onSearchWebChange: (Boolean) -> Unit,
    onOpenSearchEngineDialog: () -> Unit,
    onSearchAssistantChange: (Boolean) -> Unit,
    onOpenAssistantSearchEngineDialog: () -> Unit,
    onSearchContactsChange: (Boolean) -> Unit,
    onOpenSearchFiles: () -> Unit,
    onOpenSearchDisplayModeDialog: () -> Unit,
    swipeSubtitle: @Composable (HomeSwipeDirection) -> String,
    onEditSwipe: (HomeSwipeDirection) -> Unit,
    onOpenEditQuickButton: () -> Unit,
    onDoubleTapToLockChange: (Boolean) -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenDrawerDisplayModeDialog: () -> Unit,
    onLeftHandModeChange: (Boolean) -> Unit,
    onAlphabetOnBothSidesChange: (Boolean) -> Unit,
    onAlphabetRightSideOnlyChange: (Boolean) -> Unit,
    onAlphabetEdgeSizeChangeFinished: (Int) -> Unit,
    onShowAlphabetOnHomeChange: (Boolean) -> Unit,
    onAlphabetPosChangeFinished: (Int) -> Unit,
) {
    var alphabetPosSlider by remember(homePrefs.alphabetRailPositionPercent) {
        mutableFloatStateOf(homePrefs.alphabetRailPositionPercent.toFloat())
    }
    var alphabetEdgeSizeSlider by remember(homePrefs.alphabetEdgeSizeDp) {
        mutableFloatStateOf(homePrefs.alphabetEdgeSizeDp.toFloat())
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
    val showAssistantAppSetting = selectedBottomBarMode != BottomBarMode.NONE ||
        QuickButtonAction.Assistant in homePrefs.gestureActions
    if (showAssistantAppSetting) {
        SettingsAction(
            title = stringResource(R.string.settings_assistant_app),
            subtitle = assistantAppSubtitle,
            onClick = onOpenAssistantAppPicker,
        )
    }
    SettingsToggle(
        title = stringResource(R.string.settings_search_web),
        subtitle = stringResource(R.string.settings_search_web_desc),
        checked = homePrefs.searchWeb,
        onCheckedChange = onSearchWebChange,
    )
    val showSearchEngineSetting = homePrefs.searchWeb ||
        QuickButtonAction.WebSearch in homePrefs.gestureActions
    if (showSearchEngineSetting) {
        SettingsAction(
            title = stringResource(R.string.settings_web_search_engine),
            subtitle = selectedWebSearchEngine.label,
            onClick = onOpenSearchEngineDialog,
        )
    }
    SettingsToggle(
        title = stringResource(R.string.settings_search_assistant),
        subtitle = stringResource(R.string.settings_search_assistant_desc),
        checked = homePrefs.searchAssistant,
        onCheckedChange = onSearchAssistantChange,
    )
    if (homePrefs.searchAssistant) {
        SettingsAction(
            title = stringResource(R.string.settings_assistant_search_engine),
            subtitle = selectedAssistantSearchEngine.label,
            onClick = onOpenAssistantSearchEngineDialog,
        )
    }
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
    SettingsAction(
        title = stringResource(R.string.settings_search_files),
        subtitle = if (searchFileFoldersCount == 0) {
            stringResource(R.string.settings_search_files_desc)
        } else {
            pluralStringResource(
                R.plurals.settings_search_files_folders_count,
                searchFileFoldersCount,
                searchFileFoldersCount,
            )
        },
        onClick = onOpenSearchFiles,
    )
    SettingsAction(
        title = stringResource(R.string.settings_search_display_mode),
        subtitle = favoritesDisplayModeLabel(homePrefs.resolvedSearchDisplayMode),
        onClick = onOpenSearchDisplayModeDialog,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_gestures))
    HomeSwipeDirection.entries.forEach { direction ->
        SettingsAction(
            title = stringResource(homeSwipeTitleRes(direction)),
            subtitle = swipeSubtitle(direction),
            onClick = { onEditSwipe(direction) },
        )
    }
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
    SettingsAction(
        title = stringResource(R.string.settings_drawer_display_mode),
        subtitle = favoritesDisplayModeLabel(homePrefs.resolvedDrawerDisplayMode),
        onClick = onOpenDrawerDisplayModeDialog,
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
    if (homePrefs.alphabetOnBothSides) {
        SettingsToggle(
            title = stringResource(R.string.settings_alphabet_right_only),
            subtitle = stringResource(R.string.settings_alphabet_right_only_desc),
            checked = homePrefs.alphabetRightSideOnly,
            onCheckedChange = onAlphabetRightSideOnlyChange,
        )
    }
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
    val edgeSizeRounded = alphabetEdgeSizeSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_alphabet_edge_size),
        valueLabel = "$edgeSizeRounded dp",
        subtitle = stringResource(R.string.settings_alphabet_edge_size_desc),
        value = alphabetEdgeSizeSlider,
        onValueChange = { alphabetEdgeSizeSlider = it },
        onValueChangeFinished = { onAlphabetEdgeSizeChangeFinished(alphabetEdgeSizeSlider.roundToInt()) },
        valueRange = 16f..64f,
        steps = 23,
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
internal fun SettingsFooter(
    homePrefs: HomePrefs,
    onOpenSupport: () -> Unit,
) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0.0" }
    }
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val copiedMessage = stringResource(R.string.settings_environment_copied)
    // Built on tap so the report reflects the settings and language at that moment.
    fun issueEnvironment() = IssueEnvironment(
        appVersion = appVersion,
        device = issueDeviceName(Build.MANUFACTURER, Build.MODEL),
        androidVersion = issueAndroidVersion(Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
        language = language,
        settings = issueReportedSettings(homePrefs),
    )
    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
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
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.settings_footer_license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            onClick = onOpenSupport,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_favorite),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.settings_support_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Center,
        ) {
            SettingsFooterLink(stringResource(R.string.settings_footer_repo)) {
                openUrl(PROJECT_REPO_URL)
            }
            SettingsFooterDot()
            SettingsFooterLink(stringResource(R.string.settings_report_issue)) {
                openUrl(issueEnvironment().toBugReportUrl())
            }
            SettingsFooterDot()
            SettingsFooterLink(stringResource(R.string.settings_footer_privacy)) {
                openUrl(PROJECT_PRIVACY_POLICY_URL)
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        SettingsFooterLink(
            text = stringResource(R.string.settings_copy_environment),
            muted = true,
        ) {
            val details = issueEnvironment().toMarkdown()
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(copiedMessage, details))
            // Android 13+ confirms clipboard copies itself.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) context.showToast(copiedMessage)
        }
    }
}

@Composable
private fun SettingsFooterLink(
    text: String,
    muted: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (muted) {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
        },
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    )
}

@Composable
private fun SettingsFooterDot() {
    Text(
        text = "·",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

@Composable
private fun NightDimTimeCard(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
