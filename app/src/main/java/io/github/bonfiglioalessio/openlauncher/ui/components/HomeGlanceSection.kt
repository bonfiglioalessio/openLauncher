package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.runtime.ReadOnlyComposable
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalHomeControlColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalUse24hClock
import io.github.bonfiglioalessio.openlauncher.ui.theme.homeControlSurface
import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.calendar.UpcomingGlanceItem
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeControlState
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColorDim
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime

private val GlanceCardBackground: Color
    @Composable @ReadOnlyComposable get() = LocalHomeControlColors.current.card
private val GlanceCardBorder = Color.White.copy(alpha = 0.14f)
private val GlanceBorderHighlight = Color.White.copy(alpha = 0.55f)

@Composable
fun HomeGlanceSection(
    upcomingItem: UpcomingGlanceItem?,
    todoTasks: List<TodoTask>,
    nowMillis: Long,
    onOpenTimeline: () -> Unit,
    onOpenCalendarEvent: (UpcomingGlanceItem.Event) -> Unit,
    onCompleteUpcomingTask: (TodoTask) -> Unit,
    onToggleTask: (TodoTask) -> Unit,
    onEditTask: (TodoTask) -> Unit,
    onAddTask: () -> Unit,
    onClearDoneTasks: () -> Unit,
    modifier: Modifier = Modifier,
    inCarousel: Boolean = false,
) {
    val visibleTodoTasks = remember(upcomingItem, todoTasks) {
        if (upcomingItem is UpcomingGlanceItem.Task) {
            todoTasks.filterNot { it.id == upcomingItem.task.id }
        } else {
            todoTasks
        }
    }

    if (upcomingItem == null && visibleTodoTasks.isEmpty()) return

    val context = LocalContext.current
    val use24h = LocalUse24hClock.current ?: remember(context) { DateFormat.is24HourFormat(context) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (upcomingItem != null) {
            UpcomingGlanceCard(
                item = upcomingItem,
                nowMillis = nowMillis,
                use24h = use24h,
                onCardClick = {
                    when (upcomingItem) {
                        is UpcomingGlanceItem.Event -> onOpenCalendarEvent(upcomingItem)
                        is UpcomingGlanceItem.Task -> onOpenTimeline()
                    }
                },
                onCardLongClick = if (upcomingItem is UpcomingGlanceItem.Task) {
                    { onEditTask(upcomingItem.task) }
                } else {
                    null
                },
                onActionClick = {
                    when (upcomingItem) {
                        is UpcomingGlanceItem.Task -> onCompleteUpcomingTask(upcomingItem.task)
                        is UpcomingGlanceItem.Event -> onOpenCalendarEvent(upcomingItem)
                    }
                },
            )
        }

        if (visibleTodoTasks.isNotEmpty()) {
            TodoGlanceCard(
                tasks = visibleTodoTasks,
                nowMillis = nowMillis,
                use24h = use24h,
                inCarousel = inCarousel,
                onToggleTask = onToggleTask,
                onEditTask = onEditTask,
                onAddTask = onAddTask,
                onClearDoneTasks = onClearDoneTasks,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UpcomingGlanceCard(
    item: UpcomingGlanceItem,
    nowMillis: Long,
    use24h: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: (() -> Unit)?,
    onActionClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val locale = rememberAppLocale()
    val labels = rememberScheduleLabels()
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (item.isDueNow) GlanceBorderHighlight else GlanceCardBorder
    val borderWidth = if (item.isDueNow) 1.25.dp else 1.dp

    val prefix = if (item.isDueNow) {
        stringResource(R.string.glance_now_badge)
    } else {
        stringResource(R.string.glance_up_next_badge)
    }
    val timeBadge = ScheduleTime.formatShortBadge(
        timeMillis = item.startMillis,
        allDay = false,
        use24h = use24h,
        labels = labels,
        nowMillis = nowMillis,
        locale = locale,
    )
    val countdown = ScheduleTime.formatCountdown(
        targetMillis = item.startMillis,
        labels = labels,
        nowMillis = nowMillis,
        locale = locale,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .homeControlSurface(
                fill = GlanceCardBackground,
                rim = borderColor,
                shape = shape,
                state = if (item.isDueNow) HomeControlState.Lit else HomeControlState.Idle,
                rimWidth = borderWidth,
            )
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = if (onCardLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCardLongClick()
                    }
                } else {
                    null
                },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = HomeTextColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "$prefix  ·  $timeBadge",
                    style = MaterialTheme.typography.labelMedium,
                    color = HomeTextColorDim,
                    letterSpacing = 0.6.sp,
                )
            }
            Text(
                text = countdown,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (item.isDueNow) FontWeight.SemiBold else FontWeight.Medium,
                color = if (item.isDueNow) HomeTextColor else HomeTextColorDim,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = HomeTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(10.dp))

            val isDueTask = item.isDueNow && item is UpcomingGlanceItem.Task
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (isDueTask) 0.14f else 0.08f))
                    .border(
                        width = 1.2.dp,
                        color = Color.White.copy(alpha = if (isDueTask) 0.78f else 0.22f),
                        shape = CircleShape,
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onActionClick()
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (item) {
                    is UpcomingGlanceItem.Task -> Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = stringResource(R.string.glance_mark_done_cd),
                        tint = HomeTextColor,
                        modifier = Modifier.size(18.dp),
                    )
                    is UpcomingGlanceItem.Event -> Icon(
                        painter = painterResource(R.drawable.ic_open_in_new),
                        contentDescription = null,
                        tint = HomeTextColorDim,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoGlanceCard(
    tasks: List<TodoTask>,
    nowMillis: Long,
    use24h: Boolean,
    inCarousel: Boolean,
    onToggleTask: (TodoTask) -> Unit,
    onEditTask: (TodoTask) -> Unit,
    onAddTask: () -> Unit,
    onClearDoneTasks: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val locale = rememberAppLocale()
    val labels = rememberScheduleLabels()
    val shape = RoundedCornerShape(18.dp)
    val doneCount = tasks.count { it.isDone }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .homeControlSurface(fill = GlanceCardBackground, rim = GlanceCardBorder, shape = shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_checklist),
                    contentDescription = null,
                    tint = HomeTextColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (tasks.size > 4) {
                        "${stringResource(R.string.glance_todo_title)} · ${tasks.size}"
                    } else {
                        stringResource(R.string.glance_todo_title)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = HomeTextColorDim,
                    letterSpacing = 0.8.sp,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (doneCount > 0) {
                    Text(
                        text = stringResource(R.string.glance_clear_done, doneCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = HomeTextColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearDoneTasks)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onAddTask),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.glance_add_todo_cd),
                        tint = HomeTextColorDim,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (inCarousel) Modifier
                    else Modifier
                        .heightIn(max = 152.dp)
                        .verticalScroll(scrollState)
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            tasks.forEach { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTask(task)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEditTask(task)
                            },
                        )
                        .padding(vertical = 5.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(
                            if (task.isDone) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_unchecked
                        ),
                        contentDescription = null,
                        tint = if (task.isDone) HomeTextColorDim.copy(alpha = 0.6f) else HomeTextColorDim,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = task.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (task.isDone) HomeTextColorDim.copy(alpha = 0.6f) else HomeTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (task.scheduledAt != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ScheduleTime.formatShortBadge(
                                timeMillis = task.scheduledAt,
                                allDay = task.allDay,
                                use24h = use24h,
                                labels = labels,
                                nowMillis = nowMillis,
                                locale = locale,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (task.isDone) {
                                HomeTextColorDim.copy(alpha = 0.45f)
                            } else {
                                HomeTextColor.copy(alpha = 0.85f)
                            },
                        )
                    }
                }
            }
        }
    }
}
