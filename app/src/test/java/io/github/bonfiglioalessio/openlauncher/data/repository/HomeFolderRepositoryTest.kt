package io.github.bonfiglioalessio.openlauncher.data.repository

import android.os.Process
import androidx.room.Room
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditDraft
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditEntry
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private fun shortcut(pkg: String, id: String, serial: String = "0") =
        HomeShortcut(position = 0, packageName = pkg, shortcutId = id, label = id, userHandleString = serial)

    @Test
    fun `addHomeShortcut appends after favorites and folders and ignores duplicates`() = runTest {
        repo.toggleTopLevelFavorite(app("A", "com.a"))
        repo.createFolder("F", listOf(app("B", "com.b")), "Folder")

        assertTrue(repo.addHomeShortcut(shortcut("com.macro", "m1")))
        assertFalse(repo.addHomeShortcut(shortcut("com.macro", "m1")))
        // Same id in the Work profile is another shortcut.
        assertTrue(repo.addHomeShortcut(shortcut("com.macro", "m1", serial = "10")))
        repo.toggleTopLevelFavorite(app("C", "com.c"))

        val shortcuts = db.homeShortcutDao().getAllOnce()
        assertEquals(listOf(2, 3), shortcuts.map { it.position })
        assertEquals(4, favoriteDao.getAllFavoritesOnce().maxOf { it.position })

        repo.removeHomeShortcut("com.macro", "m1", "10")
        assertEquals(listOf("com.macro|0|m1"), db.homeShortcutDao().getAllOnce().map { it.shortcutKey })
    }

    @Test
    fun `saveHomeLayout persists reordered and removed shortcuts`() = runTest {
        repo.toggleTopLevelFavorite(app("A", "com.a"))
        repo.addHomeShortcut(shortcut("com.macro", "m1"))
        repo.addHomeShortcut(shortcut("com.macro", "m2"))

        val draft = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce(),
            folderApps = folderDao.getAllFolderAppsOnce(),
            shortcuts = db.homeShortcutDao().getAllOnce(),
        )
        assertEquals(
            listOf("app:com.a|0", "shortcut:com.macro|0|m1", "shortcut:com.macro|0|m2"),
            draft.entries.map { it.stableKey },
        )
        repo.saveHomeLayout(draft.moveEntry(2, 0).removeEntry(2), "Folder")

        assertEquals(
            listOf(0 to "com.macro|0|m2"),
            db.homeShortcutDao().getAllOnce().map { it.position to it.shortcutKey },
        )
        assertEquals(listOf(1), favoriteDao.getAllFavoritesOnce().map { it.position })
    }

    @Test
    fun `ungroupFolder restore and prune keep shortcuts consistent`() = runTest {
        val folderId = repo.createFolder("F", listOf(app("A", "com.a"), app("B", "com.b")), "Folder")
        repo.addHomeShortcut(shortcut("com.macro", "m1"))

        repo.ungroupFolder(folderId)
        assertEquals(listOf(0, 1), favoriteDao.getAllFavoritesOnce().map { it.position })
        assertEquals(listOf(2), db.homeShortcutDao().getAllOnce().map { it.position })

        // A restored backup has no shortcuts: they move after the restored items.
        repo.replaceHomeLayout(
            favorites = (0..3).map {
                FavoriteApp(position = it, packageName = "com.r$it", displayName = "R$it", userHandleString = "0")
            },
            folders = emptyList(),
        )
        assertEquals(listOf(4), db.homeShortcutDao().getAllOnce().map { it.position })

        repo.pruneRemovedApp("com.macro", 0L, isProfilePaused = false)
        assertTrue(db.homeShortcutDao().getAllOnce().isEmpty())
    }

    @Test
    fun `folder placement defaults to home and can be changed later`() = runTest {
        val homeId = repo.createFolder("Home", emptyList(), "Folder")
        val drawerId = repo.createFolder("Drawer", emptyList(), "Folder", placement = FolderPlacement.DRAWER)

        assertEquals(FolderPlacement.HOME.id, folderDao.getFolderById(homeId)!!.placement)
        assertEquals(FolderPlacement.DRAWER.id, folderDao.getFolderById(drawerId)!!.placement)

        repo.updateFolder(homeId, "Home", emptyList(), "Folder", placement = FolderPlacement.BOTH)
        assertEquals(FolderPlacement.BOTH.id, folderDao.getFolderById(homeId)!!.placement)

        repo.updateFolder(drawerId, "Drawer", emptyList(), "Folder")
        assertEquals(FolderPlacement.DRAWER.id, folderDao.getFolderById(drawerId)!!.placement)
    }

    @Test
    fun `saveHomeLayout keeps drawer-only folders and applies placement changes from the draft`() = runTest {
        val homeId = repo.createFolder("Home", emptyList(), "Folder")
        val drawerId = repo.createFolder("Drawer", emptyList(), "Folder", placement = FolderPlacement.DRAWER)
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(folderDao.getFolderById(homeId)!!),
            folderAppsByFolderId = emptyMap(),
        )

        repo.saveHomeLayout(draft, "Folder")

        assertEquals("Drawer", folderDao.getFolderById(drawerId)?.name)
        assertEquals(FolderPlacement.DRAWER.id, folderDao.getFolderById(drawerId)!!.placement)
        assertEquals(listOf("Home"), folderDao.getAllFoldersOnce().filter { it.isOnHome }.map { it.name })

        val moved = draft.updateDraftFolder(
            folderId = homeId,
            name = "Home",
            apps = emptyList(),
            fallbackName = "Folder",
            placement = FolderPlacement.DRAWER,
        )
        repo.saveHomeLayout(moved, "Folder")

        assertEquals(FolderPlacement.DRAWER.id, folderDao.getFolderById(homeId)!!.placement)
        assertTrue(folderDao.getAllFoldersOnce().none { it.isOnHome })
    }
    @Test
    fun `folder custom icon defaults to null and can be set and cleared`() = runTest {
        val homeId = repo.createFolder("Icons", emptyList(), "Folder")
        val drawerId = repo.createFolder("Custom", emptyList(), "Folder", placement = FolderPlacement.DRAWER, customIcon = "outline:FOLDER_FILES")

        assertEquals(null, folderDao.getFolderById(homeId)!!.customIcon)
        assertEquals("outline:FOLDER_FILES", folderDao.getFolderById(drawerId)!!.customIcon)

        repo.updateFolder(homeId, "Icons", emptyList(), "Folder", customIcon = "outline:PHOTOS")
        assertEquals("outline:PHOTOS", folderDao.getFolderById(homeId)!!.customIcon)
        assertEquals(FolderPlacement.HOME.id, folderDao.getFolderById(homeId)!!.placement)

        repo.updateFolder(homeId, "Icons", emptyList(), "Folder", customIcon = null)
        assertEquals(null, folderDao.getFolderById(homeId)!!.customIcon)
    }

    @Test
    fun `saveHomeLayout carries folder custom icons from the draft`() = runTest {
        val homeId = repo.createFolder("Icons", emptyList(), "Folder", customIcon = "outline:PHOTOS")
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(folderDao.getFolderById(homeId)!!),
            folderAppsByFolderId = emptyMap(),
        )
        assertEquals("outline:PHOTOS", draft.entries.filterIsInstance<HomeEditEntry.Folder>().single().customIcon)

        repo.saveHomeLayout(
            draft.updateDraftFolder(
                folderId = homeId,
                name = "Icons",
                apps = emptyList(),
                fallbackName = "Folder",
                customIcon = "outline:FOLDER_FILES",
            ),
            "Folder",
        )
        assertEquals("outline:FOLDER_FILES", folderDao.getFolderById(homeId)!!.customIcon)

        repo.saveHomeLayout(
            draft.updateDraftFolder(
                folderId = homeId,
                name = "Icons",
                apps = emptyList(),
                fallbackName = "Folder",
                customIcon = null,
            ),
            "Folder",
        )
        assertEquals(null, folderDao.getFolderById(homeId)!!.customIcon)
    }

    @Test
    fun `setFolderWidget, clearFolderWidget, and setFolderWidgetHeight persist and return replaced widget id`() = runTest {
        val folderId = repo.createFolder("Weather", emptyList(), "Folder")
        val missing = repo.setFolderWidget(999L, StoredHomeWidget(10, "com.weather", 0L))
        assertFalse(missing.applied)
        assertNull(missing.previousWidgetId)

        val first = repo.setFolderWidget(folderId, StoredHomeWidget(11, "com.weather", 0L))
        assertTrue(first.applied)
        assertNull(first.previousWidgetId)
        assertEquals(StoredHomeWidget(11, "com.weather", 0L), folderDao.getFolderById(folderId)!!.storedWidget)

        repo.setFolderWidgetHeight(folderId, WidgetCarouselHeight.LARGE)
        assertEquals(WidgetCarouselHeight.LARGE, folderDao.getFolderById(folderId)!!.resolvedWidgetHeight)

        // Replacing keeps existing height and returns previous widget ID for cleanup.
        val second = repo.setFolderWidget(folderId, StoredHomeWidget(12, "com.calendar", 0L))
        assertTrue(second.applied)
        assertEquals(11, second.previousWidgetId)
        assertEquals(StoredHomeWidget(12, "com.calendar", 0L), folderDao.getFolderById(folderId)!!.storedWidget)
        assertEquals(WidgetCarouselHeight.LARGE, folderDao.getFolderById(folderId)!!.resolvedWidgetHeight)

        val cleared = repo.clearFolderWidget(folderId)
        assertEquals(12, cleared)
        assertNull(folderDao.getFolderById(folderId)!!.storedWidget)
    }

    @Test
    fun `deleteFolder, ungroupFolder, saveHomeLayout, and replaceHomeLayout return removed widget ids`() = runTest {
        val f1 = repo.createFolder("One", emptyList(), "Folder")
        val f2 = repo.createFolder("Two", listOf(app("A", "com.a")), "Folder")
        val f3 = repo.createFolder("Three", emptyList(), "Folder")
        val drawerFolder = repo.createFolder("Drawer", emptyList(), "Folder", placement = FolderPlacement.DRAWER)
        repo.setFolderWidget(f1, StoredHomeWidget(101, "com.w1", 0L))
        repo.setFolderWidget(f2, StoredHomeWidget(102, "com.w2", 0L))
        repo.setFolderWidget(f3, StoredHomeWidget(103, "com.w3", 0L))
        repo.setFolderWidget(drawerFolder, StoredHomeWidget(104, "com.w4", 0L))

        assertEquals(101, repo.deleteFolder(f1))
        assertEquals(102, repo.ungroupFolder(f2))

        val draftWithoutF3 = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce().filter { it.isOnHome },
            folderApps = folderDao.getAllFolderAppsOnce(),
        ).removeEntry(1) // remove f3 after expanded app A at index 0
        val removedFromSave = repo.saveHomeLayout(draftWithoutF3, "Folder")
        assertEquals(listOf(103), removedFromSave)
        // Drawer-only folder and its widget survive Home layout save.
        assertEquals(104, folderDao.getFolderById(drawerFolder)?.widgetId)

        val removedFromReplace = repo.replaceHomeLayout(emptyList(), emptyList())
        assertEquals(listOf(104), removedFromReplace)
    }

    @Test
    fun `drawer-only folder mutations preserve top-level Home favorites`() = runTest {
        val a = app("A", "com.a")
        val b = app("B", "com.b")
        repo.toggleTopLevelFavorite(a)
        repo.toggleTopLevelFavorite(b)

        val drawerId = repo.createFolder("Drawer", listOf(a), "Folder", placement = FolderPlacement.DRAWER)
        assertEquals(listOf("com.a", "com.b"), favoriteDao.getAllFavoritesOnce().map { it.packageName })

        repo.moveAppToFolder(b, drawerId)
        assertEquals(listOf("com.a", "com.b"), favoriteDao.getAllFavoritesOnce().map { it.packageName })

        // Toggling B off then back on in a drawer-only folder leaves favorites untouched.
        assertFalse(repo.toggleAppInFolder(b, drawerId))
        assertTrue(repo.toggleAppInFolder(b, drawerId))
        assertEquals(listOf("com.a", "com.b"), favoriteDao.getAllFavoritesOnce().map { it.packageName })

        // Switching placement from Drawer to Home removes contained apps from top-level favorites.
        repo.updateFolder(
            folderId = drawerId,
            name = "HomeNow",
            apps = folderDao.getAppsForFolder(drawerId),
            fallbackName = "Folder",
            placement = FolderPlacement.HOME,
        )
        assertTrue(favoriteDao.getAllFavoritesOnce().isEmpty())
    }

    @Test
    fun `saveHomeLayout persists a shortcut dragged onto a folder and removes its top-level copy`() = runTest {
        val chat = app("Chat", "com.chat")
        val timer = shortcut("com.tools", "timer").copy(customLabel = "Kitchen", customIcon = "outline:TIMER")
        assertTrue(repo.addHomeShortcut(timer))
        val folderId = repo.createFolder("Tools", listOf(chat), "Folder")
        repo.addHomeShortcut(shortcut("com.tools", "stopwatch"))

        // Mirrors Settings -> Manage & reorder favorites: build the draft from stored state, drop
        // the Timer shortcut onto the Tools folder, save, and reload.
        val draft = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce().filter { it.isOnHome },
            folderAppsByFolderId = folderDao.getAllFolderAppsOnce().groupBy { it.folderId },
            shortcuts = db.homeShortcutDao().getAllOnce(),
            folderShortcutsByFolderId = folderDao.getAllFolderShortcutsOnce().groupBy { it.folderId },
        )
        val timerIndex = draft.entries.indexOfFirst {
            it is HomeEditEntry.Shortcut && it.shortcut.shortcutId == "timer"
        }
        val folderIndex = draft.entries.indexOfFirst {
            it is HomeEditEntry.Folder && it.id == folderId
        }
        assertTrue(timerIndex >= 0 && folderIndex >= 0)

        val merged = draft.mergeAppIntoFolder(timerIndex, folderIndex)
        repo.saveHomeLayout(merged, "Folder")

        // Reload from storage: the folder now owns the shortcut exactly once.
        val reloaded = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce().filter { it.isOnHome },
            folderAppsByFolderId = folderDao.getAllFolderAppsOnce().groupBy { it.folderId },
            shortcuts = db.homeShortcutDao().getAllOnce(),
            folderShortcutsByFolderId = folderDao.getAllFolderShortcutsOnce().groupBy { it.folderId },
        )
        assertEquals(listOf("timer"), folderDao.getShortcutsForFolder(folderId).map { it.shortcutId })
        assertEquals(listOf("folder:$folderId", "shortcut:com.tools|0|stopwatch"), reloaded.entries.map { it.stableKey })
        // The Timer row is no longer a top-level Home shortcut (only Stopwatch remains there).
        assertEquals(
            listOf("stopwatch"),
            db.homeShortcutDao().getAllOnce().filter { it.isOnHome }.map { it.shortcutId },
        )
        val storedTimer = db.homeShortcutDao().getAllOnce().single { it.shortcutId == "timer" }
        assertEquals("timer", storedTimer.label)
        assertEquals("Kitchen", storedTimer.customLabel)
        assertEquals("outline:TIMER", storedTimer.customIcon)
        assertEquals(ShortcutPlacement.FOLDER_ONLY, storedTimer.resolvedPlacement)
    }

    @Test
    fun `saveHomeLayout returns a shortcut that left its last Home folder`() = runTest {
        val timer = shortcut("com.tools", "timer").copy(customLabel = "Kitchen")
        assertTrue(repo.addHomeShortcut(timer))
        val folderId = repo.createFolder("Tools", emptyList(), "Folder")
        repo.setFolderShortcuts(
            folderId,
            listOf(FolderShortcut(folderId, 0, timer.packageName, timer.shortcutId, timer.userSerial)),
        )
        assertFalse(db.homeShortcutDao().getAllOnce().single().isOnHome)

        val draft = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce().filter { it.isOnHome },
            folderAppsByFolderId = folderDao.getAllFolderAppsOnce().groupBy { it.folderId },
            shortcuts = db.homeShortcutDao().getAllOnce(),
            folderShortcutsByFolderId = folderDao.getAllFolderShortcutsOnce().groupBy { it.folderId },
        )
        // The editor dropped the membership and did not put the shortcut back on the draft.
        val hidden = draft.copy(
            folderShortcuts = draft.folderShortcuts.orEmpty() + (folderId to emptyList()),
        )
        assertTrue(hidden.entries.none { it is HomeEditEntry.Shortcut })

        repo.saveHomeLayout(hidden, "Folder")

        assertTrue(folderDao.getShortcutsForFolder(folderId).isEmpty())
        val stored = db.homeShortcutDao().getAllOnce().single()
        assertEquals("timer", stored.shortcutId)
        assertEquals("timer", stored.label)
        assertEquals("Kitchen", stored.customLabel)
        assertTrue(stored.isOnHome)
        assertFalse(stored.isInDrawer)
    }

    @Test
    fun `saveHomeLayout keeps a Home shortcut that only belongs to a drawer folder`() = runTest {
        val timer = shortcut("com.tools", "timer")
        assertTrue(repo.addHomeShortcut(timer))
        val drawerId = repo.createFolder("Drawer", emptyList(), "Folder", placement = FolderPlacement.DRAWER)
        repo.setFolderShortcuts(
            drawerId,
            listOf(FolderShortcut(drawerId, 0, timer.packageName, timer.shortcutId, timer.userSerial)),
        )
        assertTrue(db.homeShortcutDao().getAllOnce().single().isOnHome)

        val draft = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce().filter { it.isOnHome },
            folderAppsByFolderId = folderDao.getAllFolderAppsOnce().groupBy { it.folderId },
            shortcuts = db.homeShortcutDao().getAllOnce(),
            folderShortcutsByFolderId = folderDao.getAllFolderShortcutsOnce().groupBy { it.folderId },
        )
        repo.saveHomeLayout(draft, "Folder")

        val stored = db.homeShortcutDao().getAllOnce().single()
        assertEquals("timer", stored.shortcutId)
        assertTrue(stored.isOnHome)
        assertEquals(listOf("timer"), folderDao.getShortcutsForFolder(drawerId).map { it.shortcutId })
    }

    @Test
    fun `saveHomeLayout without folder shortcut map keeps stored memberships untouched`() = runTest {
        val timer = shortcut("com.tools", "timer")
        assertTrue(repo.addHomeShortcut(timer))
        val folderId = repo.createFolder("Tools", emptyList(), "Folder")
        repo.setFolderShortcuts(
            folderId,
            listOf(FolderShortcut(folderId, 0, timer.packageName, timer.shortcutId, timer.userSerial)),
        )

        // Legacy drafts built without memberships (null map) must not wipe folder_shortcuts.
        val legacyDraft = HomeEditDraft.fromStored(
            favorites = favoriteDao.getAllFavoritesOnce(),
            folders = folderDao.getAllFoldersOnce().filter { it.isOnHome },
            folderAppsByFolderId = folderDao.getAllFolderAppsOnce().groupBy { it.folderId },
            shortcuts = db.homeShortcutDao().getAllOnce(),
        )
        repo.saveHomeLayout(legacyDraft, "Folder")
        assertEquals(listOf("timer"), folderDao.getShortcutsForFolder(folderId).map { it.shortcutId })
    }
}
