package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderOpenStyleHeightTest {

    @Test
    fun `sheet and popup cap the app list, full page has no height cap`() {
        assertEquals(420.dp, folderAppListMaxHeight(FolderOpenStyle.BOTTOM_SHEET, hasWidget = false))
        assertEquals(280.dp, folderAppListMaxHeight(FolderOpenStyle.BOTTOM_SHEET, hasWidget = true))
        assertEquals(420.dp, folderAppListMaxHeight(FolderOpenStyle.FLOATING_SHEET, hasWidget = false))
        assertEquals(280.dp, folderAppListMaxHeight(FolderOpenStyle.FLOATING_SHEET, hasWidget = true))
        assertEquals(380.dp, folderAppListMaxHeight(FolderOpenStyle.POPUP, hasWidget = false))
        assertEquals(240.dp, folderAppListMaxHeight(FolderOpenStyle.POPUP, hasWidget = true))
        assertNull(folderAppListMaxHeight(FolderOpenStyle.FULL_PAGE, hasWidget = false))
        assertNull(folderAppListMaxHeight(FolderOpenStyle.FULL_PAGE, hasWidget = true))
    }
}
