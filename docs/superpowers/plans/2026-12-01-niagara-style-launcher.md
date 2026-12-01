# OpenLauncher (Niagara-Style Ultra-Light) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Prune `openLauncher` of all unused features/billing/services and rebuild it into a low-RAM, 60/120fps Niagara-style launcher with an immersive wallpaper-first Home, GPU-driven wave alphabet rail, search overlay with recent/frequent history, recent installs view, Niagara-style 3-action app modal, and minimal settings — verified on the Android Emulator (`Medium_Phone_API_37.0`) before final deploy to Pixel 11 Pro.

**Architecture:** Deep pruning (Approach A) removes Play Billing, HAL, panels, folders, widgets, inline notifications, onboarding, and legacy drawers. The data layer becomes metadata-only (`@Immutable AppInfo` with zero `Drawable` retention), backed by a 3 MB byte-bounded lazy `AppIconCache`, a pre-computed `AppIndex`, Room v6 (`favorite_apps` without FK + `search_history`), and a slim `PrefsRepository`. A single state-driven `HomeScreen` (`Home` / `AlphabetScrubbing` / `AlphabetBrowse` / `RecentInstalls` / `Search`) keeps all transitions GPU-driven on top of the live wallpaper.

**Tech Stack:** Kotlin 2.4.10, Jetpack Compose (Material 3), Hilt 2.60.1, Room 2.8.4, DataStore Preferences 1.2.1, Gradle 9.7.1, AGP 9.3.2, JDK 25 (`"/Applications/Android Studio.app/Contents/jbr/Contents/Home"`), JUnit + MockK + Turbine + Robolectric, Android Emulator (`Medium_Phone_API_37.0`).

**Spec:** `docs/superpowers/specs/2026-12-01-niagara-style-launcher-design.md`

## Global Constraints
- Pin JDK 25 for every Gradle invocation: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon <task>`.
- Keep `applicationId = "com.ykatchou.ylauncher"`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`; rename `app_name` in `strings.xml` to `OpenLauncher`.
- Zero `Drawable` references retained in `AppInfo` or `AppRepository`; `AppIconCache` capped at 3 MB (`3072` KB) and trimmed in `YLauncherApp.onTrimMemory`.
- No unused permissions or services in `AndroidManifest.xml` (only `QUERY_ALL_PACKAGES`, `EXPAND_STATUS_BAR`, `REQUEST_DELETE_PACKAGES`).
- Wave alphabet rail animation must read pointer Y strictly inside `Modifier.graphicsLayer` (no layout passes per touch frame).
- App long-press modal everywhere contains strictly 3 actions: **Preferiti** (`Aggiungi ai preferiti` / `Rimuovi dai preferiti`), **Info app**, **Disinstalla**.
- No polling loops for Clock or Battery — use `BroadcastReceiver` (`ACTION_TIME_TICK`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, `ACTION_BATTERY_CHANGED`).
- Always target ADB commands explicitly with `-s <serial>` so Emulator (`emulator-5554`) and Pixel 11 Pro (`192.168.1.156:...`) never collide.

## Review Focus
1. **Accented & non-ASCII app labels (Italian locale):** `"Èlive"`, `"Àncora"`, `"1Password"` must bucket into `'E'`, `'A'`, `'#'` and match unaccented search queries (`"elive"`, `"ancora"`). *(Pinned in Task 1 & Task 3 tests)*
2. **Work Profile / multi-user duplicate package names:** Identical `packageName` across two `UserHandle` profiles must not collide in `AppIconCache`, `FavoriteApp`, or `search_history`, and uninstalling one profile must not remove the other's records. *(Pinned in Task 1 & Task 2 tests)*
3. **Room v5 → v6 migration with legacy folders & multiple panels:** Upgrading an existing DB with folder rows and multiple panels must preserve non-folder favorites from the lowest `panelId` re-indexed `0..N-1` and drop `panels`/`folders`/`folder_apps` without FK errors. *(Pinned in Task 2 test)*
4. **Empty / system-only recent installs & empty search history:** `recentInstalls` must fall back to all launchable apps if all apps have `isSystemApp = true`; empty `search_history` must return `null` last result and empty frequents; `lastSearchResult` must never be duplicated inside `frequentSearchResults`. *(Pinned in Task 1 & Task 3 tests)*
5. **Out-of-bounds drag coordinates & Home button reset:** Dragging above/below the wave rail clamps cleanly to `☆`/`°`, wave offset drops to `0f` outside the wave radius, and `onHomePressed()` from any mode resets cleanly to `HomeUiMode.Home`. *(Pinned in Task 3 & Task 4 tests)*

---

### Task 1: Metadata-Only `AppInfo`, Pre-Indexed `AppIndex` & Byte-Bounded `AppIconCache`

