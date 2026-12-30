package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.HomeSwipeDirection
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode

@Composable
internal fun GesturesPage(ui: SettingsUi) {
    SectionHeader(SettingsSection.GESTURES)
    HomeSwipeDirection.entries.forEach { direction -> SwipeRow(ui, direction) }
    DoubleTapLockRows(ui)

    SectionDivider()
    SectionHeader(SettingsSection.QUICK_ACTIONS)
    QuickButtonRow(ui)
    QuickChipsRow(ui)
    BottomBarRow(ui)
    AssistantAppRow(ui)
}

@Composable
private fun SwipeRow(ui: SettingsUi, direction: HomeSwipeDirection) {
    SettingsAction(
        setting = direction.setting,
        subtitle = formatQuickButtonActionLabel(ui.homePrefs.resolvedSwipe(direction), ui.appList),
        onClick = { ui.open(SettingsSheet.Swipe(direction)) },
    )
}

@Composable
private fun DoubleTapLockRows(ui: SettingsUi) {
    if (isAvailable(Setting.DOUBLE_TAP_LOCK)) {
        SettingsToggle(
            setting = Setting.DOUBLE_TAP_LOCK,
            checked = ui.homePrefs.doubleTapToLock,
            onCheckedChange = ui::setDoubleTapToLock,
        )
        if (ui.accessibilityMissing) {
            SettingsAction(
                setting = Setting.ENABLE_ACCESSIBILITY,
                onClick = { ui.open(SettingsSheet.AccessibilityDisclosure) },
            )
        }
    }
}

@Composable
private fun QuickButtonRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val tap = prefs.resolvedQuickButtonTap
    val swipeUp = prefs.resolvedQuickButtonSwipeUp
    val longPress = prefs.resolvedQuickButtonLongPress
    val tapLabel = formatQuickButtonActionLabel(tap, ui.appList)
    val swipeUpLabel = formatQuickButtonActionLabel(swipeUp, ui.appList)
    val longPressLabel = formatQuickButtonActionLabel(longPress, ui.appList)
    val parts = buildList {
        if (tap != QuickButtonAction.None) add(tapLabel)
        if (swipeUp != QuickButtonAction.None) add("↑ $swipeUpLabel")
        // Long press edits the button unless it was given another action: nothing to report.
        if (longPress != QuickButtonAction.None && longPress != QuickButtonAction.EditQuickButton) {
            add(longPressLabel)
        }
    }
    SettingsAction(
        setting = Setting.QUICK_BUTTON,
        subtitle = if (!prefs.showQuickButton || parts.isEmpty()) {
            stringResource(R.string.settings_off)
        } else {
            parts.joinToString(" · ")
        },
        onClick = { ui.open(SettingsSheet.EditQuickButton) },
    )
}

@Composable
private fun QuickChipsRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    SettingsAction(
        setting = Setting.QUICK_CHIPS,
        subtitle = if (!prefs.showQuickChips) {
            stringResource(R.string.settings_off)
        } else {
            pluralStringResource(
                R.plurals.settings_quick_chips_on_summary,
                prefs.quickChips.size,
                prefs.quickChips.size,
            )
        },
        onClick = { ui.open(SettingsSheet.EditQuickChips) },
    )
}

@Composable
private fun BottomBarRow(ui: SettingsUi) {
    SettingsAction(
        setting = Setting.BOTTOM_BAR,
        subtitle = when (ui.bottomBarMode) {
            BottomBarMode.NONE -> stringResource(R.string.bottom_bar_off)
            BottomBarMode.SEARCH -> stringResource(R.string.bottom_bar_search)
            BottomBarMode.GEMINI -> stringResource(R.string.bottom_bar_gemini)
        },
        onClick = { ui.open(SettingsSheet.BottomBar) },
    )
}

/** Shown while something opens the assistant: the bottom bar, or a gesture bound to it. */
@Composable
private fun AssistantAppRow(ui: SettingsUi) {
    val prefs = ui.homePrefs
    val assistantIsReachable = ui.bottomBarMode != BottomBarMode.NONE ||
        QuickButtonAction.Assistant in prefs.gestureActions
    if (assistantIsReachable) {
        SettingsAction(
            setting = Setting.ASSISTANT_APP,
            subtitle = prefs.assistantAppKey?.let(ui::appLabel) ?: ui.assistantSearchEngine.label,
            onClick = { ui.open(SettingsSheet.AssistantApp) },
        )
    }
}
