package io.github.bonfiglioalessio.openlauncher.data.model

/** App icon size on Home and in the drawer until the user picks another one, in dp. */
const val DEFAULT_ICON_SIZE_DP = 32

/** Range of the Home and drawer icon sizes, in dp. */
const val MIN_ICON_SIZE_DP = 24
const val MAX_ICON_SIZE_DP = 48

/** Step of the icon size sliders, in dp. */
const val ICON_SIZE_STEP_DP = 2

fun clampIconSizeDp(dp: Int): Int = dp.coerceIn(MIN_ICON_SIZE_DP, MAX_ICON_SIZE_DP)