**Files:**
- Modify: `app/src/main/java/com/ykatchou/ylauncher/data/model/AppInfo.kt`
- Create: `app/src/main/java/com/ykatchou/ylauncher/data/model/AppIndex.kt`
- Modify: `app/src/main/java/com/ykatchou/ylauncher/util/AppIconCache.kt`
- Modify: `app/src/main/java/com/ykatchou/ylauncher/YLauncherApp.kt`
- Test: `app/src/test/java/com/ykatchou/ylauncher/data/model/AppInfoTest.kt`
- Create: `app/src/test/java/com/ykatchou/ylauncher/data/model/AppIndexTest.kt`
- Create: `app/src/test/java/com/ykatchou/ylauncher/util/AppIconCacheTest.kt`

**Interfaces:**
- Produces:
  - `@Immutable data class AppInfo(val appLabel: String, val packageName: String, val activityClassName: String?, val userHandle: UserHandle, val userSerialNumber: Long = 0L, val normalizedLabel: String = normalizeAppLabel(appLabel), val sectionChar: Char = computeSectionChar(appLabel), val firstInstallTime: Long = 0L, val isSystemApp: Boolean = false) : Comparable<AppInfo>` with `val appKey: String get() = "$packageName|$userSerialNumber"`.
  - `fun normalizeAppLabel(text: String): String` and `fun computeSectionChar(label: String): Char`.
  - `sealed interface RailEntry { data object Favorites : RailEntry; data class Letter(val char: Char) : RailEntry; data object Launcher : RailEntry }`.
  - `sealed interface AlphabetListRow { data class Header(val char: Char) : AlphabetListRow; data class App(val app: AppInfo) : AlphabetListRow; data object LauncherFooter : AlphabetListRow }`.
  - `@Immutable data class AppIndex(val sections: List<Char>, val railEntries: List<RailEntry>, val appsBySection: Map<Char, List<AppInfo>>, val flatRows: List<AlphabetListRow>, val sectionRowIndices: Map<Char, Int>, val launcherFooterRowIndex: Int, val recentInstalls: List<AppInfo>)`.
  - `fun buildAppIndex(apps: List<AppInfo>, maxRecent: Int = 15): AppIndex`.
  - `object AppIconCache`: `getIfCached(packageName: String, userSerialNumber: Long, sizePx: Int): ImageBitmap?`, `suspend fun loadIcon(launcherApps: LauncherApps, packageName: String, activityClassName: String?, userHandle: UserHandle, userSerialNumber: Long, sizePx: Int, densityDpi: Int): ImageBitmap?`, `putForTest(...)` (internal), `evict(packageName: String, userSerialNumber: Long? = null)`, `trimMemory(level: Int)`, `sizeKb(): Int`.

- [ ] **Step 1: Write failing unit tests for `AppInfo`, `AppIndex`, and `AppIconCache`**
  - Update `AppInfoTest.kt`: remove the obsolete `icon defaults to null` assertion; add assertions verifying `appKey == "$pkg|$serial"`, `computeSectionChar("Èlive") == 'E'`, `computeSectionChar("Àncora") == 'A'`, `computeSectionChar("1Password") == '#'`, `computeSectionChar("") == '#'`, `normalizeAppLabel("Café-App") == "cafeapp"`.
  - Create `AppIndexTest.kt`: test `buildAppIndex()` produces only non-empty sections in `'#'` then `'A'..'Z'` order, `railEntries` starts with `Favorites` and ends with `Launcher`, `sectionRowIndices` points to each `AlphabetListRow.Header`, `launcherFooterRowIndex` points to `LauncherFooter`, `recentInstalls` filters `isSystemApp == false` sorted by `firstInstallTime` desc capped at 15, and falls back to all apps when all apps are `isSystemApp == true`.
  - Create `AppIconCacheTest.kt`: test distinct `userSerialNumber` for identical `packageName` do not collide; `evict(pkg, serialA)` leaves `(pkg, serialB)` intact; `trimMemory(TRIM_MEMORY_RUNNING_LOW)` trims/clears cache; byte-based `sizeKb()` stays within `3072` KB.
