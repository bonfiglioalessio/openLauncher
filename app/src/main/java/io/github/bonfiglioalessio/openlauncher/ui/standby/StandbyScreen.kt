package io.github.bonfiglioalessio.openlauncher.ui.standby

import android.app.AlarmManager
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
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalLayoutDirection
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
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyTimelineDay
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyTimelineState
import io.github.bonfiglioalessio.openlauncher.data.standby.buildStandbyTasks
import io.github.bonfiglioalessio.openlauncher.data.standby.buildStandbyTimelineState
import io.github.bonfiglioalessio.openlauncher.data.standby.computeStandbyBurnInOffset
import io.github.bonfiglioalessio.openlauncher.data.standby.firstStandbyEventIndex
import io.github.bonfiglioalessio.openlauncher.data.standby.isStandbyNightActive
import io.github.bonfiglioalessio.openlauncher.data.standby.splitStandbyRows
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
import io.github.bonfiglioalessio.openlauncher.ui.components.overlayBottomFade
import io.github.bonfiglioalessio.openlauncher.ui.components.overlayTopFade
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
import io.github.bonfiglioalessio.openlauncher.util.formatNextAlarmTime
import io.github.bonfiglioalessio.openlauncher.util.readNextAlarmTriggerTimeMs
import io.github.bonfiglioalessio.openlauncher.util.resolveNextAlarmWithinWindow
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

/** Date and battery size over `titleMedium`: they must stay readable from across the nightstand. */
private const val STATUS_SCALE = 1.375f
private const val STATUS_SCALE_LARGE = 1.75f

// Timeline and to-do sizes, chosen to be read from a nightstand.
private val RowTitleSize = 20.sp
private val RowTitleLineHeight = 26.sp
private val RowMetaSize = 15.sp
private val RowMetaLineHeight = 20.sp
private val RowPadding = 3.dp
private val RowMarkerSize = 22.dp
private val SectionTitleLineHeight = 20.sp
private val SectionTitleGap = 6.dp
private val SectionSpacing = 16.dp
private val NowDividerHeight = 36.dp

