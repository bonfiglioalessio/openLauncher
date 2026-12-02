package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import org.junit.Assert.assertEquals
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
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
        firstInstallTime = installTime,
        isSystemApp = isSystem,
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
}
