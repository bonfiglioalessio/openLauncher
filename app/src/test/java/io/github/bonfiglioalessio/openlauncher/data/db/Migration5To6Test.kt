package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_5_6
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration5To6Test {

    @Test
    fun `migrate 5 to 6 preserves lowest panel non-folder favorites, drops legacy tables, and creates search_history`() {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE panels (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, position INTEGER NOT NULL, enabled INTEGER NOT NULL DEFAULT 1)")
                        db.execSQL("CREATE TABLE folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, iconEmoji TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE folder_apps (folderId INTEGER NOT NULL, packageName TEXT NOT NULL, activityClassName TEXT, displayName TEXT NOT NULL, userHandleString TEXT NOT NULL DEFAULT '', position INTEGER NOT NULL, PRIMARY KEY(folderId, packageName))")
                        db.execSQL(
                            """
                            CREATE TABLE favorite_apps (
                                position INTEGER NOT NULL PRIMARY KEY,
                                packageName TEXT NOT NULL,
                                activityClassName TEXT,
                                displayName TEXT NOT NULL,
                                userHandleString TEXT NOT NULL DEFAULT '',
                                folderId INTEGER,
                                iconEmoji TEXT,
                                panelId INTEGER NOT NULL DEFAULT 0,
                                FOREIGN KEY(panelId) REFERENCES panels(id) ON DELETE CASCADE
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val db = helper.writableDatabase
        try {
            db.setForeignKeyConstraintsEnabled(true)
            db.execSQL("INSERT INTO panels (id, name, position, enabled) VALUES (0, 'Perso', 0, 1)")
            db.execSQL("INSERT INTO panels (id, name, position, enabled) VALUES (1, 'Pro', 1, 1)")
            db.execSQL("INSERT INTO folders (id, name, iconEmoji) VALUES (1, 'Tools', '🔧')")
            db.execSQL("INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString, folderId, iconEmoji, panelId) VALUES (0, 'com.whatsapp', 'com.whatsapp.Main', 'WhatsApp', '', NULL, NULL, 0)")
            db.execSQL("INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString, folderId, iconEmoji, panelId) VALUES (1, 'folder:1', NULL, 'Tools', '', 1, '🔧', 0)")
            db.execSQL("INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString, folderId, iconEmoji, panelId) VALUES (2, 'com.spotify', NULL, 'Spotify', '', NULL, NULL, 0)")
            db.execSQL("INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString, folderId, iconEmoji, panelId) VALUES (3, 'com.slack', NULL, 'Slack', '10', NULL, NULL, 1)")

            MIGRATION_5_6.migrate(db)

            val tableNames = mutableSetOf<String>()
            db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
                while (cursor.moveToNext()) tableNames.add(cursor.getString(0))
            }
            assertFalse(tableNames.contains("panels"))
            assertFalse(tableNames.contains("folders"))
            assertFalse(tableNames.contains("folder_apps"))
            assertTrue(tableNames.contains("favorite_apps"))
            assertTrue(tableNames.contains("search_history"))

            val favorites = mutableListOf<Triple<Int, String, String>>()
            db.query("SELECT position, packageName, userHandleString FROM favorite_apps ORDER BY position ASC").use { cursor ->
                while (cursor.moveToNext()) {
                    favorites.add(Triple(cursor.getInt(0), cursor.getString(1), cursor.getString(2)))
                }
            }
            assertEquals(
                listOf(
                    Triple(0, "com.whatsapp", "0"),
                    Triple(1, "com.spotify", "0"),
                ),
                favorites,
            )

            // Verify search_history supports identical packageName across different userHandleStrings
            db.execSQL("INSERT INTO search_history (appKey, packageName, activityClassName, userHandleString, searchCount, lastSearchedAt) VALUES ('com.chat|0', 'com.chat', NULL, '0', 1, 1000)")
            db.execSQL("INSERT INTO search_history (appKey, packageName, activityClassName, userHandleString, searchCount, lastSearchedAt) VALUES ('com.chat|10', 'com.chat', NULL, '10', 2, 2000)")
            db.query("SELECT COUNT(*) FROM search_history").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }
        } finally {
            db.close()
            helper.close()
            context.deleteDatabase(dbName)
        }
    }
}
