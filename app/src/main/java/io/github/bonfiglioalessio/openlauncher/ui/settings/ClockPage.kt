package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockTimeText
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
import io.github.bonfiglioalessio.openlauncher.util.supportsClockFontWeight
import kotlin.math.roundToInt

/** The Home clock: a preview pinned above its options, which scroll under it. */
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

    CompositionLocalProvider(LocalOverlayText provides clockOverlayText) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            if (showClock) {
                ClockPreview(ui, fontSpec)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
            ) {
                ShowClockRow(ui)

                if (showClock) {
                    SectionDivider()
                    ClockStyleRow(ui, fontSpec)

                    SectionDivider()
                    ClockFontRow(ui)
                    ClockFontWeightRow(ui)

                    SectionDivider()
                    ClockFormatRow(ui)

                    SectionDivider()
                    ClockPositionRow(ui)

                    SectionDivider()
                    ClockSystemInfoRow(ui)
                }
            }
        }
    }
}

@Composable
private fun ClockPreview(ui: SettingsUi, fontSpec: ClockFontSpec) {
    val context = LocalContext.current
    val prefs = ui.homePrefs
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
                hours = if (ui.clockFormat.is24Hour(context)) "13" else "1",
                minutes = "45",
                fontSpec = fontSpec,
                style = ui.clockStyle,
                scale = 0.72f,
                clockFontPreset = prefs.clockFontPreset,
                clockFontWeight = prefs.clockFontWeight,
                clockFontCustomName = prefs.clockFontCustomName,
                appFontPreset = prefs.appFontPreset,
            )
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
