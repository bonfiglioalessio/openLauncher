package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration6To7Test {

    @Test
    fun `migrate 6 to 7 preserves existing tables and creates valid todo_tasks Room schema`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_6_7_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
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
            "INSERT INTO search_history (appKey, packageName, activityClassName, userHandleString, searchCount, lastSearchedAt) VALUES ('com.spotify|0', 'com.spotify', NULL, '0', 3, 12345)"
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

            val taskDao = roomDb.todoTaskDao()
            val id1 = taskDao.insert(TodoTask(text = "Unscheduled task", createdAt = 100L))
            val id2 = taskDao.insert(TodoTask(text = "Meet Mr.Wick", scheduledAt = 500L, allDay = false, createdAt = 200L))
            taskDao.setDone(id1, true)

            val all = taskDao.observeAll().first()
            assertEquals(2, all.size)
            assertEquals(id2, all[0].id)
            assertFalse(all[0].isDone)
            assertEquals(500L, all[0].scheduledAt)
            assertEquals(id1, all[1].id)
            assertTrue(all[1].isDone)

            taskDao.deleteAllDone()
            val remaining = taskDao.observeAll().first()
            assertEquals(listOf(id2), remaining.map { it.id })
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
