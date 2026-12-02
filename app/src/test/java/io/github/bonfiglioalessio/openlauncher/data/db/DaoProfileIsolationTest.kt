package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DaoProfileIsolationTest {

    private lateinit var db: OpenLauncherDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `uninstalling work profile does not delete personal or legacy empty-handle records`() = runTest {
        val favDao = db.favoriteDao()
        val historyDao = db.searchHistoryDao()

        favDao.insertAll(
            listOf(
                FavoriteApp(position = 0, packageName = "com.chat", displayName = "Chat Legacy", userHandleString = ""),
                FavoriteApp(position = 1, packageName = "com.chat", displayName = "Chat Work", userHandleString = "10"),
            )
        )
        historyDao.upsert(SearchHistoryEntry("com.chat|0", "com.chat", null, "", 2, 1000L))
        historyDao.upsert(SearchHistoryEntry("com.chat|10", "com.chat", null, "10", 3, 2000L))

        favDao.deleteByPackageAndUser("com.chat", "10")
        historyDao.deleteByPackageAndUser("com.chat", "10")

        val remainingFavs = favDao.getAllFavoritesOnce()
        assertEquals(1, remainingFavs.size)
        assertEquals("", remainingFavs.single().userHandleString)

        val remainingHistory = historyDao.observeAll().first()
        assertEquals(1, remainingHistory.size)
        assertEquals("com.chat|0", remainingHistory.single().appKey)
    }
}
