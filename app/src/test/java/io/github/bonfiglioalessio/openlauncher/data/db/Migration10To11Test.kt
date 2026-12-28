package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_10_11
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_11_12
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration10To11Test {

    @Test
    fun `migrate 10 to 11 keeps folders, defaults widget columns to null, and persists folder widget updates`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_10_11_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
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
                            "CREATE TABLE home_folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, position INTEGER NOT NULL, placement TEXT NOT NULL DEFAULT 'home', customIcon TEXT)"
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
        rawDb.execSQL("INSERT INTO home_folders (id, name, position, placement, customIcon) VALUES (1, 'Social', 0, 'home', NULL)")
        rawDb.execSQL("INSERT INTO home_folders (id, name, position, placement, customIcon) VALUES (2, 'Tools', 1, 'drawer', 'outline:FOLDER_FILES')")
        rawDb.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, OpenLauncherDatabase::class.java, dbName)
            .addMigrations(MIGRATION_10_11, MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            val folders = roomDb.folderDao().getAllFoldersOnce()
            assertEquals(listOf("Social", "Tools"), folders.map { it.name })
            assertEquals(listOf("home", "drawer"), folders.map { it.placement })
            assertEquals(listOf(null, "outline:FOLDER_FILES"), folders.map { it.customIcon })
            assertEquals(listOf(null, null), folders.map { it.storedWidget })

            roomDb.folderDao().updateFolderWidget(
                folderId = 2L,
                widgetId = 42,
                packageName = "com.weather.app",
                userSerial = 0L,
                widgetHeight = WidgetCarouselHeight.LARGE.id,
            )
            val updated = roomDb.folderDao().getFolderById(2L)!!
            assertEquals(42, updated.storedWidget?.appWidgetId)
            assertEquals("com.weather.app", updated.storedWidget?.packageName)
            assertEquals(WidgetCarouselHeight.LARGE, updated.resolvedWidgetHeight)

            roomDb.folderDao().updateFolderWidgetHeight(2L, WidgetCarouselHeight.COMPACT.id)
            assertEquals(WidgetCarouselHeight.COMPACT, roomDb.folderDao().getFolderById(2L)!!.resolvedWidgetHeight)

            roomDb.folderDao().updateFolderWidget(2L, null, null, null, null)
            assertNull(roomDb.folderDao().getFolderById(2L)!!.storedWidget)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
