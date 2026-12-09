package io.github.bonfiglioalessio.openlauncher.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.util.ScheduleParser
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberScheduleLabels
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberScheduleVocabulary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class EditorEntryKind {
    TODO,
    EVENT,
}

private val SheetSurface = Color(0xFF1E1E22)
private val SheetDetectedTint = Color.White.copy(alpha = 0.88f)
private val SheetBorder = Color.White.copy(alpha = 0.14f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoEditorSheet(
    existingTask: TodoTask?,
    initialDayMillis: Long?,
    initialKind: EditorEntryKind = EditorEntryKind.TODO,
    onSaveNew: (rawText: String, overrideSchedule: Boolean, overrideScheduledAt: Long?, overrideAllDay: Boolean) -> Unit,
    onUpdateExisting: (TodoTask) -> Unit,
    onDeleteExisting: ((Long) -> Unit)? = null,
    onOpenGoogleCalendarInsert: ((startMillis: Long, endMillis: Long, allDay: Boolean, title: String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val use24h = remember(context) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val scheduleLabels = rememberScheduleLabels()
    val scheduleVocabulary = rememberScheduleVocabulary()
    val nowMillis = remember { System.currentTimeMillis() }
    val todayStartMillis = remember(nowMillis) { ScheduleParser.startOfDayMillis(nowMillis) }
    val tomorrowStartMillis = remember(todayStartMillis) { todayStartMillis + 86_400_000L }
    val focusRequester = remember { FocusRequester() }

    var entryKind by remember(existingTask, initialKind) {
        mutableStateOf(if (existingTask != null) EditorEntryKind.TODO else initialKind)
    }
    var text by remember(existingTask) { mutableStateOf(existingTask?.text.orEmpty()) }
    var useManualSchedule by remember(existingTask, initialDayMillis, initialKind) {
        mutableStateOf(existingTask != null || initialDayMillis != null || initialKind == EditorEntryKind.EVENT)
    }
    var manualDateStartMillis by remember(existingTask, initialDayMillis, initialKind) {
        mutableStateOf(
            when {
                existingTask?.scheduledAt != null -> ScheduleParser.startOfDayMillis(existingTask.scheduledAt)
                initialDayMillis != null -> ScheduleParser.startOfDayMillis(initialDayMillis)
                initialKind == EditorEntryKind.EVENT -> todayStartMillis
                else -> null
            }
        )
    }
    var manualHour by remember(existingTask, initialKind) {
        mutableStateOf(
            when {
                existingTask?.scheduledAt != null && !existingTask.allDay -> {
                    Calendar.getInstance().apply { timeInMillis = existingTask.scheduledAt }
                        .get(Calendar.HOUR_OF_DAY)
                }
                initialKind == EditorEntryKind.EVENT -> {
                    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
                    (cal.get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23)
                }
                else -> null
            }
        )
    }
    var manualMinute by remember(existingTask, initialKind) {
        mutableIntStateOf(
            when {
                existingTask?.scheduledAt != null && !existingTask.allDay -> {
                    Calendar.getInstance().apply { timeInMillis = existingTask.scheduledAt }
                        .get(Calendar.MINUTE)
                }
                else -> 0
            }
        )
    }
    var manualAllDay by remember(existingTask, initialDayMillis, initialKind) {
        mutableStateOf(
            when {
                existingTask != null -> existingTask.allDay
                initialDayMillis != null && initialKind == EditorEntryKind.TODO -> true
                else -> false
            }
        )
    }
    var durationMinutes by remember { mutableIntStateOf(60) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val parsedFromText = remember(text, nowMillis, scheduleVocabulary) {
        ScheduleParser.parse(text, nowMillis, vocabulary = scheduleVocabulary)
    }

    // Effective schedule combining manual state or parsed natural text (in TODO mode)
    val effectiveDateStartMillis: Long?
    val effectiveHour: Int?
    val effectiveMinute: Int
    val effectiveAllDay: Boolean

    if (entryKind == EditorEntryKind.EVENT) {
        effectiveDateStartMillis = manualDateStartMillis ?: todayStartMillis
        effectiveAllDay = manualAllDay
        if (manualAllDay) {
            effectiveHour = null
            effectiveMinute = 0
        } else {
            effectiveHour = manualHour ?: ((Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23))
            effectiveMinute = manualMinute
        }
    } else if (useManualSchedule) {
        effectiveDateStartMillis = manualDateStartMillis
        effectiveAllDay = manualAllDay
        effectiveHour = if (manualAllDay) null else manualHour
        effectiveMinute = if (manualAllDay) 0 else manualMinute
    } else {
        val parsedSched = parsedFromText.scheduledAtMillis
        if (parsedSched != null) {
            effectiveDateStartMillis = ScheduleParser.startOfDayMillis(parsedSched)
            effectiveAllDay = parsedFromText.allDay
            if (parsedFromText.allDay) {
                effectiveHour = null
                effectiveMinute = 0
            } else {
                val c = Calendar.getInstance().apply { timeInMillis = parsedSched }
                effectiveHour = c.get(Calendar.HOUR_OF_DAY)
                effectiveMinute = c.get(Calendar.MINUTE)
            }
        } else {
            effectiveDateStartMillis = null
            effectiveAllDay = false
            effectiveHour = null
            effectiveMinute = 0
        }
    }

    val effectiveScheduledAtMillis: Long? = effectiveDateStartMillis?.let { dayStart ->
        Calendar.getInstance().apply {
            timeInMillis = dayStart
            if (effectiveAllDay || effectiveHour == null) {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
            } else {
                set(Calendar.HOUR_OF_DAY, effectiveHour)
                set(Calendar.MINUTE, effectiveMinute)
            }
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val commitSave: () -> Unit = {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            if (entryKind == EditorEntryKind.EVENT && onOpenGoogleCalendarInsert != null) {
                val dayStart = effectiveDateStartMillis ?: todayStartMillis
                val startMillis = if (effectiveAllDay) {
                    ScheduleParser.localDayStartToUtcDateMillis(dayStart)
                } else {
                    effectiveScheduledAtMillis ?: (dayStart + 9 * 3_600_000L)
                }
                val endMillis = if (effectiveAllDay) {
                    startMillis + 86_400_000L
                } else {
                    startMillis + durationMinutes * 60_000L
                }
                onOpenGoogleCalendarInsert(startMillis, endMillis, effectiveAllDay, trimmed)
                onDismiss()
            } else if (existingTask != null) {
                val finalClean = if (useManualSchedule) trimmed else parsedFromText.cleanText.ifBlank { trimmed }
                onUpdateExisting(
                    existingTask.copy(
                        text = finalClean,
                        scheduledAt = effectiveScheduledAtMillis,
                        allDay = if (effectiveScheduledAtMillis == null) false else effectiveAllDay,
                    )
                )
                onDismiss()
            } else {
                val manualActive = useManualSchedule
                val sched = if (manualActive) effectiveScheduledAtMillis else null
                val allDayFlag = if (manualActive && sched != null) effectiveAllDay else false
                onSaveNew(trimmed, manualActive, sched, allDayFlag)
                onDismiss()
            }
        }
    }

    Column(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    existingTask != null -> stringResource(R.string.todo_editor_edit_title)
                    entryKind == EditorEntryKind.EVENT -> stringResource(R.string.todo_editor_new_event_title)
                    else -> stringResource(R.string.todo_editor_new_title)
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                }
                TextButton(
                    onClick = commitSave,
                    enabled = text.isNotBlank(),
                ) {
                    Text(
                        text = stringResource(
                            if (entryKind == EditorEntryKind.EVENT) R.string.todo_open_calendar_save
                            else R.string.action_save
                        ),
                        color = if (text.isNotBlank()) Color.White else Color.White.copy(alpha = 0.35f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (existingTask == null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, SheetBorder, RoundedCornerShape(14.dp))
                    .padding(3.dp),
            ) {
                KindSegmentButton(
                    label = stringResource(R.string.todo_editor_kind_event),
                    selected = entryKind == EditorEntryKind.EVENT,
                    onClick = {
                        entryKind = EditorEntryKind.EVENT
                        useManualSchedule = true
                        if (manualDateStartMillis == null) manualDateStartMillis = todayStartMillis
                        if (!manualAllDay && manualHour == null) {
                            manualHour = (Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23)
                            manualMinute = 0
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                KindSegmentButton(
                    label = stringResource(R.string.todo_editor_kind_todo),
                    selected = entryKind == EditorEntryKind.TODO,
                    onClick = { entryKind = EditorEntryKind.TODO },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, SheetBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (text.isEmpty()) {
                Text(
                    text = stringResource(
                        if (entryKind == EditorEntryKind.EVENT) R.string.todo_editor_event_hint
                        else R.string.todo_editor_hint
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.45f),
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { updated ->
                    text = updated
                    if (existingTask == null && initialDayMillis == null && entryKind == EditorEntryKind.TODO) {
                        useManualSchedule = false
                    }
                },
                singleLine = false,
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commitSave() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }

        if (entryKind == EditorEntryKind.TODO && !useManualSchedule && effectiveScheduledAtMillis != null) {
            Spacer(modifier = Modifier.height(8.dp))
            val formatted = ScheduleParser.formatShortBadge(
                timeMillis = effectiveScheduledAtMillis,
                allDay = effectiveAllDay,
                use24h = use24h,
                nowMillis = nowMillis,
                labels = scheduleLabels,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = SheetDetectedTint,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.todo_schedule_detected, formatted),
                    style = MaterialTheme.typography.labelLarge,
                    color = SheetDetectedTint,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Date Section (Quick shortcuts + full DatePickerDialog)
        Text(
            text = stringResource(R.string.todo_schedule_date_label),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.62f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entryKind == EditorEntryKind.TODO) {
                ScheduleOptionChip(
                    label = stringResource(R.string.todo_schedule_no_date),
                    selected = effectiveDateStartMillis == null,
                    onClick = {
                        useManualSchedule = true
                        manualDateStartMillis = null
                        manualHour = null
                        manualMinute = 0
                        manualAllDay = false
                    },
                )
            }
            ScheduleOptionChip(
                label = stringResource(R.string.todo_schedule_today),
                selected = effectiveDateStartMillis != null &&
                    ScheduleParser.isSameDay(effectiveDateStartMillis, todayStartMillis),
                onClick = {
                    useManualSchedule = true
                    manualDateStartMillis = todayStartMillis
                    if (manualHour == null && !manualAllDay) {
                        manualAllDay = entryKind == EditorEntryKind.TODO
                    }
                },
            )
            ScheduleOptionChip(
                label = stringResource(R.string.todo_schedule_tomorrow),
                selected = effectiveDateStartMillis != null &&
                    ScheduleParser.isSameDay(effectiveDateStartMillis, tomorrowStartMillis),
                onClick = {
                    useManualSchedule = true
                    manualDateStartMillis = tomorrowStartMillis
                    if (manualHour == null && !manualAllDay) {
                        manualAllDay = entryKind == EditorEntryKind.TODO
                    }
                },
            )
            val customDateLabel = if (effectiveDateStartMillis != null &&
                !ScheduleParser.isSameDay(effectiveDateStartMillis, todayStartMillis) &&
                !ScheduleParser.isSameDay(effectiveDateStartMillis, tomorrowStartMillis)
            ) {
                SimpleDateFormat("EEE, d MMM", locale).format(Date(effectiveDateStartMillis))
            } else {
                stringResource(R.string.todo_schedule_pick_date)
            }
            val customDateSelected = effectiveDateStartMillis != null &&
                !ScheduleParser.isSameDay(effectiveDateStartMillis, todayStartMillis) &&
                !ScheduleParser.isSameDay(effectiveDateStartMillis, tomorrowStartMillis)
            ScheduleOptionChip(
                label = customDateLabel,
                selected = customDateSelected,
                onClick = { showDatePicker = true },
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Time Section (All day / No time + full TimePicker dialog for ANY hour & minute)
        Text(
            text = stringResource(R.string.todo_schedule_time_label),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.62f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timeButtonLabel = if (!effectiveAllDay && effectiveHour != null) {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = effectiveDateStartMillis ?: todayStartMillis
                    set(Calendar.HOUR_OF_DAY, effectiveHour)
                    set(Calendar.MINUTE, effectiveMinute)
                }
                ScheduleParser.formatTimeOnly(cal.timeInMillis, use24h, locale)
            } else {
                stringResource(R.string.todo_schedule_pick_time)
            }
            ScheduleOptionChip(
                label = timeButtonLabel,
                selected = !effectiveAllDay && effectiveHour != null,
                onClick = { showTimePicker = true },
            )
            ScheduleOptionChip(
                label = stringResource(R.string.glance_all_day),
                selected = effectiveDateStartMillis != null && effectiveAllDay,
                onClick = {
                    useManualSchedule = true
                    if (manualDateStartMillis == null) manualDateStartMillis = todayStartMillis
                    manualAllDay = true
                    manualHour = null
                },
            )
            if (entryKind == EditorEntryKind.TODO) {
                ScheduleOptionChip(
                    label = stringResource(R.string.todo_schedule_none),
                    selected = effectiveDateStartMillis == null || (!effectiveAllDay && effectiveHour == null),
                    onClick = {
                        useManualSchedule = true
                        manualHour = null
                        manualMinute = 0
                        manualAllDay = manualDateStartMillis != null
                    },
                )
            }
        }

        if (entryKind == EditorEntryKind.EVENT && !effectiveAllDay) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.todo_schedule_duration_label),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.62f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    30 to "30m",
                    60 to "1h",
                    90 to "1h 30m",
                    120 to "2h",
                ).forEach { (mins, label) ->
                    ScheduleOptionChip(
                        label = label,
                        selected = durationMinutes == mins,
                        onClick = { durationMinutes = mins },
                    )
                }
            }
        }

        val showFooterActions = (existingTask != null && onDeleteExisting != null) ||
            (entryKind == EditorEntryKind.TODO && onOpenGoogleCalendarInsert != null)
        if (showFooterActions) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (entryKind == EditorEntryKind.TODO && onOpenGoogleCalendarInsert != null) {
                    TextButton(
                        onClick = {
                            val dayStart = effectiveDateStartMillis ?: initialDayMillis ?: todayStartMillis
                            val start = if (effectiveAllDay) {
                                ScheduleParser.localDayStartToUtcDateMillis(dayStart)
                            } else {
                                effectiveScheduledAtMillis ?: (dayStart + 9 * 3_600_000L)
                            }
                            val end = if (effectiveAllDay) start + 86_400_000L else start + 3_600_000L
                            onOpenGoogleCalendarInsert(start, end, effectiveAllDay, text.trim())
                            onDismiss()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.todo_add_to_google_calendar),
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (existingTask != null && onDeleteExisting != null) {
                    TextButton(
                        onClick = {
                            onDeleteExisting(existingTask.id)
                            onDismiss()
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = ScheduleParser.localDayStartToUtcDateMillis(
            effectiveDateStartMillis ?: todayStartMillis
        )
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = SheetSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            useManualSchedule = true
                            manualDateStartMillis = ScheduleParser.utcDateMillisToLocalDayStart(utcMillis)
                            if (entryKind == EditorEntryKind.TODO && manualHour == null && !manualAllDay) {
                                manualAllDay = true
                            }
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = SheetSurface,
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

    if (showTimePicker) {
        val fallbackHour = (Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY) + 1)
            .coerceAtMost(23)
        val timePickerState = rememberTimePickerState(
            initialHour = effectiveHour ?: fallbackHour,
            initialMinute = effectiveMinute,
            is24Hour = use24h,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = SheetSurface,
            titleContentColor = Color.White,
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Color.White.copy(alpha = 0.08f),
                        selectorColor = Color.White,
                        containerColor = SheetSurface,
                        periodSelectorBorderColor = SheetBorder,
                        clockDialSelectedContentColor = Color(0xFF141416),
                        clockDialUnselectedContentColor = Color.White,
                        periodSelectorSelectedContainerColor = Color.White.copy(alpha = 0.18f),
                        periodSelectorUnselectedContainerColor = Color.Transparent,
                        periodSelectorSelectedContentColor = Color.White,
                        periodSelectorUnselectedContentColor = Color.White.copy(alpha = 0.65f),
                        timeSelectorSelectedContainerColor = Color.White.copy(alpha = 0.18f),
                        timeSelectorUnselectedContainerColor = Color.White.copy(alpha = 0.06f),
                        timeSelectorSelectedContentColor = Color.White,
                        timeSelectorUnselectedContentColor = Color.White.copy(alpha = 0.75f),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        useManualSchedule = true
                        if (manualDateStartMillis == null) {
                            manualDateStartMillis = todayStartMillis
                        }
                        manualAllDay = false
                        manualHour = timePickerState.hour
                        manualMinute = timePickerState.minute
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
                }
            },
        )
    }
}

@Composable
private fun KindSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(11.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
        )
    }
}

@Composable
private fun ScheduleOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.72f) else SheetBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
