package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WALLPAPER_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_BLUR_LEVEL
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_WALLPAPER_NIGHT_DIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.WallpaperBlurMode
import io.github.bonfiglioalessio.openlauncher.data.model.formatTimeOfDayMinutes
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.home.MAX_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.ui.home.MIN_LIST_SIDE_PADDING_DP
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalWallpaperBlur
import io.github.bonfiglioalessio.openlauncher.util.openWallpaperPicker
import kotlin.math.roundToInt

@Composable
internal fun AppearancePage(ui: SettingsUi) {
    SectionHeader(SettingsSection.STYLE)
    ThemeRow(ui)
    DynamicColorRow(ui)
    GlassControlsRow(ui)
    IconPackRow(ui)
    IconSizeRows(ui)

    SectionDivider()
    SectionHeader(SettingsSection.TEXT)
    AppFontRow(ui)
    TextSizeRow(ui)
    SeparateTextSizesRows(ui)

    SectionDivider()
    SectionHeader(SettingsSection.SCREEN)
    WallpaperRow()
    WallpaperDimRow(ui)
    WallpaperNightDimRows(ui)
    WallpaperBlurRows(ui)
    Spacer(modifier = Modifier.height(6.dp))
    LeftPaddingRow(ui)

    SectionDivider()
    SectionHeader(SettingsSection.FOLDERS)
    FolderIconStyleRow(ui)
    FolderOpenStyleRow(ui)
}

@Composable
private fun ThemeRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.THEME,
        subtitle = themeModeLabel(ui.themeMode),
        onClick = { ui.open(SettingsSheet.Theme) },
    )
}

@Composable
private fun DynamicColorRow(ui: SettingsUi) {
    if (isAvailable(Setting.DYNAMIC_COLOR)) {
        SettingsToggle(
            setting = Setting.DYNAMIC_COLOR,
            checked = ui.homePrefs.dynamicColor,
            onCheckedChange = { enabled -> ui.save { setDynamicColor(enabled) } },
        )
    }
}

@Composable
private fun GlassControlsRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.GLASS_CONTROLS,
        checked = ui.homePrefs.glassControls,
        onCheckedChange = { enabled -> ui.save { setGlassControls(enabled) } },
    )
}

@Composable
private fun IconPackRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.ICON_PACK,
        subtitle = iconPackLabel(ui),
        onClick = { ui.open(SettingsSheet.IconPack) },
    )
}

@Composable
private fun IconSizeRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    var homeSlider by remember(prefs.homeIconSizeDp) {
        mutableFloatStateOf(prefs.homeIconSizeDp.toFloat())
    }
    var drawerSlider by remember(prefs.drawerIconSizeDp) {
        mutableFloatStateOf(prefs.drawerIconSizeDp.toFloat())
    }
    IconSizeSlider(
        setting = Setting.HOME_ICON_SIZE,
        value = homeSlider,
        onValueChange = { homeSlider = it },
        onValueChangeFinished = {
            val dp = homeSlider.roundToInt()
            ui.save { setHomeIconSizeDp(dp) }
        },
    )
    IconSizeSlider(
        setting = Setting.DRAWER_ICON_SIZE,
        value = drawerSlider,
        onValueChange = { drawerSlider = it },
        onValueChangeFinished = {
            val dp = drawerSlider.roundToInt()
            ui.save { setDrawerIconSizeDp(dp) }
        },
    )
}

@Composable
private fun AppFontRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.APP_FONT,
        subtitle = appFontLabel(ui),
        onClick = { ui.open(SettingsSheet.AppFont) },
    )
}

@Composable
private fun TextSizeRow(ui: SettingsUi) {
    val saved = ui.homePrefs.textSizeScale
    var slider by remember(saved) { mutableFloatStateOf(saved) }
    SettingsSliderRow(
        setting = Setting.TEXT_SIZE,
        valueLabel = "${(slider * 100).roundToInt()}%",
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = {
            val percent = (slider * 100).roundToInt()
            ui.save { setTextSizeScale(percent) }
        },
        valueRange = MIN_TEXT_SCALE_PERCENT / 100f..MAX_TEXT_SCALE_PERCENT / 100f,
        steps = (MAX_TEXT_SCALE_PERCENT - MIN_TEXT_SCALE_PERCENT) / 5 - 1,
    )
}

