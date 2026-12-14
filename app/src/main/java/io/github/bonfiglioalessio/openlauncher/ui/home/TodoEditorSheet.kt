package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalUse24hClock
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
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
import io.github.bonfiglioalessio.openlauncher.ui.components.ScheduleDatePickerDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.ScheduleTimePickerDialog
import io.github.bonfiglioalessio.openlauncher.ui.components.rememberAppLocale
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnInk

enum class EditorEntryKind {
    TODO,
    EVENT,
}

private val SheetSurface: Color
    @Composable @ReadOnlyComposable get() = LocalSheetColors.current.surface
private val SheetBorder: Color
    @Composable @ReadOnlyComposable get() = SheetInk.copy(alpha = 0.14f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoEditorSheet(
    existingTask: TodoTask?,
    initialDayMillis: Long?,
    initialKind: EditorEntryKind = EditorEntryKind.TODO,
    onSaveNew: (rawText: String, scheduledAt: Long?, allDay: Boolean) -> Unit,
    onUpdateExisting: (TodoTask) -> Unit,
    onDeleteExisting: ((Long) -> Unit)? = null,
    onOpenGoogleCalendarInsert: ((startMillis: Long, endMillis: Long, allDay: Boolean, title: String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val use24h = LocalUse24hClock.current ?: remember(context) { DateFormat.is24HourFormat(context) }
    val locale = rememberAppLocale()
    val nowMillis = remember { System.currentTimeMillis() }
    val todayStartMillis = remember(nowMillis) { ScheduleTime.startOfDayMillis(nowMillis) }
    val tomorrowStartMillis = remember(todayStartMillis) {
        ScheduleTime.startOfNextDayMillis(todayStartMillis)
    }
    val focusRequester = remember { FocusRequester() }

    var entryKind by remember(existingTask, initialKind) {
        mutableStateOf(if (existingTask != null) EditorEntryKind.TODO else initialKind)
    }
    var text by remember(existingTask) { mutableStateOf(existingTask?.text.orEmpty()) }
    var manualDateStartMillis by remember(existingTask, initialDayMillis, initialKind) {
        mutableStateOf(
            when {
                existingTask?.scheduledAt != null -> ScheduleTime.startOfDayMillis(existingTask.scheduledAt)
                initialDayMillis != null -> ScheduleTime.startOfDayMillis(initialDayMillis)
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

    // The editor never guesses. These are the fields the user picked.
    val effectiveDateStartMillis: Long? = manualDateStartMillis
    val effectiveAllDay: Boolean = manualAllDay
    val effectiveHour: Int? = if (manualAllDay) null else manualHour
    val effectiveMinute: Int = if (manualAllDay) 0 else manualMinute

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
                    ScheduleTime.localDayStartToUtcDateMillis(dayStart)
                } else {
                    effectiveScheduledAtMillis ?: (dayStart + 9 * 3_600_000L)
                }
                val endMillis = if (effectiveAllDay) {
                    ScheduleTime.utcAllDayEndMillis(startMillis)
                } else {
                    startMillis + durationMinutes * 60_000L
                }
                onOpenGoogleCalendarInsert(startMillis, endMillis, effectiveAllDay, trimmed)
                onDismiss()
            } else if (existingTask != null) {
                onUpdateExisting(
                    existingTask.copy(
                        text = trimmed,
                        scheduledAt = effectiveScheduledAtMillis,
                        allDay = if (effectiveScheduledAtMillis == null) false else effectiveAllDay,
                    )
                )
                onDismiss()
            } else {
                onSaveNew(trimmed, effectiveScheduledAtMillis, effectiveScheduledAtMillis != null && effectiveAllDay)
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
                color = SheetInk,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = SheetInk.copy(alpha = 0.72f))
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
                        color = if (text.isNotBlank()) SheetInk else SheetInk.copy(alpha = 0.35f),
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
                    .background(SheetInk.copy(alpha = 0.06f))
                    .border(1.dp, SheetBorder, RoundedCornerShape(14.dp))
                    .padding(3.dp),
            ) {
                KindSegmentButton(
                    label = stringResource(R.string.todo_editor_kind_event),
                    selected = entryKind == EditorEntryKind.EVENT,
                    onClick = {
                        entryKind = EditorEntryKind.EVENT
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
                .background(SheetInk.copy(alpha = 0.08f))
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
                    color = SheetInk.copy(alpha = 0.45f),
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { updated -> text = updated },
                singleLine = false,
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = SheetInk),
                cursorBrush = SolidColor(SheetInk),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commitSave() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Date Section (Quick shortcuts + full DatePickerDialog)
        Text(
            text = stringResource(R.string.todo_schedule_date_label),
            style = MaterialTheme.typography.labelMedium,
            color = SheetInk.copy(alpha = 0.62f),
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
                    ScheduleTime.isSameDay(effectiveDateStartMillis, todayStartMillis),
                onClick = {
                    manualDateStartMillis = todayStartMillis
                    if (manualHour == null && !manualAllDay) {
                        manualAllDay = entryKind == EditorEntryKind.TODO
                    }
                },
            )
            ScheduleOptionChip(
                label = stringResource(R.string.todo_schedule_tomorrow),
                selected = effectiveDateStartMillis != null &&
                    ScheduleTime.isSameDay(effectiveDateStartMillis, tomorrowStartMillis),
                onClick = {
                    manualDateStartMillis = tomorrowStartMillis
                    if (manualHour == null && !manualAllDay) {
                        manualAllDay = entryKind == EditorEntryKind.TODO
                    }
                },
            )
            val customDateLabel = if (effectiveDateStartMillis != null &&
                !ScheduleTime.isSameDay(effectiveDateStartMillis, todayStartMillis) &&
                !ScheduleTime.isSameDay(effectiveDateStartMillis, tomorrowStartMillis)
            ) {
                SimpleDateFormat("EEE, d MMM", locale).format(Date(effectiveDateStartMillis))
            } else {
                stringResource(R.string.todo_schedule_pick_date)
            }
            val customDateSelected = effectiveDateStartMillis != null &&
                !ScheduleTime.isSameDay(effectiveDateStartMillis, todayStartMillis) &&
                !ScheduleTime.isSameDay(effectiveDateStartMillis, tomorrowStartMillis)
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
            color = SheetInk.copy(alpha = 0.62f),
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
                ScheduleTime.formatTimeOnly(cal.timeInMillis, use24h, locale)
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
                color = SheetInk.copy(alpha = 0.62f),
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
            HorizontalDivider(color = SheetInk.copy(alpha = 0.10f))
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
                                ScheduleTime.localDayStartToUtcDateMillis(dayStart)
                            } else {
                                effectiveScheduledAtMillis ?: (dayStart + 9 * 3_600_000L)
                            }
                            val end = if (effectiveAllDay) {
                                ScheduleTime.utcAllDayEndMillis(start)
                            } else {
                                start + 3_600_000L
                            }
                            onOpenGoogleCalendarInsert(start, end, effectiveAllDay, text.trim())
                            onDismiss()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.todo_add_to_google_calendar),
                            color = SheetInk.copy(alpha = 0.85f),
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
                            color = SheetInk.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        ScheduleDatePickerDialog(
            initialUtcMillis = ScheduleTime.localDayStartToUtcDateMillis(
                effectiveDateStartMillis ?: todayStartMillis,
            ),
            containerColor = SheetSurface,
            onDismiss = { showDatePicker = false },
            onDateSelected = { utcMillis ->
                manualDateStartMillis = ScheduleTime.utcDateMillisToLocalDayStart(utcMillis)
                if (entryKind == EditorEntryKind.TODO && manualHour == null && !manualAllDay) {
                    manualAllDay = true
                }
            },
        )
    }

    if (showTimePicker) {
        val fallbackHour = (Calendar.getInstance().apply { timeInMillis = nowMillis })
            .get(Calendar.HOUR_OF_DAY) + 1
        ScheduleTimePickerDialog(
            initialHour = effectiveHour ?: fallbackHour.coerceAtMost(23),
            initialMinute = effectiveMinute,
            use24h = use24h,
            containerColor = SheetSurface,
            onDismiss = { showTimePicker = false },
            onTimeSelected = { hour, minute ->
                if (manualDateStartMillis == null) {
                    manualDateStartMillis = todayStartMillis
                }
                manualAllDay = false
                manualHour = hour
                manualMinute = minute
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
            .background(if (selected) SheetInk.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, SheetInk.copy(alpha = 0.34f), RoundedCornerShape(11.dp))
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
            color = if (selected) SheetInk else SheetInk.copy(alpha = 0.65f),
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
        color = if (selected) SheetInk else SheetInk.copy(alpha = 0.72f),
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) SheetInk.copy(alpha = 0.18f) else SheetInk.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (selected) SheetInk.copy(alpha = 0.72f) else SheetBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
