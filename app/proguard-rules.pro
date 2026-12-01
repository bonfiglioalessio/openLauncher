# Keep NotificationListenerService and Room entities/database
-keep class com.ykatchou.ylauncher.service.MediaNotificationListener { *; }
-keep class com.ykatchou.ylauncher.data.db.** { *; }
-keep class com.ykatchou.ylauncher.data.model.FavoriteApp { *; }
-keep class com.ykatchou.ylauncher.data.model.SearchHistoryEntry { *; }

# Reflection used for StatusBarManager.expandNotificationsPanel
-dontwarn android.app.StatusBarManager
