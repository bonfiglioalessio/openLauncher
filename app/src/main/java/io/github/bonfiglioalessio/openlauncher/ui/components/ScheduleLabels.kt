package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.util.ScheduleLabels

/**
 * Localized labels for [io.github.bonfiglioalessio.openlauncher.util.ScheduleTime].
 * Keeping them in resources lets a new `values-<tag>` folder work without code.
 */
@Composable
fun rememberScheduleLabels(): ScheduleLabels = ScheduleLabels(
    badgeToday = stringResource(R.string.schedule_badge_today),
    badgeTomorrow = stringResource(R.string.schedule_badge_tomorrow),
    badgeYesterday = stringResource(R.string.schedule_badge_yesterday),
    now = stringResource(R.string.schedule_now),
    inFormat = stringResource(R.string.schedule_in),
    agoFormat = stringResource(R.string.schedule_ago),
    hoursFormat = stringResource(R.string.schedule_unit_hours),
    minutesFormat = stringResource(R.string.schedule_unit_minutes),
    durationFormat = stringResource(R.string.schedule_unit_join),
)
