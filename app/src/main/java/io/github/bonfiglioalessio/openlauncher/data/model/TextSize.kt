package io.github.bonfiglioalessio.openlauncher.data.model

import kotlin.math.roundToInt

/** Size in sp of an app name at 100% (`bodyLarge`): every other text style scales with it. */
const val APP_LABEL_BASE_SP = 17

const val MIN_TEXT_SCALE_PERCENT = 85
const val MAX_TEXT_SCALE_PERCENT = 150
const val DEFAULT_TEXT_SCALE_PERCENT = 100

/** Range of the Home and drawer app-name sizes, in sp. */
const val MIN_AREA_TEXT_SP = 12
const val MAX_AREA_TEXT_SP = 32

fun clampTextScalePercent(percent: Int): Int =
    percent.coerceIn(MIN_TEXT_SCALE_PERCENT, MAX_TEXT_SCALE_PERCENT)

fun clampAreaTextSp(sp: Int): Int = sp.coerceIn(MIN_AREA_TEXT_SP, MAX_AREA_TEXT_SP)

/**
 * App-name size, in sp, that an area shows while it follows the app text [scale], so turning
 * on separate sizes starts from what the user already sees.
 */
fun areaTextSpForScale(scale: Float): Int = clampAreaTextSp((APP_LABEL_BASE_SP * scale).roundToInt())

/** Typography scale for an area whose app names are [sp] large. */
fun textScaleForAreaSp(sp: Int): Float = clampAreaTextSp(sp) / APP_LABEL_BASE_SP.toFloat()