private const val SCROLL_RESET_MS = 15_000L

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
    var nextAlarmTriggerMs by remember {
        mutableStateOf(if (homePrefs.standbyShowNextAlarm) readNextAlarmTriggerTimeMs(context) else null)
    }
    val currentShowNextAlarm by rememberUpdatedState(homePrefs.standbyShowNextAlarm)
    val metrics = homePrefs.standbySystemMetrics

    LaunchedEffect(homePrefs.standbyShowNextAlarm) {
        nextAlarmTriggerMs = if (homePrefs.standbyShowNextAlarm) readNextAlarmTriggerTimeMs(context) else null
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
                        systemSnapshot = refreshDynamicSystemMetrics(systemSnapshot, context)
                        if (currentShowNextAlarm) {
                            nextAlarmTriggerMs = readNextAlarmTriggerTimeMs(context)
                        }
                    }
                    Intent.ACTION_TIME_TICK -> {
                        currentTimeMs = System.currentTimeMillis()
                        systemSnapshot = refreshDynamicSystemMetrics(systemSnapshot, context)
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
            if (currentShowNextAlarm) {
                nextAlarmTriggerMs = readNextAlarmTriggerTimeMs(context)
            }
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
    val nextAlarmText = remember(
        homePrefs.standbyShowNextAlarm,
        nextAlarmTriggerMs,
        minuteEpoch,
        use24h,
        locale,
    ) {
        if (!homePrefs.standbyShowNextAlarm) {
            null
        } else {
            resolveNextAlarmWithinWindow(nextAlarmTriggerMs, currentTimeMs)?.let { triggerMs ->
                formatNextAlarmTime(triggerMs, use24h = use24h, locale = locale)
            }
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
                    events = calendarEvents,
                    hiddenCalendarIds = homePrefs.hiddenCalendarIds,
                    nowMillis = currentTimeMs,
                ),
                tasks = buildStandbyTasks(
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

    val clock: @Composable (Boolean, Float, Float) -> Unit = { centered, clockScale, statusScale ->
        StandbyClockBlock(
            homePrefs = homePrefs,
            currentTimeMs = currentTimeMs,
            use24h = use24h,
            clockScale = clockScale,
            statusScale = statusScale,
            systemSnapshot = systemSnapshot,
            showBattery = SystemInfoMetric.BATTERY in metrics,
            nextAlarmText = nextAlarmText,
            locale = locale,
            palette = palette,
            centered = centered,
        )
    }
    // In landscape the camera cutout insets one side only: mirror it so the layout stays centered.
    val layoutDirection = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout
    val cutoutSidePadding = with(density) {
        maxOf(cutout.getLeft(this, layoutDirection), cutout.getRight(this, layoutDirection)).toDp()
    }
    val weatherCard: @Composable (Modifier) -> Unit = { cardModifier ->
        if (activeWeather != null) {
            StandbyWeatherCard(
                activeWeather = activeWeather,
                tempUnit = homePrefs.resolvedWeatherTempUnit,
                currentTimeMs = currentTimeMs,
                use24h = use24h,
                locale = locale,
                palette = palette,
                modifier = cardModifier,
            )
        }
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
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Vertical))
                    .padding(horizontal = cutoutSidePadding)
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
                        // Locking keeps the two panes, so the clock does not jump when the phone unlocks.
                        targetState = homePrefs.standbyShowTimeline,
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
                            if (timelineHiddenByLock) {
                                StandbyLockedPane(palette, centerVertically = isLandscape, modifier = paneModifier)
                            } else {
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
                                    clock(false, clockScale, STATUS_SCALE)
                                    weatherCard(Modifier.padding(top = 18.dp))
                                    mediaPlayer(Modifier.padding(top = if (activeWeather != null) 10.dp else 18.dp))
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
                                clock(false, clockScale, STATUS_SCALE)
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
                                weatherCard(Modifier.padding(top = 14.dp))
                                mediaPlayer(Modifier.padding(top = if (activeWeather != null) 10.dp else 14.dp))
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
                                    clock(true, clockScale, if (isLandscape) STATUS_SCALE_LARGE else STATUS_SCALE)
                                }
                                weatherCard(Modifier.widthIn(max = 460.dp))
                                mediaPlayer(
                                    Modifier
                                        .widthIn(max = 460.dp)
                                        .padding(top = if (activeWeather != null) 10.dp else 0.dp),
                                )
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
    val tasks: List<TodoTask>,
) {
    companion object {
        val Empty = StandbyAgenda(
            timeline = StandbyTimelineState(StandbyTimelineDay.TODAY, emptyList()),
            tasks = emptyList(),
        )
    }
}

@Composable
private fun StandbyLockedPane(
    palette: StandbyPalette,
    centerVertically: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = if (centerVertically) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier
                .padding(top = 3.dp)
                .size(20.dp),
        )
        Text(
            text = stringResource(R.string.standby_timeline_hidden_locked),
            style = standbyRowTitleStyle(),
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
    statusScale: Float,
    systemSnapshot: SystemInfoSnapshot,
    showBattery: Boolean,
    nextAlarmText: String?,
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
    val baseStyle = MaterialTheme.typography.titleMedium
    val dateStyle = baseStyle.copy(
        fontSize = baseStyle.fontSize * statusScale,
        lineHeight = baseStyle.lineHeight * statusScale,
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
        if (homePrefs.standbyShowDate || showBattery || nextAlarmText != null) {
            FlowRow(
                modifier = Modifier.padding(top = 10.dp * statusScale),
                horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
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
                if (showBattery) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (homePrefs.standbyShowDate) StandbyDot(palette, statusScale)
                        StandbyBattery(systemSnapshot, homePrefs, locale, dateStyle, statusScale, palette)
                    }
                }
                if (nextAlarmText != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (homePrefs.standbyShowDate || showBattery) StandbyDot(palette, statusScale)
                        StandbyNextAlarm(nextAlarmText, dateStyle, palette)
                    }
                }
            }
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
private fun StandbyDot(palette: StandbyPalette, statusScale: Float) {
    Box(
        modifier = Modifier
            .padding(horizontal = 6.dp * statusScale)
            .size(2.5.dp * statusScale)
            .clip(CircleShape)
            .background(palette.muted),
    )
}

@Composable
private fun StandbyNextAlarm(
    timeText: String,
    style: TextStyle,
    palette: StandbyPalette,
) {
    val iconSize = with(LocalDensity.current) { (style.fontSize * 0.88f).toDp() }
    val description = stringResource(R.string.next_alarm_cd, timeText)
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_alarm),
            contentDescription = null,
            tint = palette.secondary,
            modifier = Modifier.size(iconSize),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = timeText, style = style, color = palette.secondary, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun StandbyBattery(
    snapshot: SystemInfoSnapshot,
    homePrefs: HomePrefs,
    locale: Locale,
    style: TextStyle,
    statusScale: Float,
    palette: StandbyPalette,
) {
    val iconSize = with(LocalDensity.current) { style.fontSize.toDp() }
    val value = formatHeaderMetricText(
        SystemInfoMetric.BATTERY,
        snapshot,
        homePrefs.resolvedWeatherTempUnit,
        locale,
    ) ?: "--"
    val description = stringResource(
        R.string.system_info_header_cd,
        stringResource(SystemInfoMetric.BATTERY.labelRes),
        listOfNotNull(value, batteryStatusText(snapshot)).joinToString(", "),
    )
    // The bolt already says "charging", so the time left needs no words.
    val chargeTimeLeft = snapshot.chargeTimeRemainingMs
        ?.takeIf { snapshot.isCharging && !snapshot.isBatteryFull && it > 0L }
        ?.let { formatDurationReadable(it) }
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
            modifier = Modifier.size(iconSize),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = value, style = style, color = palette.secondary, maxLines = 1, softWrap = false)
        if (chargeTimeLeft != null) {
            StandbyDot(palette, statusScale)
            Text(text = chargeTimeLeft, style = style, color = palette.secondary, maxLines = 1, softWrap = false)
        }
    }
}

