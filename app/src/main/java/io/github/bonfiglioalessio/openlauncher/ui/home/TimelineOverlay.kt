package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalUse24hClock
import android.Manifest
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.TimelineDayItem
import io.github.bonfiglioalessio.openlauncher.data.calendar.buildDayTimelineItems
import io.github.bonfiglioalessio.openlauncher.data.calendar.computeMarkedDaysInMonth
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberScheduleLabels
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

private val TimelineCardBg: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.card
private val TimelineCardBorder = Color.White.copy(alpha = 0.14f)
private val TimelineSpineColor = Color.White.copy(alpha = 0.16f)
private const val DAY_MS = 86_400_000L

@Composable
fun TimelineOverlay(
    todoTasks: List<TodoTask>,
    calendarEvents: List<CalendarEvent>,
    hasCalendarPermission: Boolean,
    nowMillis: Long,
    onCalendarPermissionGranted: () -> Unit,
    onEnsureWindow: (startMillis: Long, endMillis: Long) -> Unit,
    onAddTask: (selectedDayStartMillis: Long) -> Unit,
    onToggleTask: (TodoTask) -> Unit,
    onEditTask: (TodoTask) -> Unit,
    onOpenCalendarEvent: (CalendarEvent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    shownCalendarCount: Int = 0,
    totalCalendarCount: Int = 0,
    onOpenCalendarPicker: () -> Unit = {},
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val use24h = LocalUse24hClock.current ?: remember(context) { DateFormat.is24HourFormat(context) }
    val locale = rememberAppLocale()
    val todayStartMillis = remember(nowMillis) { ScheduleTime.startOfDayMillis(nowMillis) }

    var isMonthMode by remember { mutableStateOf(true) }
    var calendarBannerDismissed by remember { mutableStateOf(false) }
    var selectedDayStartMillis by remember { mutableLongStateOf(todayStartMillis) }
    val initCal = remember(todayStartMillis) {
        Calendar.getInstance().apply { timeInMillis = todayStartMillis }
    }
    var displayedYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onCalendarPermissionGranted()
    }

    LaunchedEffect(displayedYear, displayedMonth) {
        val monthCal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = monthCal.timeInMillis - 7 * DAY_MS
        monthCal.add(Calendar.MONTH, 1)
        val end = monthCal.timeInMillis + 7 * DAY_MS
        onEnsureWindow(start, end)
    }

    val shiftPeriod: (Int) -> Unit = { delta ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (isMonthMode) {
            val cal = Calendar.getInstance().apply {
                clear()
                set(displayedYear, displayedMonth, 1)
                add(Calendar.MONTH, delta)
            }
            displayedYear = cal.get(Calendar.YEAR)
            displayedMonth = cal.get(Calendar.MONTH)
            val todayCal = Calendar.getInstance().apply { timeInMillis = todayStartMillis }
            selectedDayStartMillis = if (
                displayedYear == todayCal.get(Calendar.YEAR) &&
                displayedMonth == todayCal.get(Calendar.MONTH)
            ) {
                todayStartMillis
            } else {
                cal.timeInMillis
            }
        } else {
            val cal = Calendar.getInstance().apply {
                timeInMillis = selectedDayStartMillis
                add(Calendar.DAY_OF_YEAR, delta * 7)
            }
            selectedDayStartMillis = cal.timeInMillis
            displayedYear = cal.get(Calendar.YEAR)
            displayedMonth = cal.get(Calendar.MONTH)
        }
    }

    val markedDays = remember(todoTasks, calendarEvents, displayedYear, displayedMonth) {
        computeMarkedDaysInMonth(todoTasks, calendarEvents, displayedYear, displayedMonth)
    }

    val dayItems = remember(todoTasks, calendarEvents, selectedDayStartMillis) {
        buildDayTimelineItems(todoTasks, calendarEvents, selectedDayStartMillis)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                    tint = HomeTextColor,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.timeline_title),
                    style = MaterialTheme.typography.titleLarge.copy(shadow = WallpaperTextShadow),
                    color = HomeTextColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TimelineCardBg)
                    .border(1.dp, TimelineCardBorder, RoundedCornerShape(18.dp))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModePillButton(
                    label = stringResource(R.string.timeline_week_short),
                    selected = !isMonthMode,
                    onClick = { isMonthMode = false },
                )
                ModePillButton(
                    label = stringResource(R.string.timeline_month_short),
                    selected = isMonthMode,
                    onClick = { isMonthMode = true },
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(TimelineCardBg)
                    .border(1.dp, TimelineCardBorder, CircleShape)
                    .clickable { onAddTask(selectedDayStartMillis) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.glance_add_todo_cd),
                    tint = HomeTextColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Calendar Card (Month / Week)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(TimelineCardBg)
                .border(1.dp, TimelineCardBorder, RoundedCornerShape(18.dp))
                .pointerInput(isMonthMode, displayedYear, displayedMonth, selectedDayStartMillis) {
                    var totalDx = 0f
                    var switched = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            switched = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (switched) return@detectHorizontalDragGestures
                            totalDx += dragAmount
                            if (kotlin.math.abs(totalDx) > 90f) {
                                switched = true
                                change.consume()
                                shiftPeriod(if (totalDx < 0f) 1 else -1)
                            }
                        },
                    )
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val monthCal = remember(displayedYear, displayedMonth) {
                Calendar.getInstance().apply {
                    clear()
                    set(displayedYear, displayedMonth, 1)
                }
            }
            val monthLabel = remember(displayedYear, displayedMonth, locale) {
                SimpleDateFormat("MMMM yyyy", locale)
                    .format(Date(monthCal.timeInMillis))
                    .uppercase(locale)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.timeline_prev_period_cd),
                    tint = HomeTextColorDim,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { shiftPeriod(-1) }
                        .padding(4.dp),
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum",
                            letterSpacing = 1.4.sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = HomeTextColor,
                    )
                    if (!ScheduleTime.isSameDay(selectedDayStartMillis, todayStartMillis)) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.timeline_today),
                            style = MaterialTheme.typography.labelSmall,
                            color = HomeTextColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    selectedDayStartMillis = todayStartMillis
                                    displayedYear = initCal.get(Calendar.YEAR)
                                    displayedMonth = initCal.get(Calendar.MONTH)
                                }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.timeline_next_period_cd),
                    tint = HomeTextColorDim,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { shiftPeriod(1) }
                        .padding(4.dp),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val weekdayHeaders = remember(locale) { mondayFirstWeekdayHeaders(locale) }
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayHeaders.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = HomeTextColorDim.copy(alpha = 0.62f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isMonthMode) {
                MonthGrid(
                    year = displayedYear,
                    monthZeroBased = displayedMonth,
                    todayStartMillis = todayStartMillis,
                    selectedDayStartMillis = selectedDayStartMillis,
                    markedDays = markedDays,
                    onSelectDay = { dayStart -> selectedDayStartMillis = dayStart },
                )
            } else {
                WeekStrip(
                    selectedDayStartMillis = selectedDayStartMillis,
                    todayStartMillis = todayStartMillis,
                    todoTasks = todoTasks,
                    calendarEvents = calendarEvents,
                    onSelectDay = { dayStart ->
                        selectedDayStartMillis = dayStart
                        val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
                        displayedYear = cal.get(Calendar.YEAR)
                        displayedMonth = cal.get(Calendar.MONTH)
                    },
                )
            }
        }

        // Subtle single-line optional Calendar prompt below the calendar card
        if (!hasCalendarPermission && !calendarBannerDismissed) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TimelineCardBg)
                    .border(1.dp, TimelineCardBorder, RoundedCornerShape(14.dp))
                    .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = HomeTextColorDim,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.timeline_calendar_banner_short),
                    style = MaterialTheme.typography.bodySmall,
                    color = HomeTextColorDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.timeline_calendar_grant),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeTextColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .clickable { calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { calendarBannerDismissed = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = HomeTextColorDim.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val isViewingToday = ScheduleTime.isSameDay(selectedDayStartMillis, todayStartMillis)
        val todayLabel = stringResource(R.string.timeline_today)
        val selectedDayHeader = remember(selectedDayStartMillis, isViewingToday, locale, todayLabel) {
            val base = SimpleDateFormat("EEEE, MMM d", locale)
                .format(Date(selectedDayStartMillis))
                .uppercase(locale)
            if (isViewingToday) {
                "${todayLabel.uppercase(locale)}  ·  $base"
            } else {
                base
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedDayHeader,
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.2.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = HomeTextColorDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hasCalendarPermission) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TimelineCardBg)
                        .border(1.dp, TimelineCardBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCalendarPicker)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar),
                        contentDescription = stringResource(R.string.settings_calendars_title),
                        tint = HomeTextColorDim,
                        modifier = Modifier.size(13.dp),
                    )
                    if (totalCalendarCount > 0 && shownCalendarCount < totalCalendarCount) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$shownCalendarCount/$totalCalendarCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = HomeTextColorDim,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val nowInsertIndex = remember(dayItems, isViewingToday, nowMillis) {
            if (!isViewingToday) -1
            else {
                val firstAfter = dayItems.indexOfFirst { !it.allDay && it.sortMillis > nowMillis }
                if (firstAfter == -1) dayItems.size else firstAfter
            }
        }

        val firstUpcomingIndex = remember(dayItems, isViewingToday, nowMillis) {
            if (!isViewingToday) -1
            else dayItems.indexOfFirst { item ->
                when (item) {
                    is TimelineDayItem.Event -> !item.event.allDay && item.event.endMillis >= nowMillis
                    is TimelineDayItem.Task -> !item.task.isDone && !item.task.allDay &&
                        (item.task.scheduledAt ?: 0L) >= nowMillis - 15 * 60_000L
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (dayItems.isEmpty()) {
                if (isViewingToday) {
                    item(key = "now_divider_empty") {
                        NowTimelineDivider(timeText = ScheduleTime.formatTimeOnly(nowMillis, use24h, locale))
                    }
                }
                item(key = "empty_day") {
                    Text(
                        text = stringResource(R.string.timeline_empty_day),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HomeTextColorDim,
                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 2.dp),
                    )
                }
            } else {
                dayItems.forEachIndexed { index, item ->
                    if (isViewingToday && index == nowInsertIndex) {
                        item(key = "now_divider") {
                            NowTimelineDivider(timeText = ScheduleTime.formatTimeOnly(nowMillis, use24h, locale))
                        }
                    }

                    val showTopLine = index > 0 && !(isViewingToday && index == nowInsertIndex)
                    val showBottomLine = index < dayItems.lastIndex && !(isViewingToday && index + 1 == nowInsertIndex)
                    val isNextUpcoming = index == firstUpcomingIndex

                    when (item) {
                        is TimelineDayItem.Event -> {
                            val isPast = isViewingToday && !item.event.allDay && item.event.endMillis < nowMillis
                            item(key = "ev_${item.event.instanceId}_${item.event.startMillis}") {
                                TimelineSpineRow(
                                    timeLabel = if (item.event.allDay) {
                                        stringResource(R.string.glance_all_day)
                                    } else {
                                        ScheduleTime.formatTimeOnly(item.event.startMillis, use24h, locale)
                                    },
                                    dotColor = item.event.displayColor?.let { Color(it) } ?: HomeTextColor,
                                    isHighlighted = isNextUpcoming,
                                    isDimmed = isPast,
                                    showTopLine = showTopLine,
                                    showBottomLine = showBottomLine,
                                ) {
                                    TimelineEventCard(
                                        event = item.event,
                                        use24h = use24h,
                                        isPast = isPast,
                                        isHighlighted = isNextUpcoming,
                                        isViewingToday = isViewingToday,
                                        nowMillis = nowMillis,
                                        locale = locale,
                                        onClick = { onOpenCalendarEvent(item.event) },
                                    )
                                }
                            }
                        }
                        is TimelineDayItem.Task -> {
                            val isPast = isViewingToday && !item.task.allDay &&
                                (item.task.scheduledAt ?: Long.MAX_VALUE) < nowMillis
                            val isDimmed = item.task.isDone || isPast
                            item(key = "task_${item.task.id}") {
                                TimelineSpineRow(
                                    timeLabel = when {
                                        item.task.scheduledAt == null -> ""
                                        item.task.allDay -> stringResource(R.string.glance_all_day)
                                        else -> ScheduleTime.formatTimeOnly(item.task.scheduledAt, use24h, locale)
                                    },
                                    dotColor = HomeTextColor,
                                    isHighlighted = isNextUpcoming,
                                    isDimmed = isDimmed,
                                    showTopLine = showTopLine,
                                    showBottomLine = showBottomLine,
                                ) {
                                    TimelineTaskCard(
                                        task = item.task,
                                        isDimmed = isDimmed,
                                        isHighlighted = isNextUpcoming,
                                        isViewingToday = isViewingToday,
                                        nowMillis = nowMillis,
                                        onToggle = { onToggleTask(item.task) },
                                        onEdit = { onEditTask(item.task) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (isViewingToday && nowInsertIndex == dayItems.size) {
                    item(key = "now_divider_end") {
                        NowTimelineDivider(timeText = ScheduleTime.formatTimeOnly(nowMillis, use24h, locale))
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(15.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) HomeTextColor else HomeTextColorDim,
        )
    }
}

@Composable
private fun MonthGrid(
    year: Int,
    monthZeroBased: Int,
    todayStartMillis: Long,
    selectedDayStartMillis: Long,
    markedDays: Set<Int>,
    onSelectDay: (Long) -> Unit,
) {
    val cal = remember(year, monthZeroBased) {
        Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDow = cal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (firstDow - Calendar.MONDAY + 7) % 7
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (rowStart in 0 until totalCells step 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (offset in 0 until 7) {
                    val cellIdx = rowStart + offset
                    val dayNum = cellIdx - leadingBlanks + 1
                    if (dayNum !in 1..daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(40.dp))
                    } else {
                        val dayMillis = remember(year, monthZeroBased, dayNum) {
                            Calendar.getInstance().apply {
                                clear()
                                set(year, monthZeroBased, dayNum, 0, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        }
                        DayCell(
                            dayNumber = dayNum,
                            isToday = ScheduleTime.isSameDay(dayMillis, todayStartMillis),
                            isSelected = ScheduleTime.isSameDay(dayMillis, selectedDayStartMillis),
                            hasDot = dayNum in markedDays,
                            onClick = { onSelectDay(dayMillis) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(
    selectedDayStartMillis: Long,
    todayStartMillis: Long,
    todoTasks: List<TodoTask>,
    calendarEvents: List<CalendarEvent>,
    onSelectDay: (Long) -> Unit,
) {
    val weekStartCal = remember(selectedDayStartMillis) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDayStartMillis
            val diff = (get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_YEAR, -diff)
        }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        for (i in 0 until 7) {
            val dayCal = remember(selectedDayStartMillis, i) {
                (weekStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            }
            val dayMillis = dayCal.timeInMillis
            val hasDot = remember(todoTasks, calendarEvents, dayMillis) {
                buildDayTimelineItems(todoTasks, calendarEvents, dayMillis).isNotEmpty()
            }
            DayCell(
                dayNumber = dayCal.get(Calendar.DAY_OF_MONTH),
                isToday = ScheduleTime.isSameDay(dayMillis, todayStartMillis),
                isSelected = ScheduleTime.isSameDay(dayMillis, selectedDayStartMillis),
                hasDot = hasDot,
                onClick = { onSelectDay(dayMillis) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DayCell(
    dayNumber: Int,
    isToday: Boolean,
    isSelected: Boolean,
    hasDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isSelected) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                .then(
                    when {
                        isSelected -> Modifier.border(1.2.dp, Color.White.copy(alpha = 0.78f), CircleShape)
                        isToday -> Modifier.border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected || isToday) HomeTextColor else HomeTextColor.copy(alpha = 0.88f),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(
                    when {
                        !hasDot -> Color.Transparent
                        isSelected -> Color.White.copy(alpha = 0.95f)
                        else -> Color.White.copy(alpha = 0.70f)
                    }
                ),
        )
    }
}

@Composable
private fun NowTimelineDivider(timeText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${stringResource(R.string.timeline_now_line)} $timeText",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                letterSpacing = 0.6.sp,
            ),
            fontWeight = FontWeight.SemiBold,
            color = HomeTextColor,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        HorizontalDivider(
            color = Color.White.copy(alpha = 0.30f),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TimelineSpineRow(
    timeLabel: String,
    dotColor: Color,
    isHighlighted: Boolean,
    isDimmed: Boolean,
    showTopLine: Boolean,
    showBottomLine: Boolean,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        // Left Time Column
        Box(
            modifier = Modifier
                .width(54.dp)
                .padding(top = 12.dp, end = 4.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    isDimmed -> HomeTextColorDim.copy(alpha = 0.45f)
                    isHighlighted -> HomeTextColor
                    else -> HomeTextColorDim
                },
                maxLines = 1,
            )
        }

        // Center Spine Column
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(if (showTopLine) TimelineSpineColor else Color.Transparent),
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDimmed -> dotColor.copy(alpha = 0.35f)
                                isHighlighted -> dotColor
                                else -> dotColor.copy(alpha = 0.72f)
                            }
                        ),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .weight(1f)
                        .background(if (showBottomLine) TimelineSpineColor else Color.Transparent),
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right Content Card
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun TimelineEventCard(
    event: CalendarEvent,
    use24h: Boolean,
    isPast: Boolean,
    isHighlighted: Boolean,
    isViewingToday: Boolean,
    nowMillis: Long,
    locale: Locale,
    onClick: () -> Unit,
) {
    val labels = rememberScheduleLabels()
    val shape = RoundedCornerShape(14.dp)
    val contentAlpha = if (isPast) 0.58f else 1f
    val borderColor = if (isHighlighted) Color.White.copy(alpha = 0.48f) else TimelineCardBorder
    val timeRange = if (event.allDay) {
        stringResource(R.string.glance_all_day)
    } else {
        "${ScheduleTime.formatTimeOnly(event.startMillis, use24h, locale)} – ${ScheduleTime.formatTimeOnly(event.endMillis, use24h, locale)}"
    }
    val countdown = if (isViewingToday && !event.allDay && event.startMillis >= nowMillis - 15 * 60_000L) {
        ScheduleTime.formatCountdown(event.startMillis, labels, nowMillis, locale)
    } else {
        null
    }
    val metaLine = listOfNotNull(
        countdown,
        if (event.allDay) null else timeRange,
        event.calendarName?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TimelineCardBg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodyMedium,
                color = HomeTextColor.copy(alpha = contentAlpha),
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaLine.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = HomeTextColorDim.copy(alpha = if (isPast) 0.50f else 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_open_in_new),
            contentDescription = null,
            tint = HomeTextColorDim.copy(alpha = contentAlpha),
            modifier = Modifier.size(15.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineTaskCard(
    task: TodoTask,
    isDimmed: Boolean,
    isHighlighted: Boolean,
    isViewingToday: Boolean,
    nowMillis: Long,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val labels = rememberScheduleLabels()
    val locale = rememberAppLocale()
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (isHighlighted && !task.isDone) Color.White.copy(alpha = 0.48f) else TimelineCardBorder
    val countdown = if (
        isViewingToday && !task.isDone && !task.allDay &&
        task.scheduledAt != null && task.scheduledAt >= nowMillis - 15 * 60_000L
    ) {
        ScheduleTime.formatCountdown(task.scheduledAt, labels, nowMillis, locale)
    } else {
        null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TimelineCardBg)
            .border(1.dp, borderColor, shape)
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(
                if (task.isDone) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_unchecked
            ),
            contentDescription = null,
            tint = if (isDimmed) HomeTextColorDim.copy(alpha = 0.50f) else HomeTextColor,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (isDimmed) HomeTextColorDim.copy(alpha = 0.58f) else HomeTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (countdown != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = HomeTextColorDim.copy(alpha = 0.72f),
                )
            }
        }
    }
}

private fun mondayFirstWeekdayHeaders(locale: Locale): List<String> {
    val fmt = SimpleDateFormat("EE", locale)
    val cal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    }
    return List(7) { idx ->
        val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }
        fmt.format(Date(c.timeInMillis)).take(2).uppercase(locale)
    }
}
