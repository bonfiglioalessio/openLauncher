package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask

@Database(
    entities = [
        FavoriteApp::class,
        SearchHistoryEntry::class,
        TodoTask::class,
        HomeFolder::class,
        FolderApp::class,
        FolderShortcut::class,
        HomeShortcut::class,
    ],
    version = 12,
    exportSchema = false,
)
abstract class OpenLauncherDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun todoTaskDao(): TodoTaskDao
    abstract fun folderDao(): FolderDao
    abstract fun homeShortcutDao(): HomeShortcutDao
}
