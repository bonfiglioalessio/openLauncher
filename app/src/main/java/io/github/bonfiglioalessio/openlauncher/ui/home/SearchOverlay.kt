package io.github.bonfiglioalessio.openlauncher.ui.home

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.components.AppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberScheduleLabels
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import io.github.bonfiglioalessio.openlauncher.util.SwipeDirection
import io.github.bonfiglioalessio.openlauncher.util.SwipeThresholdTracker
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import java.util.Calendar

private val QuickAddSurface = Color(0xFF1E1E22)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SearchOverlay(
    query: String,
    suggestions: List<SearchSuggestion>,
    filteredApps: List<AppInfo>,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    webSearchEngineLabel: String = WebSearchEngine.DUCKDUCKGO.label,
    onWebSearch: (String) -> Unit = {},
    onQuickAddTodo: (text: String, scheduledAt: Long?, allDay: Boolean) -> Unit = { _, _, _ -> },
    hiddenAppKeys: Set<String> = emptySet(),
) {
    val context = LocalContext.current
    val use24h = remember(context) { DateFormat.is24HourFormat(context) }
    val locale = LocalConfiguration.current.locales[0]
    val scheduleLabels = rememberScheduleLabels()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var quickAddDateStartMillis by remember { mutableStateOf<Long?>(null) }
    var quickAddAllDay by remember { mutableStateOf(true) }
    var quickAddHour by remember { mutableStateOf<Int?>(null) }
    var quickAddMinute by remember { mutableStateOf(0) }
    var showQuickAddDatePicker by remember { mutableStateOf(false) }
    var showQuickAddTimePicker by remember { mutableStateOf(false) }
    val todoPayload = remember(query) {
        val trimmedStart = query.trimStart()
        if (trimmedStart.startsWith("- ")) trimmedStart.drop(2).trim() else ""
    }
    fun quickAddScheduledAt(): Long? {
        val day = quickAddDateStartMillis ?: return null
        if (quickAddAllDay || quickAddHour == null) return day
        return Calendar.getInstance().apply {
            timeInMillis = day
            set(Calendar.HOUR_OF_DAY, quickAddHour!!)
            set(Calendar.MINUTE, quickAddMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val workLabel = stringResource(R.string.work_section_title)
    val workPausedLabel = stringResource(R.string.work_paused_label)
    val privateLabel = stringResource(R.string.private_section_title)
    val hiddenLabel = stringResource(R.string.hidden_app_label)
    val dismissThresholdPx = with(density) { 48.dp.toPx() }
    val listSwipeTracker = remember(dismissThresholdPx) { SwipeThresholdTracker(dismissThresholdPx) }
    val listNestedScroll = remember(listSwipeTracker) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (atTop && source == NestedScrollSource.UserInput && available.y > 0f) {
                    if (listSwipeTracker.onDelta(available.y) == SwipeDirection.DOWN) {
                        keyboardController?.hide()
                        onClose()
                        return available
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                listSwipeTracker.reset()
                return Velocity.Zero
            }
        }
    }

    BackHandler {
        keyboardController?.hide()
        onClose()
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    if (showQuickAddDatePicker) {
        val initialUtcMillis = ScheduleTime.localDayStartToUtcDateMillis(
            quickAddDateStartMillis ?: ScheduleTime.startOfDayMillis(System.currentTimeMillis())
        )
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showQuickAddDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = QuickAddSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            quickAddDateStartMillis = ScheduleTime.utcDateMillisToLocalDayStart(utcMillis)
                        }
                        showQuickAddDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = QuickAddSurface,
                    titleContentColor = Color.White,
                    headlineContentColor = Color.White,
                    weekdayContentColor = Color.White.copy(alpha = 0.65f),
                    subheadContentColor = Color.White.copy(alpha = 0.78f),
                    navigationContentColor = Color.White,
                    yearContentColor = Color.White,
                    currentYearContentColor = Color.White,
                    selectedYearContentColor = Color(0xFF141416),
                    selectedYearContainerColor = Color.White,
                    dayContentColor = Color.White,
                    selectedDayContentColor = Color(0xFF141416),
                    selectedDayContainerColor = Color.White,
                    todayContentColor = Color.White,
                    todayDateBorderColor = Color.White.copy(alpha = 0.55f),
                ),
            )
        }
    }

    if (showQuickAddTimePicker) {
        val fallbackHour = (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23)
        val timePickerState = rememberTimePickerState(
            initialHour = quickAddHour ?: fallbackHour,
            initialMinute = quickAddMinute,
            is24Hour = use24h,
        )
        AlertDialog(
            onDismissRequest = { showQuickAddTimePicker = false },
            containerColor = QuickAddSurface,
            titleContentColor = Color.White,
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Color.White.copy(alpha = 0.08f),
                        selectorColor = Color.White,
                        containerColor = QuickAddSurface,
                        periodSelectorBorderColor = Color.White.copy(alpha = 0.14f),
                        clockDialSelectedContentColor = Color(0xFF141416),
                        clockDialUnselectedContentColor = Color.White,
                        periodSelectorSelectedContainerColor = Color.White.copy(alpha = 0.18f),
                        periodSelectorUnselectedContainerColor = Color.White.copy(alpha = 0.08f),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        quickAddHour = timePickerState.hour
                        quickAddMinute = timePickerState.minute
                        quickAddAllDay = false
                        showQuickAddTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .pointerInput(dismissThresholdPx) {
                val tracker = SwipeThresholdTracker(dismissThresholdPx)
                detectVerticalDragGestures(
                    onDragStart = { tracker.reset() },
                    onDragEnd = { tracker.reset() },
                    onDragCancel = { tracker.reset() },
                    onVerticalDrag = { _, dragAmount ->
                        val atTop = listState.firstVisibleItemIndex == 0 &&
                            listState.firstVisibleItemScrollOffset == 0
                        if (atTop && tracker.onDelta(dragAmount) == SwipeDirection.DOWN) {
                            keyboardController?.hide()
                            onClose()
                        }
                    },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0x991C1C1E),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = HomeTextColorDim,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = HomeTextColorDim,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = HomeTextColor),
                            cursorBrush = SolidColor(HomeTextColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (todoPayload.isNotEmpty()) {
                                        keyboardController?.hide()
                                        onQuickAddTodo(
                                            todoPayload,
                                            quickAddScheduledAt(),
                                            quickAddScheduledAt() != null && quickAddAllDay,
                                        )
                                    } else {
                                        val trimmed = query.trim()
                                        val target = if (trimmed.isEmpty()) {
                                            suggestions.firstOrNull()?.app
                                        } else {
                                            filteredApps.firstOrNull()
                                        }
                                        if (target != null) {
                                            keyboardController?.hide()
                                            onAppClick(target)
                                        } else if (trimmed.isNotEmpty()) {
                                            keyboardController?.hide()
                                            onWebSearch(trimmed)
                                        }
                                    }
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = HomeTextColorDim,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onQueryChange("") },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(listNestedScroll),
            ) {
                if (query.isBlank()) {
                    if (suggestions.isEmpty()) {
                        item(key = "search_empty_hint") {
                            Text(
                                text = stringResource(R.string.search_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HomeTextColorDim,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                            )
                        }
                    } else {
                        items(
                            items = suggestions,
                            key = { it.app.appKey },
                        ) { suggestion ->
                            val baseSubtitle = stringResource(
                                if (suggestion.isLastResult) {
                                    R.string.last_search_result
                                } else {
                                    R.string.frequent_searches
                                }
                            )
                            val resolvedSubtitle = if (suggestion.app.isWorkProfile) {
                                val tag = if (suggestion.app.isProfilePaused) workPausedLabel else workLabel
                                "$baseSubtitle · $tag"
                            } else {
                                baseSubtitle
                            }
                            AppRow(
                                app = suggestion.app,
                                subtitle = resolvedSubtitle,
                                dimmed = suggestion.app.isProfilePaused,
                                onClick = {
                                    keyboardController?.hide()
                                    onAppClick(suggestion.app)
                                },
                                onLongClick = { onAppLongClick(suggestion.app) },
                                onSwipeAction = { onAppLongClick(suggestion.app) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                    }
                } else if (todoPayload.isNotEmpty()) {
                    item(key = "quick_add_todo_action") {
                        val scheduledAt = quickAddScheduledAt()
                        val sub = if (scheduledAt == null) {
                            stringResource(R.string.search_add_todo_no_time)
                        } else {
                            ScheduleTime.formatShortBadge(
                                timeMillis = scheduledAt,
                                allDay = quickAddAllDay,
                                use24h = use24h,
                                labels = scheduleLabels,
                                locale = locale,
                            )
                        }
                        val nowStart = System.currentTimeMillis()
                        val tomorrowStart = ScheduleTime.startOfDayMillis(nowStart) + 86_400_000L
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        keyboardController?.hide()
                                        onQuickAddTodo(
                                            todoPayload,
                                            scheduledAt,
                                            scheduledAt != null && quickAddAllDay,
                                        )
                                    }
                                    .padding(horizontal = 6.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_checklist),
                                        contentDescription = null,
                                        tint = HomeTextColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.search_add_todo, todoPayload),
                                        style = MaterialTheme.typography.bodyLarge.copy(shadow = WallpaperTextShadow),
                                        color = HomeTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall.copy(shadow = WallpaperTextShadow),
                                        color = HomeTextColorDim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 56.dp, end = 6.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                QuickAddChip(
                                    label = stringResource(R.string.todo_schedule_no_date),
                                    selected = quickAddDateStartMillis == null,
                                    onClick = {
                                        quickAddDateStartMillis = null
                                        quickAddHour = null
                                        quickAddMinute = 0
                                        quickAddAllDay = true
                                    },
                                )
                                QuickAddChip(
                                    label = stringResource(R.string.todo_schedule_today),
                                    selected = quickAddDateStartMillis != null &&
                                        ScheduleTime.isSameDay(quickAddDateStartMillis!!, nowStart),
                                    onClick = {
                                        quickAddDateStartMillis = ScheduleTime.startOfDayMillis(nowStart)
                                    },
                                )
                                QuickAddChip(
                                    label = stringResource(R.string.todo_schedule_tomorrow),
                                    selected = quickAddDateStartMillis != null &&
                                        ScheduleTime.isSameDay(quickAddDateStartMillis!!, tomorrowStart),
                                    onClick = {
                                        quickAddDateStartMillis = tomorrowStart
                                    },
                                )
                                val customDate = quickAddDateStartMillis?.takeIf {
                                    !ScheduleTime.isSameDay(it, nowStart) &&
                                        !ScheduleTime.isSameDay(it, tomorrowStart)
                                }
                                QuickAddChip(
                                    label = customDate?.let {
                                        ScheduleTime.formatShortBadge(
                                            timeMillis = it,
                                            allDay = true,
                                            use24h = use24h,
                                            labels = scheduleLabels,
                                        )
                                    } ?: stringResource(R.string.todo_schedule_pick_date),
                                    selected = customDate != null,
                                    onClick = { showQuickAddDatePicker = true },
                                )
                                if (quickAddDateStartMillis != null) {
                                    val timeLabel = if (!quickAddAllDay && quickAddHour != null) {
                                        val cal = Calendar.getInstance().apply {
                                            timeInMillis = quickAddDateStartMillis!!
                                            set(Calendar.HOUR_OF_DAY, quickAddHour!!)
                                            set(Calendar.MINUTE, quickAddMinute)
                                        }
                                        ScheduleTime.formatTimeOnly(cal.timeInMillis, use24h, locale)
                                    } else {
                                        stringResource(R.string.todo_schedule_pick_time)
                                    }
                                    QuickAddChip(
                                        label = timeLabel,
                                        selected = !quickAddAllDay && quickAddHour != null,
                                        onClick = { showQuickAddTimePicker = true },
                                    )
                                    QuickAddChip(
                                        label = stringResource(R.string.glance_all_day),
                                        selected = quickAddAllDay,
                                        onClick = {
                                            quickAddAllDay = true
                                            quickAddHour = null
                                            quickAddMinute = 0
                                        },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredApps,
                        key = { it.appKey },
                    ) { app ->
                        AppRow(
                            app = app,
                            subtitle = listOfNotNull(
                                when {
                                    app.isPrivateSpace -> privateLabel
                                    app.isWorkProfile && app.isProfilePaused -> workPausedLabel
                                    app.isWorkProfile -> workLabel
                                    else -> null
                                },
                                hiddenLabel.takeIf { app.appKey in hiddenAppKeys },
                            ).joinToString(" · ").ifEmpty { null },
                            dimmed = app.isProfilePaused,
                            onClick = {
                                keyboardController?.hide()
                                onAppClick(app)
                            },
                            onLongClick = { onAppLongClick(app) },
                            onSwipeAction = { onAppLongClick(app) },
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                    item(key = "web_search_action") {
                        val trimmedQuery = query.trim()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboardController?.hide()
                                    onWebSearch(trimmedQuery)
                                }
                                .padding(horizontal = 6.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_search),
                                    contentDescription = null,
                                    tint = HomeTextColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.search_web_for, trimmedQuery),
                                    style = MaterialTheme.typography.bodyLarge.copy(shadow = WallpaperTextShadow),
                                    color = HomeTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = webSearchEngineLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(shadow = WallpaperTextShadow),
                                    color = HomeTextColorDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_open_in_new),
                                contentDescription = null,
                                tint = HomeTextColorDim,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !isImeVisible,
            enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC242426))
                    .border(1.dp, HomeTextColor.copy(alpha = 0.24f), CircleShape)
                    .clickable {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard),
                    contentDescription = stringResource(R.string.open_keyboard),
                    tint = HomeTextColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickAddChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) HomeTextColor else HomeTextColorDim,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) HomeTextColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = 1.dp,
                color = if (selected) HomeTextColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}
