# Keep NotificationListenerService, AccessibilityService, and Room entities/database
-keep class io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener { *; }
-keep class io.github.bonfiglioalessio.openlauncher.service.ScreenLockAccessibilityService { *; }
-keep class io.github.bonfiglioalessio.openlauncher.service.StandbyDreamService { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.db.** { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.model.TodoTask { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.model.FolderApp { *; }
-keep class io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut { *; }

# Reflection used for StatusBarManager.expandNotificationsPanel
-dontwarn android.app.StatusBarManager
