package io.github.bonfiglioalessio.openlauncher.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.HomeShortcutDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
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

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS todo_tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                text TEXT NOT NULL,
                isDone INTEGER NOT NULL,
                scheduledAt INTEGER,
                allDay INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS home_folders (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                position INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS folder_apps (
                folderId INTEGER NOT NULL,
                position INTEGER NOT NULL,
                packageName TEXT NOT NULL,
                activityClassName TEXT,
                displayName TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0',
                PRIMARY KEY(folderId, packageName, userHandleString)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_folder_apps_folderId ON folder_apps(folderId)"
        )
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS home_shortcuts (
                position INTEGER NOT NULL,
                packageName TEXT NOT NULL,
                shortcutId TEXT NOT NULL,
                label TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0',
                PRIMARY KEY(packageName, shortcutId, userHandleString)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE home_folders ADD COLUMN placement TEXT NOT NULL DEFAULT 'home'"
        )
        db.execSQL("ALTER TABLE home_folders ADD COLUMN customIcon TEXT")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetId INTEGER")
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetPackageName TEXT")
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetUserSerial INTEGER")
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetHeight TEXT")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE home_shortcuts ADD COLUMN placement TEXT NOT NULL DEFAULT 'home'")
        db.execSQL("ALTER TABLE home_shortcuts ADD COLUMN customLabel TEXT")
        db.execSQL("ALTER TABLE home_shortcuts ADD COLUMN customIcon TEXT")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS folder_shortcuts (
                folderId INTEGER NOT NULL,
                position INTEGER NOT NULL,
                packageName TEXT NOT NULL,
                shortcutId TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0',
                PRIMARY KEY(folderId, packageName, shortcutId, userHandleString)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_folder_shortcuts_folderId ON folder_shortcuts(folderId)")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OpenLauncherDatabase {
        return Room.databaseBuilder(
            context,
            OpenLauncherDatabase::class.java,
            "openlauncher.db"
        )
            .addMigrations(
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
            )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideFavoriteDao(database: OpenLauncherDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun provideSearchHistoryDao(database: OpenLauncherDatabase): SearchHistoryDao = database.searchHistoryDao()

    @Provides
    fun provideTodoTaskDao(database: OpenLauncherDatabase): TodoTaskDao = database.todoTaskDao()

    @Provides
    fun provideFolderDao(database: OpenLauncherDatabase): FolderDao = database.folderDao()

    @Provides
    fun provideHomeShortcutDao(database: OpenLauncherDatabase): HomeShortcutDao = database.homeShortcutDao()
}
