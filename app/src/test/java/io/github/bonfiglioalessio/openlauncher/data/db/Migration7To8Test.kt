package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_10_11
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_11_12
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_5_6
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_6_7
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_7_8
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_8_9
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_9_10
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration7To8Test {

    @Test
    fun `migrate 7 to 8 preserves favorites and todos while adding valid home_folders and folder_apps schema`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_7_8_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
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
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        rawDb.execSQL(
            "INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString) VALUES (0, 'com.whatsapp', NULL, 'WhatsApp', '0')"
        )
        rawDb.execSQL(
            "INSERT INTO todo_tasks (id, text, isDone, scheduledAt, allDay, createdAt) VALUES (1, 'Pay bills', 0, NULL, 1, 100)"
        )
        rawDb.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, OpenLauncherDatabase::class.java, dbName)
            .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            val favs = roomDb.favoriteDao().getAllFavoritesOnce()
            assertEquals(1, favs.size)
            assertEquals("com.whatsapp", favs[0].packageName)

            val todos = roomDb.todoTaskDao().observeAll().first()
            assertEquals(1, todos.size)
            assertEquals("Pay bills", todos[0].text)

            val folderDao = roomDb.folderDao()
            val folderId = folderDao.insertFolder(HomeFolder(name = "Social", position = 1))
            folderDao.upsertFolderApps(
                listOf(
                    FolderApp(folderId = folderId, position = 0, packageName = "org.telegram.messenger", displayName = "Telegram", userHandleString = "0"),
                )
            )
            val loadedFolders = folderDao.getAllFoldersOnce()
            assertEquals(1, loadedFolders.size)
            assertEquals("Social", loadedFolders[0].name)
            assertEquals(1, folderDao.getAppsForFolder(folderId).size)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