@Composable
private fun SeparateTextSizesRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.SEPARATE_TEXT_SIZES,
        checked = prefs.separateTextSizes,
        onCheckedChange = { enabled -> ui.save { setSeparateTextSizes(enabled) } },
    )
    if (prefs.separateTextSizes) {
        var homeSlider by remember(prefs.homeTextSizeSp) {
            mutableFloatStateOf(prefs.homeTextSizeSp.toFloat())
        }
        var drawerSlider by remember(prefs.drawerTextSizeSp) {
            mutableFloatStateOf(prefs.drawerTextSizeSp.toFloat())
        }
        TextSizeSpSlider(
            setting = Setting.HOME_TEXT_SIZE,
            value = homeSlider,
            onValueChange = { homeSlider = it },
            onValueChangeFinished = {
                val sp = homeSlider.roundToInt()
                ui.save { setHomeTextSizeSp(sp) }
            },
        )
        TextSizeSpSlider(
            setting = Setting.DRAWER_TEXT_SIZE,
            value = drawerSlider,
            onValueChange = { drawerSlider = it },
            onValueChangeFinished = {
                val sp = drawerSlider.roundToInt()
                ui.save { setDrawerTextSizeSp(sp) }
            },
        )
    }
}

@Composable
private fun WallpaperRow() {
    val context = LocalContext.current
    SettingsAction(
        setting = Setting.WALLPAPER,
        onClick = { context.openWallpaperPicker() },
    )
}

@Composable
private fun WallpaperDimRow(ui: SettingsUi) {
    val saved = ui.homePrefs.wallpaperDimPercent
    var slider by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    val rounded = slider.roundToInt()
    SettingsSliderRow(
        setting = Setting.WALLPAPER_DIM,
        valueLabel = if (rounded == 0) stringResource(R.string.settings_off) else "$rounded%",
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = {
            val percent = slider.roundToInt()
            ui.save { setWallpaperDimPercent(percent) }
        },
        valueRange = MIN_WALLPAPER_DIM_PERCENT.toFloat()..MAX_WALLPAPER_DIM_PERCENT.toFloat(),
        steps = 13,
    )
}

@Composable
private fun WallpaperBlurRows(ui: SettingsUi) {
    if (!isAvailable(Setting.WALLPAPER_BLUR)) return
    val prefs = ui.homePrefs
    val mode = prefs.resolvedWallpaperBlurMode
    // The option is on, but the system has blur switched off right now (Battery Saver, reduced effects).
    val paused = mode != WallpaperBlurMode.OFF && !LocalWallpaperBlur.current.isOn
    SettingsAction(
        setting = Setting.WALLPAPER_BLUR,
        subtitle = if (paused) {
            stringResource(R.string.settings_wallpaper_blur_paused)
        } else {
            wallpaperBlurModeLabel(mode)
        },
        onClick = { ui.open(SettingsSheet.WallpaperBlur) },
    )
    if (mode != WallpaperBlurMode.OFF) {
        var slider by remember(prefs.wallpaperBlurLevel) {
            mutableFloatStateOf(prefs.wallpaperBlurLevel.toFloat())
        }
        SettingsSliderRow(
            setting = Setting.WALLPAPER_BLUR_LEVEL,
            valueLabel = wallpaperBlurLevelLabel(slider.roundToInt()),
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = {
                val level = slider.roundToInt()
                ui.save { setWallpaperBlurLevel(level) }
            },
            valueRange = MIN_WALLPAPER_BLUR_LEVEL.toFloat()..MAX_WALLPAPER_BLUR_LEVEL.toFloat(),
            steps = MAX_WALLPAPER_BLUR_LEVEL - MIN_WALLPAPER_BLUR_LEVEL - 1,
        )
    }
}

