package io.github.bonfiglioalessio.openlauncher.util

/**
 * Localized strings used by [ScheduleTime] to render date badges and
 * countdowns. Resources stay in `values*`, so adding a language needs no
 * Kotlin change and the formatter itself stays testable on the JVM.
 */
data class ScheduleLabels(
    val badgeToday: String,
    val badgeTomorrow: String,
    val badgeYesterday: String,
    val now: String,
    val inFormat: String,
    val agoFormat: String,
    val hoursFormat: String,
    val minutesFormat: String,
    val durationFormat: String,
)
