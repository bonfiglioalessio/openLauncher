package io.github.bonfiglioalessio.openlauncher.data.repository

import android.os.Process
import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditDraft
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class HomeFolderRepositoryTest {

    private lateinit var db: OpenLauncherDatabase
    private lateinit var favoriteDao: FavoriteDao
    private lateinit var folderDao: FolderDao
    private lateinit var repo: HomeFolderRepository
    private val userHandle = Process.myUserHandle()

    private fun app(
        label: String,
        pkg: String,
        serial: Long = 0L,
        isWork: Boolean = serial > 0L,
        isPrivate: Boolean = false,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
        userSerialNumber = serial,
        isWorkProfile = isWork,
        isPrivateSpace = isPrivate,
    )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            OpenLauncherDatabase::class.java,
        ).allowMainThreadQueries().build()
        favoriteDao = db.favoriteDao()
        folderDao = db.folderDao()
        repo = HomeFolderRepository(db, favoriteDao, folderDao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `toggleTopLevelFavorite preserves interleaved folder positions and avoids PK collision`() = runTest {
        folderDao.insertFolder(HomeFolder(name = "Folder0", position = 0))
        favoriteDao.insertOrReplace(FavoriteApp(position = 1, packageName = "com.one", displayName = "One", userHandleString = "0"))

        val two = app("Two", "com.two")
        repo.toggleTopLevelFavorite(two)

        val favsAfterAdd = favoriteDao.getAllFavoritesOnce()
        assertEquals(listOf(1 to "com.one", 2 to "com.two"), favsAfterAdd.map { it.position to it.packageName })
        assertEquals(0, folderDao.getAllFoldersOnce().single().position)

        // Removing "com.one" must delete only its row, leaving folder at 0 and "com.two" at 2
        repo.toggleTopLevelFavorite(app("One", "com.one"))
        val favsAfterRemove = favoriteDao.getAllFavoritesOnce()
        assertEquals(listOf(2 to "com.two"), favsAfterRemove.map { it.position to it.packageName })
        assertEquals(0, folderDao.getAllFoldersOnce().single().position)
    }

    @Test
    fun `moveAppToFolder deletes legacy empty userHandleString favorite row`() = runTest {
        favoriteDao.insertOrReplace(FavoriteApp(position = 0, packageName = "com.chat", displayName = "Chat", userHandleString = ""))
        val folderId = repo.createFolder("Comms", emptyList(), "Folder")

        repo.moveAppToFolder(app("Chat", "com.chat", serial = 0L), folderId)

        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())
        val inFolder = folderDao.getAppsForFolder(folderId)
        assertEquals(1, inFolder.size)
        assertEquals("com.chat", inFolder[0].packageName)
        assertEquals("0", inFolder[0].userHandleString)
    }

    @Test
    fun `updateFolder preserves unresolved paused Work Profile apps and dedupes top-level favorites`() = runTest {
        val personal = app("Slack", "com.slack", serial = 0L)
        val folderId = repo.createFolder("Work", listOf(personal), "Folder")
        favoriteDao.insertOrReplace(FavoriteApp(position = 3, packageName = "com.mail", displayName = "Mail", userHandleString = "0"))

        val pausedWorkRow = FolderApp(folderId = folderId, position = 1, packageName = "com.work.docs", displayName = "Docs", userHandleString = "10")
        val updatedApps = listOf(
            FolderApp(folderId = folderId, position = 0, packageName = "com.slack", displayName = "Slack", userHandleString = "0"),
            pausedWorkRow,
            FolderApp(folderId = folderId, position = 2, packageName = "com.mail", displayName = "Mail", userHandleString = "0"),
        )
        repo.updateFolder(folderId, "Work Renamed", updatedApps, "Folder")

        assertEquals("Work Renamed", folderDao.getFolderById(folderId)?.name)
        assertEquals(listOf("com.slack|0", "com.work.docs|10", "com.mail|0"), folderDao.getAppsForFolder(folderId).map { it.appKey })
        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())
    }

    @Test
    fun `private space apps are never persisted by any folder or favorite mutation`() = runTest {
        val secret = app("Vault", "com.secret", serial = 15L, isWork = false, isPrivate = true)
        val folderId = repo.createFolder("Mixed", listOf(secret), "Folder")
        repo.toggleTopLevelFavorite(secret)
        repo.moveAppToFolder(secret, folderId)
        assertFalse(repo.toggleAppInFolder(secret, folderId))
        repo.updateFolder(
            folderId,
            "Mixed",
            listOf(FolderApp(folderId, 0, "com.secret", null, "Vault", "15")),
            "Folder",
            privateKeys = setOf(secret.appKey),
        )

        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())
        assertTrue(folderDao.getAppsForFolder(folderId).isEmpty())
    }

    @Test
    fun `ungroupFolder skips apps already pinned at top-level and compacts positions cleanly`() = runTest {
        val fav0 = app("WhatsApp", "com.whatsapp")
        val fav1 = app("Chrome", "com.chrome")
        repo.toggleTopLevelFavorite(fav0) // pos 0
        val folderId = repo.createFolder("Tools", listOf(fav0, fav1), "Folder") // pos 1 -> deletes fav0? No, let's re-pin fav0 explicitly after!
        repo.toggleTopLevelFavorite(fav0) // explicit top-level pin at pos 2 (one-way exclusivity!)

        repo.ungroupFolder(folderId)

        assertTrue(folderDao.getAllFoldersOnce().isEmpty())
        assertTrue(folderDao.getAllFolderAppsOnce().isEmpty())
        val finalFavs = favoriteDao.getAllFavoritesOnce()
        // Order: folder slot (position 1) expanded [Chrome] before explicit fav0 (position 2), or compacted [Chrome(0), WhatsApp(1)]
        assertEquals(listOf(0 to "com.chrome", 1 to "com.whatsapp"), finalFavs.map { it.position to it.packageName })
    }

    @Test
    fun `saveHomeLayout atomically commits mixed positions new folders merges and deletions`() = runTest {
        val a = app("A", "com.a")
        val b = app("B", "com.b")
        val c = app("C", "com.c")
        val folderKeep = repo.createFolder("Keep", listOf(a), "Folder")
        val folderDelete = repo.createFolder("DeleteMe", listOf(b), "Folder")
        repo.toggleTopLevelFavorite(c)

        val rawDraft = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce(),
            folderApps = folderDao.getAllFolderAppsOnce(),
        )
        // Reorder Keep -> folderDelete, delete folderDelete (index 1), create new draft folder with C, reorder new folder first
        val withoutDeleted = rawDraft.removeEntry(1)
        val withNewFolder = withoutDeleted.createDraftFolder(
            name = "Fresh",
            apps = listOf(FolderApp(0L, 0, c.packageName, c.activityClassName, c.appLabel, "0")),
            fallbackName = "Folder",
        ).moveEntry(1, 0)

        repo.saveHomeLayout(withNewFolder, "Folder")

        val savedFolders = folderDao.getAllFoldersOnce()
        assertEquals(2, savedFolders.size)
        assertEquals("Fresh", savedFolders[0].name)
        assertEquals(0, savedFolders[0].position)
        assertEquals("Keep", savedFolders[1].name)
        assertEquals(1, savedFolders[1].position)
        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())
        assertEquals(listOf("com.c|0"), folderDao.getAppsForFolder(savedFolders[0].id).map { it.appKey })
        assertEquals(listOf("com.a|0"), folderDao.getAppsForFolder(folderKeep).map { it.appKey })
        assertTrue(folderDao.getAppsForFolder(folderDelete).isEmpty())
    }

    @Test
    fun `pruneRemovedApp deletes entries only when profile is unlocked`() = runTest {
        val work = app("Work", "com.work", serial = 10L)
        val folderId = repo.createFolder("Work", listOf(work), "Folder")
        repo.toggleTopLevelFavorite(work)

        repo.pruneRemovedApp("com.work", 10L, isProfilePaused = true)
        assertEquals(1, folderDao.getAppsForFolder(folderId).size)
        assertEquals(1, favoriteDao.getAllFavoritesOnce().size)

        repo.pruneRemovedApp("com.work", 10L, isProfilePaused = false)
        assertTrue(folderDao.getAppsForFolder(folderId).isEmpty())
        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())
    }
}
