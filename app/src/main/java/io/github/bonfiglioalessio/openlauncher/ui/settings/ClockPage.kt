package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatHeaderMetricText
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.readSystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.data.weather.resolveWeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockTimeText
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.components.systemMetricCopy
import io.github.bonfiglioalessio.openlauncher.ui.components.weatherConditionIconRes
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.formatNextAlarmTime
import io.github.bonfiglioalessio.openlauncher.util.readNextAlarmTriggerTimeMs
import io.github.bonfiglioalessio.openlauncher.util.resolveNextAlarmWithinWindow
import io.github.bonfiglioalessio.openlauncher.util.supportsClockFontWeight
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

/** Sample temperature (18 °C / 64 °F) used in the clock preview when no weather broadcast is cached. */
private const val PREVIEW_WEATHER_TEMP_KELVIN = 291.15

internal enum class ClockTab {
    CLOCK,
    COMPLICATIONS,
}

internal fun clockTabForSetting(setting: Setting?): ClockTab? = when {
    setting == null || setting.page != SettingsPage.CLOCK -> null
    setting.section == SettingsSection.COMPLICATIONS -> ClockTab.COMPLICATIONS
    else -> ClockTab.CLOCK
}

/** The Home clock: a preview and tab switcher pinned above its options, which scroll under them. */
@Composable
internal fun ClockPage(
    ui: SettingsUi,
    modifier: Modifier = Modifier,
) {
    val showClock = ui.homePrefs.showClock
    val fontSpec = rememberClockFontSpec(ui)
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
    val focus = LocalSettingsFocus.current
    val targetTab = remember(focus?.target) { clockTabForSetting(focus?.target) }
    var selectedTab by rememberSaveable { mutableStateOf(targetTab ?: ClockTab.CLOCK) }
    LaunchedEffect(targetTab) {
        if (targetTab != null) selectedTab = targetTab
    }

    CompositionLocalProvider(LocalOverlayText provides clockOverlayText) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            if (!showClock) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                ) {
                    ShowClockRow(ui)
                }
            } else {
                ClockPreview(ui, fontSpec)
                ClockTabBar(
                    selectedTab = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "clock_page_tab",
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp),
                    ) {
                        when (tab) {
                            ClockTab.CLOCK -> {
                                ShowClockRow(ui)

                                SectionDivider()
                                ClockStyleRow(ui, fontSpec)

                                SectionDivider()
                                ClockFontRow(ui)
                                ClockFontWeightRow(ui)

                                SectionDivider()
                                ClockFormatRow(ui)
                                Spacer(modifier = Modifier.height(6.dp))
                                ClockPositionRow(ui)
                            }
                            ClockTab.COMPLICATIONS -> {
                                ShowDateRow(ui)
                                ClockSystemInfoRow(ui)
                                ShowNextAlarmRow(ui)
                                ClockAppRow(ui)

                                SectionDivider()
                                WeatherRows(ui)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockTabBar(
    selectedTab: ClockTab,
    onSelect: (ClockTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tabs = listOf(
            ClockTab.CLOCK to R.string.settings_clock_tab_clock,
            ClockTab.COMPLICATIONS to R.string.settings_subsection_complications,
        )
        tabs.forEach { (tab, labelRes) ->
            val selected = selectedTab == tab
            ChoiceChip(
                selected = selected,
                onClick = { onSelect(tab) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockPreview(ui: SettingsUi, fontSpec: ClockFontSpec) {
    val context = LocalContext.current
    val prefs = ui.homePrefs
    val locale = rememberAppLocale()
    val use24h = ui.clockFormat.is24Hour(context)
    val nowMillis = remember { System.currentTimeMillis() }
    val systemSnapshot = remember(context) { readSystemInfoSnapshot(context) }
    val nextAlarmTriggerMs = remember(context) { readNextAlarmTriggerTimeMs(context) }
    val formattedDate = remember(nowMillis, locale) {
        SimpleDateFormat("EEE d MMM", locale).format(Date(nowMillis))
            .lowercase(locale)
            .replace(".", "")
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
    }
    val resolvedMetric = remember(prefs.headerActiveSystemMetric, prefs.headerSystemMetrics) {
        SystemInfoMetric.resolveActive(prefs.headerActiveSystemMetric, prefs.headerSystemMetrics)
    }
    val metricValueText = resolvedMetric?.let { metric ->
        formatHeaderMetricText(metric, systemSnapshot, prefs.resolvedWeatherTempUnit, locale)
    }
    val previewMetric = resolvedMetric?.takeIf { metric ->
        metricValueText != null || metric != SystemInfoMetric.BATTERY
    }
    val alarmPreviewText = remember(prefs.showNextAlarm, nextAlarmTriggerMs, nowMillis, use24h, locale) {
        if (!prefs.showNextAlarm) {
            null
        } else {
            resolveNextAlarmWithinWindow(nextAlarmTriggerMs, nowMillis)
                ?.let { formatNextAlarmTime(it, use24h = use24h, locale = locale) }
                ?: if (use24h) "07:30" else "7:30 AM"
        }
    }
    val freshWeather = ui.weatherSnapshot?.takeIf {
        prefs.showWeather && isWeatherSnapshotFresh(it, maxOf(nowMillis, System.currentTimeMillis()))
    }
    val weatherIconRes = if (freshWeather != null) {
        weatherConditionIconRes(
            resolveWeatherConditionKind(
                code = freshWeather.conditionCode,
                nowSec = nowMillis / 1000L,
                sunRiseSec = freshWeather.sunRiseSec,
                sunSetSec = freshWeather.sunSetSec,
            ),
        )
    } else {
        R.drawable.ic_weather_partly_cloudy_day
    }
    val weatherTempText = if (prefs.showWeather) {
        formatWeatherTemperature(
            tempKelvin = freshWeather?.tempKelvin ?: PREVIEW_WEATHER_TEMP_KELVIN,
            unit = prefs.resolvedWeatherTempUnit,
            locale = locale,
            includeUnitSymbol = false,
        )
    } else {
        null
    }
    val inlineAlarm = if (previewMetric == null) alarmPreviewText else null
    val belowAlarm = if (previewMetric != null) alarmPreviewText else null
    val hasComplicationsRow = prefs.showDate || previewMetric != null || inlineAlarm != null || weatherTempText != null
    val overlayTextColor = LocalOverlayText.current.text
    val previewSubtitleStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    )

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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 108.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            ClockTimeText(
                hours = if (use24h) "13" else "1",
                minutes = "45",
                fontSpec = fontSpec,
                style = ui.clockStyle,
                scale = 0.72f,
                clockFontPreset = prefs.clockFontPreset,
                clockFontWeight = prefs.clockFontWeight,
                clockFontCustomName = prefs.clockFontCustomName,
                appFontPreset = prefs.appFontPreset,
                appFontVersion = ui.appFontVersion,
            )
            if (hasComplicationsRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (weatherTempText != null) 12.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (prefs.showDate) {
                            Text(
                                text = formattedDate,
                                style = previewSubtitleStyle,
                                color = overlayTextColor.copy(alpha = 0.94f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (previewMetric != null) {
                            if (prefs.showDate) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(3.dp)
                                        .clip(CircleShape)
                                        .background(overlayTextColor.copy(alpha = 0.42f)),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = systemMetricCopy(previewMetric, metricValueText),
                                style = previewSubtitleStyle,
                                color = overlayTextColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else if (inlineAlarm != null) {
                            if (prefs.showDate) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(3.dp)
                                        .clip(CircleShape)
                                        .background(overlayTextColor.copy(alpha = 0.42f)),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_alarm),
                                contentDescription = null,
                                tint = overlayTextColor.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = inlineAlarm,
                                style = previewSubtitleStyle,
                                color = overlayTextColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    if (weatherTempText != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(weatherIconRes),
                                contentDescription = null,
                                tint = overlayTextColor.copy(alpha = 0.94f),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = weatherTempText,
                                style = previewSubtitleStyle,
                                color = overlayTextColor.copy(alpha = 0.94f),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            if (belowAlarm != null) {
                Row(
                    modifier = Modifier.padding(top = if (hasComplicationsRow) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_alarm),
                        contentDescription = null,
                        tint = overlayTextColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = belowAlarm,
                        style = previewSubtitleStyle.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = overlayTextColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowClockRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.SHOW_CLOCK,
        checked = ui.homePrefs.showClock,
        onCheckedChange = { show -> ui.save { setShowClock(show) } },
    )
}

@Composable
private fun ClockStyleRow(ui: SettingsUi, fontSpec: ClockFontSpec) {
    val prefs = ui.homePrefs
    val selectedStyle = ui.clockStyle
    SettingBlock(Setting.CLOCK_STYLE) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ClockStyle.entries.chunked(2).forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowStyles.forEach { style ->
                        val selected = selectedStyle == style
                        Surface(
                            onClick = { ui.save { setClockStyle(style.id) } },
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
                                        fontSpec = fontSpec,
                                        style = style,
                                        scale = 0.32f,
                                        clockFontPreset = prefs.clockFontPreset,
                                        clockFontCustomName = prefs.clockFontCustomName,
                                        appFontPreset = prefs.appFontPreset,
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
    }
}

@Composable
private fun ClockFontRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.CLOCK_FONT,
        subtitle = clockFontLabel(ui),
        onClick = { ui.open(SettingsSheet.ClockFont) },
    )
}

@Composable
private fun ClockFontWeightRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    if (supportsClockFontWeight(prefs.clockFontPreset, prefs.appFontPreset)) {
        val selectedWeight = ui.clockFontWeight
        Spacer(modifier = Modifier.height(6.dp))
        SettingBlock(Setting.CLOCK_FONT_WEIGHT) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClockFontWeight.entries.forEach { weight ->
                    ChoiceChip(
                        selected = selectedWeight == weight,
                        onClick = { ui.save { setClockFontWeight(weight.id) } },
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
    }
}

@Composable
private fun ClockFormatRow(ui: SettingsUi) {
    val context = LocalContext.current
    val selectedFormat = ui.clockFormat
    SettingBlock(Setting.CLOCK_FORMAT) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ClockFormat.entries.forEach { format ->
                val selected = selectedFormat == format
                val example = if (format.is24Hour(context)) "13:45" else "1:45"
                ChoiceChip(
                    selected = selected,
                    onClick = { ui.save { setClockFormat(format.id) } },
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
    }
}

/** One of a row of mutually exclusive choices: filled while [selected], outlined otherwise. */
@Composable
private fun ChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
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
        modifier = modifier,
        content = content,
    )
}

@Composable
private fun ClockPositionRow(ui: SettingsUi) {
    val saved = ui.homePrefs.clockPositionPercent
    var slider by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    SettingsSliderRow(
        setting = Setting.CLOCK_POSITION,
        valueLabel = "${slider.roundToInt()}%",
        value = slider,
        onValueChange = { slider = it },
        onValueChangeFinished = {
            val percent = slider.roundToInt()
            ui.save { setClockPositionPercent(percent) }
        },
        valueRange = MIN_CLOCK_POSITION_PERCENT.toFloat()..MAX_CLOCK_POSITION_PERCENT.toFloat(),
        steps = 19,
    )
}

@Composable
private fun ShowDateRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.SHOW_DATE,
        checked = ui.homePrefs.showDate,
        onCheckedChange = { enabled -> ui.save { setShowDate(enabled) } },
    )
}

@Composable
private fun ClockSystemInfoRow(ui: SettingsUi) {
    val metrics = ui.homePrefs.headerSystemMetrics
    SettingsAction(
        setting = Setting.CLOCK_SYSTEM_INFO,
        subtitle = if (metrics.isEmpty()) {
            stringResource(R.string.settings_clock_system_info_off)
        } else {
            metrics.map { stringResource(it.labelRes) }.joinToString(", ")
        },
        onClick = { ui.open(SettingsSheet.SystemMetrics) },
    )
}

@Composable
private fun ShowNextAlarmRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.SHOW_NEXT_ALARM,
        checked = ui.homePrefs.showNextAlarm,
        onCheckedChange = { enabled -> ui.save { setShowNextAlarm(enabled) } },
    )
}

@Composable
private fun ClockAppRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.CLOCK_APP,
        subtitle = ui.homePrefs.clockAppKey?.let(ui::appLabel)
            ?: stringResource(R.string.settings_system_default),
        onClick = { ui.open(SettingsSheet.ClockApp) },
    )
}

@Composable
private fun WeatherRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val snapshot = ui.weatherSnapshot
    val locale = rememberAppLocale()
    SettingsToggle(
        setting = Setting.WEATHER,
        subtitle = when {
            !prefs.showWeather -> settingDescription(Setting.WEATHER)
            snapshot != null && isWeatherSnapshotFresh(snapshot, System.currentTimeMillis()) -> {
                val temperature = formatWeatherTemperature(
                    tempKelvin = snapshot.tempKelvin,
                    unit = prefs.resolvedWeatherTempUnit,
                    locale = locale,
                    includeUnitSymbol = true,
                )
                buildList {
                    add(temperature)
                    if (snapshot.conditionLabel.isNotBlank()) add(snapshot.conditionLabel)
                    if (snapshot.location.isNotBlank()) add(snapshot.location)
                }.joinToString(" · ")
            }
            else -> stringResource(R.string.settings_show_weather_waiting)
        },
        checked = prefs.showWeather,
        onCheckedChange = { enabled -> ui.save { setShowWeather(enabled) } },
    )
    if (prefs.showWeather) {
        SettingsAction(
            setting = Setting.WEATHER_UNIT,
            subtitle = weatherTempUnitLabel(prefs.resolvedWeatherTempUnit),
            onClick = { ui.open(SettingsSheet.WeatherTempUnit) },
        )
        val weatherAppName = prefs.weatherAppKey?.let(ui::appLabel)
            ?: stringResource(R.string.settings_system_default)
        SettingsAction(
            setting = Setting.WEATHER_APP,
            subtitle = weatherAppName,
            onClick = { ui.open(SettingsSheet.WeatherApp) },
        )
    }
}
