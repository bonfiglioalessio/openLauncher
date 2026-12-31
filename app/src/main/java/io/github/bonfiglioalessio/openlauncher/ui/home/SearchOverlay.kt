package io.github.bonfiglioalessio.openlauncher.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.model.SearchContact
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFile
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.matchesPrivateSpaceSearch
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.ui.components.AppRow
import io.github.bonfiglioalessio.openlauncher.ui.components.SearchShortcutRow
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SEARCH_SCRIM_ALPHA
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeDarkText
import io.github.bonfiglioalessio.openlauncher.ui.components.ScheduleDatePickerDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.ScheduleTimePickerDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberScheduleLabels
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalUse24hClock
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.Calculator
import io.github.bonfiglioalessio.openlauncher.util.QuickClockAction
import io.github.bonfiglioalessio.openlauncher.util.QuickClockParser
import io.github.bonfiglioalessio.openlauncher.util.QuickClockVocabulary
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import io.github.bonfiglioalessio.openlauncher.util.setQuickAlarm
import io.github.bonfiglioalessio.openlauncher.util.showToast
import io.github.bonfiglioalessio.openlauncher.util.startQuickTimer
import io.github.bonfiglioalessio.openlauncher.util.SwipeDirection
import io.github.bonfiglioalessio.openlauncher.util.SwipeThresholdTracker
import io.github.bonfiglioalessio.openlauncher.util.AssistantSearchEngine
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import java.util.Calendar

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    webSearchEnabled: Boolean = true,
    webSearchEngineLabel: String = WebSearchEngine.DUCKDUCKGO.label,
    onWebSearch: (String) -> Unit = {},
    onWebSearchLongClick: (() -> Unit)? = null,
    assistantSearchEnabled: Boolean = false,
    assistantSearchEngineLabel: String = AssistantSearchEngine.GEMINI.label,
    onAssistantSearch: (String) -> Unit = {},
    onAssistantSearchLongClick: (() -> Unit)? = null,
    privateSpaceState: PrivateSpaceState = PrivateSpaceState.Absent,
    onPrivateSpaceClick: () -> Unit = {},
    onQuickAddTodo: (text: String, scheduledAt: Long?, allDay: Boolean) -> Unit = { _, _, _ -> },
    hiddenAppKeys: Set<String> = emptySet(),
    filteredShortcuts: List<SearchShortcut> = emptyList(),
    onShortcutClick: (SearchShortcut) -> Unit = {},
    onShortcutLongClick: (SearchShortcut) -> Unit = {},
    filteredContacts: List<SearchContact> = emptyList(),
    onContactClick: (SearchContact) -> Unit = {},
    filteredFiles: List<SearchFile> = emptyList(),
    onFileClick: (SearchFile) -> Unit = {},
    showIcons: Boolean = true,
    showLabels: Boolean = true,
) {
    val effectiveShowLabels = showLabels || !showIcons
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val use24h = LocalUse24hClock.current ?: remember(context) { DateFormat.is24HourFormat(context) }
    val locale = rememberAppLocale()
    val scheduleLabels = rememberScheduleLabels()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var quickAddDateStartMillis by remember { mutableStateOf<Long?>(null) }
    var quickAddAllDay by remember { mutableStateOf(true) }
    var quickAddHour by remember { mutableStateOf<Int?>(null) }
    var quickAddMinute by remember { mutableIntStateOf(0) }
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
    val calculatorResult = remember(query, locale) {
        Calculator.evaluate(query)?.let { Calculator.format(it, locale) }
    }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timerKeywordsCsv = stringResource(R.string.search_timer_keywords)
    val alarmKeywordsCsv = stringResource(R.string.search_alarm_keywords)
    val hourUnitsCsv = stringResource(R.string.search_clock_unit_hours)
    val minuteUnitsCsv = stringResource(R.string.search_clock_unit_minutes)
    val secondUnitsCsv = stringResource(R.string.search_clock_unit_seconds)
    val clockVocabulary = remember(
        timerKeywordsCsv,
        alarmKeywordsCsv,
        hourUnitsCsv,
        minuteUnitsCsv,
        secondUnitsCsv,
    ) {
        QuickClockVocabulary.fromCsv(
            timerKeywordsCsv = timerKeywordsCsv,
            alarmKeywordsCsv = alarmKeywordsCsv,
            hoursCsv = hourUnitsCsv,
            minutesCsv = minuteUnitsCsv,
            secondsCsv = secondUnitsCsv,
        )
    }
    val quickClockAction = remember(query, calculatorResult, clockVocabulary) {
        if (calculatorResult == null) QuickClockParser.parse(query, clockVocabulary) else null
    }
    val copiedMessage = stringResource(R.string.search_calculator_copied)
    fun copyCalculatorResult(result: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(result, result))
        // Android 13+ confirms clipboard copies itself.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) context.showToast(copiedMessage)
    }
    fun triggerQuickClockAction(action: QuickClockAction) {
        when (action) {
            is QuickClockAction.Timer -> {
                if (context.startQuickTimer(action.totalSeconds, action.label)) {
                    val formatted = QuickClockParser.formatDuration(action.totalSeconds)
                    context.showToast(
                        AppLocale.wrap(context).getString(R.string.toast_timer_started, formatted),
                    )
                    onClose()
                }
            }
            is QuickClockAction.Alarm -> {
                if (context.setQuickAlarm(action.hour, action.minute, action.label)) {
                    val formatted = QuickClockParser.formatAlarmTime(action.hour, action.minute, is24Hour)
                    context.showToast(
                        AppLocale.wrap(context).getString(R.string.toast_alarm_set, formatted),
                    )
                    onClose()
                }
            }
        }
    }
    val workLabel = stringResource(R.string.work_section_title)
    val workPausedLabel = stringResource(R.string.work_paused_label)
    val privateLabel = stringResource(R.string.private_section_title)
    val privateSpaceName = stringResource(R.string.private_space_name)
    val showPrivateSpaceAction = remember(query, privateSpaceState, privateSpaceName) {
        matchesPrivateSpaceSearch(query, privateSpaceState, privateSpaceName)
    }
    val hiddenLabel = stringResource(R.string.hidden_app_label)
    val contactLabel = stringResource(R.string.search_contact_label)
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

    LaunchedEffect(query) {
        if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
            listState.scrollToItem(0)
        }
    }

    if (showQuickAddDatePicker) {
        ScheduleDatePickerDialog(
            initialUtcMillis = ScheduleTime.localDayStartToUtcDateMillis(
                quickAddDateStartMillis ?: ScheduleTime.startOfDayMillis(System.currentTimeMillis()),
            ),
            onDismiss = { showQuickAddDatePicker = false },
            onDateSelected = { utcMillis ->
                quickAddDateStartMillis = ScheduleTime.utcDateMillisToLocalDayStart(utcMillis)
            },
        )
    }

    if (showQuickAddTimePicker) {
        val fallbackHour = (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23)
        ScheduleTimePickerDialog(
            initialHour = quickAddHour ?: fallbackHour,
            initialMinute = quickAddMinute,
            use24h = use24h,
            onDismiss = { showQuickAddTimePicker = false },
            onTimeSelected = { hour, minute ->
                quickAddHour = hour
                quickAddMinute = minute
                quickAddAllDay = false
            },
        )
    }

    val horizontalPad = rememberOverlayHorizontalPadding(maxContentWidthDp = 480)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (LocalHomeDarkText.current) 0.55f else SEARCH_SCRIM_ALPHA))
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
                .padding(horizontal = horizontalPad),
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            val searchFieldShape = RoundedCornerShape(28.dp)
            Surface(
                shape = searchFieldShape,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .homeControlSurface(
                        fill = LocalHomeControlColors.current.searchField,
                        rim = Color.Transparent,
                        shape = searchFieldShape,
                    ),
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
                                    } else if (calculatorResult != null) {
                                        copyCalculatorResult(calculatorResult)
                                    } else if (quickClockAction != null) {
                                        keyboardController?.hide()
                                        triggerQuickClockAction(quickClockAction)
                                    } else {
                                        val trimmed = query.trim()
                                        val target = if (trimmed.isEmpty()) {
                                            suggestions.firstOrNull()?.app
                                        } else {
                                            filteredApps.firstOrNull()
                                        }
                                        val shortcutTarget = filteredShortcuts.firstOrNull()
                                            .takeIf { trimmed.isNotEmpty() }
                                        val contactTarget = filteredContacts.firstOrNull()
                                            .takeIf { trimmed.isNotEmpty() }
                                        val fileTarget = filteredFiles.firstOrNull()
                                            .takeIf { trimmed.isNotEmpty() }
                                        if (target != null) {
                                            keyboardController?.hide()
                                            onAppClick(target)
                                        } else if (showPrivateSpaceAction) {
                                            keyboardController?.hide()
                                            onPrivateSpaceClick()
                                        } else if (contactTarget != null) {
                                            keyboardController?.hide()
                                            onContactClick(contactTarget)
                                        } else if (shortcutTarget != null) {
                                            keyboardController?.hide()
                                            onShortcutClick(shortcutTarget)
                                        } else if (fileTarget != null) {
                                            keyboardController?.hide()
                                            onFileClick(fileTarget)
                                        } else if (trimmed.isNotEmpty() && webSearchEnabled) {
                                            keyboardController?.hide()
                                            onWebSearch(trimmed)
                                        } else if (trimmed.isNotEmpty() && assistantSearchEnabled) {
                                            keyboardController?.hide()
                                            onAssistantSearch(trimmed)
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

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(listNestedScroll),
            ) {
                // Constant top anchor so LazyColumn's key-based scroll preservation never
                // jumps down to shortcuts or web search when filteredApps emits or reorders above them.
                item(key = "search_list_top") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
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
                                subtitle = if (effectiveShowLabels) resolvedSubtitle else null,
                                dimmed = suggestion.app.isProfilePaused,
                                showIcon = showIcons,
                                showLabel = showLabels,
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
                        val tomorrowStart = ScheduleTime.startOfNextDayMillis(nowStart)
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
                                if (showIcons) {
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
                                }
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
                                    .padding(start = if (showIcons) 56.dp else 6.dp, end = 6.dp, bottom = 10.dp),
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
                                            locale = locale,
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
                    val hasCalculator = calculatorResult != null
                    val hasClockAction = quickClockAction != null
                    val hasQuickTool = hasCalculator || hasClockAction
                    val hasApps = filteredApps.isNotEmpty()
                    val hasPrivateSpace = showPrivateSpaceAction
                    val hasContacts = filteredContacts.isNotEmpty()
                    val hasShortcuts = filteredShortcuts.isNotEmpty()
                    val hasFiles = filteredFiles.isNotEmpty()
                    val hasAnyResult = hasQuickTool || hasApps || hasPrivateSpace || hasContacts || hasShortcuts || hasFiles
                    if (calculatorResult != null) {
                        item(key = "calculator_result") {
                            SearchActionRow(
                                iconRes = R.drawable.ic_calculate,
                                title = "= $calculatorResult",
                                subtitle = stringResource(R.string.search_calculator_tap_to_copy),
                                showIcon = showIcons,
                                onClick = { copyCalculatorResult(calculatorResult) },
                            )
                        }
                    }
                    if (quickClockAction != null) {
                        item(key = "quick_clock_action") {
                            val titleBase = when (quickClockAction) {
                                is QuickClockAction.Timer -> stringResource(
                                    R.string.search_timer_start,
                                    QuickClockParser.formatDuration(quickClockAction.totalSeconds),
                                )
                                is QuickClockAction.Alarm -> stringResource(
                                    R.string.search_alarm_set,
                                    QuickClockParser.formatAlarmTime(
                                        quickClockAction.hour,
                                        quickClockAction.minute,
                                        is24Hour,
                                    ),
                                )
                            }
                            val title = quickClockAction.label?.let { "$titleBase · $it" } ?: titleBase
                            val subtitle = stringResource(
                                when (quickClockAction) {
                                    is QuickClockAction.Timer -> R.string.search_clock_tap_to_start
                                    is QuickClockAction.Alarm -> R.string.search_clock_tap_to_set
                                },
                            )
                            val iconRes = when (quickClockAction) {
                                is QuickClockAction.Timer -> R.drawable.ic_timer
                                is QuickClockAction.Alarm -> R.drawable.ic_alarm
                            }
                            SearchActionRow(
                                iconRes = iconRes,
                                title = title,
                                subtitle = subtitle,
                                showIcon = showIcons,
                                onClick = {
                                    keyboardController?.hide()
                                    triggerQuickClockAction(quickClockAction)
                                },
                            )
                        }
                    }
                    if (hasApps && (hasContacts || hasShortcuts || hasFiles)) {
                        item(key = "search_section_apps") {
                            SearchSectionHeader(
                                title = stringResource(R.string.search_section_apps),
                                showTopDivider = hasQuickTool,
                            )
                        }
                    }
                    items(
                        items = filteredApps,
                        key = { it.appKey },
                    ) { app ->
                        val resolvedSubtitle = listOfNotNull(
                            when {
                                app.isPrivateSpace -> privateLabel
                                app.isWorkProfile && app.isProfilePaused -> workPausedLabel
                                app.isWorkProfile -> workLabel
                                else -> null
                            },
                            hiddenLabel.takeIf { app.appKey in hiddenAppKeys },
                        ).joinToString(" · ").ifEmpty { null }
                        AppRow(
                            app = app,
                            subtitle = if (effectiveShowLabels) resolvedSubtitle else null,
                            dimmed = app.isProfilePaused,
                            showIcon = showIcons,
                            showLabel = showLabels,
                            onClick = {
                                keyboardController?.hide()
                                onAppClick(app)
                            },
                            onLongClick = { onAppLongClick(app) },
                            onSwipeAction = { onAppLongClick(app) },
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                    if (hasPrivateSpace) {
                        item(key = "private_space_action") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (hasQuickTool || hasApps) {
                                    HorizontalDivider(
                                        color = HomeTextColor.copy(alpha = 0.12f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    )
                                }
                                SearchActionRow(
                                    iconRes = if (privateSpaceState.isLocked || privateSpaceState.requiresDefaultHome) {
                                        R.drawable.ic_lock
                                    } else {
                                        R.drawable.ic_lock_open
                                    },
                                    title = privateSpaceName,
                                    subtitle = stringResource(
                                        when {
                                            privateSpaceState.requiresDefaultHome -> R.string.private_requires_default_home
                                            privateSpaceState.isLocked -> R.string.private_tap_to_unlock
                                            else -> R.string.private_unlocked_state
                                        },
                                    ),
                                    showIcon = showIcons,
                                    onClick = {
                                        keyboardController?.hide()
                                        onPrivateSpaceClick()
                                    },
                                )
                            }
                        }
                    }
                    if (hasContacts) {
                        item(key = "search_section_contacts") {
                            SearchSectionHeader(
                                title = stringResource(R.string.search_section_contacts),
                                showTopDivider = hasQuickTool || hasApps || hasPrivateSpace,
                            )
                        }
                    }
                    items(
                        items = filteredContacts,
                        key = { "contact:${it.id}" },
                    ) { contact ->
                        SearchActionRow(
                            iconRes = R.drawable.ic_person,
                            title = contact.name,
                            subtitle = contactLabel,
                            showIcon = showIcons,
                            onClick = {
                                keyboardController?.hide()
                                onContactClick(contact)
                            },
                        )
                    }
                    if (hasShortcuts) {
                        item(key = "search_section_shortcuts") {
                            SearchSectionHeader(
                                title = stringResource(R.string.search_section_shortcuts),
                                showTopDivider = hasQuickTool || hasApps || hasPrivateSpace || hasContacts,
                            )
                        }
                    }
                    items(
                        items = filteredShortcuts,
                        key = { "shortcut:${it.key}" },
                    ) { shortcut ->
                        val owner = shortcut.app
                        SearchShortcutRow(
                            shortcut = shortcut,
                            subtitle = listOfNotNull(
                                owner.appLabel,
                                when {
                                    owner.isWorkProfile && owner.isProfilePaused -> workPausedLabel
                                    owner.isWorkProfile -> workLabel
                                    else -> null
                                },
                            ).joinToString(" · "),
                            showIcon = showIcons,
                            showLabel = showLabels,
                            onClick = {
                                keyboardController?.hide()
                                onShortcutClick(shortcut)
                            },
                            onLongClick = { onShortcutLongClick(shortcut) },
                            onSwipeAction = { onShortcutLongClick(shortcut) },
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                    if (hasFiles) {
                        item(key = "search_section_files") {
                            SearchSectionHeader(
                                title = stringResource(R.string.search_section_files),
                                showTopDivider = hasQuickTool || hasApps || hasPrivateSpace || hasContacts || hasShortcuts,
                            )
                        }
                    }
                    items(
                        items = filteredFiles,
                        key = { "file:${it.uri}" },
                    ) { file ->
                        SearchActionRow(
                            iconRes = R.drawable.ic_file,
                            title = file.name,
                            subtitle = file.folderLabel,
                            showIcon = showIcons,
                            onClick = {
                                keyboardController?.hide()
                                onFileClick(file)
                            },
                        )
                    }
                    if (webSearchEnabled) {
                        item(key = "web_search_action") {
                            val trimmedQuery = query.trim()
                            val iconOnly = showIcons && !effectiveShowLabels
                            val titleText = stringResource(R.string.search_web_for, trimmedQuery)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (hasAnyResult) {
                                    HorizontalDivider(
                                        color = HomeTextColor.copy(alpha = 0.12f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .then(if (iconOnly) Modifier else Modifier.fillMaxWidth())
                                        .defaultMinSize(
                                            minWidth = if (iconOnly) 48.dp else Dp.Unspecified,
                                            minHeight = if (!showIcons) 48.dp else Dp.Unspecified,
                                        )
                                        .then(if (iconOnly) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
                                        .then(
                                            if (iconOnly) {
                                                Modifier.semantics {
                                                    contentDescription = "$titleText · $webSearchEngineLabel"
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                keyboardController?.hide()
                                                onWebSearch(trimmedQuery)
                                            },
                                            onLongClick = onWebSearchLongClick?.let { openPicker ->
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    keyboardController?.hide()
                                                    openPicker()
                                                }
                                            },
                                        )
                                        .padding(
                                            start = 6.dp,
                                            end = if (iconOnly) 16.dp else 6.dp,
                                            top = 12.dp,
                                            bottom = 12.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (showIcons) {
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
                                    }
                                    if (showIcons && effectiveShowLabels) {
                                        Spacer(modifier = Modifier.width(18.dp))
                                    }
                                    if (effectiveShowLabels) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = titleText,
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
                                    }
                                    if (showIcons && effectiveShowLabels) {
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
                    if (assistantSearchEnabled) {
                        item(key = "assistant_search_action") {
                            val trimmedQuery = query.trim()
                            val iconOnly = showIcons && !effectiveShowLabels
                            val titleText = stringResource(R.string.search_assistant_for, trimmedQuery)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (hasAnyResult && !webSearchEnabled) {
                                    HorizontalDivider(
                                        color = HomeTextColor.copy(alpha = 0.12f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .then(if (iconOnly) Modifier else Modifier.fillMaxWidth())
                                        .defaultMinSize(
                                            minWidth = if (iconOnly) 48.dp else Dp.Unspecified,
                                            minHeight = if (!showIcons) 48.dp else Dp.Unspecified,
                                        )
                                        .then(if (iconOnly) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier)
                                        .then(
                                            if (iconOnly) {
                                                Modifier.semantics {
                                                    contentDescription = "$titleText · $assistantSearchEngineLabel"
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                keyboardController?.hide()
                                                onAssistantSearch(trimmedQuery)
                                            },
                                            onLongClick = onAssistantSearchLongClick?.let { openPicker ->
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    keyboardController?.hide()
                                                    openPicker()
                                                }
                                            },
                                        )
                                        .padding(
                                            start = 6.dp,
                                            end = if (iconOnly) 16.dp else 6.dp,
                                            top = 12.dp,
                                            bottom = 12.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (showIcons) {
                                        Box(
                                            modifier = Modifier.size(32.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_gemini_sparkle),
                                                contentDescription = null,
                                                tint = HomeTextColor,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    if (showIcons && effectiveShowLabels) {
                                        Spacer(modifier = Modifier.width(18.dp))
                                    }
                                    if (effectiveShowLabels) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = titleText,
                                                style = MaterialTheme.typography.bodyLarge.copy(shadow = WallpaperTextShadow),
                                                color = HomeTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = assistantSearchEngineLabel,
                                                style = MaterialTheme.typography.bodySmall.copy(shadow = WallpaperTextShadow),
                                                color = HomeTextColorDim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (showIcons && effectiveShowLabels) {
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
                    if (!webSearchEnabled && !assistantSearchEnabled && !hasAnyResult) {
                        item(key = "search_no_results") {
                            Text(
                                text = stringResource(R.string.search_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HomeTextColorDim,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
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
                    .homeControlSurface(
                        fill = LocalHomeControlColors.current.searchButton,
                        rim = HomeTextColor.copy(alpha = 0.24f),
                        shape = CircleShape,
                    )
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
private fun SearchSectionHeader(
    title: String,
    showTopDivider: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
    ) {
        if (showTopDivider) {
            HorizontalDivider(
                color = HomeTextColor.copy(alpha = 0.12f),
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                shadow = WallpaperTextShadow,
            ),
            color = HomeTextColorDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(top = if (showTopDivider) 0.dp else 4.dp, bottom = 4.dp)
                .semantics { heading() },
        )
    }
}

/** Icon + title + subtitle row, like the web search action (no filled surface). */
@Composable
private fun SearchActionRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showIcon: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = HomeTextColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(shadow = WallpaperTextShadow),
                color = HomeTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(shadow = WallpaperTextShadow),
                color = HomeTextColorDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickAddChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) HomeTextColor else HomeTextColorDim,
        textDecoration = if (selected) TextDecoration.Underline else null,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}
