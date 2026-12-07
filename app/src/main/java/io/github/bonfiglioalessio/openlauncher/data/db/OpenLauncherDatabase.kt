package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask

@Database(
    entities = [FavoriteApp::class, SearchHistoryEntry::class, TodoTask::class],
    version = 7,
    exportSchema = false,
)
abstract class OpenLauncherDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun todoTaskDao(): TodoTaskDao
}
