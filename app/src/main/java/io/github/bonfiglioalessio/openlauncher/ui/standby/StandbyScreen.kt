package io.github.bonfiglioalessio.openlauncher.ui.standby

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.TimelineDayItem
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyTimelineDay
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyTimelineState
import io.github.bonfiglioalessio.openlauncher.data.standby.buildStandbyOpenTasks
import io.github.bonfiglioalessio.openlauncher.data.standby.buildStandbyTimelineState
import io.github.bonfiglioalessio.openlauncher.data.standby.computeStandbyBurnInOffset
import io.github.bonfiglioalessio.openlauncher.data.standby.isStandbyNightActive
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoMetric
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatDurationReadable
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.formatHeaderMetricText
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.readSystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.refreshDynamicSystemMetrics
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.updateSnapshotFromBatteryIntent
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.data.weather.resolveWeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.ui.components.ClockTimeText
import io.github.bonfiglioalessio.openlauncher.ui.components.MediaPlayerColors
import io.github.bonfiglioalessio.openlauncher.ui.components.MediaPlayerWidget
import io.github.bonfiglioalessio.openlauncher.ui.components.homeMediaPlayerColors
import io.github.bonfiglioalessio.openlauncher.ui.components.mediaDismissKey
import io.github.bonfiglioalessio.openlauncher.ui.components.nextDismissedMediaKey
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberScheduleLabels
import io.github.bonfiglioalessio.openlauncher.ui.components.systemInfoMetricIconRes
import io.github.bonfiglioalessio.openlauncher.ui.components.systemMetricCopy
import io.github.bonfiglioalessio.openlauncher.ui.components.weatherConditionIconRes
import io.github.bonfiglioalessio.openlauncher.ui.theme.AreaTextScale
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.supportsDynamicColor
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.ScheduleLabels
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Immutable
private data class StandbyPalette(
    val isNight: Boolean,
    val background: Color,
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val accent: Color,
    val divider: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val cardHighlightBorder: Color,
)

private val StandbyNightPalette = StandbyPalette(
    isNight = true,
    background = Color.Black,
    primary = Color(0xFFE05252),
    secondary = Color(0xFFA83E3E),
    muted = Color(0xFF732A2A),
    accent = Color(0xFFE05252),
    divider = Color(0xFFE05252).copy(alpha = 0.18f),
    cardBg = Color(0xFFE05252).copy(alpha = 0.07f),
    cardBorder = Color(0xFFE05252).copy(alpha = 0.16f),
    cardHighlightBorder = Color(0xFFE05252).copy(alpha = 0.42f),
)

/** Grayscale artwork mapped to dim red: a plain red multiply would leave blue covers almost black. */
private val NightArtworkFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.150f, 0.293f, 0.057f, 0f, 0f,
            0.045f, 0.088f, 0.017f, 0f, 0f,
            0.045f, 0.088f, 0.017f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

@Composable
private fun rememberStandbyPalette(
    nightActive: Boolean,
    dynamicColorEnabled: Boolean,
): StandbyPalette {
    val homeControls = LocalHomeControlColors.current
    val colorScheme = MaterialTheme.colorScheme
    val useDynamicAccent = dynamicColorEnabled && supportsDynamicColor()
    return remember(nightActive, homeControls, colorScheme.primary, useDynamicAccent) {
        if (nightActive) {
            StandbyNightPalette
        } else {
            val accent = if (useDynamicAccent) colorScheme.primary else Color(0xFFF2F2F2)
            val highlightBorder = if (useDynamicAccent) {
                colorScheme.primary.copy(alpha = 0.62f)
            } else {
                Color.White.copy(alpha = 0.48f)
            }
            StandbyPalette(
                isNight = false,
                background = Color.Black,
                primary = Color(0xFFF2F2F2),
                secondary = Color(0xFF9A9A9E),
                muted = Color(0xFF66666B),
                accent = accent,
                divider = Color.White.copy(alpha = 0.14f),
                cardBg = homeControls.card,
                cardBorder = Color.White.copy(alpha = 0.14f),
                cardHighlightBorder = highlightBorder,
            )
        }
    }
}

/** How long a to-do stays listed, struck through, after being completed here: the undo window. */
private const val DONE_TASK_LINGER_MS = 5_000L

