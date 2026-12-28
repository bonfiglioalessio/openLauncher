package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.scoreAppSearchMatch
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.quickButtonActionLabel
import io.github.bonfiglioalessio.openlauncher.ui.components.quickButtonIconRes
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

private enum class QuickButtonSlot {
    TAP,
    SWIPE_UP,
    LONG_PRESS,
}

@Composable
internal fun formatQuickButtonActionLabel(
    action: QuickButtonAction,
    apps: List<AppInfo>,
): String {
    val resolvedApp = if (action is QuickButtonAction.LaunchApp) {
        apps.firstOrNull { it.appKey == action.appKey }
    } else {
        null
    }
    return quickButtonActionLabel(action, resolvedApp)
}

@Composable
fun EditQuickButtonSheet(
    showQuickButton: Boolean,
    tapAction: QuickButtonAction,
    swipeUpAction: QuickButtonAction,
    longPressAction: QuickButtonAction,
    apps: List<AppInfo>,
    isAccessibilityEnabled: Boolean,
    onShowQuickButtonChange: (Boolean) -> Unit,
    onTapActionChange: (QuickButtonAction) -> Unit,
    onSwipeUpActionChange: (QuickButtonAction) -> Unit,
    onLongPressActionChange: (QuickButtonAction) -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingSlot by remember { mutableStateOf<QuickButtonSlot?>(null) }
    val selectableApps = remember(apps) { apps.filterNot { it.isPrivateSpace } }

    val activeSlot = pickingSlot
    if (activeSlot == null) {
        QuickButtonOverviewContent(
            showQuickButton = showQuickButton,
            tapAction = tapAction,
            swipeUpAction = swipeUpAction,
            longPressAction = longPressAction,
            apps = selectableApps,
            isAccessibilityEnabled = isAccessibilityEnabled,
            onShowQuickButtonChange = onShowQuickButtonChange,
            onPickTap = { pickingSlot = QuickButtonSlot.TAP },
            onPickSwipeUp = { pickingSlot = QuickButtonSlot.SWIPE_UP },
            onPickLongPress = { pickingSlot = QuickButtonSlot.LONG_PRESS },
            onOpenAccessibilityDisclosure = onOpenAccessibilityDisclosure,
            onDismiss = onDismiss,
            modifier = modifier,
        )
    } else {
        val currentSelection = when (activeSlot) {
            QuickButtonSlot.TAP -> tapAction
            QuickButtonSlot.SWIPE_UP -> swipeUpAction
            QuickButtonSlot.LONG_PRESS -> longPressAction
        }
        val title = when (activeSlot) {
            QuickButtonSlot.TAP -> stringResource(R.string.quick_button_pick_tap)
            QuickButtonSlot.SWIPE_UP -> stringResource(R.string.quick_button_pick_swipe_up)
            QuickButtonSlot.LONG_PRESS -> stringResource(R.string.quick_button_pick_long_press)
        }
        QuickButtonActionPickerContent(
            title = title,
            selectedAction = currentSelection,
            includeEditQuickButton = activeSlot == QuickButtonSlot.LONG_PRESS,
            apps = selectableApps,
            onBack = { pickingSlot = null },
            onSelect = { chosen ->
                when (activeSlot) {
                    QuickButtonSlot.TAP -> onTapActionChange(chosen)
                    QuickButtonSlot.SWIPE_UP -> onSwipeUpActionChange(chosen)
                    QuickButtonSlot.LONG_PRESS -> onLongPressActionChange(chosen)
                }
                pickingSlot = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    chosen == QuickButtonAction.LockScreen &&
                    !isAccessibilityEnabled
                ) {
                    onOpenAccessibilityDisclosure()
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
private fun QuickButtonOverviewContent(
    showQuickButton: Boolean,
    tapAction: QuickButtonAction,
    swipeUpAction: QuickButtonAction,
    longPressAction: QuickButtonAction,
    apps: List<AppInfo>,
    isAccessibilityEnabled: Boolean,
    onShowQuickButtonChange: (Boolean) -> Unit,
    onPickTap: () -> Unit,
    onPickSwipeUp: () -> Unit,
    onPickLongPress: () -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tapApp = (tapAction as? QuickButtonAction.LaunchApp)?.let { target ->
        apps.firstOrNull { it.appKey == target.appKey }
    }
    val swipeApp = (swipeUpAction as? QuickButtonAction.LaunchApp)?.let { target ->
        apps.firstOrNull { it.appKey == target.appKey }
    }
    val longPressApp = (longPressAction as? QuickButtonAction.LaunchApp)?.let { target ->
        apps.firstOrNull { it.appKey == target.appKey }
    }
    val needsAccessibility = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        showQuickButton &&
        (
            tapAction.requiresAccessibility ||
                swipeUpAction.requiresAccessibility ||
                longPressAction.requiresAccessibility
            ) &&
        !isAccessibilityEnabled

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_quick_button_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_done),
                    color = SheetInk,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onShowQuickButtonChange(!showQuickButton) }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.settings_show_quick_button),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SheetInk,
                )
                Text(
                    text = stringResource(R.string.settings_show_quick_button_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.62f),
                )
            }
            Switch(
                checked = showQuickButton,
                onCheckedChange = onShowQuickButtonChange,
            )
        }

        if (showQuickButton) {
            HorizontalDivider(
                color = SheetInk.copy(alpha = 0.10f),
                modifier = Modifier.padding(vertical = 8.dp),
            )

            QuickButtonSlotRow(
                title = stringResource(R.string.quick_button_tap),
                action = tapAction,
                resolvedApp = tapApp,
                onClick = onPickTap,
            )
            QuickButtonSlotRow(
                title = stringResource(R.string.quick_button_swipe_up),
                action = swipeUpAction,
                resolvedApp = swipeApp,
                onClick = onPickSwipeUp,
            )
            QuickButtonSlotRow(
                title = stringResource(R.string.quick_button_long_press),
                action = longPressAction,
                resolvedApp = longPressApp,
                onClick = onPickLongPress,
            )

            if (needsAccessibility) {
                HorizontalDivider(
                    color = SheetInk.copy(alpha = 0.10f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAccessibilityDisclosure)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock),
                        contentDescription = null,
                        tint = SheetInk,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_enable_accessibility),
                            style = MaterialTheme.typography.bodyLarge,
                            color = SheetInk,
                        )
                        Text(
                            text = stringResource(R.string.settings_enable_accessibility_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = SheetInk.copy(alpha = 0.62f),
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = SheetInk.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun QuickButtonSlotRow(
    title: String,
    action: QuickButtonAction,
    resolvedApp: AppInfo?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (action is QuickButtonAction.LaunchApp && resolvedApp != null) {
            AppIcon(app = resolvedApp, size = 24.dp)
        } else {
            Icon(
                painter = painterResource(quickButtonIconRes(action)),
                contentDescription = null,
                tint = SheetInk.copy(alpha = if (action == QuickButtonAction.None) 0.45f else 0.85f),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = SheetInk,
            )
            Text(
                text = quickButtonActionLabel(action, resolvedApp),
                style = MaterialTheme.typography.bodySmall,
                color = SheetInk.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = SheetInk.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun QuickButtonActionPickerContent(
    title: String,
    selectedAction: QuickButtonAction,
    includeEditQuickButton: Boolean,
    apps: List<AppInfo>,
    onBack: (() -> Unit)?,
    onSelect: (QuickButtonAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val trimmedQuery = query.trim()

    val builtInOptions = remember(includeEditQuickButton) {
        QuickButtonAction.builtInActions.filterNot {
            (it == QuickButtonAction.LockScreen && Build.VERSION.SDK_INT < Build.VERSION_CODES.P) ||
                (!includeEditQuickButton && it == QuickButtonAction.EditQuickButton)
        }
    }

    val displayedApps = remember(trimmedQuery, apps) {
        if (trimmedQuery.isEmpty()) {
            apps
        } else {
            val normalizedQuery = normalizeAppLabel(trimmedQuery)
            apps.mapNotNull { app ->
                val score = scoreAppSearchMatch(
                    appLabel = app.appLabel,
                    normalizedLabel = app.normalizedLabel,
                    rawQuery = trimmedQuery,
                    normalizedQuery = normalizedQuery,
                )
                if (score > 0) score to app else null
            }
                .sortedWith(compareByDescending<Pair<Int, AppInfo>> { it.first }.thenBy { it.second })
                .map { it.second }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .imePadding()
            .padding(horizontal = 22.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                        tint = SheetInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SheetInk,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SheetInk.copy(alpha = 0.08f))
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = SheetInk.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.5f),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = SheetInk),
                    cursorBrush = SolidColor(SheetInk),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { query = "" },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_clear),
                        tint = SheetInk.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (trimmedQuery.isEmpty()) {
                items(
                    items = builtInOptions,
                    key = { "builtin_${it.toStorageValue()}" },
                ) { action ->
                    val isSelected = selectedAction == action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(action) }
                            .padding(vertical = 11.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(quickButtonIconRes(action)),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = if (action == QuickButtonAction.None) 0.45f else 0.85f),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = quickButtonActionLabel(action, null),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = SheetInk,
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                        )
                        Text(
                            text = if (isSelected) "✓" else "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SheetInk,
                        )
                    }
                }
                item(key = "__divider__") {
                    HorizontalDivider(
                        color = SheetInk.copy(alpha = 0.10f),
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }

            items(
                items = displayedApps,
                key = { it.appKey },
            ) { app ->
                val isSelected = selectedAction == QuickButtonAction.LaunchApp(app.appKey)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(QuickButtonAction.LaunchApp(app.appKey)) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app = app, size = 28.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = app.appLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = SheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    Text(
                        text = if (isSelected) "✓" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SheetInk,
                    )
                }
            }

            if (trimmedQuery.isNotEmpty() && displayedApps.isEmpty()) {
                item(key = "__empty__") {
                    Text(
                        text = stringResource(R.string.swipe_action_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SheetInk.copy(alpha = 0.62f),
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
                    )
                }
            }
        }
    }
}
