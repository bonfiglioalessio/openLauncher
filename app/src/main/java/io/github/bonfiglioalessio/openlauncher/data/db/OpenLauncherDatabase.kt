package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry

@Database(
    entities = [FavoriteApp::class, SearchHistoryEntry::class],
    version = 6,
    exportSchema = false,
)
abstract class OpenLauncherDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
