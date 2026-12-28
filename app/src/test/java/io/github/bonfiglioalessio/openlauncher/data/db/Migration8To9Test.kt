package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_10_11
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_11_12
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_5_6
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_6_7
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_7_8
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_8_9
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_9_10
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration8To9Test {

    @Test
    fun `migrate 8 to 9 keeps favorites and folders and adds a profile-scoped home_shortcuts table`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_8_9_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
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
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        rawDb.execSQL(
            "INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString) VALUES (0, 'com.whatsapp', NULL, 'WhatsApp', '0')"
        )
        rawDb.execSQL("INSERT INTO home_folders (id, name, position) VALUES (1, 'Social', 1)")
        rawDb.execSQL(
            "INSERT INTO folder_apps (folderId, position, packageName, activityClassName, displayName, userHandleString) VALUES (1, 0, 'org.telegram.messenger', NULL, 'Telegram', '0')"
        )
        rawDb.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, OpenLauncherDatabase::class.java, dbName)
            .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            assertEquals(listOf("com.whatsapp"), roomDb.favoriteDao().getAllFavoritesOnce().map { it.packageName })
            assertEquals(listOf("Social"), roomDb.folderDao().getAllFoldersOnce().map { it.name })
            assertEquals(1, roomDb.folderDao().getAppsForFolder(1L).size)

            val dao = roomDb.homeShortcutDao()
            // Same package and shortcut id in two profiles must not collide.
            dao.upsert(HomeShortcut(2, "com.arlosoft.macrodroid", "macro_1", "Lights on", "0"))
            dao.upsert(HomeShortcut(3, "com.arlosoft.macrodroid", "macro_1", "Lights on", "10"))
            assertEquals(2, dao.getAllOnce().size)

            dao.delete("com.arlosoft.macrodroid", "macro_1", "10")
            assertEquals(listOf("0"), dao.getAllOnce().map { it.userHandleString })
            assertEquals(2, dao.maxPosition())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
