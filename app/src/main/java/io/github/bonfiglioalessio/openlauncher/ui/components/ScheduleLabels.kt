package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.util.ScheduleLabels
import io.github.bonfiglioalessio.openlauncher.util.ScheduleVocabulary

@Composable
fun rememberScheduleLabels(): ScheduleLabels = ScheduleLabels(
    today = stringResource(R.string.schedule_badge_today),
    tomorrow = stringResource(R.string.schedule_badge_tomorrow),
    yesterday = stringResource(R.string.schedule_badge_yesterday),
    now = stringResource(R.string.schedule_now),
    agoFormat = stringResource(R.string.schedule_ago),
    inFormat = stringResource(R.string.schedule_in),
)

@Composable
fun rememberScheduleVocabulary(): ScheduleVocabulary {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { ScheduleVocabulary.fromResources(resources) }
}