- [ ] **Step 2: Run unit tests to verify failure**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "com.ykatchou.ylauncher.data.model.AppInfoTest" --tests "com.ykatchou.ylauncher.data.model.AppIndexTest" --tests "com.ykatchou.ylauncher.util.AppIconCacheTest"`
  - Expected: FAIL (compilation errors on new symbols).
- [ ] **Step 3: Implement `AppInfo`, `AppIndex`, `AppIconCache`, and `YLauncherApp.onTrimMemory`**
  - Update `AppInfo.kt` removing `icon: Drawable?` and adding `@Immutable`, `userSerialNumber`, `sectionChar`, `firstInstallTime`, `isSystemApp`, `appKey`, `normalizeAppLabel`, `computeSectionChar`.
  - Create `AppIndex.kt` with `RailEntry`, `AlphabetListRow`, `AppIndex`, `buildAppIndex`.
  - Refactor `AppIconCache.kt` to byte-bounded `LruCache<String, ImageBitmap>(3072)` (`sizeOf = maxOf(1, (bitmap.width * bitmap.height * 4) / 1024)`), lazy IO decoding via `LauncherApps.getActivityList(packageName, userHandle)` matching `activityClassName` (or first activity) + `getBadgedIcon(densityDpi).toBitmap(sizePx, sizePx).asImageBitmap()`, `evict`, and `trimMemory`.
  - Override `onTrimMemory(level: Int)` in `YLauncherApp.kt` to delegate to `AppIconCache.trimMemory(level)`.
- [ ] **Step 4: Re-run tests (if legacy files break compilation because `AppInfo.icon` was removed, complete Task 2 pruning immediately and then verify all Task 1 + Task 2 tests PASS together).**
- [ ] **Step 5: Commit once compiling and green.**

---

### Task 2: Deep Pruning, Room v6 (`favorite_apps` + `search_history`), Slim `PrefsRepository` & `AppRepository`

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`
- Delete: `app/src/main/java/com/ykatchou/ylauncher/billing/BillingManager.kt`, `service/NotificationService.kt`, `widget/LauncherWidgetHost.kt`, `ui/hal/*`, `ui/onboarding/*`, `ui/about/*`, `ui/drawer/*`, `ui/components/{AllAppsButton,AppWidgetContainer,CoffeeFab,NotificationBubble,RateFab,ReviewPromptDialog,WidgetPickerDialog,AlphabetSidebar}.kt`, `ui/home/{EditFolderDialog,EditPanelsDialog,FolderPickerDialog,FolderPopup,PanelPickerDialog,FavoriteItem}.kt`, `data/db/{FolderDao,PanelDao}.kt`, `data/model/{AppNotification,Folder,Panel,SwipeAction}.kt`, `data/repository/ConfigBackupRepository.kt`, `util/{FeedbackMailer,FlashlightHelper,PlayStoreLauncher,ReviewEligibility,TimeConstants,UsageStatsHelper}.kt`
- Delete obsolete tests: `app/src/test/java/com/ykatchou/ylauncher/{data/db/FavoritePanelForeignKeyTest.kt,data/model/FolderTest.kt,data/model/SwipeActionTest.kt,ui/drawer/AppDrawerViewModelTest.kt,util/ReviewEligibilityTest.kt,ui/home/HomeViewModelErrorTest.kt,ui/home/HomeViewModelTest.kt}` and `app/src/androidTest/java/com/ykatchou/ylauncher/{data/db/FolderDaoTest.kt,ui/home/HomeViewModelStartupRaceTest.kt}`
- Modify: `data/model/FavoriteApp.kt`, `data/db/FavoriteDao.kt`, `data/db/YLauncherDatabase.kt`, `di/AppModule.kt`, `data/repository/PrefsRepository.kt`, `data/repository/AppRepository.kt`
- Create: `data/model/SearchHistoryEntry.kt`, `data/db/SearchHistoryDao.kt`
- Temporarily strip deleted references in `MainActivity.kt`, `HomeScreen.kt`, `HomeViewModel.kt`, `SettingsScreen.kt`, `EditFavoritesSheet.kt` (minimal compiling shell)
- Test: `app/src/test/java/com/ykatchou/ylauncher/data/model/FavoriteAppTest.kt`, `app/src/test/java/com/ykatchou/ylauncher/data/db/Migration5To6Test.kt`, `app/src/test/java/com/ykatchou/ylauncher/data/repository/PrefsRepositoryTest.kt`

**Interfaces:**
- Consumes: `AppInfo`, `normalizeAppLabel`, `computeSectionChar`, `AppIconCache` from Task 1.
- Produces:
  - `@Entity(tableName = "favorite_apps") data class FavoriteApp(@PrimaryKey val position: Int, val packageName: String, val activityClassName: String? = null, val displayName: String, val userHandleString: String = "0")` with `val appKey: String get() = "$packageName|$userHandleString"`.
  - `@Entity(tableName = "search_history") data class SearchHistoryEntry(@PrimaryKey val appKey: String, val packageName: String, val activityClassName: String? = null, val userHandleString: String = "0", val searchCount: Int = 1, val lastSearchedAt: Long)`.
  - `FavoriteDao`: `getAllFavorites(): Flow<List<FavoriteApp>>`, `getAllFavoritesOnce(): List<FavoriteApp>`, `replaceAll(favorites: List<FavoriteApp>)`, `insertFavorite(favorite: FavoriteApp)`, `deleteByPackageAndUser(packageName: String, userHandleString: String)`, `deleteAll()`.
  - `SearchHistoryDao`: `observeAll(): Flow<List<SearchHistoryEntry>>`, `recordLaunch(appKey: String, packageName: String, activityClassName: String?, userHandleString: String, timestamp: Long)`, `deleteByPackageAndUser(packageName: String, userHandleString: String)`.
  - `data class HomePrefs(val hideStatusBar: Boolean = true, val hideNavBar: Boolean = true, val leftHandMode: Boolean = false, val textSizeScale: Float = 1f)`.
  - `PrefsRepository`: `homePrefs: Flow<HomePrefs>`, `textSizeScale: Flow<Float>`, `setHideStatusBar(Boolean)`, `setHideNavBar(Boolean)`, `setLeftHandMode(Boolean)`, `setTextSizeScale(Int)`.
  - `AppRepository`: `appList: StateFlow<List<AppInfo>>`, `refreshApps()`, `getAppList(): List<AppInfo>`, `registerCallback()`, `unregisterCallback()`, `userHandleForSerial(serial: Long): UserHandle`, `serialForUser(userHandle: UserHandle): Long`.

