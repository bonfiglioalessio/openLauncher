package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppIndexTest {

    private val userHandle = Process.myUserHandle()

    private fun app(
        label: String,
        pkg: String = "pkg.${label.lowercase()}",
        installTime: Long = 100L,
        isSystem: Boolean = false,
        isWork: Boolean = false,
        isPaused: Boolean = false,
        isPrivate: Boolean = false,
        serial: Long = if (isWork) 10L else if (isPrivate) 11L else 0L,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
        userSerialNumber = serial,
        firstInstallTime = installTime,
        isSystemApp = isSystem,
        isWorkProfile = isWork,
        isProfilePaused = isPaused,
        isPrivateSpace = isPrivate,
    )

    @Test
    fun `buildAppIndex builds only non-empty sections ordered hash then A to Z`() {
        val apps = listOf(
            app("Spotify"),
            app("1Password"),
            app("Àncora"),
            app("Airbnb"),
        ).sorted()

        val index = buildAppIndex(apps)

        assertEquals(listOf('#', 'A', 'S'), index.sections)
        assertEquals(
            listOf(
                RailEntry.Favorites,
                RailEntry.Letter('#'),
                RailEntry.Letter('A'),
                RailEntry.Letter('S'),
                RailEntry.Launcher,
            ),
            index.railEntries,
        )
        assertEquals(listOf("Airbnb", "Àncora"), index.appsBySection['A']?.map { it.appLabel })
    }

    @Test
    fun `buildAppIndex maps sectionRowIndices to headers and launcherFooterRowIndex to footer`() {
        val apps = listOf(app("Alpha"), app("Beta")).sorted()
        val index = buildAppIndex(apps)

        val aIdx = index.sectionRowIndices.getValue('A')
        val bIdx = index.sectionRowIndices.getValue('B')
        assertEquals(AlphabetListRow.Header('A'), index.flatRows[aIdx])
        assertEquals(AlphabetListRow.Header('B'), index.flatRows[bIdx])
        assertEquals(AlphabetListRow.LauncherFooter, index.flatRows[index.launcherFooterRowIndex])
    }

    @Test
    fun `recentInstalls excludes system apps, sorts descending, and caps at maxRecent`() {
        val userApps = (1..20).map { i ->
            app(label = "User$i", pkg = "u.$i", installTime = i.toLong(), isSystem = false)
        }
        val sysApp = app(label = "SysNew", pkg = "sys.new", installTime = 999L, isSystem = true)

        val index = buildAppIndex((userApps + sysApp).sorted(), maxRecent = 15)

        assertEquals(15, index.recentInstalls.size)
        assertEquals("User20", index.recentInstalls.first().appLabel)
        assertEquals("User6", index.recentInstalls.last().appLabel)
        assertTrue(index.recentInstalls.none { it.isSystemApp })
    }

    @Test
    fun `recentInstalls falls back to all apps when only system apps exist`() {
        val sysApps = listOf(
            app("Phone", "com.phone", installTime = 10L, isSystem = true),
            app("Camera", "com.cam", installTime = 30L, isSystem = true),
        )

        val index = buildAppIndex(sysApps.sorted(), maxRecent = 15)

        assertEquals(listOf("Camera", "Phone"), index.recentInstalls.map { it.appLabel })
    }

    @Test
    fun `buildAppIndex omits Work section and rail entry when no work apps exist`() {
        val index = buildAppIndex(listOf(app("Alpha"), app("Beta")).sorted())

        assertTrue(index.workApps.isEmpty())
        assertNull(index.workHeaderRowIndex)
        assertTrue(RailEntry.Work !in index.railEntries)
    }

    @Test
    fun `buildAppIndex isolates work profile apps into dedicated bottom section before footer`() {
        val personalAlpha = app("Alpha", "com.alpha", isWork = false)
        val personalGmail = app("Gmail", "com.google.android.gm", isWork = false, serial = 0L)
        val workSlack = app("Slack", "com.slack", isWork = true)
        val workGmail = app("Gmail", "com.google.android.gm", isWork = true, serial = 10L)

        val index = buildAppIndex(
            listOf(personalAlpha, personalGmail, workSlack, workGmail).sorted(),
        )

        assertEquals(listOf('A', 'G'), index.sections)
        assertEquals(listOf("Gmail"), index.appsBySection['G']?.map { it.appLabel })
        assertEquals(listOf(workGmail, workSlack), index.workApps)
        assertEquals(
            listOf(
                RailEntry.Favorites,
                RailEntry.Letter('A'),
                RailEntry.Letter('G'),
                RailEntry.Work,
                RailEntry.Launcher,
            ),
            index.railEntries,
        )
        val workHeaderIdx = index.workHeaderRowIndex!!
        assertEquals(AlphabetListRow.WorkHeader, index.flatRows[workHeaderIdx])
        assertEquals(AlphabetListRow.WorkApp(workGmail), index.flatRows[workHeaderIdx + 1])
        assertEquals(AlphabetListRow.WorkApp(workSlack), index.flatRows[workHeaderIdx + 2])
        assertEquals(workHeaderIdx + 3, index.launcherFooterRowIndex)
        assertEquals(AlphabetListRow.LauncherFooter, index.flatRows[index.launcherFooterRowIndex])
    }

    @Test
    fun `buildAppIndex handles work-only app list cleanly`() {
        val workDocs = app("Docs", "com.docs", isWork = true)
        val workMail = app("Mail", "com.mail", isWork = true)

        val index = buildAppIndex(listOf(workMail, workDocs).sorted())

        assertTrue(index.sections.isEmpty())
        assertEquals(0, index.workHeaderRowIndex)
        assertEquals(
            listOf(RailEntry.Favorites, RailEntry.Work, RailEntry.Launcher),
            index.railEntries,
        )
        assertEquals(
            listOf(
                AlphabetListRow.WorkHeader,
                AlphabetListRow.WorkApp(workDocs),
                AlphabetListRow.WorkApp(workMail),
                AlphabetListRow.LauncherFooter,
            ),
            index.flatRows,
        )
    }

    @Test
    fun `buildAppIndex excludes paused work apps from drawer, rail, and recentInstalls`() {
        val personalApp = app("Alpha", "com.alpha", installTime = 100L, isWork = false)
        val pausedWorkApp = app("Slack", "com.slack", installTime = 500L, isWork = true, isPaused = true)

        val index = buildAppIndex(listOf(personalApp, pausedWorkApp).sorted())

        assertTrue(index.workApps.isEmpty())
        assertNull(index.workHeaderRowIndex)
        assertTrue(RailEntry.Work !in index.railEntries)
        assertTrue(index.flatRows.none { it is AlphabetListRow.WorkHeader || it is AlphabetListRow.WorkApp })
        assertEquals(listOf(personalApp), index.recentInstalls)
    }

    @Test
    fun `unlocked Private Space gets its own section after Work and before the footer`() {
        val apps = listOf(
            app("Maps"),
            app("Slack", isWork = true),
            app("Bank", installTime = 999L, isPrivate = true),
            app("Authenticator", isPrivate = true),
        ).sorted()

        val index = buildAppIndex(apps, PrivateSpaceState(isPresent = true, isLocked = false))

        assertEquals(listOf('M'), index.sections)
        assertEquals(
            listOf(RailEntry.Favorites, RailEntry.Letter('M'), RailEntry.Work, RailEntry.Private, RailEntry.Launcher),
            index.railEntries,
        )
        assertEquals(listOf("Authenticator", "Bank"), index.privateApps.map { it.appLabel })
        val privateHeaderIdx = index.privateHeaderRowIndex!!
        assertTrue(privateHeaderIdx > index.workHeaderRowIndex!!)
        assertEquals(AlphabetListRow.PrivateHeader(isLocked = false), index.flatRows[privateHeaderIdx])
        assertEquals(AlphabetListRow.PrivateLockAction, index.flatRows[privateHeaderIdx + 3])
        assertEquals(index.launcherFooterRowIndex, privateHeaderIdx + 4)
        assertTrue(index.recentInstalls.none { it.isPrivateSpace })
    }

    @Test
    fun `locked Private Space shows only a locked header unless its entry point is hidden`() {
        val apps = listOf(app("Maps"))

        val locked = buildAppIndex(apps, PrivateSpaceState(isPresent = true, isLocked = true))
        assertEquals(AlphabetListRow.PrivateHeader(isLocked = true), locked.flatRows[locked.privateHeaderRowIndex!!])
        assertEquals(locked.privateHeaderRowIndex!! + 1, locked.launcherFooterRowIndex)
        assertTrue(RailEntry.Private in locked.railEntries)
        assertTrue(locked.privateApps.isEmpty())
        assertTrue(locked.flatRows.none { it == AlphabetListRow.PrivateLockAction })

        val hidden = buildAppIndex(
            apps,
            PrivateSpaceState(isPresent = true, isLocked = true, isEntryHiddenWhenLocked = true),
        )
        assertNull(hidden.privateHeaderRowIndex)
        assertTrue(RailEntry.Private !in hidden.railEntries)
        assertTrue(hidden.flatRows.none { it is AlphabetListRow.PrivateHeader })

        val absent = buildAppIndex(apps)
        assertNull(absent.privateHeaderRowIndex)
        assertTrue(RailEntry.Private !in absent.railEntries)
    }

    @Test
    fun `private space placeholder appears when default home role is required`() {
        val apps = listOf(app("Maps"), app("Secret", pkg = "com.secret", isPrivate = true))
        val index = buildAppIndex(apps, PrivateSpaceState(requiresDefaultHome = true))

        val privateHeaderIdx = index.privateHeaderRowIndex!!
        assertEquals(
            AlphabetListRow.PrivateHeader(isLocked = false, requiresDefaultHome = true),
            index.flatRows[privateHeaderIdx],
        )
        assertEquals(privateHeaderIdx + 1, index.launcherFooterRowIndex)
        assertTrue(RailEntry.Private in index.railEntries)
        assertTrue(index.privateApps.isEmpty())
        assertTrue(index.flatRows.none { it is AlphabetListRow.PrivateApp })
        assertTrue(index.flatRows.none { it == AlphabetListRow.PrivateLockAction })
    }

    @Test
    fun `hidden apps are left out of A-Z, Work and recent installs but private apps cannot be hidden`() {
        val spotify = app("Spotify", installTime = 900L)
        val signal = app("Signal")
        val slack = app("Slack", pkg = "com.slack", isWork = true)
        val bank = app("Bank", pkg = "com.bank", isPrivate = true)
        val apps = listOf(spotify, signal, slack, bank).sorted()

        val index = buildAppIndex(
            apps = apps,
            privateSpace = PrivateSpaceState(isPresent = true, isLocked = false),
            hiddenAppKeys = setOf(spotify.appKey, slack.appKey, bank.appKey),
        )

        assertEquals(listOf("Signal"), index.appsBySection['S']?.map { it.appLabel })
        assertTrue(index.workApps.isEmpty())
        assertNull(index.workHeaderRowIndex)
        assertTrue(RailEntry.Work !in index.railEntries)
        assertEquals(listOf(bank), index.privateApps)
        assertTrue(index.recentInstalls.none { it.appKey == spotify.appKey })
        assertTrue(
            index.flatRows.none { row ->
                (row as? AlphabetListRow.App)?.app == spotify ||
                    (row as? AlphabetListRow.WorkApp)?.app == slack
            }
        )
    }

    @Test
    fun `hiding every app of a letter removes that letter from the rail`() {
        val zoom = app("Zoom")
        val index = buildAppIndex(listOf(app("Airbnb"), zoom), hiddenAppKeys = setOf(zoom.appKey))

        assertEquals(listOf('A'), index.sections)
        assertTrue(RailEntry.Letter('Z') !in index.railEntries)
    }

    private fun folder(id: Long, name: String) = HomeEntry.Folder(
        id = id,
        name = name,
        position = 0,
        apps = emptyList(),
        totalStoredCount = 0,
    )

    @Test
    fun `sorted drawer folders sit in the A-Z list under their own name`() {
        val folderGames = folder(1L, "Games")
        val folderArcade = folder(2L, "Arcade")
        val index = buildAppIndex(
            apps = listOf(app("Airbnb"), app("Maps")).sorted(),
            folders = listOf(folderGames, folderArcade),
            drawerFoldersMode = DrawerFoldersMode.SORTED,
        )

        assertEquals(listOf('A', 'G', 'M'), index.sections)
        assertEquals(
            listOf(
                RailEntry.Favorites,
                RailEntry.Letter('A'),
                RailEntry.Letter('G'),
                RailEntry.Letter('M'),
                RailEntry.Launcher,
            ),
            index.railEntries,
        )
        val aHeader = index.sectionRowIndices.getValue('A')
        assertEquals(AlphabetListRow.Header('A'), index.flatRows[aHeader])
        assertEquals("Airbnb", (index.flatRows[aHeader + 1] as AlphabetListRow.App).app.appLabel)
        assertEquals(AlphabetListRow.Folder(folderArcade, 'A'), index.flatRows[aHeader + 2])
        val gHeader = index.sectionRowIndices.getValue('G')
        assertEquals(AlphabetListRow.Folder(folderGames, 'G'), index.flatRows[gHeader + 1])
        assertNull(index.foldersHeaderRowIndex)
        assertFalse(index.foldersHaveOwnSection)
    }

    @Test
    fun `section drawer folders are collected in a Folders section with its own rail entry before Work`() {
        val folderGames = folder(1L, "Games")
        val folderArcade = folder(2L, "Arcade")
        val workSlack = app("Slack", isWork = true)
        val index = buildAppIndex(
            apps = listOf(app("Maps"), workSlack).sorted(),
            folders = listOf(folderGames, folderArcade),
            drawerFoldersMode = DrawerFoldersMode.SECTION,
        )

        assertEquals(
            listOf(
                RailEntry.Favorites,
                RailEntry.Letter('M'),
                RailEntry.Folders,
                RailEntry.Work,
                RailEntry.Launcher,
            ),
            index.railEntries,
        )
        assertTrue(index.foldersHaveOwnSection)
        val headerIdx = index.foldersHeaderRowIndex!!
        assertEquals(AlphabetListRow.FoldersHeader, index.flatRows[headerIdx])
        assertEquals(AlphabetListRow.Folder(folderArcade, null), index.flatRows[headerIdx + 1])
        assertEquals(AlphabetListRow.Folder(folderGames, null), index.flatRows[headerIdx + 2])
        assertEquals(AlphabetListRow.WorkHeader, index.flatRows[headerIdx + 3])
    }

    @Test
    fun `index with only drawer folders still lists them`() {
        val folderGames = folder(1L, "Games")
        val sectionIndex = buildAppIndex(
            apps = emptyList(),
            folders = listOf(folderGames),
            drawerFoldersMode = DrawerFoldersMode.SECTION,
        )
        assertEquals(
            listOf(RailEntry.Favorites, RailEntry.Folders, RailEntry.Launcher),
            sectionIndex.railEntries,
        )
        assertEquals(AlphabetListRow.FoldersHeader, sectionIndex.flatRows[0])
        assertEquals(AlphabetListRow.Folder(folderGames, null), sectionIndex.flatRows[1])
        assertEquals(AlphabetListRow.LauncherFooter, sectionIndex.flatRows[2])

        val sortedIndex = buildAppIndex(
            apps = emptyList(),
            folders = listOf(folderGames),
            drawerFoldersMode = DrawerFoldersMode.SORTED,
        )
        assertEquals(listOf('G'), sortedIndex.sections)
        assertEquals(AlphabetListRow.Folder(folderGames, 'G'), sortedIndex.flatRows[1])
        assertTrue(RailEntry.Folders !in sortedIndex.railEntries)
    }

    @Test
    fun `recentInstallsCutoffMs respects 30-day window, newer clear time, and clamps negatives`() {
        val now = 100L * 24L * 60L * 60L * 1000L
        assertEquals(now - RECENT_INSTALLS_WINDOW_MS, recentInstallsCutoffMs(nowMs = now))
        assertEquals(
            now - 1_000L,
            recentInstallsCutoffMs(nowMs = now, clearedAtMs = now - 1_000L),
        )
        assertEquals(
            now - RECENT_INSTALLS_WINDOW_MS,
            recentInstallsCutoffMs(nowMs = now, clearedAtMs = now - RECENT_INSTALLS_WINDOW_MS - 1_000L),
        )
        assertEquals(0L, recentInstallsCutoffMs(nowMs = 1_000L, clearedAtMs = -500L))
    }

    @Test
    fun `buildAppIndex drops apps at or before recentInstallsMinTimeMs without system fallback`() {
        val oldUser = app("OldUser", "com.old.user", installTime = 100L, isSystem = false)
        val boundaryUser = app("Boundary", "com.boundary", installTime = 500L, isSystem = false)
        val newUser = app("NewUser", "com.new.user", installTime = 501L, isSystem = false)
        val newSys = app("NewSys", "com.new.sys", installTime = 900L, isSystem = true)

        val withMatch = buildAppIndex(
            apps = listOf(oldUser, boundaryUser, newUser, newSys).sorted(),
            recentInstallsMinTimeMs = 500L,
        )
        assertEquals(listOf(newUser), withMatch.recentInstalls)

        val empty = buildAppIndex(
            apps = listOf(oldUser, boundaryUser, newSys).sorted(),
            recentInstallsMinTimeMs = 500L,
        )
        assertTrue(empty.recentInstalls.isEmpty())
    }
}
