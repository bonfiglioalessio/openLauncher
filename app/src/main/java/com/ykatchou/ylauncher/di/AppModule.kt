package com.ykatchou.ylauncher.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ykatchou.ylauncher.data.db.FavoriteDao
import com.ykatchou.ylauncher.data.db.SearchHistoryDao
import com.ykatchou.ylauncher.data.db.YLauncherDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS favorite_apps_new (
                position INTEGER NOT NULL PRIMARY KEY,
                packageName TEXT NOT NULL,
                activityClassName TEXT,
                displayName TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0'
            )
            """.trimIndent()
        )

        val kept = mutableListOf<Triple<String, String?, Pair<String, String>>>()
        db.query(
            """
            SELECT packageName, activityClassName, displayName,
                   CASE WHEN userHandleString = '' THEN '0' ELSE userHandleString END
            FROM favorite_apps
            WHERE folderId IS NULL
              AND panelId = (SELECT MIN(panelId) FROM favorite_apps WHERE folderId IS NULL)
            ORDER BY position ASC
            """.trimIndent()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val pkg = cursor.getString(0)
                val activity = if (cursor.isNull(1)) null else cursor.getString(1)
                val name = cursor.getString(2)
                val userStr = cursor.getString(3)
                kept.add(Triple(pkg, activity, name to userStr))
            }
        }

        kept.forEachIndexed { index, (pkg, activity, nameAndUser) ->
            db.execSQL(
                "INSERT INTO favorite_apps_new (position, packageName, activityClassName, displayName, userHandleString) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any?>(index, pkg, activity, nameAndUser.first, nameAndUser.second),
            )
        }

        db.execSQL("DROP TABLE IF EXISTS favorite_apps")
        db.execSQL("ALTER TABLE favorite_apps_new RENAME TO favorite_apps")
        db.execSQL("DROP TABLE IF EXISTS folder_apps")
        db.execSQL("DROP TABLE IF EXISTS folders")
        db.execSQL("DROP TABLE IF EXISTS panels")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS search_history (
                appKey TEXT NOT NULL PRIMARY KEY,
                packageName TEXT NOT NULL,
                activityClassName TEXT,
                userHandleString TEXT NOT NULL DEFAULT '0',
                searchCount INTEGER NOT NULL DEFAULT 1,
                lastSearchedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): YLauncherDatabase {
        return Room.databaseBuilder(
            context,
            YLauncherDatabase::class.java,
            "ylauncher.db"
        )
            .addMigrations(MIGRATION_5_6)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideFavoriteDao(database: YLauncherDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun provideSearchHistoryDao(database: YLauncherDatabase): SearchHistoryDao = database.searchHistoryDao()
}
