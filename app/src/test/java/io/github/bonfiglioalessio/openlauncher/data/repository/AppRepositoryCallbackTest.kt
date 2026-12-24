package io.github.bonfiglioalessio.openlauncher.data.repository

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.HomeShortcutDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.IconPackMapping
import io.github.bonfiglioalessio.openlauncher.util.LoadedIconPack
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AppRepositoryCallbackTest {

    private val primaryProfile = Process.myUserHandle()
    private lateinit var launcherApps: LauncherApps
    private lateinit var userManager: UserManager
    private lateinit var context: Context
    private lateinit var favoriteDao: FavoriteDao
    private lateinit var folderDao: FolderDao
    private lateinit var searchHistoryDao: SearchHistoryDao
    private lateinit var homeShortcutDao: HomeShortcutDao
    private lateinit var repo: AppRepository

    @Before
    fun setUp() {
        launcherApps = mockk(relaxed = true)
        userManager = mockk(relaxed = true) {
            every { userProfiles } returns listOf(primaryProfile)
            every { getSerialNumberForUser(primaryProfile) } returns 0L
            every { getUserForSerialNumber(0L) } returns primaryProfile
        }
        context = mockk(relaxed = true) {
            every { getSystemService(Context.LAUNCHER_APPS_SERVICE) } returns launcherApps
            every { getSystemService(Context.USER_SERVICE) } returns userManager
        }
        favoriteDao = mockk(relaxed = true)
        folderDao = mockk(relaxed = true)
        searchHistoryDao = mockk(relaxed = true)
        homeShortcutDao = mockk(relaxed = true)

        repo = AppRepository(
            context = context,
            favoriteDao = favoriteDao,
            folderDao = folderDao,
            searchHistoryDao = searchHistoryDao,
            homeShortcutDao = homeShortcutDao,
        )
    }

    @After
    fun tearDown() {
        AppIconCache.setActiveIconPack(null, force = true)
    }

    private fun fakeActivity(label: String, pkg: String): LauncherActivityInfo {
        val appInfo = ApplicationInfo().apply {
            packageName = pkg
            flags = 0
        }
        return mockk(relaxed = true) {
            every { this@mockk.label } returns label
            every { applicationInfo } returns appInfo
            every { componentName } returns ComponentName(pkg, "$pkg.MainActivity")
            every { firstInstallTime } returns 1_000L
        }
    }

    @Test
    fun `registerCallback and unregisterCallback are reference counted`() {
        repo.registerCallback()
        repo.registerCallback()
        verify(exactly = 1) { launcherApps.registerCallback(any(), any()) }

        repo.unregisterCallback()
        verify(exactly = 0) { launcherApps.unregisterCallback(any()) }

        repo.unregisterCallback()
        verify(exactly = 1) { launcherApps.unregisterCallback(any()) }
    }

    @Test
    fun `handlePackageBroadcast removes app for PACKAGE_REMOVED and PACKAGE_FULLY_REMOVED unless replacing`() = runTest {
        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Alpha", "com.example.alpha"),
            fakeActivity("Beta", "com.example.beta"),
            fakeActivity("Gamma", "com.example.gamma"),
        )
        repo.refreshApps()
        assertEquals(3, repo.appList.value.size)

        // Updating a package (replacing = true) must keep the app listed.
        repo.handlePackageBroadcast(Intent.ACTION_PACKAGE_REMOVED, "com.example.alpha", replacing = true)
        assertEquals(
            listOf("com.example.alpha", "com.example.beta", "com.example.gamma"),
            repo.appList.value.map { it.packageName },
        )

        // Real removal via ACTION_PACKAGE_REMOVED removes it immediately.
        repo.handlePackageBroadcast(Intent.ACTION_PACKAGE_REMOVED, "com.example.alpha", replacing = false)
        assertEquals(
            listOf("com.example.beta", "com.example.gamma"),
            repo.appList.value.map { it.packageName },
        )
        coVerify(timeout = 2_000L, exactly = 1) { favoriteDao.deleteByPackageAndUser("com.example.alpha", "0") }

        // Removal via ACTION_PACKAGE_FULLY_REMOVED also removes it even if replacing flag is set.
        repo.handlePackageBroadcast(Intent.ACTION_PACKAGE_FULLY_REMOVED, "com.example.beta", replacing = true)
        assertEquals(
            listOf("com.example.gamma"),
            repo.appList.value.map { it.packageName },
        )
        coVerify(timeout = 2_000L, exactly = 1) { favoriteDao.deleteByPackageAndUser("com.example.beta", "0") }
    }

    @Test
    fun `verifyPendingUninstallsNow removes uninstalled app and keeps still installed app`() = runTest {
        val alphaActivity = fakeActivity("Alpha", "com.example.alpha")
        val betaActivity = fakeActivity("Beta", "com.example.beta")
        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(alphaActivity, betaActivity)
        repo.refreshApps()

        every { launcherApps.getActivityList("com.example.alpha", primaryProfile) } returns emptyList()
        every { launcherApps.getActivityList("com.example.beta", primaryProfile) } returns listOf(betaActivity)

        val now = SystemClock.elapsedRealtime()
        repo.markPendingUninstall("com.example.alpha", 0L)
        repo.markPendingUninstall("com.example.beta", 0L)

        val remaining = repo.verifyPendingUninstallsNow(nowElapsedMs = now)

        assertEquals(1, remaining)
        assertEquals(listOf("com.example.beta"), repo.appList.value.map { it.packageName })
        coVerify(timeout = 2_000L, exactly = 1) { favoriteDao.deleteByPackageAndUser("com.example.alpha", "0") }
        coVerify(timeout = 2_000L, exactly = 1) { folderDao.deleteAppsByPackageAndUser("com.example.alpha", "0") }
        coVerify(timeout = 2_000L, exactly = 1) { searchHistoryDao.deleteByPackageAndUser("com.example.alpha", "0") }
        coVerify(timeout = 2_000L, exactly = 1) { homeShortcutDao.deleteByPackageAndUser("com.example.alpha", "0") }
        assertTrue(repo.appList.value.none { it.packageName == "com.example.alpha" })
    }

    @Test
    fun `markForceRefreshOnNextResume bypasses staleness once`() {
        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Alpha", "com.example.alpha"),
        )
        repo.refreshApps()
        assertFalse(repo.refreshAppsIfStale(minIntervalMs = 60_000L))

        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Alpha", "com.example.alpha"),
            fakeActivity("Beta", "com.example.beta"),
        )
        repo.markForceRefreshOnNextResume()
        assertTrue(repo.refreshAppsIfStale(minIntervalMs = 60_000L))
        assertEquals(listOf("com.example.alpha", "com.example.beta"), repo.appList.value.map { it.packageName })
        assertFalse(repo.refreshAppsIfStale(minIntervalMs = 60_000L))
    }

    @Test
    fun `verifyPendingUninstallsNow updates changed label and keeps unchanged app`() {
        val alphaOld = fakeActivity("Alpha", "com.example.alpha")
        val beta = fakeActivity("Beta", "com.example.beta")
        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(alphaOld, beta)
        repo.refreshApps()

        val alphaRenamed = fakeActivity("Alpha Legacy", "com.example.alpha")
        every { launcherApps.getActivityList("com.example.alpha", primaryProfile) } returns listOf(alphaRenamed)
        every { launcherApps.getActivityList("com.example.beta", primaryProfile) } returns listOf(beta)

        val now = SystemClock.elapsedRealtime()
        repo.markPendingPackageCheck("com.example.alpha", 0L)
        repo.markPendingPackageCheck("com.example.beta", 0L)

        val remaining = repo.verifyPendingUninstallsNow(nowElapsedMs = now)

        assertEquals(1, remaining)
        assertEquals("Alpha Legacy", repo.appList.value.first { it.packageName == "com.example.alpha" }.appLabel)
        assertEquals("Beta", repo.appList.value.first { it.packageName == "com.example.beta" }.appLabel)
    }

    @Test
    fun `handleProfileOrLocaleBroadcast clears icon cache and refreshes apps on locale change`() {
        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Settings", "com.android.settings"),
        )
        repo.refreshApps()
        val initialGen = AppIconCache.iconGeneration.value

        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Impostazioni", "com.android.settings"),
        )
        repo.handleProfileOrLocaleBroadcast(Intent.ACTION_LOCALE_CHANGED)

        assertTrue(AppIconCache.iconGeneration.value > initialGen)
        assertEquals("Impostazioni", repo.appList.value.single().appLabel)
    }

    @Test
    fun `handlePackageRemoved resets active icon pack and bumps iconGeneration`() {
        val pack = LoadedIconPack(
            packageName = "com.example.iconpack",
            resources = mockk<Resources>(relaxed = true),
            mapping = IconPackMapping(emptyMap(), emptyMap()),
        )
        AppIconCache.setActiveIconPack(pack, force = true)
        val initialGen = AppIconCache.iconGeneration.value

        repo.handlePackageRemoved("com.example.iconpack", primaryProfile)

        val deadline = System.currentTimeMillis() + 2_000L
        while (AppIconCache.activeIconPackPackage() != null && System.currentTimeMillis() < deadline) {
            Thread.sleep(10L)
        }
        assertNull(AppIconCache.activeIconPackPackage())
        assertTrue(AppIconCache.iconGeneration.value > initialGen)
    }

    @Test
    @Config(sdk = [35])
    fun `refreshAppsIfStale refreshes immediately when default home role changes`() {
        val roleManager = mockk<RoleManager>()
        var holdsHome = false
        every { roleManager.isRoleHeld(RoleManager.ROLE_HOME) } answers { holdsHome }
        every { context.getSystemService(Context.ROLE_SERVICE) } returns roleManager

        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Alpha", "com.example.alpha"),
        )
        repo.refreshApps()
        assertFalse(repo.refreshAppsIfStale(minIntervalMs = 60_000L))

        holdsHome = true
        every { launcherApps.getActivityList(null, primaryProfile) } returns listOf(
            fakeActivity("Alpha", "com.example.alpha"),
            fakeActivity("Beta", "com.example.beta"),
        )
        assertTrue(repo.refreshAppsIfStale(minIntervalMs = 60_000L))
        assertEquals(listOf("com.example.alpha", "com.example.beta"), repo.appList.value.map { it.packageName })
        assertFalse(repo.refreshAppsIfStale(minIntervalMs = 60_000L))
    }

    @Test
    fun `refreshAppsIfStale returns false while refreshApps is already running`() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val callCount = AtomicInteger(0)
        every { launcherApps.getActivityList(null, primaryProfile) } answers {
            callCount.incrementAndGet()
            entered.countDown()
            release.await(2, TimeUnit.SECONDS)
            listOf(fakeActivity("Alpha", "com.example.alpha"))
        }

        val worker = Thread { repo.refreshApps() }
        worker.start()
        assertTrue(entered.await(2, TimeUnit.SECONDS))

        val concurrentResult = AtomicBoolean(true)
        concurrentResult.set(repo.refreshAppsIfStale(minIntervalMs = 0L))

        release.countDown()
        worker.join(2_000L)

        assertFalse(concurrentResult.get())
        assertEquals(1, callCount.get())
        assertEquals(listOf("com.example.alpha"), repo.appList.value.map { it.packageName })
    }
}
