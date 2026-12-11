package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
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

/**
 * Date and time pickers shared by the quick-add row and the To-Do editor.
 * Both screens use the same dark sheet surface, so the colors live here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDatePickerDialog(
    initialUtcMillis: Long,
    containerColor: Color,
    onDismiss: () -> Unit,
    onDateSelected: (utcDateMillis: Long) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
    val colors = DatePickerDefaults.colors(
        containerColor = containerColor,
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
                Text(stringResource(R.string.action_save), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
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
    containerColor: Color,
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = use24h,
    )
    val colors = TimePickerDefaults.colors(
        clockDialColor = Color.White.copy(alpha = 0.08f),
        selectorColor = Color.White,
        containerColor = containerColor,
        periodSelectorBorderColor = Color.White.copy(alpha = 0.14f),
        clockDialSelectedContentColor = Color(0xFF141416),
        clockDialUnselectedContentColor = Color.White,
        periodSelectorSelectedContainerColor = Color.White.copy(alpha = 0.18f),
        periodSelectorUnselectedContainerColor = Color.White.copy(alpha = 0.08f),
        periodSelectorSelectedContentColor = Color.White,
        periodSelectorUnselectedContentColor = Color.White.copy(alpha = 0.65f),
        timeSelectorSelectedContainerColor = Color.White.copy(alpha = 0.18f),
        timeSelectorUnselectedContainerColor = Color.White.copy(alpha = 0.06f),
        timeSelectorSelectedContentColor = Color.White,
        timeSelectorUnselectedContentColor = Color.White.copy(alpha = 0.75f),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        titleContentColor = Color.White,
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
                Text(stringResource(R.string.action_save), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.72f))
            }
        },
    )
}
