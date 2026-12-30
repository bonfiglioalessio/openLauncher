package io.github.bonfiglioalessio.openlauncher.ui.components

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.BatteryManager
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatHeaderMetricText
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.readSystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.refreshDynamicSystemMetrics
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.updateSnapshotFromBatteryIntent
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.data.weather.resolveWeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.ui.theme.DigitalSevenSegment
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.formatNextAlarmTime
import io.github.bonfiglioalessio.openlauncher.util.readNextAlarmTriggerTimeMs
import io.github.bonfiglioalessio.openlauncher.util.resolveNextAlarmWithinWindow
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.resolveClockOutlineTypeface
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockBatteryHeader(
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onClockLongClick: (() -> Unit)? = null,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_SANS.id,
    clockFontWeight: String = ClockFontWeight.BOLD.id,
    clockFontCustomName: String? = null,
    appFontPreset: String = AppFontPreset.DEFAULT.id,
    clockStyle: String = ClockStyle.OUTLINE.id,
    clockFormat: String = ClockFormat.SYSTEM.id,
    showDate: Boolean = true,
    showNextAlarm: Boolean = true,
    weather: WeatherSnapshot? = null,
    weatherTempUnit: WeatherTempUnit = WeatherTempUnit.AUTO,
    onWeatherClick: (() -> Unit)? = null,
    onWeatherLongClick: (() -> Unit)? = null,
    enabledSystemMetrics: List<SystemInfoMetric> = SystemInfoMetric.DEFAULT_ENABLED,
    activeSystemMetric: SystemInfoMetric? = SystemInfoMetric.BATTERY,
    onSelectSystemMetric: ((SystemInfoMetric) -> Unit)? = null,
    onSystemInfoLongClick: ((SystemInfoSnapshot) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var systemSnapshot by remember { mutableStateOf(readSystemInfoSnapshot(context)) }
    var nextAlarmTriggerMs by remember {
        mutableStateOf(if (showNextAlarm) readNextAlarmTriggerTimeMs(context) else null)
    }
    val currentShowNextAlarm by rememberUpdatedState(showNextAlarm)
    val resolvedMetric = remember(enabledSystemMetrics, activeSystemMetric) {
        SystemInfoMetric.resolveActive(activeSystemMetric?.id, enabledSystemMetrics)
    }
    val currentResolvedMetric by rememberUpdatedState(resolvedMetric)

    LaunchedEffect(showNextAlarm) {
        nextAlarmTriggerMs = if (showNextAlarm) readNextAlarmTriggerTimeMs(context) else null
    }

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        systemSnapshot = updateSnapshotFromBatteryIntent(systemSnapshot, context, intent)
                    }
                    AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> {
                        if (currentShowNextAlarm) {
                            nextAlarmTriggerMs = readNextAlarmTriggerTimeMs(context)
                        }
                    }
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    -> {
                        currentTimeMs = System.currentTimeMillis()
                        if (currentResolvedMetric == SystemInfoMetric.RAM ||
                            currentResolvedMetric == SystemInfoMetric.STORAGE ||
                            currentResolvedMetric == SystemInfoMetric.UPTIME
                        ) {
                            systemSnapshot = refreshDynamicSystemMetrics(systemSnapshot, context)
                        }
                        if (currentShowNextAlarm) {
                            nextAlarmTriggerMs = readNextAlarmTriggerTimeMs(context)
                        }
                    }
                    Intent.ACTION_TIME_TICK -> {
                        currentTimeMs = System.currentTimeMillis()
                        if (currentResolvedMetric == SystemInfoMetric.RAM ||
                            currentResolvedMetric == SystemInfoMetric.STORAGE ||
                            currentResolvedMetric == SystemInfoMetric.UPTIME
                        ) {
                            systemSnapshot = refreshDynamicSystemMetrics(systemSnapshot, context)
                        }
                        if (currentShowNextAlarm && nextAlarmTriggerMs != null && nextAlarmTriggerMs!! <= currentTimeMs) {
                            nextAlarmTriggerMs = readNextAlarmTriggerTimeMs(context)
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        var isRegistered = false
        var initialAttach = true

        fun register() {
            val fromInitialAttach = initialAttach
            initialAttach = false
            if (!isRegistered) {
                val sticky = context.registerReceiver(receiver, filter)
                isRegistered = true
                if (fromInitialAttach) {
                    if (sticky != null) {
                        systemSnapshot = updateSnapshotFromBatteryIntent(systemSnapshot, context, sticky)
                    }
                    return
                }
            }
            currentTimeMs = System.currentTimeMillis()
            systemSnapshot = readSystemInfoSnapshot(context)
            if (currentShowNextAlarm) {
                nextAlarmTriggerMs = readNextAlarmTriggerTimeMs(context)
            }
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { context.unregisterReceiver(receiver) }
                isRegistered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    val date = remember(currentTimeMs / 60_000L) { Date(currentTimeMs) }
    val locale = rememberAppLocale()
    // Re-read each minute: the phone's 24-hour setting can change while Home is open.
    val use24h = remember(clockFormat, currentTimeMs / 60_000L) {
        ClockFormat.fromId(clockFormat).is24Hour(context)
    }
    val hoursFormat = remember(locale, use24h) { SimpleDateFormat(if (use24h) "HH" else "h", locale) }
    val minutesFormat = remember(locale) { SimpleDateFormat("mm", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEE d MMM", locale) }
    val overlayTextColor = LocalOverlayText.current.text
    val haptic = LocalHapticFeedback.current
    val formattedDate = remember(date, locale) {
        dateFormat.format(date)
            .lowercase(locale)
            .replace(".", "")
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
    }

    val appFontVersion by customAppFontVersion.collectAsState()
    val fontSpec = remember(clockFontPreset, clockFontWeight, clockFontCustomName, appFontPreset, appFontVersion) {
        resolveClockFontSpec(context, clockFontPreset, appFontPreset, clockFontWeight)
    }
    val resolvedStyle = remember(clockStyle) { ClockStyle.fromId(clockStyle) }
    val subtitleStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum",
        shadow = LocalOverlayText.current.shadow,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )
    val activeWeather = remember(weather, currentTimeMs / 60_000L) {
        weather?.takeIf { isWeatherSnapshotFresh(it, maxOf(currentTimeMs, System.currentTimeMillis())) }
    }
    val nextAlarmText = remember(
        showNextAlarm,
        nextAlarmTriggerMs,
        currentTimeMs / 60_000L,
        use24h,
        locale,
    ) {
        if (!showNextAlarm) {
            null
        } else {
            resolveNextAlarmWithinWindow(nextAlarmTriggerMs, currentTimeMs)?.let { triggerMs ->
                formatNextAlarmTime(triggerMs, use24h = use24h, locale = locale)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        ClockTimeText(
            hours = hoursFormat.format(date),
            minutes = minutesFormat.format(date),
            fontSpec = fontSpec,
            style = resolvedStyle,
            clockFontPreset = clockFontPreset,
            clockFontWeight = clockFontWeight,
            clockFontCustomName = clockFontCustomName,
            appFontPreset = appFontPreset,
            appFontVersion = appFontVersion,
            modifier = Modifier.combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick,
                onLongClickLabel = stringResource(R.string.settings_clock_title),
                onLongClick = onClockLongClick?.let { callback ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                },
            ),
        )
        val metricValueText = resolvedMetric?.let { metric ->
            formatHeaderMetricText(metric, systemSnapshot, weatherTempUnit, locale)
        }
        val visibleMetric = resolvedMetric?.takeIf { metric ->
            metricValueText != null || metric != SystemInfoMetric.BATTERY
        }
        val inlineAlarmText = if (visibleMetric == null) nextAlarmText else null
        val belowAlarmText = if (visibleMetric != null) nextAlarmText else null
        val hasComplicationsRow = showDate || visibleMetric != null || inlineAlarmText != null || activeWeather != null
        if (hasComplicationsRow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            var lastStepDirection by remember { mutableIntStateOf(1) }
            val currentOnSelectMetric by rememberUpdatedState(onSelectSystemMetric)
            val currentEnabledMetrics by rememberUpdatedState(enabledSystemMetrics)
            val canCycleMetrics = enabledSystemMetrics.size > 1 && onSelectSystemMetric != null

            fun stepActiveMetric(delta: Int) {
                val next = SystemInfoMetric.stepMetric(currentResolvedMetric, currentEnabledMetrics, delta)
                    ?: return
                lastStepDirection = delta
                if (next == SystemInfoMetric.RAM ||
                    next == SystemInfoMetric.STORAGE ||
                    next == SystemInfoMetric.UPTIME
                ) {
                    systemSnapshot = refreshDynamicSystemMetrics(systemSnapshot, context)
                }
                currentOnSelectMetric?.invoke(next)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .padding(end = if (activeWeather != null) 12.dp else 0.dp)
                    .then(
                        if (canCycleMetrics && visibleMetric != null) {
                            Modifier.horizontalStepSwipe(::stepActiveMetric)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (showDate) {
                    Text(
                        text = formattedDate,
                        style = subtitleStyle,
                        color = overlayTextColor.copy(alpha = 0.94f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = overlayTextColor),
                                onClick = onDateClick,
                            )
                            .padding(top = 4.dp, bottom = 4.dp, end = 4.dp),
                    )
                }
                if (visibleMetric != null) {
                    val displayText = metricValueText ?: "--"
                    val formattedMetricCopy = systemMetricCopy(visibleMetric, metricValueText)
                    val metricLabel = stringResource(visibleMetric.labelRes)
                    val metricA11y = stringResource(R.string.system_info_header_cd, metricLabel, displayText)
                    val metricColor = overlayTextColor.copy(alpha = 0.72f)
                    val metricInteractionSource = remember { MutableInteractionSource() }
                    if (showDate) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(overlayTextColor.copy(alpha = 0.42f)),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = metricA11y
                            }
                            .combinedClickable(
                                interactionSource = metricInteractionSource,
                                indication = null,
                                onClick = {
                                    if (canCycleMetrics) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        stepActiveMetric(1)
                                    } else {
                                        onDateClick()
                                    }
                                },
                                onLongClick = onSystemInfoLongClick?.let { callback ->
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val fresh = readSystemInfoSnapshot(context)
                                        systemSnapshot = fresh
                                        callback(fresh)
                                    }
                                },
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .indication(metricInteractionSource, ripple(color = overlayTextColor))
                                .padding(
                                    start = if (showDate) 4.dp else 0.dp,
                                    end = 4.dp,
                                    top = 4.dp,
                                    bottom = 4.dp,
                                )
                                .clipToBounds(),
                        ) {
                            AnimatedContent(
                                targetState = visibleMetric to formattedMetricCopy,
                                contentKey = { it.first },
                                transitionSpec = {
                                    val dir = if (lastStepDirection >= 0) 1 else -1
                                    (slideInHorizontally(animationSpec = tween(160)) { it * dir } +
                                        fadeIn(animationSpec = tween(160))) togetherWith
                                        (slideOutHorizontally(animationSpec = tween(160)) { -it * dir } +
                                            fadeOut(animationSpec = tween(120)))
                                },
                                label = "header_system_metric",
                            ) { (_, text) ->
                                Text(
                                    text = text,
                                    style = subtitleStyle,
                                    color = metricColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else if (inlineAlarmText != null) {
                    val alarmColor = overlayTextColor.copy(alpha = 0.72f)
                    val alarmA11y = stringResource(R.string.next_alarm_cd, inlineAlarmText)
                    if (showDate) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(overlayTextColor.copy(alpha = 0.42f)),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = alarmA11y
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = overlayTextColor),
                                onClick = onClockClick,
                            )
                            .padding(
                                start = if (showDate) 4.dp else 0.dp,
                                end = 4.dp,
                                top = 4.dp,
                                bottom = 4.dp,
                            ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_alarm),
                            contentDescription = null,
                            tint = alarmColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = inlineAlarmText,
                            style = subtitleStyle,
                            color = alarmColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            if (activeWeather != null) {
                val conditionKind = resolveWeatherConditionKind(
                    code = activeWeather.conditionCode,
                    nowSec = currentTimeMs / 1000L,
                    sunRiseSec = activeWeather.sunRiseSec,
                    sunSetSec = activeWeather.sunSetSec,
                )
                val tempDisplay = formatWeatherTemperature(
                    tempKelvin = activeWeather.tempKelvin,
                    unit = weatherTempUnit,
                    locale = locale,
                    includeUnitSymbol = false,
                )
                val tempFull = formatWeatherTemperature(
                    tempKelvin = activeWeather.tempKelvin,
                    unit = weatherTempUnit,
                    locale = locale,
                    includeUnitSymbol = true,
                )
                val openWeatherLabel = stringResource(R.string.weather_open_app_cd)
                val weatherA11y = buildList {
                    add(tempFull)
                    if (activeWeather.conditionLabel.isNotBlank()) add(activeWeather.conditionLabel)
                    if (activeWeather.location.isNotBlank()) add(activeWeather.location)
                    add(openWeatherLabel)
                }.joinToString(", ")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = weatherA11y
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = overlayTextColor),
                            onClick = { onWeatherClick?.invoke() },
                            onLongClick = onWeatherLongClick?.let { callback ->
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    callback()
                                }
                            },
                        )
                        .padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(weatherConditionIconRes(conditionKind)),
                        contentDescription = null,
                        tint = overlayTextColor.copy(alpha = 0.94f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tempDisplay,
                        style = subtitleStyle.copy(lineHeight = 18.sp),
                        color = overlayTextColor.copy(alpha = 0.94f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        }
        if (belowAlarmText != null) {
            val alarmColor = overlayTextColor.copy(alpha = 0.72f)
            val alarmA11y = stringResource(R.string.next_alarm_cd, belowAlarmText)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = if (hasComplicationsRow) 0.dp else 6.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = alarmA11y
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = overlayTextColor),
                        onClick = onClockClick,
                    )
                    .padding(top = 2.dp, bottom = 2.dp, end = 6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_alarm),
                    contentDescription = null,
                    tint = alarmColor,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = belowAlarmText,
                    style = subtitleStyle.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    color = alarmColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** Short header text for [metric]; "--" stands in for values the device does not report. */
@Composable
internal fun systemMetricCopy(metric: SystemInfoMetric, valueText: String?): String {
    val displayText = valueText ?: "--"
    return when (metric) {
        SystemInfoMetric.BATTERY -> displayText
        SystemInfoMetric.RAM -> stringResource(R.string.system_info_header_ram, displayText)
        SystemInfoMetric.STORAGE -> if (valueText != null) {
            stringResource(R.string.system_info_header_storage_free, valueText)
        } else {
            displayText
        }
        SystemInfoMetric.TEMPERATURE -> if (valueText != null) {
            stringResource(R.string.system_info_header_temperature, valueText)
        } else {
            displayText
        }
        SystemInfoMetric.UPTIME -> stringResource(R.string.system_info_header_uptime, displayText)
    }
}

/**
 * Calls [onStep] once per horizontal swipe: 1 when swiping left, -1 when swiping right.
 * Taps and vertical drags pass through.
 */
@Composable
private fun Modifier.horizontalStepSwipe(onStep: (Int) -> Unit): Modifier {
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val thresholdPx = with(LocalDensity.current) { 18.dp.toPx() }
    val currentOnStep by rememberUpdatedState(onStep)
    return pointerInput(touchSlop, thresholdPx) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            var totalDx = 0f
            var totalDy = 0f
            var horizontalLocked = false
            var fired = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                    ?: event.changes.firstOrNull()
                    ?: break
                if (!horizontalLocked) {
                    if (!change.pressed || change.isConsumed) break
                    val delta = change.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y
                    val absX = abs(totalDx)
                    val absY = abs(totalDy)
                    if (maxOf(absX, absY) >= touchSlop) {
                        if (absX > absY * 1.2f) {
                            horizontalLocked = true
                            change.consume()
                        } else {
                            break
                        }
                    }
                } else {
                    val delta = change.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y
                    change.consume()
                    if (!fired && abs(totalDx) >= thresholdPx) {
                        fired = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnStep(if (totalDx < 0f) 1 else -1)
                    }
                    if (!change.pressed) break
                }
            }
        }
    }
}

@DrawableRes
internal fun weatherConditionIconRes(kind: WeatherConditionKind): Int = when (kind) {
    WeatherConditionKind.CLEAR_DAY -> R.drawable.ic_weather_clear_day
    WeatherConditionKind.CLEAR_NIGHT -> R.drawable.ic_weather_clear_night
    WeatherConditionKind.PARTLY_CLOUDY_DAY -> R.drawable.ic_weather_partly_cloudy_day
    WeatherConditionKind.PARTLY_CLOUDY_NIGHT -> R.drawable.ic_weather_partly_cloudy_night
    WeatherConditionKind.CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherConditionKind.RAIN -> R.drawable.ic_weather_rain
    WeatherConditionKind.THUNDERSTORM -> R.drawable.ic_weather_thunderstorm
    WeatherConditionKind.SNOW -> R.drawable.ic_weather_snow
    WeatherConditionKind.FOG -> R.drawable.ic_weather_fog
    WeatherConditionKind.WIND -> R.drawable.ic_weather_wind
    WeatherConditionKind.UNKNOWN -> R.drawable.ic_weather_cloudy
}

@Composable
fun ClockTimeText(
    hours: String,
    minutes: String,
    fontSpec: ClockFontSpec,
    style: ClockStyle,
    scale: Float = 1f,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_SANS.id,
    clockFontWeight: String = ClockFontWeight.BOLD.id,
    clockFontCustomName: String? = null,
    appFontPreset: String = AppFontPreset.DEFAULT.id,
    appFontVersion: Int = 0,
    modifier: Modifier = Modifier,
) {
    val baseStyle = MaterialTheme.typography.displayLarge
    val overlayText = LocalOverlayText.current
    val textColor = overlayText.text
    val textShadow = overlayText.shadow
    when (style) {
        ClockStyle.CLASSIC,
        ClockStyle.MINIMAL,
        -> {
            val isMinimal = style == ClockStyle.MINIMAL
            val fontSizeSp = (if (isMinimal) 58f else 62f) * scale
            val lineHeightSp = (if (isMinimal) 60f else 64f) * scale
            val letterSpacingSp = (if (isMinimal) 1.5f else -1.2f) * scale
            val weight = fontSpec.fontWeight
            val colonAlpha = if (isMinimal) 0.40f else 0.62f

            val textStyle = remember(baseStyle, fontSpec, weight, fontSizeSp, lineHeightSp, letterSpacingSp, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = weight,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    letterSpacing = letterSpacingSp.sp,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            val timeAnnotated = remember(hours, minutes, colonAlpha, textColor) {
                buildAnnotatedString {
                    append(hours)
                    withStyle(SpanStyle(color = textColor.copy(alpha = colonAlpha))) {
                        append(":")
                    }
                    append(minutes)
                }
            }
            Text(
                text = timeAnnotated,
                style = textStyle,
                color = textColor,
                modifier = modifier,
            )
        }

        ClockStyle.OUTLINE -> {
            val timeText = remember(hours, minutes) { "$hours:$minutes" }
            CleanOutlineClockText(
                timeText = timeText,
                clockFontPreset = clockFontPreset,
                clockFontWeight = clockFontWeight,
                clockFontCustomName = clockFontCustomName,
                appFontPreset = appFontPreset,
                appFontVersion = appFontVersion,
                scale = scale,
                modifier = modifier,
            )
        }

        ClockStyle.STACKED -> {
            val isDigital = fontSpec.fontFamily == DigitalSevenSegment
            val lineSize = (58f * scale).sp
            val lineHeight = ((if (isDigital) 60f else 56f) * scale).sp
            val rowSpacing = ((if (isDigital) 5f else 0f) * scale).dp
            val tracking = ((if (isDigital) 0.5f else -1.5f) * scale).sp
            val hourStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = fontSpec.fontWeight,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            val minStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(rowSpacing),
            ) {
                Text(text = hours, style = hourStyle, color = textColor)
                Text(text = minutes, style = minStyle, color = textColor.copy(alpha = 0.85f))
            }
        }
    }
}

private data class PreparedOutlineClock(
    val path: AndroidPath,
    val widthPx: Float,
    val heightPx: Float,
)

@Composable
private fun CleanOutlineClockText(
    timeText: String,
    clockFontPreset: String,
    clockFontWeight: String,
    clockFontCustomName: String?,
    appFontPreset: String,
    appFontVersion: Int,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val typeface = remember(context, clockFontPreset, clockFontWeight, clockFontCustomName, appFontPreset, appFontVersion) {
        resolveClockOutlineTypeface(context, clockFontPreset, appFontPreset, clockFontWeight)
    }
    val textSizePx = with(density) { (64f * scale).sp.toPx() }
    val strokePx = with(density) { (1.45f * scale).dp.toPx().coerceAtLeast(1.2f) }
    val shadowOffsetPx = with(density) { (1f * scale).dp.toPx() }

    val prepared = remember(timeText, typeface, textSizePx, strokePx, shadowOffsetPx) {
        val measurePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
            letterSpacing = 0.045f
            fontFeatureSettings = "tnum"
        }

        val rawPath = AndroidPath()
        measurePaint.getTextPath(timeText, 0, timeText.length, 0f, 0f, rawPath)
        rawPath.fillType = AndroidPath.FillType.WINDING

        val simplified = AndroidPath()
        val ok = simplified.op(rawPath, AndroidPath(), AndroidPath.Op.UNION)
        val finalPath = if (ok && !simplified.isEmpty) simplified else rawPath

        val refPath = AndroidPath()
        measurePaint.getTextPath("08", 0, 2, 0f, 0f, refPath)
        val refBounds = RectF()
        refPath.computeBounds(refBounds, true)

        val textBounds = RectF()
        finalPath.computeBounds(textBounds, true)

        val pad = strokePx * 0.75f
        val topRef = minOf(refBounds.top, textBounds.top)
        val bottomRef = maxOf(refBounds.bottom, textBounds.bottom)
        finalPath.offset(-textBounds.left + pad, -topRef + pad)

        PreparedOutlineClock(
            path = finalPath,
            widthPx = (textBounds.width() + pad * 2f).coerceAtLeast(1f),
            heightPx = (bottomRef - topRef + pad * 2f + shadowOffsetPx).coerceAtLeast(1f),
        )
    }

    val overlayText = LocalOverlayText.current
    val fgColorInt = overlayText.text.toArgb()
    val shadowColorInt = if (overlayText.shadow != null) {
        Color.Black.copy(alpha = 0.38f).toArgb()
    } else {
        Color.Transparent.toArgb()
    }
    val shadowPaint = remember(strokePx, shadowColorInt) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            strokeWidth = strokePx
            color = shadowColorInt
        }
    }
    val fgPaint = remember(strokePx, fgColorInt) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            strokeWidth = strokePx
            color = fgColorInt
        }
    }

    val widthDp = with(density) { prepared.widthPx.toDp() }
    val heightDp = with(density) { prepared.heightPx.toDp() }

    Canvas(
        modifier = modifier
            .size(widthDp, heightDp)
            .semantics { contentDescription = timeText },
    ) {
        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.translate(0f, shadowOffsetPx)
        canvas.drawPath(prepared.path, shadowPaint)
        canvas.restore()
        canvas.drawPath(prepared.path, fgPaint)
    }
}

@DrawableRes
internal fun systemInfoMetricIconRes(
    metric: SystemInfoMetric,
    isCharging: Boolean = false,
): Int = when (metric) {
    SystemInfoMetric.BATTERY -> {
        if (isCharging) R.drawable.ic_sys_battery_charging else R.drawable.ic_sys_battery
    }
    SystemInfoMetric.RAM -> R.drawable.ic_sys_ram
    SystemInfoMetric.STORAGE -> R.drawable.ic_sys_storage
    SystemInfoMetric.TEMPERATURE -> R.drawable.ic_sys_temperature
    SystemInfoMetric.UPTIME -> R.drawable.ic_sys_uptime
}
