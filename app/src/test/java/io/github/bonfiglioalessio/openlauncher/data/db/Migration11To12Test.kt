package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_11_12
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration11To12Test {

    @Test
    fun `migrate 11 to 12 keeps shortcuts with home placement and adds folder_shortcuts table`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_11_12_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE favorite_apps (
                                position INTEGER NOT NULL PRIMARY KEY,
                                packageName TEXT NOT NULL,
                                activityClassName TEXT,
                                displayName TEXT NOT NULL,
                                userHandleString TEXT NOT NULL DEFAULT '0'
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE search_history (
                                appKey TEXT NOT NULL PRIMARY KEY,
                                packageName TEXT NOT NULL,
                                activityClassName TEXT,
                                userHandleString TEXT NOT NULL DEFAULT '0',
                                searchCount INTEGER NOT NULL DEFAULT 1,
                                lastSearchedAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE todo_tasks (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                text TEXT NOT NULL,
                                isDone INTEGER NOT NULL,
                                scheduledAt INTEGER,
                                allDay INTEGER NOT NULL,
                                createdAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "CREATE TABLE home_folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, position INTEGER NOT NULL, placement TEXT NOT NULL DEFAULT 'home', " +
                                "customIcon TEXT, widgetId INTEGER, widgetPackageName TEXT, widgetUserSerial INTEGER, widgetHeight TEXT)"
                        )
                        db.execSQL(
                            "CREATE TABLE folder_apps (folderId INTEGER NOT NULL, position INTEGER NOT NULL, packageName TEXT NOT NULL, " +
                                "activityClassName TEXT, displayName TEXT NOT NULL, userHandleString TEXT NOT NULL DEFAULT '0', " +
                                "PRIMARY KEY(folderId, packageName, userHandleString))"
                        )
                        db.execSQL("CREATE INDEX index_folder_apps_folderId ON folder_apps(folderId)")
                        db.execSQL(
                            "CREATE TABLE home_shortcuts (position INTEGER NOT NULL, packageName TEXT NOT NULL, " +
                                "shortcutId TEXT NOT NULL, label TEXT NOT NULL, userHandleString TEXT NOT NULL DEFAULT '0', " +
                                "PRIMARY KEY(packageName, shortcutId, userHandleString))"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        rawDb.execSQL("INSERT INTO home_folders (id, name, position, placement) VALUES (1, 'Web', 0, 'home')")
        rawDb.execSQL("INSERT INTO home_shortcuts (position, packageName, shortcutId, label, userHandleString) VALUES (1, 'com.android.chrome', 'pwa_1', 'Docs', '0')")
        rawDb.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, OpenLauncherDatabase::class.java, dbName)
            .addMigrations(MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            val shortcuts = roomDb.homeShortcutDao().getAllOnce()
            assertEquals(1, shortcuts.size)
            assertEquals("Docs", shortcuts[0].label)
            assertEquals(ShortcutPlacement.HOME.id, shortcuts[0].placement)
            assertNull(shortcuts[0].customLabel)
            assertNull(shortcuts[0].customIcon)

            roomDb.homeShortcutDao().updatePlacement("com.android.chrome", "pwa_1", "0", ShortcutPlacement.BOTH.id)
            roomDb.homeShortcutDao().updateCustomLabel("com.android.chrome", "pwa_1", "0", "My Docs")
            roomDb.homeShortcutDao().updateCustomIcon("com.android.chrome", "pwa_1", "0", "outline:FOLDER_FILES")
            roomDb.folderDao().upsertFolderShortcuts(
                listOf(
                    FolderShortcut(
                        folderId = 1L,
                        position = 0,
                        packageName = "com.android.chrome",
                        shortcutId = "pwa_1",
                        userHandleString = "0",
                    )
                )
            )

            val updated = roomDb.homeShortcutDao().getAllOnce().single()
            assertEquals(ShortcutPlacement.BOTH, updated.resolvedPlacement)
            assertEquals("My Docs", updated.customLabel)
            assertEquals("outline:FOLDER_FILES", updated.customIcon)
            assertEquals(1, roomDb.folderDao().getAllFolderShortcutsOnce().size)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