/** Everything but the battery, on one quiet line at the bottom: `RAM 50% · 4.7 GB free · …`. */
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
        systemMetricCopy(metric, formatHeaderMetricText(metric, snapshot, tempUnit, locale))
    }
    FlowRow(
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        parts.forEach { part ->
            Text(
                text = part,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = palette.secondary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun StandbyWeatherCard(
    activeWeather: WeatherSnapshot,
    tempUnit: WeatherTempUnit,
    currentTimeMs: Long,
    use24h: Boolean,
    locale: Locale,
    palette: StandbyPalette,
    modifier: Modifier = Modifier,
) {
    val conditionKind = resolveWeatherConditionKind(
        code = activeWeather.conditionCode,
        nowSec = currentTimeMs / 1000L,
        sunRiseSec = activeWeather.sunRiseSec,
        sunSetSec = activeWeather.sunSetSec,
    )
    val tempText = formatWeatherTemperature(
        tempKelvin = activeWeather.tempKelvin,
        unit = tempUnit,
        locale = locale,
        includeUnitSymbol = false,
    )
    val tempFull = formatWeatherTemperature(
        tempKelvin = activeWeather.tempKelvin,
        unit = tempUnit,
        locale = locale,
        includeUnitSymbol = true,
    )
    val rangeText = if (activeWeather.minTempKelvin != null && activeWeather.maxTempKelvin != null) {
        val minText = formatWeatherTemperature(activeWeather.minTempKelvin, tempUnit, locale)
        val maxText = formatWeatherTemperature(activeWeather.maxTempKelvin, tempUnit, locale)
        "↓$minText ↑$maxText"
    } else {
        null
    }
    val primaryLine = activeWeather.conditionLabel.ifBlank { activeWeather.location }
    val secondaryLine = buildList {
        if (activeWeather.conditionLabel.isNotBlank() && activeWeather.location.isNotBlank()) {
            add(activeWeather.location)
        }
        if (rangeText != null) {
            add(rangeText)
        } else if (activeWeather.humidityPercent != null) {
            add(stringResource(R.string.weather_humidity, activeWeather.humidityPercent))
        }
    }.joinToString(" · ")
    val extraLine = buildList {
        if (activeWeather.feelsLikeKelvin != null) {
            add(
                stringResource(
                    R.string.weather_feels_like,
                    formatWeatherTemperature(activeWeather.feelsLikeKelvin, tempUnit, locale),
                ),
            )
        }
        if (rangeText != null && activeWeather.humidityPercent != null) {
            add(stringResource(R.string.weather_humidity, activeWeather.humidityPercent))
        }
        if (
            activeWeather.sunRiseSec != null &&
            activeWeather.sunSetSec != null &&
            activeWeather.sunRiseSec in 1 until activeWeather.sunSetSec
        ) {
            val rise = ScheduleTime.formatTimeOnly(activeWeather.sunRiseSec * 1000L, use24h, locale)
            val set = ScheduleTime.formatTimeOnly(activeWeather.sunSetSec * 1000L, use24h, locale)
            add("↑ $rise  ↓ $set")
        }
    }.joinToString(" · ").takeIf { it.isNotEmpty() }

    val weatherA11y = buildList {
        add(tempFull)
        if (activeWeather.conditionLabel.isNotBlank()) add(activeWeather.conditionLabel)
        if (activeWeather.location.isNotBlank()) add(activeWeather.location)
        if (rangeText != null) add(rangeText)
    }.joinToString(", ")

    var showExtra by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(22.dp)
    val tileShape = RoundedCornerShape(12.dp)
    val tileBg = if (palette.isNight) palette.cardBg else Color(0xCC1C1C20)
    Surface(
        shape = cardShape,
        color = palette.cardBg,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = weatherA11y
            }
            .clip(cardShape)
            .then(
                if (extraLine != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = palette.primary),
                        onClick = { showExtra = !showExtra },
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Column(modifier = Modifier.padding(all = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(tileShape)
                        .background(tileBg)
                        .border(0.75.dp, palette.cardBorder, tileShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(weatherConditionIconRes(conditionKind)),
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = primaryLine.ifBlank { tempFull },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (secondaryLine.isNotBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = secondaryLine,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (primaryLine.isNotBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tempText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            AnimatedVisibility(visible = showExtra && extraLine != null) {
                Column(modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 2.dp)) {
                    HorizontalDivider(color = palette.divider)
                    Text(
                        text = extraLine.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.secondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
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
    // There is room for the whole word instead of the short badge ("Tmrw").
    val labels = rememberScheduleLabels().copy(
        badgeTomorrow = stringResource(R.string.todo_schedule_tomorrow),
    )
    val timeline = agenda.timeline
    val isToday = timeline.day == StandbyTimelineDay.TODAY
    val nowText = ScheduleTime.formatTimeOnly(nowMillis, use24h, locale)
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        // Nobody scrolls from a distance, so at rest both lists get some rows and the titles count the
        // others. Dragging the pane opens the full lists for a while.
        val titleLine = with(density) { RowTitleLineHeight.toDp() }
        val rowHeight = titleLine + with(density) { RowMetaLineHeight.toDp() } + RowPadding * 2
        val sectionHeight = with(density) { SectionTitleLineHeight.toDp() } + SectionTitleGap
        val events = timeline.events
        val tasks = agenda.tasks
        val nowHeight = if (isToday) NowDividerHeight else 0.dp
        val rowsHeight = maxHeight - sectionHeight - nowHeight -
            (if (tasks.isNotEmpty()) sectionHeight + SectionSpacing else 0.dp) -
            (if (events.isEmpty()) rowHeight else 0.dp)
        val split = splitStandbyRows(
            eventCount = events.size,
            taskCount = tasks.size,
            capacity = (rowsHeight / rowHeight).toInt(),
        )
        // Long titles wrap only when every row fits anyway.
        val titleLines = if ((rowHeight + titleLine) * (events.size + tasks.size) <= rowsHeight) 2 else 1
        // Upcoming events sit below the NOW line; all-day and ongoing ones above it.
        val nowIndex = events.indexOfFirst { !it.allDay && it.startMillis > nowMillis }
            .let { if (it == -1) events.size else it }

        val listState = rememberLazyListState()
        var expanded by remember { mutableStateOf(false) }
        val isDragged by listState.interactionSource.collectIsDraggedAsState()
        LaunchedEffect(isDragged) {
            if (isDragged) {
                expanded = true
            } else if (expanded) {
                delay(SCROLL_RESET_MS)
                listState.animateScrollToItem(0)
                expanded = false
            }
        }
        val firstEvent = if (expanded) 0 else firstStandbyEventIndex(events, split.events, nowMillis)
        val shownEvents = if (expanded) events else events.drop(firstEvent).take(split.events)
        val shownTasks = if (expanded) tasks else tasks.take(split.tasks)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .overlayTopFade(listState)
                .overlayBottomFade(listState),
            // Short lists stay together beside the clock instead of leaving a hole under the title.
            verticalArrangement = if (centerVertically) Arrangement.Center else Arrangement.Top,
        ) {
            item(key = "timeline_title") {
                StandbySectionTitle(
                    text = stringResource(
                        if (isToday) R.string.standby_timeline_today else R.string.standby_timeline_tomorrow,
                    ).uppercase(locale),
                    hiddenCount = events.size - shownEvents.size,
                    palette = palette,
                )
            }
            itemsIndexed(
                items = shownEvents,
                key = { _, event -> "ev_${event.instanceId}_${event.startMillis}" },
            ) { shownIndex, event ->
                val index = firstEvent + shownIndex
                Column(modifier = Modifier.animateItem()) {
                    if (isToday && index == nowIndex) StandbyNowDivider(nowText, palette)
                    StandbyEventLine(
                        event = event,
                        showCountdown = isToday,
                        nowMillis = nowMillis,
                        use24h = use24h,
                        labels = labels,
                        locale = locale,
                        titleLines = titleLines,
                        palette = palette,
                    )
                }
            }
            if (isToday && nowIndex == events.size) {
                item(key = "now_line") { StandbyNowDivider(nowText, palette) }
            }
            if (events.isEmpty()) {
                item(key = "timeline_empty") {
                    Text(
                        text = stringResource(R.string.standby_timeline_empty),
                        style = standbyRowTitleStyle(),
                        color = palette.muted,
                    )
                }
            }

            if (tasks.isNotEmpty()) {
                item(key = "todo_title") {
                    StandbySectionTitle(
                        text = stringResource(R.string.glance_todo_title),
                        hiddenCount = tasks.size - shownTasks.size,
                        palette = palette,
                        modifier = Modifier
                            .animateItem()
                            .padding(top = SectionSpacing),
                    )
                }
                items(items = shownTasks, key = { "task_${it.id}" }) { task ->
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
                        titleLines = titleLines,
                        palette = palette,
                        onToggle = { onToggleTask(task) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StandbySectionTitle(
    text: String,
    hiddenCount: Int,
    palette: StandbyPalette,
    modifier: Modifier = Modifier,
) {
    Text(
        text = if (hiddenCount > 0) "$text  +$hiddenCount" else text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 15.sp,
            lineHeight = SectionTitleLineHeight,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = palette.secondary,
        maxLines = 1,
        modifier = modifier
            .padding(bottom = SectionTitleGap)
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
            .heightIn(min = NowDividerHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${stringResource(R.string.timeline_now_line)} $timeText",
            style = MaterialTheme.typography.labelMedium.copy(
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

@Composable
private fun StandbyEventLine(
    event: CalendarEvent,
    showCountdown: Boolean,
    nowMillis: Long,
    use24h: Boolean,
    labels: ScheduleLabels,
    locale: Locale,
    titleLines: Int,
    palette: StandbyPalette,
    modifier: Modifier = Modifier,
) {
    val start = ScheduleTime.formatTimeOnly(event.startMillis, use24h, locale)
    val time = when {
        event.allDay -> stringResource(R.string.glance_all_day)
        event.endMillis <= event.startMillis -> start
        else -> "$start - ${ScheduleTime.formatTimeOnly(event.endMillis, use24h, locale)}"
    }
    val countdown = if (showCountdown && !event.allDay && event.startMillis > nowMillis) {
        ScheduleTime.formatCountdown(event.startMillis, labels, nowMillis, locale)
    } else {
        null
    }
    StandbyLine(
        title = event.title,
        meta = listOfNotNull(time, countdown).joinToString(" · "),
        done = false,
        titleLines = titleLines,
        palette = palette,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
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

/** Tapping anywhere on the line completes the to-do, or restores it while it is still listed. */
@Composable
private fun StandbyTaskLine(
    task: TodoTask,
    meta: String?,
    titleLines: Int,
    palette: StandbyPalette,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StandbyLine(
        title = task.text,
        meta = meta,
        done = task.isDone,
        titleLines = titleLines,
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
            modifier = Modifier.size(RowMarkerSize),
        )
    }
}

@Composable
private fun standbyRowTitleStyle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
    fontSize = RowTitleSize,
    lineHeight = RowTitleLineHeight,
)

/** One row shape for events and to-dos: marker, title, and when it is due underneath. */
@Composable
private fun StandbyLine(
    title: String,
    meta: String?,
    done: Boolean,
    titleLines: Int,
    palette: StandbyPalette,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .padding(vertical = RowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(RowMarkerSize), contentAlignment = Alignment.Center) { leading() }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = standbyRowTitleStyle().copy(
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (done) palette.muted else palette.primary.copy(alpha = 0.92f),
                maxLines = titleLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = RowMetaSize,
                        lineHeight = RowMetaLineHeight,
                        fontFeatureSettings = "tnum",
                    ),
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
                    val showBatteryPreview = SystemInfoMetric.BATTERY in homePrefs.standbySystemMetrics
                    val showAlarmPreview = homePrefs.standbyShowNextAlarm
                    if (showBatteryPreview || showAlarmPreview) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (showBatteryPreview) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                            if (showAlarmPreview) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_alarm),
                                        contentDescription = null,
                                        tint = palette.secondary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = if (use24h) "07:30" else "7:30 AM",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = palette.secondary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    if (homePrefs.showWeather) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardBg,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (palette.isNight) palette.cardBg else Color(0xCC1C1C20))
                                        .border(0.75.dp, palette.cardBorder, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_weather_partly_cloudy_day),
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(10.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(palette.muted),
                                )
                                Text(
                                    text = "18°",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(end = 2.dp),
                                )
                            }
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StandbyPreviewSection(
                            title = stringResource(R.string.standby_timeline_today).uppercase(rememberAppLocale()),
                            titleFraction = 0.85f,
                            palette = palette,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                        }
                        StandbyPreviewSection(
                            title = stringResource(R.string.glance_todo_title),
                            titleFraction = 0.65f,
                            palette = palette,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_checkbox_unchecked),
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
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

/** A list title and one sketched row: marker, title bar, and a shorter time bar underneath. */
@Composable
private fun StandbyPreviewSection(
    title: String,
    titleFraction: Float,
    palette: StandbyPalette,
    marker: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = palette.secondary,
            maxLines = 1,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(12.dp), contentAlignment = Alignment.Center) { marker() }
            Spacer(modifier = Modifier.width(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(titleFraction)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.7f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(titleFraction * 0.55f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.muted),
                )
            }
        }
    }
}
