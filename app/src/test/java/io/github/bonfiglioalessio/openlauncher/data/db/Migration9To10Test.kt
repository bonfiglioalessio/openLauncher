package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_10_11
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_11_12
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_9_10
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration9To10Test {

    @Test
    fun `migrate 9 to 10 keeps folders, defaults placement to home and customIcon to null`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_9_10_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(9) {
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
                            "CREATE TABLE home_folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, position INTEGER NOT NULL)"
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
        rawDb.execSQL("INSERT INTO home_folders (id, name, position) VALUES (1, 'Social', 0)")
        rawDb.execSQL("INSERT INTO home_folders (id, name, position) VALUES (2, 'Games', 1)")
        rawDb.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, OpenLauncherDatabase::class.java, dbName)
            .addMigrations(MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            val folders = roomDb.folderDao().getAllFoldersOnce()
            assertEquals(listOf("Social", "Games"), folders.map { it.name })
            assertEquals(listOf("home", "home"), folders.map { it.placement })
            assertEquals(listOf(null, null), folders.map { it.customIcon })

            roomDb.folderDao().updateFolderPlacement(2L, "drawer")
            assertEquals(
                listOf("home", "drawer"),
                roomDb.folderDao().getAllFoldersOnce().map { it.placement },
            )

            roomDb.folderDao().updateFolderCustomIcon(2L, "outline:FOLDER_FILES")
            assertEquals(
                listOf(null, "outline:FOLDER_FILES"),
                roomDb.folderDao().getAllFoldersOnce().map { it.customIcon },
            )
            roomDb.folderDao().updateFolderCustomIcon(2L, null)
            assertEquals(
                listOf(null, null),
                roomDb.folderDao().getAllFoldersOnce().map { it.customIcon },
            )
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
