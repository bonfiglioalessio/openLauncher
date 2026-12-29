package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.sysinfo.SystemInfoSnapshot
import io.github.bonfiglioalessio.openlauncher.ui.components.PendingMindfulLaunch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeModalStateTest {

    private val userHandle = Process.myUserHandle()

    private fun sampleApp(pkg: String = "com.example.app") = AppInfo(
        appLabel = "App",
        packageName = pkg,
        activityClassName = "$pkg.MainActivity",
        userHandle = userHandle,
        userSerialNumber = 0L,
    )

    @Test
    fun `dismissAll resets every modal and dialog field`() {
        val state = HomeModalState()
        val app = sampleApp()
        val shortcut = HomeEntry.Shortcut(
            position = 0,
            shortcut = HomeShortcut(0, app.packageName, "s1", "Shortcut", "0"),
            app = app,
            label = "Shortcut",
        )
        state.modalApp = app
        state.modalFolderContextId = 7L
        state.modalShortcut = shortcut
        state.openFolderId = 3L
        state.editingFolderId = 4L
        state.addToFolderApp = app
        state.renameApp = app
        state.changeIconApp = app
        state.showTodoEditor = true
        state.editingTodoTask = TodoTask(id = 1L, text = "Task")
        state.todoInitialDayMillis = 12345L
        state.showEditQuickChips = true
        state.showEditQuickButton = true
        state.showEditWidgets = true
        state.showAccessibilityDisclosure = true
        state.systemInfoSheetSnapshot = SystemInfoSnapshot(batteryPercent = 80)
        state.showEditSystemMetrics = true
        state.showHomeMenu = true
        state.pendingMindfulLaunch = PendingMindfulLaunch.App(
            app = app,
            fromSearch = false,
            preferHomeTransition = true,
        )

        state.dismissAll()

        assertNull(state.modalApp)
        assertNull(state.modalFolderContextId)
        assertNull(state.modalShortcut)
        assertNull(state.openFolderId)
        assertNull(state.editingFolderId)
        assertNull(state.addToFolderApp)
        assertNull(state.renameApp)
        assertNull(state.changeIconApp)
        assertFalse(state.showTodoEditor)
        assertNull(state.editingTodoTask)
        assertNull(state.todoInitialDayMillis)
        assertFalse(state.showEditQuickChips)
        assertFalse(state.showEditQuickButton)
        assertFalse(state.showEditWidgets)
        assertFalse(state.showAccessibilityDisclosure)
        assertNull(state.systemInfoSheetSnapshot)
        assertFalse(state.showEditSystemMetrics)
        assertFalse(state.showHomeMenu)
        assertNull(state.pendingMindfulLaunch)
    }

    @Test
    fun `openNewTodo and openEditTodo configure editor state`() {
        val state = HomeModalState()
        val task = TodoTask(id = 9L, text = "Buy milk")

        state.openEditTodo(task)
        assertTrue(state.showTodoEditor)
        assertEquals(task, state.editingTodoTask)
        assertNull(state.todoInitialDayMillis)
        assertEquals(EditorEntryKind.TODO, state.todoEditorInitialKind)

        state.openNewTodo(dayMillis = 999L, initialKind = EditorEntryKind.EVENT)
        assertTrue(state.showTodoEditor)
        assertNull(state.editingTodoTask)
        assertEquals(999L, state.todoInitialDayMillis)
        assertEquals(EditorEntryKind.EVENT, state.todoEditorInitialKind)
    }
}
