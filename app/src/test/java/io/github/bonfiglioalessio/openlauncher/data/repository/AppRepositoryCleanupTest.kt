package io.github.bonfiglioalessio.openlauncher.data.repository

import android.content.Context
import android.content.pm.LauncherApps
import android.os.UserManager
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AppRepositoryCleanupTest {

    @Test
    fun `appRepository constructs with folderDao and cleanup prunes favorites folders and history`() = runTest {
        val launcherApps = mockk<LauncherApps>(relaxed = true)
        val userManager = mockk<UserManager>(relaxed = true)
        val context = mockk<Context>(relaxed = true) {
            every { getSystemService(Context.LAUNCHER_APPS_SERVICE) } returns launcherApps
            every { getSystemService(Context.USER_SERVICE) } returns userManager
        }
        val favoriteDao = mockk<FavoriteDao>(relaxed = true)
        val folderDao = mockk<FolderDao>(relaxed = true)
        val searchHistoryDao = mockk<SearchHistoryDao>(relaxed = true)

        val repo = AppRepository(
            context = context,
            favoriteDao = favoriteDao,
            folderDao = folderDao,
            searchHistoryDao = searchHistoryDao,
        )

        repo.cleanupRemovedPackageData("com.example.app", 10L)

        coVerify(exactly = 1) { favoriteDao.deleteByPackageAndUser("com.example.app", "10") }
        coVerify(exactly = 1) { folderDao.deleteAppsByPackageAndUser("com.example.app", "10") }
        coVerify(exactly = 1) { searchHistoryDao.deleteByPackageAndUser("com.example.app", "10") }
    }
}