@Composable
internal fun StandbyScreen(
    homePrefs: HomePrefs,
    weatherSnapshot: WeatherSnapshot?,
    todoTasks: List<TodoTask>,
    calendarEvents: List<CalendarEvent>,
    mediaState: MediaPlaybackState?,
    isDeviceLocked: Boolean,
    isPreview: Boolean,
    onDismiss: () -> Unit,
    onToggleTask: (TodoTask) -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaTogglePlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPause: () -> Unit,
    modifier: Modifier = Modifier,
    onNightModeActiveChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val locale = rememberAppLocale()

    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var systemSnapshot by remember { mutableStateOf(readSystemInfoSnapshot(context)) }
    val metrics = homePrefs.standbySystemMetrics

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        systemSnapshot = updateSnapshotFromBatteryIntent(systemSnapshot, context, intent)
                    }
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    -> {
                        currentTimeMs = System.currentTimeMillis()
                        systemSnapshot = refreshDynamicSystemMetrics(systemSnapshot, context)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        var registered = false
        var initialAttach = true

        fun register() {
            val fromInitial = initialAttach
            initialAttach = false
            if (!registered) {
                val sticky = context.registerReceiver(receiver, filter)
                registered = true
                if (fromInitial) {
                    if (sticky != null) {
                        systemSnapshot = updateSnapshotFromBatteryIntent(systemSnapshot, context, sticky)
                    }
                    return
                }
            }
            currentTimeMs = System.currentTimeMillis()
            systemSnapshot = readSystemInfoSnapshot(context)
        }

        fun unregister() {
            if (registered) {
                runCatching { context.unregisterReceiver(receiver) }
                registered = false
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

    val minuteEpoch = currentTimeMs / 60_000L
    val currentHour = remember(minuteEpoch) {
        Calendar.getInstance().apply { timeInMillis = currentTimeMs }.get(Calendar.HOUR_OF_DAY)
    }
    val nightActive = remember(homePrefs.standbyNightMode, currentHour) {
        isStandbyNightActive(homePrefs.resolvedStandbyNightMode, currentHour)
    }
    LaunchedEffect(nightActive) {
        onNightModeActiveChanged(nightActive)
    }

    val palette = rememberStandbyPalette(
        nightActive = nightActive,
        dynamicColorEnabled = homePrefs.dynamicColor,
    )
    val burnInOffset = remember(minuteEpoch) { computeStandbyBurnInOffset(minuteEpoch) }
    val shiftXPxState = animateFloatAsState(
        targetValue = with(density) { burnInOffset.xDp.dp.toPx() },
        animationSpec = tween(durationMillis = 900),
        label = "standby_burn_in_x",
    )
    val shiftYPxState = animateFloatAsState(
        targetValue = with(density) { burnInOffset.yDp.dp.toPx() },
        animationSpec = tween(durationMillis = 900),
        label = "standby_burn_in_y",
    )
    val use24h = remember(homePrefs.clockFormat, minuteEpoch) {
        ClockFormat.fromId(homePrefs.clockFormat).is24Hour(context)
    }
    val activeWeather = remember(weatherSnapshot, homePrefs.showWeather, minuteEpoch) {
        weatherSnapshot?.takeIf {
            homePrefs.showWeather && isWeatherSnapshotFresh(it, maxOf(currentTimeMs, System.currentTimeMillis()))
        }
    }

    var recentlyDoneIds by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(recentlyDoneIds) {
        if (recentlyDoneIds.isNotEmpty()) {
            delay(DONE_TASK_LINGER_MS)
            recentlyDoneIds = emptySet()
        }
    }
    val timelineHiddenByLock = homePrefs.standbyShowTimeline &&
        homePrefs.standbyHideTimelineWhenLocked &&
        isDeviceLocked
    val showAgenda = homePrefs.standbyShowTimeline && !timelineHiddenByLock
    val agenda = remember(
        showAgenda,
        todoTasks,
        calendarEvents,
        homePrefs.hiddenCalendarIds,
        recentlyDoneIds,
        minuteEpoch,
    ) {
        if (!showAgenda) {
            StandbyAgenda.Empty
        } else {
            StandbyAgenda(
                timeline = buildStandbyTimelineState(
                    tasks = todoTasks,
                    events = calendarEvents,
                    hiddenCalendarIds = homePrefs.hiddenCalendarIds,
                    nowMillis = currentTimeMs,
                    keepDoneIds = recentlyDoneIds,
                ),
                openTasks = buildStandbyOpenTasks(
                    tasks = todoTasks,
                    nowMillis = currentTimeMs,
                    keepDoneIds = recentlyDoneIds,
                ),
            )
        }
    }

    // Same rule as Home: a swiped-away player returns when playback resumes or the track changes.
    var dismissedMediaKey by remember { mutableStateOf<String?>(null) }
    var previousMediaState by remember { mutableStateOf<MediaPlaybackState?>(null) }
    LaunchedEffect(mediaState) {
        dismissedMediaKey = nextDismissedMediaKey(dismissedMediaKey, previousMediaState, mediaState)
        previousMediaState = mediaState
    }
    val visibleMedia = mediaState?.takeIf {
        homePrefs.standbyShowMedia && mediaDismissKey(it) != dismissedMediaKey
    }

    val overlayTextColors = remember(palette) {
        OverlayTextColors(
            text = palette.primary,
            textDim = palette.secondary,
            shadow = null,
        )
    }

    val clock: @Composable (Boolean, Float) -> Unit = { centered, clockScale ->
        StandbyClockBlock(
            homePrefs = homePrefs,
            currentTimeMs = currentTimeMs,
            use24h = use24h,
            clockScale = clockScale,
            systemSnapshot = systemSnapshot,
            showBattery = SystemInfoMetric.BATTERY in metrics,
            activeWeather = activeWeather,
            locale = locale,
            palette = palette,
            centered = centered,
        )
    }
    val mediaPlayer: @Composable (Modifier) -> Unit = { playerModifier ->
        StandbyMediaPlayer(
            state = visibleMedia,
            palette = palette,
            onPrevious = onMediaPrevious,
            onTogglePlayPause = onMediaTogglePlayPause,
            onNext = onMediaNext,
            onSwipeAway = { swiped ->
                dismissedMediaKey = mediaDismissKey(swiped)
                onMediaPause()
            },
            modifier = playerModifier,
        )
    }

    CompositionLocalProvider(LocalOverlayText provides overlayTextColors) {
        AreaTextScale(scale = homePrefs.homeTextScale) {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(vertical = 18.dp)
                    .graphicsLayer {
                        translationX = shiftXPxState.value
                        translationY = shiftYPxState.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
                    val containerWidth = maxWidth
                    val style = ClockStyle.fromId(homePrefs.clockStyle)

                    Crossfade(
                        targetState = showAgenda,
                        animationSpec = tween(durationMillis = 350),
                        label = "standby_layout",
                    ) { agendaVisible ->
                        val clockScale = computeStandbyClockScale(
                            isLandscape = isLandscape,
                            showTimeline = agendaVisible,
                            style = style,
                            containerWidth = containerWidth,
                        )
                        val agendaPane: @Composable (Modifier) -> Unit = { paneModifier ->
                            StandbyAgendaPane(
                                agenda = agenda,
                                nowMillis = currentTimeMs,
                                use24h = use24h,
                                locale = locale,
                                palette = palette,
                                centerVertically = isLandscape,
                                onToggleTask = { task ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    recentlyDoneIds = if (task.isDone) {
                                        recentlyDoneIds - task.id
                                    } else {
                                        recentlyDoneIds + task.id
                                    }
                                    onToggleTask(task)
                                },
                                modifier = paneModifier,
                            )
                        }

                        when {
                            agendaVisible && isLandscape -> Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.46f)
                                        .padding(end = 20.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    clock(false, clockScale)
                                    mediaPlayer(Modifier.padding(top = 18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight(0.72f)
                                        .background(palette.divider),
                                )
                                agendaPane(
                                    Modifier
                                        .weight(0.54f)
                                        .fillMaxHeight()
                                        .padding(start = 20.dp),
                                )
                            }

                            agendaVisible -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = homePrefs.listSidePaddingDp.dp),
                            ) {
                                Spacer(modifier = Modifier.height(24.dp))
                                clock(false, clockScale)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 16.dp)
                                        .height(1.dp)
                                        .background(palette.divider),
                                )
                                agendaPane(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                )
                                mediaPlayer(Modifier.padding(top = 14.dp))
                            }

                            else -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    clock(true, clockScale)
                                    if (timelineHiddenByLock) {
                                        StandbyLockedHint(palette)
                                    }
                                }
                                mediaPlayer(Modifier.widthIn(max = 460.dp))
                            }
                        }
                    }
                }

                StandbyFooterMetrics(
                    metrics = metrics - SystemInfoMetric.BATTERY,
                    snapshot = systemSnapshot,
                    tempUnit = homePrefs.resolvedWeatherTempUnit,
                    locale = locale,
                    palette = palette,
                )
                if (isPreview) {
                    Text(
                        text = stringResource(R.string.standby_preview_dismiss_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Immutable
private data class StandbyAgenda(
    val timeline: StandbyTimelineState,
    val openTasks: List<TodoTask>,
) {
    companion object {
        val Empty = StandbyAgenda(
            timeline = StandbyTimelineState(StandbyTimelineDay.TODAY, emptyList(), -1),
            openTasks = emptyList(),
        )
    }
}

@Composable
private fun StandbyLockedHint(palette: StandbyPalette) {
    Row(
        modifier = Modifier.padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.standby_timeline_hidden_locked),
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
        )
    }
}

private fun computeStandbyClockScale(
    isLandscape: Boolean,
    showTimeline: Boolean,
    style: ClockStyle,
    containerWidth: Dp,
): Float {
    val base = when {
        isLandscape && showTimeline -> when (style) {
            ClockStyle.STACKED -> 1.18f
            ClockStyle.OUTLINE -> 1.24f
            ClockStyle.CLASSIC, ClockStyle.MINIMAL -> 1.28f
        }
        isLandscape -> when (style) {
            ClockStyle.STACKED -> 1.50f
            ClockStyle.OUTLINE -> 1.65f
            ClockStyle.CLASSIC, ClockStyle.MINIMAL -> 1.72f
        }
        showTimeline -> when (style) {
            ClockStyle.STACKED -> 1.14f
            ClockStyle.OUTLINE -> 1.24f
            ClockStyle.CLASSIC, ClockStyle.MINIMAL -> 1.28f
        }
        else -> when (style) {
            ClockStyle.STACKED -> 1.48f
            ClockStyle.OUTLINE -> 1.52f
            ClockStyle.CLASSIC, ClockStyle.MINIMAL -> 1.58f
        }
    }
    val widthFactor = (containerWidth.value / 412f).coerceIn(0.82f, 1.12f)
    return (base * widthFactor).coerceIn(0.9f, 1.9f)
}

@Composable
private fun StandbyClockBlock(
    homePrefs: HomePrefs,
    currentTimeMs: Long,
    use24h: Boolean,
    clockScale: Float,
    systemSnapshot: SystemInfoSnapshot,
    showBattery: Boolean,
    activeWeather: WeatherSnapshot?,
    locale: Locale,
    palette: StandbyPalette,
    centered: Boolean,
) {
    val context = LocalContext.current
    val minuteEpoch = currentTimeMs / 60_000L
    // Formatters are rebuilt each minute so a time zone change while charging is picked up.
    val (hours, minutes, formattedDate) = remember(minuteEpoch, use24h, locale) {
        val date = Date(currentTimeMs)
        Triple(
            SimpleDateFormat(if (use24h) "HH" else "h", locale).format(date),
            SimpleDateFormat("mm", locale).format(date),
            SimpleDateFormat("EEE d MMM", locale).format(date)
                .lowercase(locale)
                .replace(".", "")
                .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() },
        )
    }
    // Home leaves AM/PM out, but seen from the bed "6:16" alone would be ambiguous.
    val dayPeriod = remember(minuteEpoch, use24h, locale) {
        if (use24h) null else SimpleDateFormat("a", locale).format(Date(currentTimeMs))
    }
    val appFontVersion by customAppFontVersion.collectAsState()
    val fontSpec = remember(
        homePrefs.clockFontPreset,
        homePrefs.clockFontWeight,
        homePrefs.clockFontCustomName,
        homePrefs.appFontPreset,
        appFontVersion,
    ) {
        resolveClockFontSpec(
            context = context,
            presetId = homePrefs.clockFontPreset,
            appFontPresetId = homePrefs.appFontPreset,
            weightId = homePrefs.clockFontWeight,
        )
    }
    var showWeatherDetail by remember { mutableStateOf(false) }
    val weatherDetail = activeWeather?.let { weather ->
        listOf(weather.conditionLabel, weather.location).filter { it.isNotBlank() }.joinToString(" · ")
    }?.takeIf { it.isNotEmpty() }

    val dateStyle = MaterialTheme.typography.titleMedium.copy(
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Medium,
    )
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start

    Column(horizontalAlignment = alignment) {
        Row(verticalAlignment = Alignment.Bottom) {
            ClockTimeText(
                hours = hours,
                minutes = minutes,
                fontSpec = fontSpec,
                style = ClockStyle.fromId(homePrefs.clockStyle),
                scale = clockScale,
                clockFontPreset = homePrefs.clockFontPreset,
                clockFontWeight = homePrefs.clockFontWeight,
                clockFontCustomName = homePrefs.clockFontCustomName,
                appFontPreset = homePrefs.appFontPreset,
                appFontVersion = appFontVersion,
            )
            if (dayPeriod != null) {
                Text(
                    text = dayPeriod,
                    style = dateStyle.copy(fontWeight = FontWeight.Normal),
                    color = palette.secondary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
        if (homePrefs.standbyShowDate || showBattery || activeWeather != null) {
            Row(
                modifier = Modifier.heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (homePrefs.standbyShowDate) {
                    Text(
                        text = formattedDate,
                        style = dateStyle,
                        color = palette.primary.copy(alpha = 0.90f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (homePrefs.standbyShowDate && showBattery) StandbyDot(palette)
                if (showBattery) {
                    StandbyBattery(systemSnapshot, homePrefs, locale, dateStyle, palette)
                }
                if (activeWeather != null) {
                    StandbyWeatherChip(
                        activeWeather = activeWeather,
                        homePrefs = homePrefs,
                        currentTimeMs = currentTimeMs,
                        locale = locale,
                        tint = palette.primary.copy(alpha = 0.90f),
                        onClick = weatherDetail?.let { { showWeatherDetail = !showWeatherDetail } },
                    )
                }
            }
        }
        AnimatedVisibility(visible = showWeatherDetail && weatherDetail != null) {
            Text(
                text = weatherDetail.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val batteryStatus = batteryStatusText(systemSnapshot)
        if (showBattery && batteryStatus != null) {
            Text(
                text = batteryStatus,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun batteryStatusText(snapshot: SystemInfoSnapshot): String? = when {
    snapshot.isBatteryFull -> stringResource(R.string.system_info_battery_full)
    snapshot.isCharging -> {
        val etaMs = snapshot.chargeTimeRemainingMs
        if (etaMs != null && etaMs > 0L) {
            stringResource(R.string.system_info_charge_eta, formatDurationReadable(etaMs))
        } else {
            stringResource(R.string.system_info_battery_charging)
        }
    }
    else -> null
}

@Composable
private fun StandbyDot(palette: StandbyPalette) {
    Box(
        modifier = Modifier
            .padding(start = 8.dp, end = 6.dp)
            .size(3.dp)
            .clip(CircleShape)
            .background(palette.muted),
    )
}

@Composable
private fun StandbyBattery(
    snapshot: SystemInfoSnapshot,
    homePrefs: HomePrefs,
    locale: Locale,
    style: TextStyle,
    palette: StandbyPalette,
) {
    val value = formatHeaderMetricText(
        SystemInfoMetric.BATTERY,
        snapshot,
        homePrefs.resolvedWeatherTempUnit,
        locale,
    ) ?: "--"
    val description = stringResource(
        R.string.system_info_header_cd,
        stringResource(SystemInfoMetric.BATTERY.labelRes),
        value,
    )
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(
                systemInfoMetricIconRes(
                    metric = SystemInfoMetric.BATTERY,
                    isCharging = snapshot.isCharging || snapshot.isBatteryFull,
                ),
            ),
            contentDescription = null,
            tint = palette.secondary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = value, style = style, color = palette.secondary, maxLines = 1)
    }
}

/** Everything but the battery, on one quiet line at the bottom: `RAM 50% - 4.7 GB free - …`. */
@Composable
private fun StandbyFooterMetrics(
    metrics: List<SystemInfoMetric>,
    snapshot: SystemInfoSnapshot,
    tempUnit: WeatherTempUnit,
    locale: Locale,
    palette: StandbyPalette,
) {
    if (metrics.isEmpty()) return
    val parts = metrics.map { metric ->
        // Non-breaking spaces: when the line wraps in portrait it does so between metrics.
        systemMetricCopy(metric, formatHeaderMetricText(metric, snapshot, tempUnit, locale))
            .replace(' ', '\u00A0')
    }
    Text(
        text = parts.joinToString("\u00A0- "),
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = palette.secondary,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
    )
}

@Composable
private fun StandbyWeatherChip(
    activeWeather: WeatherSnapshot,
    homePrefs: HomePrefs,
    currentTimeMs: Long,
    locale: Locale,
    tint: Color,
    onClick: (() -> Unit)?,
) {
    val conditionKind = resolveWeatherConditionKind(
        code = activeWeather.conditionCode,
        nowSec = currentTimeMs / 1000L,
        sunRiseSec = activeWeather.sunRiseSec,
        sunSetSec = activeWeather.sunSetSec,
    )
    val tempText = formatWeatherTemperature(
        tempKelvin = activeWeather.tempKelvin,
        unit = homePrefs.resolvedWeatherTempUnit,
        locale = locale,
        includeUnitSymbol = false,
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = tint),
                        onClickLabel = activeWeather.conditionLabel.takeIf { it.isNotBlank() },
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 40.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(weatherConditionIconRes(conditionKind)),
            contentDescription = activeWeather.conditionLabel.takeIf { it.isNotBlank() },
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = tempText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun StandbyAgendaPane(
    agenda: StandbyAgenda,
    nowMillis: Long,
    use24h: Boolean,
    locale: Locale,
    palette: StandbyPalette,
    centerVertically: Boolean,
    onToggleTask: (TodoTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = rememberScheduleLabels()
    val timeline = agenda.timeline
    val isToday = timeline.day == StandbyTimelineDay.TODAY
    // Upcoming items sit below the NOW line; all-day and ongoing ones above it.
    val nowIndex = remember(timeline, nowMillis) {
        timeline.items.indexOfFirst { !it.allDay && it.sortMillis > nowMillis }
            .let { if (it == -1) timeline.items.size else it }
    }
    val nowText = ScheduleTime.formatTimeOnly(nowMillis, use24h, locale)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
        // Short lists stay together beside the clock instead of leaving a hole under the title.
        verticalArrangement = if (centerVertically) Arrangement.Center else Arrangement.Top,
    ) {
        item(key = "timeline_title") {
            StandbySectionTitle(
                text = stringResource(
                    if (isToday) R.string.standby_timeline_today else R.string.standby_timeline_tomorrow,
                ).uppercase(locale),
                palette = palette,
            )
        }
        timeline.items.forEachIndexed { index, item ->
            if (isToday && index == nowIndex) {
                item(key = "now_line") { StandbyNowDivider(nowText, palette) }
            }
            val key = when (item) {
                is TimelineDayItem.Event -> "ev_${item.event.instanceId}_${item.event.startMillis}"
                is TimelineDayItem.Task -> "task_${item.task.id}"
            }
            item(key = key) {
                StandbyTimelineRow(
                    item = item,
                    highlighted = index == timeline.nextItemIndex,
                    showCountdown = isToday,
                    nowMillis = nowMillis,
                    use24h = use24h,
                    labels = labels,
                    locale = locale,
                    palette = palette,
                    onToggleTask = onToggleTask,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (isToday && nowIndex == timeline.items.size) {
            item(key = "now_line") { StandbyNowDivider(nowText, palette) }
        }
        if (timeline.items.isEmpty()) {
            item(key = "timeline_empty") {
                Text(
                    text = stringResource(R.string.standby_timeline_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.muted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        if (agenda.openTasks.isNotEmpty()) {
            item(key = "todo_title") {
                StandbySectionTitle(
                    text = stringResource(R.string.glance_todo_title),
                    palette = palette,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
            items(items = agenda.openTasks, key = { "task_${it.id}" }) { task ->
                StandbyTaskLine(
                    task = task,
                    meta = task.scheduledAt?.let { scheduledAt ->
                        ScheduleTime.formatShortBadge(
                            timeMillis = scheduledAt,
                            allDay = task.allDay,
                            use24h = use24h,
                            labels = labels,
                            nowMillis = nowMillis,
                            locale = locale,
                        )
                    },
                    highlighted = false,
                    palette = palette,
                    onToggle = { onToggleTask(task) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun StandbySectionTitle(
    text: String,
    palette: StandbyPalette,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = palette.secondary,
        maxLines = 1,
        modifier = modifier
            .padding(bottom = 6.dp)
            .semantics { heading() },
    )
}

@Composable
private fun StandbyNowDivider(
    timeText: String,
    palette: StandbyPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${stringResource(R.string.timeline_now_line)} $timeText",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                letterSpacing = 0.6.sp,
            ),
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.cardBg)
                .border(1.dp, palette.cardHighlightBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        HorizontalDivider(
            color = palette.divider,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Time on the left, then the event or the to-do as plain text: no filled cards on the OLED black. */
@Composable
private fun StandbyTimelineRow(
    item: TimelineDayItem,
    highlighted: Boolean,
    showCountdown: Boolean,
    nowMillis: Long,
    use24h: Boolean,
    labels: ScheduleLabels,
    locale: Locale,
    palette: StandbyPalette,
    onToggleTask: (TodoTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (item.allDay) {
                stringResource(R.string.glance_all_day)
            } else {
                ScheduleTime.formatTimeOnly(item.sortMillis, use24h, locale)
            },
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlighted) palette.primary else palette.secondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .width(68.dp)
                .padding(end = 8.dp),
        )
        when (item) {
            is TimelineDayItem.Event -> {
                val event = item.event
                val countdown = if (showCountdown && !event.allDay && event.startMillis > nowMillis) {
                    ScheduleTime.formatCountdown(event.startMillis, labels, nowMillis, locale)
                } else {
                    null
                }
                val range = if (event.allDay || event.endMillis <= event.startMillis) {
                    null
                } else {
                    "${ScheduleTime.formatTimeOnly(event.startMillis, use24h, locale)} - ${
                        ScheduleTime.formatTimeOnly(event.endMillis, use24h, locale)
                    }"
                }
                StandbyLine(
                    title = event.title,
                    meta = listOfNotNull(countdown, range).joinToString(" · "),
                    highlighted = highlighted,
                    done = false,
                    palette = palette,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (palette.isNight) {
                                    palette.primary
                                } else {
                                    event.displayColor?.let { Color(it) } ?: palette.accent
                                },
                            ),
                    )
                }
            }
            is TimelineDayItem.Task -> {
                val task = item.task
                StandbyTaskLine(
                    task = task,
                    meta = task.scheduledAt
                        ?.takeIf { showCountdown && !task.allDay && !task.isDone }
                        ?.let { ScheduleTime.formatCountdown(it, labels, nowMillis, locale) },
                    highlighted = highlighted,
                    palette = palette,
                    onToggle = { onToggleTask(task) },
                )
            }
        }
    }
}

/** Tapping anywhere on the line completes the to-do, or restores it while it is still listed. */
@Composable
private fun StandbyTaskLine(
    task: TodoTask,
    meta: String?,
    highlighted: Boolean,
    palette: StandbyPalette,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StandbyLine(
        title = task.text,
        meta = meta,
        highlighted = highlighted && !task.isDone,
        done = task.isDone,
        palette = palette,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .toggleable(
                value = task.isDone,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = palette.primary),
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
    ) {
        Icon(
            painter = painterResource(
                if (task.isDone) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_unchecked,
            ),
            contentDescription = null,
            tint = if (task.isDone) palette.muted else palette.secondary,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun StandbyLine(
    title: String,
    meta: String?,
    highlighted: Boolean,
    done: Boolean,
    palette: StandbyPalette,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(17.dp), contentAlignment = Alignment.Center) { leading() }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                ),
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    done -> palette.muted
                    highlighted -> palette.primary
                    else -> palette.primary.copy(alpha = 0.88f)
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Home's media card with StandBy Night mode colors; taps on the card itself never leave StandBy. */
@Composable
private fun StandbyMediaPlayer(
    state: MediaPlaybackState?,
    palette: StandbyPalette,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSwipeAway: (MediaPlaybackState) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keeps the last track on screen while the card animates out.
    var lastState by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        if (state != null) lastState = state
    }
    val colors = if (palette.isNight) {
        MediaPlayerColors(
            content = palette.primary,
            contentDim = palette.secondary,
            card = palette.cardBg,
            border = palette.cardBorder,
            buttonFill = palette.cardBg,
            artworkFilter = NightArtworkFilter,
        )
    } else {
        homeMediaPlayerColors()
    }
    AnimatedVisibility(
        visible = state != null,
        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
        exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
    ) {
        (state ?: lastState)?.let { shown ->
            MediaPlayerWidget(
                state = shown,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onOpenApp = null,
                onDismiss = { onSwipeAway(shown) },
                colors = colors,
                modifier = modifier,
            )
        }
    }
}

@Composable
fun StandbySettingsPreviewCard(
    homePrefs: HomePrefs,
    selectedClockStyle: ClockStyle,
    selectedClockFormat: ClockFormat,
    currentClockFontSpec: ClockFontSpec,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val nightPreview = homePrefs.resolvedStandbyNightMode == StandbyNightMode.ALWAYS
    val palette = rememberStandbyPalette(
        nightActive = nightPreview,
        dynamicColorEnabled = homePrefs.dynamicColor,
    )
    val overlayText = remember(palette) {
        OverlayTextColors(
            text = palette.primary,
            textDim = palette.secondary,
            shadow = null,
        )
    }
    val use24h = selectedClockFormat.is24Hour(context)
    val appFontVersion by customAppFontVersion.collectAsState()

    CompositionLocalProvider(LocalOverlayText provides overlayText) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.background,
            border = BorderStroke(
                width = 1.dp,
                color = if (nightPreview) {
                    palette.cardHighlightBorder
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                },
            ),
            modifier = modifier
                .fillMaxWidth()
                .height(148.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(if (homePrefs.standbyShowTimeline) 0.52f else 1f),
                    horizontalAlignment = if (homePrefs.standbyShowTimeline) {
                        Alignment.Start
                    } else {
                        Alignment.CenterHorizontally
                    },
                    verticalArrangement = Arrangement.Center,
                ) {
                    ClockTimeText(
                        hours = if (use24h) "22" else "10",
                        minutes = "40",
                        fontSpec = currentClockFontSpec,
                        style = selectedClockStyle,
                        scale = if (selectedClockStyle == ClockStyle.STACKED) 0.40f else 0.56f,
                        clockFontPreset = homePrefs.clockFontPreset,
                        clockFontWeight = homePrefs.clockFontWeight,
                        clockFontCustomName = homePrefs.clockFontCustomName,
                        appFontPreset = homePrefs.appFontPreset,
                        appFontVersion = appFontVersion,
                    )
                    if (SystemInfoMetric.BATTERY in homePrefs.standbySystemMetrics) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sys_battery_charging),
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "82%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.secondary,
                            )
                        }
                    }
                }

                if (homePrefs.standbyShowTimeline) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .width(1.dp)
                            .fillMaxHeight(0.76f)
                            .background(palette.divider),
                    )
                    Column(
                        modifier = Modifier.weight(0.48f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.standby_timeline_today).uppercase(rememberAppLocale()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.secondary,
                            maxLines = 1,
                        )
                        StandbyPreviewTimelineRow(
                            time = if (use24h) "09:30" else "9:30",
                            widthFraction = 0.85f,
                            highlighted = true,
                            palette = palette,
                        )
                        StandbyPreviewTimelineRow(
                            time = if (use24h) "14:00" else "2:00",
                            widthFraction = 0.65f,
                            highlighted = false,
                            palette = palette,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Bottom,
            ) {
                (homePrefs.standbySystemMetrics - SystemInfoMetric.BATTERY).forEach { metric ->
                    Icon(
                        painter = painterResource(systemInfoMetricIconRes(metric)),
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StandbyPreviewTimelineRow(
    time: String,
    widthFraction: Float,
    highlighted: Boolean,
    palette: StandbyPalette,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                fontSize = 10.sp,
            ),
            color = if (highlighted) palette.primary else palette.secondary,
            modifier = Modifier.width(34.dp),
        )
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (highlighted) palette.accent else palette.muted),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .height(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.cardBg)
                .border(
                    width = 1.dp,
                    color = if (highlighted) palette.cardHighlightBorder else palette.cardBorder,
                    shape = RoundedCornerShape(6.dp),
                ),
        )
    }
}
