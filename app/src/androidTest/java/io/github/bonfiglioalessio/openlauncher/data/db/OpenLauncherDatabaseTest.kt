package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OpenLauncherDatabaseTest {

    private lateinit var database: OpenLauncherDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun databaseCreationSucceeds() {
        assertNotNull(database)
        assertTrue(database.isOpen)
        assertNotNull(database.favoriteDao())
        assertNotNull(database.searchHistoryDao())
        assertEquals(6, database.openHelper.readableDatabase.version)
    }
}
