package com.ykatchou.ylauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ykatchou.ylauncher.data.model.FavoriteApp
import com.ykatchou.ylauncher.data.model.SearchHistoryEntry

@Database(
    entities = [FavoriteApp::class, SearchHistoryEntry::class],
    version = 6,
    exportSchema = false,
)
abstract class YLauncherDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
