package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FolderDaoTest {

    private lateinit var db: OpenLauncherDatabase
    private lateinit var folderDao: FolderDao
    private lateinit var favoriteDao: FavoriteDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        folderDao = db.folderDao()
        favoriteDao = db.favoriteDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `folder and folder_apps CRUD isolates profiles and honors legacy empty userHandleString`() = runTest {
        val folderId = folderDao.insertFolder(HomeFolder(name = "Work & Chat", position = 0))
        folderDao.upsertFolderApps(
            listOf(
                FolderApp(folderId = folderId, position = 0, packageName = "com.slack", displayName = "Slack Legacy", userHandleString = ""),
                FolderApp(folderId = folderId, position = 1, packageName = "com.slack", displayName = "Slack Work", userHandleString = "10"),
            )
        )
        favoriteDao.insertOrReplace(
            FavoriteApp(position = 1, packageName = "com.slack", displayName = "Slack Legacy", userHandleString = "")
        )

        assertEquals(2, folderDao.getAppsForFolder(folderId).size)
        assertEquals(1, favoriteDao.getAllFavoritesOnce().size)

        // Querying/deleting serial "0" matches legacy empty string "" without touching Work "10"
        folderDao.deleteAppFromFolder(folderId, "com.slack", "0")
        favoriteDao.deleteByPackageAndUser("com.slack", "0")

        val remainingInFolder = folderDao.getAppsForFolder(folderId)
        assertEquals(1, remainingInFolder.size)
        assertEquals("10", remainingInFolder.single().userHandleString)
        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())

        folderDao.deleteAllAppsInFolder(folderId)
        folderDao.deleteFolder(folderId)
        assertTrue(folderDao.observeAllFolders().first().isEmpty())
    }
}