- [ ] **Step 1: Write failing tests (`Migration5To6Test.kt`, `PrefsRepositoryTest.kt`, update `FavoriteAppTest.kt`)**
  - `Migration5To6Test.kt` (Robolectric + `SupportSQLiteOpenHelper`): seed a real SQLite v5 schema with `panels` (id 0 & 1), `folders`, `folder_apps`, and `favorite_apps` (panel 0 apps at pos 0 & 2, a folder row at pos 1, panel 1 app at pos 3); run `MIGRATION_5_6.migrate(db)`; assert `panels`, `folders`, `folder_apps` are dropped, `favorite_apps` has 2 rows re-indexed `0, 1` with no `panelId`/`folderId`, and `search_history` exists and accepts composite `appKey` inserts for two profiles of the same package.
  - `PrefsRepositoryTest.kt`: verify `HomePrefs` defaults (`hideStatusBar = true`, `hideNavBar = true`, `leftHandMode = false`, `textSizeScale = 1f`) and setter round-trips.
- [ ] **Step 2: Remove pruned dependencies, permissions, and legacy files**
  - Edit `gradle/libs.versions.toml` & `app/build.gradle.kts` to remove `billing` / `billing-ktx`.
  - Edit `AndroidManifest.xml` to remove `BILLING`, `BIND_APPWIDGET`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `PACKAGE_USAGE_STATS`, and `<service NotificationService>`.
  - Update `strings.xml` with `app_name` = `OpenLauncher` and Italian UI strings (modal labels, search strings, settings labels).
  - Delete all listed legacy files and obsolete tests.
- [ ] **Step 3: Implement Room v6, slim `PrefsRepository`, refactored `AppRepository`, and minimal compiling shell for UI entrypoints**
  - Update `FavoriteApp.kt`, `FavoriteDao.kt` (plain interface/abstract without `Panel` FK logic), create `SearchHistoryEntry.kt` & `SearchHistoryDao.kt` (`@Transaction` `recordLaunch` increments `searchCount` and updates `lastSearchedAt` or inserts new row).
  - Update `YLauncherDatabase.kt` (version = 6, entities = `[FavoriteApp, SearchHistoryEntry]`) and `AppModule.kt` (`MIGRATION_5_6`, remove `FolderDao`/`PanelDao`/`LauncherWidgetHost` providers, add `provideSearchHistoryDao`).
  - Slim `PrefsRepository.kt` to `HomePrefs` and its 4 setters.
  - Refactor `AppRepository.kt`: stop calling `activity.getIcon(0)`, record `userSerialNumber = userManager.getSerialNumberForUser(profile)`, `firstInstallTime = activity.firstInstallTime`, `isSystemApp = (activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0`; in `onPackageRemoved`, evict `AppIconCache.evict(pkg, serial)` and delete from both `favoriteDao` and `searchHistoryDao` using `(pkg, serial.toString())`; expose `userHandleForSerial(serial)` and `serialForUser(user)`.
  - Update `MainActivity.kt`, `HomeScreen.kt`, `HomeViewModel.kt`, `SettingsScreen.kt`, `EditFavoritesSheet.kt` just enough to compile cleanly against the pruned DI graph.
