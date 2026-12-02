package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FavoriteDaoTest {

    private lateinit var database: OpenLauncherDatabase
    private lateinit var dao: FavoriteDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.favoriteDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertFavorite_andVerifyCount() = runTest {
        dao.insertFavorite(FavoriteApp(position = 0, packageName = "com.example.app", displayName = "Example"))
        assertEquals(1, dao.count())
    }

    @Test
    fun replaceAll_reordersFavoritesCleanly() = runTest {
        dao.replaceAll(
            listOf(
                FavoriteApp(position = 2, packageName = "com.app.a", displayName = "App A"),
                FavoriteApp(position = 0, packageName = "com.app.b", displayName = "App B"),
            )
        )
        val result = dao.getAllFavorites().first()
        assertEquals(listOf(0, 1), result.map { it.position })
        assertEquals(listOf("com.app.a", "com.app.b"), result.map { it.packageName })
    }
}
