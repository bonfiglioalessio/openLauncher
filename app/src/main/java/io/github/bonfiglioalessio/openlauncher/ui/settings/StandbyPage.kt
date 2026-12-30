package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.StandbyPreviewActivity
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.ui.standby.StandbySettingsPreviewCard
import io.github.bonfiglioalessio.openlauncher.util.openDreamSettings

/** The StandBy screen saver: a preview pinned above its options, which scroll under it. */
@Composable
internal fun StandbyPage(
    ui: SettingsUi,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        StandbySettingsPreviewCard(
            homePrefs = ui.homePrefs,
            selectedClockStyle = ui.clockStyle,
            selectedClockFormat = ui.clockFormat,
            currentClockFontSpec = rememberClockFontSpec(ui),
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            ScreenSaverRow()
            Text(
                text = stringResource(R.string.standby_low_light_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
            PreviewRow()

            SectionDivider()
            NightModeRow(ui)

            SectionDivider()
            ShowDateRow(ui)
            ShowNextAlarmRow(ui)
            StandbySystemInfoRow(ui)
            TimelineRows(ui)
            ShowMediaRow(ui)

            SectionDivider()
            ClockStyleLinkRow(ui)
        }
    }
}

/** Opens the system Screen saver page, where StandBy is picked and its trigger is set. */
@Composable
private fun ScreenSaverRow() {
    val context = LocalContext.current
    val setting = Setting.STANDBY_SCREENSAVER
    Surface(
        onClick = { context.openDreamSettings() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier
            .settingAnchor(rememberSettingAnchor(setting))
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
                    text = stringResource(setting.titleRes),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = settingDescription(setting),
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
}

@Composable
private fun PreviewRow() {
    val context = LocalContext.current
    SettingsAction(
        setting = Setting.STANDBY_PREVIEW,
        onClick = { context.startActivity(Intent(context, StandbyPreviewActivity::class.java)) },
    )
}

@Composable
private fun NightModeRow(ui: SettingsUi) {
    val selectedMode = ui.homePrefs.resolvedStandbyNightMode
    SettingBlock(Setting.STANDBY_NIGHT_MODE) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StandbyNightMode.entries.forEach { mode ->
                val selected = selectedMode == mode
                Surface(
                    onClick = { ui.save { setStandbyNightMode(mode) } },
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
            text = stringResource(selectedMode.subtitleRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ShowDateRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.STANDBY_SHOW_DATE,
        checked = ui.homePrefs.standbyShowDate,
        onCheckedChange = { enabled -> ui.save { setStandbyShowDate(enabled) } },
    )
}

@Composable
private fun ShowNextAlarmRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.STANDBY_SHOW_NEXT_ALARM,
        checked = ui.homePrefs.standbyShowNextAlarm,
        onCheckedChange = { enabled -> ui.save { setStandbyShowNextAlarm(enabled) } },
    )
}

@Composable
private fun StandbySystemInfoRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.STANDBY_SYSTEM_INFO,
        subtitle = ui.homePrefs.standbySystemMetrics
            .map { stringResource(it.labelRes) }
            .joinToString(", ")
            .ifEmpty { stringResource(R.string.settings_clock_system_info_off) },
        onClick = { ui.open(SettingsSheet.StandbyMetrics) },
    )
}

@Composable
private fun TimelineRows(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsToggle(
        setting = Setting.STANDBY_SHOW_TIMELINE,
        checked = prefs.standbyShowTimeline,
        onCheckedChange = { enabled -> ui.save { setStandbyShowTimeline(enabled) } },
    )
    if (prefs.standbyShowTimeline) {
        SettingsToggle(
            setting = Setting.STANDBY_HIDE_TIMELINE_LOCKED,
            checked = prefs.standbyHideTimelineWhenLocked,
            onCheckedChange = { enabled -> ui.save { setStandbyHideTimelineWhenLocked(enabled) } },
        )
    }
}

@Composable
private fun ShowMediaRow(ui: SettingsUi) {
    SettingsToggle(
        setting = Setting.STANDBY_SHOW_MEDIA,
        checked = ui.homePrefs.standbyShowMedia,
        onCheckedChange = { enabled -> ui.save { setStandbyShowMedia(enabled) } },
    )
}

@Composable
private fun ClockStyleLinkRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.STANDBY_CLOCK_STYLE,
        onClick = { ui.nav.open(SettingsPage.CLOCK) },
    )
}
