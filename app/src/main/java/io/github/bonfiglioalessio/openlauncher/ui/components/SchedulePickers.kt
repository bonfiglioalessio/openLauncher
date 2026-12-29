package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetAccent
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetOnAccent

/**
 * Date and time pickers shared by the quick-add row and the To-Do editor.
 * Colors follow the sheet theme ([LocalSheetColors]), light or dark.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDatePickerDialog(
    initialUtcMillis: Long,
    containerColor: Color = LocalSheetColors.current.surface,
    onDismiss: () -> Unit,
    onDateSelected: (utcDateMillis: Long) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
    val colors = DatePickerDefaults.colors(
        containerColor = containerColor,
        titleContentColor = SheetInk,
        headlineContentColor = SheetInk,
        weekdayContentColor = SheetInk.copy(alpha = 0.65f),
        subheadContentColor = SheetInk.copy(alpha = 0.78f),
        navigationContentColor = SheetInk,
        yearContentColor = SheetInk,
        currentYearContentColor = SheetInk,
        selectedYearContentColor = SheetOnAccent,
        selectedYearContainerColor = SheetAccent,
        dayContentColor = SheetInk,
        selectedDayContentColor = SheetOnAccent,
        selectedDayContainerColor = SheetAccent,
        todayContentColor = SheetInk,
        todayDateBorderColor = SheetInk.copy(alpha = 0.55f),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = colors,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let(onDateSelected)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_save), color = SheetInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = SheetInk.copy(alpha = 0.72f))
            }
        },
    ) {
        DatePicker(state = state, colors = colors)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    use24h: Boolean,
    title: String? = null,
    containerColor: Color = LocalSheetColors.current.surface,
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = use24h,
    )
    val colors = TimePickerDefaults.colors(
        clockDialColor = SheetInk.copy(alpha = 0.08f),
        selectorColor = SheetAccent,
        containerColor = containerColor,
        periodSelectorBorderColor = SheetInk.copy(alpha = 0.14f),
        clockDialSelectedContentColor = SheetOnAccent,
        clockDialUnselectedContentColor = SheetInk,
        periodSelectorSelectedContainerColor = SheetInk.copy(alpha = 0.18f),
        periodSelectorUnselectedContainerColor = SheetInk.copy(alpha = 0.08f),
        periodSelectorSelectedContentColor = SheetInk,
        periodSelectorUnselectedContentColor = SheetInk.copy(alpha = 0.65f),
        timeSelectorSelectedContainerColor = SheetInk.copy(alpha = 0.18f),
        timeSelectorUnselectedContainerColor = SheetInk.copy(alpha = 0.06f),
        timeSelectorSelectedContentColor = SheetInk,
        timeSelectorUnselectedContentColor = SheetInk.copy(alpha = 0.75f),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        titleContentColor = SheetInk,
        title = title?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                    color = SheetInk,
                )
            }
        },
        text = {
            TimePicker(state = state, colors = colors, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(state.hour, state.minute)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_save), color = SheetInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = SheetInk.copy(alpha = 0.72f))
            }
        },
    )
}
