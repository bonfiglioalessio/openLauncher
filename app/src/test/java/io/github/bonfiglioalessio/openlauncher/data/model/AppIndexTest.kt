package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import org.junit.Assert.assertEquals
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
        serial: Long = if (isWork) 10L else 0L,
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
}
