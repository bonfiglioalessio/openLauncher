package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.ShortcutPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import java.text.Collator
import java.util.Locale
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeLayoutDraftTest {

    private val userHandle = Process.myUserHandle()

    private fun app(label: String, pkg: String, serial: Long = 0L, isPrivate: Boolean = false) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
        userSerialNumber = serial,
        isWorkProfile = serial > 0L && !isPrivate,
        isPrivateSpace = isPrivate,
    )

    @Test
    fun `fromStored interleaves apps and folders and mergeAppIntoFolder moves without duplicates`() {
        val fav0 = FavoriteApp(position = 0, packageName = "com.whatsapp", displayName = "WhatsApp", userHandleString = "0")
        val fav2 = FavoriteApp(position = 2, packageName = "com.chrome", displayName = "Chrome", userHandleString = "0")
        val folder1 = HomeFolder(id = 5L, name = "Social", position = 1)
        val folderApps = listOf(
            FolderApp(folderId = 5L, position = 0, packageName = "com.telegram", displayName = "Telegram", userHandleString = "0"),
        )

        val initial = HomeEditDraft.fromStored(listOf(fav0, fav2), listOf(folder1), folderApps)
        assertEquals(listOf("app:com.whatsapp|0", "folder:5", "app:com.chrome|0"), initial.entries.map { it.stableKey })

        // Drag WhatsApp (index 0) onto folder Social (index 1)
        val merged = initial.mergeAppIntoFolder(fromIndex = 0, targetFolderIndex = 1)
        assertEquals(listOf("folder:5", "app:com.chrome|0"), merged.entries.map { it.stableKey })
        assertEquals(
            listOf("com.telegram|0", "com.whatsapp|0"),
            merged.folderApps[5L]?.map { it.appKey },
        )

        // Merging Chrome again when Telegram is already there deduplicates cleanly
        val afterDupMerge = merged.mergeAppIntoFolder(fromIndex = 1, targetFolderIndex = 0)
        assertEquals(1, afterDupMerge.entries.size)
        assertEquals(3, afterDupMerge.folderApps[5L]?.size)
    }

    @Test
    fun `mergeAppIntoFolder moves a top-level shortcut into folderShortcuts without duplicates`() {
        val fav0 = FavoriteApp(position = 0, packageName = "com.whatsapp", displayName = "WhatsApp", userHandleString = "0")
        val folder = HomeFolder(id = 5L, name = "Social", position = 1)
        val timer = HomeShortcut(
            position = 2,
            packageName = "com.tools",
            shortcutId = "timer",
            label = "Timer",
            userHandleString = "0",
        )
        val initial = HomeEditDraft.fromStored(
            favorites = listOf(fav0),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(timer),
            folderShortcutsByFolderId = mapOf(5L to emptyList()),
        )
        assertEquals(listOf("app:com.whatsapp|0", "folder:5", "shortcut:com.tools|0|timer"), initial.entries.map { it.stableKey })

        // Drag the shortcut (index 2) onto folder Social (index 1)
        val merged = initial.mergeAppIntoFolder(fromIndex = 2, targetFolderIndex = 1)
        assertEquals(listOf("app:com.whatsapp|0", "folder:5"), merged.entries.map { it.stableKey })
        assertEquals(listOf("com.tools|0|timer"), merged.shortcutsForFolder(5L).map { it.shortcutKey })
        assertEquals(listOf(0), merged.shortcutsForFolder(5L).map { it.position })

        // Dropping the same shortcut again does not duplicate its membership.
        val again = merged.copy(entries = merged.entries + HomeEditEntry.Shortcut(timer))
        val duplicate = again.mergeAppIntoFolder(fromIndex = again.entries.lastIndex, targetFolderIndex = 1)
        assertEquals(1, duplicate.shortcutsForFolder(5L).size)

        // Dropping a folder onto a folder is a no-op, and merging without memberships still records the shortcut.
        assertSame(initial, initial.mergeAppIntoFolder(fromIndex = 1, targetFolderIndex = 1))
        val legacy = HomeEditDraft.fromStored(
            favorites = listOf(fav0),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(timer),
        )
        val mergedLegacy = legacy.mergeAppIntoFolder(fromIndex = 2, targetFolderIndex = 1)
        assertEquals(listOf("com.tools|0|timer"), mergedLegacy.shortcutsForFolder(5L).map { it.shortcutKey })
    }

    @Test
    fun `fromStored hides shortcuts already inside a Home folder and keeps drawer folder members top-level`() {
        val homeFolder = HomeFolder(id = 5L, name = "Home Folder", position = 0)
        val drawerFolder = HomeFolder(id = 6L, name = "Drawer Folder", position = 1, placement = FolderPlacement.DRAWER.id)
        val inHome = HomeShortcut(position = 2, packageName = "com.tools", shortcutId = "timer", label = "Timer")
        val inDrawer = HomeShortcut(position = 3, packageName = "com.tools", shortcutId = "stopwatch", label = "Stopwatch")
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(homeFolder, drawerFolder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(inHome, inDrawer),
            folderShortcutsByFolderId = mapOf(
                5L to listOf(FolderShortcut(5L, 0, "com.tools", "timer", "0")),
                6L to listOf(FolderShortcut(6L, 0, "com.tools", "stopwatch", "0")),
            ),
        )
        // The home-folder shortcut is rendered by the folder, not twice at top level.
        assertEquals(
            listOf("folder:5", "folder:6", "shortcut:com.tools|0|stopwatch"),
            draft.entries.map { it.stableKey },
        )
    }

    @Test
    fun `updateDraftFolder keeps drawer folder from consuming a top-level shortcut and retains memberships`() {
        val folder = HomeFolder(id = 7L, name = "AI", position = 0)
        val grok = HomeShortcut(position = 1, packageName = "com.browser", shortcutId = "web-grok", label = "Grok")
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(grok),
            folderShortcutsByFolderId = mapOf(7L to emptyList()),
        )
        val movedToDrawer = draft.updateDraftFolder(
            folderId = 7L,
            name = "AI",
            apps = emptyList(),
            fallbackName = "Folder",
            placement = FolderPlacement.DRAWER,
            shortcuts = listOf(FolderShortcut(7L, 0, grok.packageName, grok.shortcutId, "0")),
        )
        // A drawer-only folder keeps its shortcut in the folder and does not hide the Home copy.
        assertEquals(listOf("shortcut:com.browser|0|web-grok"), movedToDrawer.entries.filterIsInstance<HomeEditEntry.Shortcut>().map { it.stableKey })
        assertEquals(listOf("web-grok"), movedToDrawer.shortcutsForFolder(7L).map { it.shortcutId })

        // Removing the membership restores the Home shortcut from the draft entries.
        val removed = movedToDrawer.updateDraftFolder(
            folderId = 7L,
            name = "AI",
            apps = emptyList(),
            fallbackName = "Folder",
            placement = FolderPlacement.DRAWER,
            shortcuts = emptyList(),
        )
        assertEquals(listOf("shortcut:com.browser|0|web-grok"), removed.entries.filterIsInstance<HomeEditEntry.Shortcut>().map { it.stableKey })
        assertEquals(emptyList<String>(), removed.shortcutsForFolder(7L).map { it.shortcutId })
    }

    @Test
    fun `updateDraftFolder restores a shortcut that leaves its last Home folder and keeps its label`() {
        val folder = HomeFolder(id = 5L, name = "Tools", position = 0)
        val timer = HomeShortcut(
            position = 1,
            packageName = "com.tools",
            shortcutId = "timer",
            label = "Timer",
            customLabel = "Kitchen timer",
            placement = ShortcutPlacement.FOLDER_ONLY.id,
        )
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(timer),
            folderShortcutsByFolderId = mapOf(5L to listOf(FolderShortcut(5L, 0, "com.tools", "timer", "0"))),
        )
        assertEquals(listOf("folder:5"), draft.entries.map { it.stableKey })

        val removed = draft.updateDraftFolder(
            folderId = 5L,
            name = "Tools",
            apps = emptyList(),
            fallbackName = "Folder",
            shortcuts = emptyList(),
        )
        val restored = removed.entries.filterIsInstance<HomeEditEntry.Shortcut>().single()
        assertEquals("shortcut:com.tools|0|timer", restored.stableKey)
        assertEquals("Timer", restored.shortcut.label)
        assertEquals("Kitchen timer", restored.shortcut.customLabel)
        assertTrue(restored.shortcut.isOnHome)
        assertTrue(removed.shortcutsForFolder(5L).isEmpty())
    }

    @Test
    fun `updateDraftFolder keeps a shortcut that is still inside another Home folder`() {
        val tools = HomeFolder(id = 5L, name = "Tools", position = 0)
        val more = HomeFolder(id = 6L, name = "More", position = 1)
        val timer = HomeShortcut(
            position = 2,
            packageName = "com.tools",
            shortcutId = "timer",
            label = "Timer",
            placement = ShortcutPlacement.FOLDER_ONLY.id,
        )
        val membership = { folderId: Long -> FolderShortcut(folderId, 0, "com.tools", "timer", "0") }
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(tools, more),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(timer),
            folderShortcutsByFolderId = mapOf(5L to listOf(membership(5L)), 6L to listOf(membership(6L))),
        )
        val removed = draft.updateDraftFolder(
            folderId = 5L,
            name = "Tools",
            apps = emptyList(),
            fallbackName = "Folder",
            shortcuts = emptyList(),
        )
        assertEquals(listOf("folder:5", "folder:6"), removed.entries.map { it.stableKey })
        assertTrue(removed.shortcutsForFolder(5L).isEmpty())
        assertEquals(listOf("timer"), removed.shortcutsForFolder(6L).map { it.shortcutId })
    }

    @Test
    fun `updateDraftFolder returns a shortcut when its folder leaves Home`() {
        val folder = HomeFolder(id = 5L, name = "Tools", position = 0)
        val timer = HomeShortcut(
            position = 1,
            packageName = "com.tools",
            shortcutId = "timer",
            label = "Timer",
            placement = ShortcutPlacement.FOLDER_ONLY.id,
        )
        val membership = listOf(FolderShortcut(5L, 0, "com.tools", "timer", "0"))
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(timer),
            folderShortcutsByFolderId = mapOf(5L to membership),
        )
        val moved = draft.updateDraftFolder(
            folderId = 5L,
            name = "Tools",
            apps = emptyList(),
            fallbackName = "Folder",
            placement = FolderPlacement.DRAWER,
            shortcuts = membership,
        )
        val restored = moved.entries.filterIsInstance<HomeEditEntry.Shortcut>().single()
        assertEquals("shortcut:com.tools|0|timer", restored.stableKey)
        assertEquals("Timer", restored.shortcut.label)
        assertTrue(restored.shortcut.isOnHome)
        assertEquals(listOf("timer"), moved.shortcutsForFolder(5L).map { it.shortcutId })
    }

    @Test
    fun `ungroupDraftFolder promotes folder shortcuts back to top-level entries`() {
        val folder = HomeFolder(id = 8L, name = "Tools", position = 0)
        val timer = HomeShortcut(position = 0, packageName = "com.tools", shortcutId = "timer", label = "Timer")
        val draft = HomeEditDraft.fromStored(
            favorites = emptyList(),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(timer),
            folderShortcutsByFolderId = mapOf(8L to listOf(FolderShortcut(8L, 0, "com.tools", "timer", "0"))),
        )
        assertEquals(listOf("folder:8"), draft.entries.map { it.stableKey })
        val ungrouped = draft.ungroupDraftFolder(8L)
        assertEquals(listOf("shortcut:com.tools|0|timer"), ungrouped.entries.map { it.stableKey })
        assertTrue(ungrouped.shortcutsForFolder(8L).isEmpty())
    }

    @Test
    fun `createDraftFolder updateDraftFolder and ungroupDraftFolder maintain consistency and exclude duplicates`() {
        val fav0 = FavoriteApp(position = 0, packageName = "com.whatsapp", displayName = "WhatsApp", userHandleString = "0")
        val fav1 = FavoriteApp(position = 1, packageName = "com.spotify", displayName = "Spotify", userHandleString = "0")
        val draft0 = HomeEditDraft.fromStored(listOf(fav0, fav1), emptyList(), emptyMap())

        // Create new folder containing WhatsApp + Signal -> strips top-level WhatsApp
        val signal = app("Signal", "org.signal")
        val whatsapp = app("WhatsApp", "com.whatsapp")
        val secret = app("Secret", "com.secret", serial = 15L, isPrivate = true)
        val draft1 = draft0.createDraftFolder(
            name = "Chat",
            apps = listOf(
                FolderApp(0L, 0, whatsapp.packageName, whatsapp.activityClassName, whatsapp.appLabel, "0"),
                FolderApp(0L, 1, signal.packageName, signal.activityClassName, signal.appLabel, "0"),
                FolderApp(0L, 2, secret.packageName, secret.activityClassName, secret.appLabel, "15"),
            ),
            fallbackName = "Folder",
            privateKeys = setOf(secret.appKey),
        )
        assertEquals(listOf("app:com.spotify|0", "folder:-1"), draft1.entries.map { it.stableKey })
        assertEquals(listOf("com.whatsapp|0", "org.signal|0"), draft1.folderApps[-1L]?.map { it.appKey })

        // Re-add Spotify inside folder via updateDraftFolder -> strips top-level Spotify
        val draft2 = draft1.updateDraftFolder(
            folderId = -1L,
            name = "Media & Chat",
            apps = listOf(
                FolderApp(-1L, 0, "com.whatsapp", null, "WhatsApp", "0"),
                FolderApp(-1L, 1, "com.spotify", null, "Spotify", "0"),
            ),
            fallbackName = "Folder",
            privateKeys = setOf(secret.appKey),
        )
        assertEquals(listOf("folder:-1"), draft2.entries.map { it.stableKey })
        assertEquals("Media & Chat", (draft2.entries.single() as HomeEditEntry.Folder).name)

        // Add WhatsApp back at top level manually (simulating explicit fav outside) -> ungroup should skip dup WhatsApp
        val draftWithFav = draft2.copy(
            entries = listOf(
                HomeEditEntry.App(fav0),
                HomeEditEntry.Folder(-1L, "Media & Chat"),
            )
        )
        val ungrouped = draftWithFav.ungroupDraftFolder(-1L)
        assertFalse(ungrouped.folderApps.containsKey(-1L))
        assertEquals(listOf("app:com.whatsapp|0", "app:com.spotify|0"), ungrouped.entries.map { it.stableKey })
        assertTrue(ungrouped.ungroupedFolderIds.isEmpty()) // negative temp ID doesn't need DB ungroup
    }

    @Test
    fun `sortedAlphabetically sorts mixed apps, folders, and shortcuts with custom labels and collator`() {
        val emptyDraft = HomeEditDraft(entries = emptyList(), folderApps = emptyMap())
        assertSame(emptyDraft, emptyDraft.sortedAlphabetically(labelFor = { it.stableKey }))

        val favZ = FavoriteApp(position = 0, packageName = "com.z", displayName = "Zebra", userHandleString = "0")
        val favA = FavoriteApp(position = 1, packageName = "com.a", displayName = "éditor", userHandleString = "0")
        val folderM = HomeFolder(id = 2L, name = "Media", position = 2)
        val shortcutB = HomeShortcut(position = 3, packageName = "com.tools", shortcutId = "s1", label = "Backup")

        val draft = HomeEditDraft.fromStored(
            favorites = listOf(favZ, favA),
            folders = listOf(folderM),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(shortcutB),
        )
        val customLabels = mapOf("app:com.z|0" to "Alpha")
        val sorted = draft.sortedAlphabetically(
            labelFor = { entry ->
                when (entry) {
                    is HomeEditEntry.App -> {
                        val key = "app:${entry.favorite.packageName}|${entry.favorite.userHandleString}"
                        customLabels[key] ?: entry.favorite.displayName
                    }
                    is HomeEditEntry.Folder -> entry.name
                    is HomeEditEntry.Shortcut -> entry.shortcut.label
                }
            },
            collator = Collator.getInstance(Locale.US).apply { strength = Collator.PRIMARY },
        )

        assertEquals(
            listOf("app:com.z|0", "shortcut:com.tools|0|s1", "app:com.a|0", "folder:2"),
            sorted.entries.map { it.stableKey },
        )
        // Sorting an already-sorted draft returns the same instance.
        assertSame(
            sorted,
            sorted.sortedAlphabetically(
                labelFor = { entry ->
                    when (entry) {
                        is HomeEditEntry.App -> {
                            val key = "app:${entry.favorite.packageName}|${entry.favorite.userHandleString}"
                            customLabels[key] ?: entry.favorite.displayName
                        }
                        is HomeEditEntry.Folder -> entry.name
                        is HomeEditEntry.Shortcut -> entry.shortcut.label
                    }
                },
                collator = Collator.getInstance(Locale.US).apply { strength = Collator.PRIMARY },
            ),
        )
    }

    @Test
    fun `reorderedByHomeKeys moves listed entries into their home slots and keeps other entries in place`() {
        val favA = FavoriteApp(position = 0, packageName = "com.a", displayName = "A", userHandleString = "0")
        val favB = FavoriteApp(position = 1, packageName = "com.b", displayName = "B", userHandleString = "0")
        val folder = HomeFolder(id = 2L, name = "Folder", position = 2)
        val offHome = FavoriteApp(position = 3, packageName = "com.off", displayName = "Off", userHandleString = "0")

        val draft = HomeEditDraft.fromStored(
            favorites = listOf(favA, favB, offHome),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
        )
        assertEquals(
            listOf("app:com.a|0", "app:com.b|0", "folder:2", "app:com.off|0"),
            draft.entries.map { it.stableKey },
        )

        val reordered = draft.reorderedByHomeKeys(
            listOf("folder:2", "app:com.b|0", "app:com.a|0"),
        )
        assertEquals(
            listOf("folder:2", "app:com.b|0", "app:com.a|0", "app:com.off|0"),
            reordered.entries.map { it.stableKey },
        )
        assertSame(draft, draft.reorderedByHomeKeys(listOf("app:com.a|0", "app:com.b|0", "folder:2")))
    }

    @Test
    fun `applySelectedApps updates top-level apps, preserves folders and shortcuts, and rejects Private Space`() {
        val favA = FavoriteApp(position = 0, packageName = "com.a", displayName = "Alpha", userHandleString = "0")
        val favB = FavoriteApp(position = 1, packageName = "com.b", displayName = "Beta", userHandleString = "0")
        val folder = HomeFolder(id = 2L, name = "Folder", position = 2)
        val shortcut = HomeShortcut(
            position = 3,
            packageName = "com.tools",
            shortcutId = "s1",
            label = "Timer",
            userHandleString = "0",
        )
        val draft = HomeEditDraft.fromStored(
            favorites = listOf(favA, favB),
            folders = listOf(folder),
            folderAppsByFolderId = emptyMap(),
            shortcuts = listOf(shortcut),
        )

        val appB = app("Beta", "com.b")
        val appC = app("Gamma", "com.c")
        val privateByFlag = app("Secret", "com.secret", isPrivate = true)
        val privateByKey = app("Vault", "com.vault", serial = 11L)

        val updated = draft.applySelectedApps(
            selectedApps = listOf(appC, appB, privateByFlag, privateByKey),
            privateKeys = setOf(privateByKey.appKey),
        )

        assertEquals(
            listOf("app:com.b|0", "folder:2", "shortcut:com.tools|0|s1", "app:com.c|0"),
            updated.entries.map { it.stableKey },
        )
        assertSame(
            updated,
            updated.applySelectedApps(listOf(appB, appC)),
        )
    }
}
