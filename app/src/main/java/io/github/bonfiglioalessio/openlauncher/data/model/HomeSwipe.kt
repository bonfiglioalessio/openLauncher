package io.github.bonfiglioalessio.openlauncher.data.model

enum class HomeSwipeDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT,
}

/**
 * Reads a stored Home swipe action, or null when the direction was never configured (or holds
 * something unknown) and must follow [defaultHomeSwipeAction].
 */
fun parseHomeSwipeAction(raw: String?): QuickButtonAction? =
    // Editing the Quick button is only offered on the button itself, so it doubles as "not set" here.
    QuickButtonAction.fromStorageValue(raw, default = QuickButtonAction.EditQuickButton)
        .takeUnless { it == QuickButtonAction.EditQuickButton }

/** Up opens Search, down the notification shade, and swiping away from the alphabet rail All apps. */
fun defaultHomeSwipeAction(direction: HomeSwipeDirection, leftHandMode: Boolean): QuickButtonAction =
    when (direction) {
        HomeSwipeDirection.UP -> QuickButtonAction.Search
        HomeSwipeDirection.DOWN -> QuickButtonAction.ExpandNotifications
        HomeSwipeDirection.LEFT -> if (leftHandMode) QuickButtonAction.None else QuickButtonAction.AllApps
        HomeSwipeDirection.RIGHT -> if (leftHandMode) QuickButtonAction.AllApps else QuickButtonAction.None
    }