- [ ] **Step 4: Run all unit tests to verify Tasks 1 & 2 pass**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest`
  - Expected: BUILD SUCCESSFUL, all tests in `AppInfoTest`, `AppIndexTest`, `AppIconCacheTest`, `FavoriteAppTest`, `Migration5To6Test`, `PrefsRepositoryTest` PASS.
- [ ] **Step 5: Commit**
  - `git add -A && git commit -m "refactor: prune legacy features and migrate to low-RAM data layer (Room v6)"`

---

### Task 3: `HomeViewModel` State Machine, Search Ranking & Event-Driven `ClockBatteryHeader`

**Files:**
- Modify: `app/src/main/java/com/ykatchou/ylauncher/ui/home/HomeViewModel.kt`
- Rename/Replace: `app/src/main/java/com/ykatchou/ylauncher/ui/components/ClockWidget.kt` → `app/src/main/java/com/ykatchou/ylauncher/ui/components/ClockBatteryHeader.kt`
- Create: `app/src/test/java/com/ykatchou/ylauncher/ui/home/HomeViewModelTest.kt`

**Interfaces:**
- Consumes: `AppRepository`, `AppIndex`, `buildAppIndex`, `FavoriteDao`, `SearchHistoryDao`, `PrefsRepository`, `AppIconCache`.
- Produces:
  - `sealed interface HomeUiMode`: `Home`, `AlphabetScrubbing(val entry: RailEntry)`, `AlphabetBrowse(val targetSection: Char? = null, val scrollToLauncherFooter: Boolean = false)`, `RecentInstalls`, `Search`.
  - `data class SearchSuggestion(val app: AppInfo, val isLastResult: Boolean)`.
  - `HomeViewModel`:
    - StateFlows: `uiMode: StateFlow<HomeUiMode>`, `appIndex: StateFlow<AppIndex>`, `favorites: StateFlow<List<FavoriteApp>>`, `favoriteKeys: StateFlow<Set<String>>`, `homePrefs: StateFlow<HomePrefs>`, `searchQuery: StateFlow<String>`, `searchSuggestions: StateFlow<List<SearchSuggestion>>`, `filteredApps: StateFlow<List<AppInfo>>`.
    - Actions: `startScrubbing(entry: RailEntry)`, `updateScrubbing(entry: RailEntry)`, `endScrubbing()`, `openRecentInstalls()`, `closeRecentInstalls()`, `openSearch()`, `updateSearchQuery(query: String)`, `closeSearch()`, `returnHome()`, `toggleFavorite(app: AppInfo)`, `reorderFavorites(reordered: List<FavoriteApp>)`, `recordSearchLaunch(app: AppInfo)`, `resolveApp(favorite: FavoriteApp): AppInfo?`, `refreshAppsIfEmpty()`.
  - `@Composable fun ClockBatteryHeader(onClockClick: () -> Unit, onDateClick: () -> Unit, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Write failing `HomeViewModelTest.kt`**
  - Test `startScrubbing` → `updateScrubbing(Letter('D'))` → `endScrubbing()` transitions to `AlphabetBrowse(targetSection = 'D')`.
  - Test `endScrubbing()` on `RailEntry.Favorites` transitions to `HomeUiMode.Home`; on `RailEntry.Launcher` transitions to `AlphabetBrowse(scrollToLauncherFooter = true)`.
  - Test `openRecentInstalls()` → `closeRecentInstalls()` returns to `AlphabetBrowse(scrollToLauncherFooter = true)`.
  - Test `returnHome()` from `Search`, `AlphabetBrowse`, and `RecentInstalls` resets to `HomeUiMode.Home` and clears `searchQuery`.
  - Test `toggleFavorite(app)` appends to `favorite_apps` when absent and deletes + re-indexes remaining positions `0..N-1` when present.
  - Test `searchSuggestions` when query is empty: most recent `lastSearchedAt` entry is first with `isLastResult = true`, followed by up to 5 highest-`searchCount` entries with `isLastResult = false` and **no duplicate** of the first entry; stale history entries for uninstalled apps are omitted.
  - Test `filteredApps` matches diacritic-normalized queries (e.g., query `"elive"` matches `"Èlive"`).
- [ ] **Step 2: Run test to verify failure**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "com.ykatchou.ylauncher.ui.home.HomeViewModelTest"`
  - Expected: FAIL.
- [ ] **Step 3: Implement `HomeViewModel.kt` and `ClockBatteryHeader.kt`**
  - `HomeViewModel`: compute `appIndex` on `Dispatchers.Default` via `flowOn(Dispatchers.Default)`; pre-warm favorite icons on `Dispatchers.IO` whenever `favorites` + `appList` are ready; implement `SearchSuggestion` ranking and `HomeUiMode` state machine cleanly.
  - `ClockBatteryHeader.kt` (delete old `ClockWidget.kt`): register a single `BroadcastReceiver` in `DisposableEffect` for `ACTION_TIME_TICK`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, `ACTION_BATTERY_CHANGED`; render time (`HH:mm`, `displayLarge` with `WallpaperTextShadow`) and compact second line `"$shortDate  $batteryPct%"` (`SimpleDateFormat("EEE d MMM", Locale.getDefault())`, lowercase as in Italian `"mar 1 dic  35%"`), clickable separately for Clock & Calendar.
- [ ] **Step 4: Run tests to verify pass**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest`
  - Expected: BUILD SUCCESSFUL, all tests PASS.
- [ ] **Step 5: Commit**
  - `git add -A && git commit -m "feat: add HomeViewModel state machine and event-driven ClockBatteryHeader"`

---

### Task 4: GPU-Driven `NiagaraWaveRail`, `AppRow` & Niagara Long-Press `AppActionModal`

**Files:**
- Create: `app/src/main/java/com/ykatchou/ylauncher/ui/components/NiagaraWaveRail.kt`
- Create: `app/src/main/java/com/ykatchou/ylauncher/ui/components/AppRow.kt`
- Create: `app/src/main/java/com/ykatchou/ylauncher/ui/components/AppActionModal.kt`
- Create: `app/src/test/java/com/ykatchou/ylauncher/ui/components/NiagaraWaveMathTest.kt`

**Interfaces:**
- Consumes: `AppInfo`, `RailEntry`, `AppIconCache`, `WallpaperTextShadow`, `HomeTextColor`, `HomeTextColorDim`.
- Produces:
  - `data class WaveTransform(val translationX: Float, val scale: Float, val alpha: Float)`.
  - `fun computeWaveTransform(itemCenterY: Float, fingerY: Float, waveRadiusPx: Float, maxShiftPx: Float, leftHandMode: Boolean): WaveTransform`.
  - `fun railIndexForY(y: Float, railHeightPx: Float, count: Int): Int`.
  - `@Composable fun NiagaraWaveRail(entries: List<RailEntry>, isVisible: Boolean, isScrubbing: Boolean, activeEntry: RailEntry?, leftHandMode: Boolean, onScrubStart: (RailEntry) -> Unit, onScrubMove: (RailEntry) -> Unit, onScrubEnd: () -> Unit, onEntryTap: (RailEntry) -> Unit, modifier: Modifier = Modifier)`.
  - `@Composable fun AppRow(app: AppInfo, onClick: () -> Unit, onLongClick: () -> Unit, subtitle: String? = null, iconSize: Dp = 32.dp, modifier: Modifier = Modifier)`.
  - `@Composable fun AppActionModal(app: AppInfo, isFavorite: Boolean, onToggleFavorite: () -> Unit, onAppInfo: () -> Unit, onUninstall: () -> Unit, onDismiss: () -> Unit)`.

- [ ] **Step 1: Write failing `NiagaraWaveMathTest.kt`**
  - Assert `computeWaveTransform` at `itemCenterY == fingerY` yields `translationX == -maxShiftPx` (right-hand) and `+maxShiftPx` (left-hand), `scale == 1.35f`, `alpha == 1f`.
  - Assert `abs(itemCenterY - fingerY) >= waveRadiusPx` yields `translationX == 0f`, `scale == 1f`.
  - Assert intermediate distance (`0.5 * waveRadiusPx`) produces smooth raised-cosine value (`0.5 * maxShiftPx`).
  - Assert `railIndexForY` clamps negative Y to `0`, Y > height to `count - 1`, and handles `count == 0` returning `-1`.
- [ ] **Step 2: Run test to verify failure**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "com.ykatchou.ylauncher.ui.components.NiagaraWaveMathTest"`
  - Expected: FAIL.
- [ ] **Step 3: Implement `NiagaraWaveRail.kt`, `AppRow.kt`, and `AppActionModal.kt`**
  - `NiagaraWaveRail`: invisible `44.dp` touch strip along the active edge (middle ~78% of screen height); pointer Y lives in `mutableFloatStateOf` read inside each item's `Modifier.graphicsLayer { ... }` using `computeWaveTransform` multiplied by an animated `waveProgress` (`0f` when resting flat in `AlphabetBrowse`, `1f` when scrubbing); fires `HapticFeedbackType.TextHandleMove` only when the active index changes; `railAlpha` animates `0f` (invisible on Home at rest) ↔ `1f` (`tween(160)`).
  - `AppRow`: zero-flicker cached icon lookup + lazy `produceState` decode + crisp white text with `WallpaperTextShadow` + `combinedClickable` (tap + long-press).
  - `AppActionModal`: dark rounded card (`Color(0xF01C1C1E)`, `RoundedCornerShape(24.dp)`), app icon + label header, divider, and strictly 3 clickable rows with icons:
    1. `Aggiungi ai preferiti` / `Rimuovi dai preferiti`
    2. `Info app`
    3. `Disinstalla`
- [ ] **Step 4: Run tests to verify pass**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest`
  - Expected: BUILD SUCCESSFUL, all tests PASS.
- [ ] **Step 5: Commit**
  - `git add -A && git commit -m "feat: add GPU wave alphabet rail, lazy AppRow, and Niagara AppActionModal"`

---

### Task 5: Unified `HomeScreen` (Immersive Home, Alphabet Scrub/Browse, Recent Installs, Search Overlay)

**Files:**
- Rewrite: `app/src/main/java/com/ykatchou/ylauncher/ui/home/HomeScreen.kt`
- Create: `app/src/main/java/com/ykatchou/ylauncher/ui/home/SearchOverlay.kt`
- Create: `app/src/main/java/com/ykatchou/ylauncher/ui/home/AlphabetOverlay.kt`
- Create: `app/src/main/java/com/ykatchou/ylauncher/ui/home/RecentInstallsOverlay.kt`

**Interfaces:**
- Consumes: `HomeViewModel`, `HomeUiMode`, `ClockBatteryHeader`, `NiagaraWaveRail`, `AppRow`, `AppActionModal`, `AppLauncher`, `expandNotificationDrawer`, `openAppInfo`, `uninstallApp`.
- Produces:
  - `@Composable fun HomeScreen(onNavigateToSettings: () -> Unit, viewModel: HomeViewModel = hiltViewModel())`.

- [ ] **Step 1: Implement `SearchOverlay.kt`**
  - Translucent dark scrim (`Color.Black.copy(alpha = 0.58f)`) over the live wallpaper, `statusBarsPadding()` + `navigationBarsPadding()` + `imePadding()`.
  - Top rounded dark pill (`RoundedCornerShape(28.dp)`, `Color(0xCC222222)`) with placeholder `"Cerca app"`, `FocusRequester` auto-focus + keyboard show on open, IME `ImeAction.Search` launches top match.
  - Empty query: renders `searchSuggestions` with subtitle `"Ultimo risultato"` (`isLastResult == true`) or `"Ricerche frequenti"` (`isLastResult == false`).
  - Non-empty query: renders `filteredApps` in `LazyColumn` with `key = { it.appKey }`.
  - Tap launches app via `AppLauncher.launch`, calls `onAppLaunched(app)` (records search history + closes search). Long-press opens `AppActionModal`.
  - `BackHandler` closes Search (first Back dismisses IME, second Back closes Search). Vertical swipe down at top of list also closes Search.
- [ ] **Step 2: Implement `AlphabetOverlay.kt` & `RecentInstallsOverlay.kt`**
  - `AlphabetOverlay`:
    - While `AlphabetScrubbing(Letter(c))`: displays letter header (`c.toString()`) + `appsBySection[c]` in thumb-reach zone, animated smoothly with `graphicsLayer` cross-fade.
    - While `AlphabetScrubbing(Launcher)`: displays `"OpenLauncher"` header + **Installate recenti** and **Impostazioni** positioned near the bottom-left.
    - While `AlphabetBrowse`: `LazyColumn` over `appIndex.flatRows` (with stable `key`s), `LaunchedEffect`-scrolled to `sectionRowIndices[targetSection]` or `launcherFooterRowIndex`, `start = 56.dp` when `leftHandMode` is enabled.
  - `RecentInstallsOverlay`: translucent dark scrim, `"Installate recenti"` header, `LazyColumn` of `appIndex.recentInstalls` using `AppRow`, tap to launch + return Home, long-press for `AppActionModal`, `BackHandler` returns to `AlphabetBrowse`.
- [ ] **Step 3: Implement unified `HomeScreen.kt`**
  - Manage system bars via `DisposableEffect(uiMode, homePrefs.hideStatusBar, homePrefs.hideNavBar)` using `WindowInsetsControllerCompat`: hide status bar & nav bar on Home/Alphabet/RecentInstalls per `HomePrefs` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`; keep status bar visible in `Search`.
  - Listen to `MainActivity.homePressed`: hide keyboard and call `viewModel.returnHome()`.
  - Listen to `Lifecycle.Event.ON_RESUME`: `viewModel.refreshAppsIfEmpty()`.
  - Home layer (`graphicsLayer { alpha = homeAlpha }` animated smoothly when scrubbing away from `☆`):
    - Vertical swipe detector (outside edge rail strip): swipe up → `viewModel.openSearch()`; swipe down → `context.expandNotificationDrawer()`.
    - Top breathing space (`~24%` screen height), `ClockBatteryHeader`, `28.dp` spacer, then favorite `AppRow` list (left-aligned, `start = 28.dp`).
  - Layer `AlphabetOverlay`, `NiagaraWaveRail`, `RecentInstallsOverlay`, `SearchOverlay`, and shared `AppActionModal`.
- [ ] **Step 4: Compile & run unit tests**
  - Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" ./gradlew --no-daemon :app:compileDebugKotlin :app:testDebugUnitTest`
  - Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit**
  - `git add -A && git commit -m "feat: build unified Niagara-style HomeScreen, AlphabetOverlay, SearchOverlay, and RecentInstalls"`

---

### Task 6: Minimal `SettingsScreen`, `MainActivity` & Theme Polish, Emulator Testing (`Medium_Phone_API_37.0`) & Pixel 11 Pro Deploy

**Files:**
- Rewrite: `app/src/main/java/com/ykatchou/ylauncher/ui/settings/SettingsScreen.kt`
- Simplify: `app/src/main/java/com/ykatchou/ylauncher/ui/home/EditFavoritesSheet.kt`
- Modify: `app/src/main/java/com/ykatchou/ylauncher/MainActivity.kt`
- Modify: `app/src/main/java/com/ykatchou/ylauncher/ui/theme/{Color,Theme,Type}.kt`

**Interfaces:**
- Consumes: `PrefsRepository`, `FavoriteDao`, `AppRepository`, `DragDropListState`, `HomeScreen`, `openDefaultLauncherSettings`.
- Produces: Final production-ready launcher activity & settings UI, visually and performance-verified on Android Emulator and installed on Pixel 11 Pro.

- [ ] **Step 1: Polish `Theme.kt`, `Color.kt`, and `Type.kt`**
  - Remove unused `HalRed`/`HalAmber`/`HalBezel` accents; use clean monochrome/neutral accents and crisp typography (`displayLarge` ~`52sp` for clock, `bodyLarge` `17sp` for app labels, `labelLarge` `14sp` for `mar 1 dic  35%`).
- [ ] **Step 2: Simplify `EditFavoritesSheet.kt` and rewrite `SettingsScreen.kt`**
  - `EditFavoritesSheet`: drag handle reordering via `DragDropList.kt` + remove button + `"Salva"` / `"Annulla"`, Italian copy, lazy icon rendering via `AppIconCache`.
  - `SettingsScreen`: restores system bars on entry; clean Italian UI with `Gestisci e riordina preferiti`, `Nascondi barra di stato in Home`, `Nascondi barra di navigazione in Home`, `Modalità mano sinistra`, `Dimensione testo` (85%–130%), `Imposta come launcher predefinito`.
- [ ] **Step 3: Clean `MainActivity.kt`**
  - `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))`
  - Only 2 NavHost destinations: `"home"` and `"settings"`.
  - On `onNewIntent` (Home pressed): pop back to `"home"` if on `"settings"`, and emit `_homePressed.tryEmit(Unit)`.
- [ ] **Step 4: Run full unit tests & build debug APK**
  - Run:
    ```bash
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
    ANDROID_HOME="/Users/abonfiglio/Library/Android/sdk" \
    ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
    ```
  - Expected: BUILD SUCCESSFUL, 0 test failures, `app/build/outputs/apk/debug/app-debug.apk` built.
- [ ] **Step 5: Live Test on Android Emulator (`Medium_Phone_API_37.0`)**
  - Start AVD `Medium_Phone_API_37.0` (`$ANDROID_HOME/emulator/emulator -avd Medium_Phone_API_37.0 -no-boot-anim -gpu host`), wait for `sys.boot_completed == 1`.
  - Install APK onto `emulator-5554` (`adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk`) and launch `MainActivity`.
  - Exercise real flows via `adb -s emulator-5554 shell input` and inspect screenshots (`screencap -p` -> `read_file`):
    1. Home screen (verify hidden status/nav bars, clock + short date + battery, clean wallpaper, invisible rail at rest).
    2. Edge drag along right border (verify wave rail + letter section + `°` launcher footer with `Installate recenti` & `Impostazioni`).
    3. Long-press on an app (verify 3-action modal: `Preferiti`, `Info app`, `Disinstalla`, add favorite and verify it appears on Home).
    4. Swipe up (verify Search overlay with `"Cerca app"`, live typing filter, `"Ultimo risultato"` on reopen).
    5. Open `Impostazioni` from `°` (verify restored system bars and all settings toggles).
  - Verify performance & stability on emulator:
    - `adb -s emulator-5554 shell dumpsys meminfo com.ykatchou.ylauncher` (low PSS/RAM, small native/graphics bitmap memory).
    - `adb -s emulator-5554 shell dumpsys gfxinfo com.ykatchou.ylauncher` (smooth frame times).
    - `adb -s emulator-5554 logcat -d -s AndroidRuntime:E` (zero crashes).
  - Fix any visual, gesture, or performance issues found on the emulator before moving to Step 6.
- [ ] **Step 6: Deploy verified APK wirelessly to Pixel 11 Pro & Commit**
  - Verify Pixel 11 Pro connection (`adb devices -l` / `adb mdns services` -> `ro.product.model == Pixel 11 Pro`), install via `adb -s <pixel-serial> install -r app/build/outputs/apk/debug/app-debug.apk`, verify `dumpsys package` & `dumpsys meminfo`.
  - `git add -A && git commit -m "feat: add minimal Settings, clean MainActivity/Theme, verify on emulator and deploy to Pixel 11 Pro"`