@Composable
private fun WallpaperNightDimRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.WALLPAPER_NIGHT_DIM,
        checked = prefs.wallpaperNightDimEnabled,
        onCheckedChange = { enabled -> ui.save { setWallpaperNightDimEnabled(enabled) } },
    )
    if (prefs.wallpaperNightDimEnabled) {
        var slider by remember(prefs.wallpaperNightDimPercent) {
            mutableFloatStateOf(prefs.wallpaperNightDimPercent.toFloat())
        }
        SettingsSliderRow(
            setting = Setting.WALLPAPER_NIGHT_DIM_LEVEL,
            valueLabel = "${slider.roundToInt()}%",
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = {
                val percent = slider.roundToInt()
                ui.save { setWallpaperNightDimPercent(percent) }
            },
            valueRange = MIN_WALLPAPER_NIGHT_DIM_PERCENT.toFloat()..MAX_WALLPAPER_DIM_PERCENT.toFloat(),
            steps = (MAX_WALLPAPER_DIM_PERCENT - MIN_WALLPAPER_NIGHT_DIM_PERCENT) / 5 - 1,
        )
        val context = LocalContext.current
        val appLocale = LocalAppLocale.current
        val clockFormat = ui.clockFormat
        val use24h = remember(clockFormat, context) { clockFormat.is24Hour(context) }
        val startLabel = remember(prefs.wallpaperNightDimStartMinutes, use24h, appLocale) {
            formatTimeOfDayMinutes(prefs.wallpaperNightDimStartMinutes, use24h, appLocale)
        }
        val endLabel = remember(prefs.wallpaperNightDimEndMinutes, use24h, appLocale) {
            formatTimeOfDayMinutes(prefs.wallpaperNightDimEndMinutes, use24h, appLocale)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NightDimTimeCard(
                setting = Setting.WALLPAPER_NIGHT_DIM_START,
                timeText = startLabel,
                onClick = { ui.open(SettingsSheet.NightDimTime(NightDimTimeTarget.START)) },
                modifier = Modifier.weight(1f),
            )
            NightDimTimeCard(
                setting = Setting.WALLPAPER_NIGHT_DIM_END,
                timeText = endLabel,
                onClick = { ui.open(SettingsSheet.NightDimTime(NightDimTimeTarget.END)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NightDimTimeCard(
    setting: Setting,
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
        modifier = modifier.settingAnchor(rememberSettingAnchor(setting)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(setting.titleRes),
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

@Composable
private fun LeftPaddingRow(ui: SettingsUi) {
    val saved = ui.homePrefs.listSidePaddingDp
    var slider by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    val rounded = slider.roundToInt()
    LeftPaddingPreview(paddingDp = rounded)
    SettingsSliderRow(
        setting = Setting.LEFT_PADDING,
        valueLabel = "$rounded dp",
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = {
            val dp = slider.roundToInt()
            ui.save { setListSidePaddingDp(dp) }
        },
        valueRange = MIN_LIST_SIDE_PADDING_DP.toFloat()..MAX_LIST_SIDE_PADDING_DP.toFloat(),
        steps = (MAX_LIST_SIDE_PADDING_DP - MIN_LIST_SIDE_PADDING_DP) / 2 - 1,
    )
}

/** A sketch of the app list with its left margin drawn at [paddingDp]. */
@Composable
private fun LeftPaddingPreview(paddingDp: Int) {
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
                        .width(paddingDp.dp)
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
                    LeftPaddingPreviewLine(labelWidthDp = 88)
                    LeftPaddingPreviewLine(labelWidthDp = 68)
                }
            }
        }
    }
}

@Composable
private fun LeftPaddingPreviewLine(labelWidthDp: Int) {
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
                .width(labelWidthDp.dp)
                .height(8.dp)
                .background(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(4.dp),
                ),
        )
    }
}

@Composable
private fun FolderIconStyleRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.FOLDER_ICON_STYLE,
        subtitle = folderIconStyleLabel(ui.homePrefs.resolvedFolderIconStyle),
        onClick = { ui.open(SettingsSheet.FolderIconStyle) },
    )
}

@Composable
private fun FolderOpenStyleRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.FOLDER_OPEN_STYLE,
        subtitle = folderOpenStyleLabel(ui.homePrefs.resolvedFolderOpenStyle),
        onClick = { ui.open(SettingsSheet.FolderOpenStyle) },
    )
}
