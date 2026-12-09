# Home Folders Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add Niagara-style interleaved Home folders with a 2×2 mini-grid icon, aggregated notification badge, vertical `FolderPopupSheet`, draft-buffered `EditFavoritesSheet` drag-to-merge, `EditFolderSheet`, and `AddToFolderSheet`.

**Architecture:** Persist `home_folders` and `folder_apps` in Room v8 (`MIGRATION_7_8`) without altering `favorite_apps`, sharing unified top-level `position` slots coordinated atomically via `HomeFolderRepository`. Project merged `HomeEntry.App` / `HomeEntry.Folder` items in `HomeViewModel` and surface folder CRUD across `FolderRow`, `FolderPopupSheet`, stateless `EditFolderSheet`, `AddToFolderSheet`, and `EditFavoritesSheet`.

**Tech Stack:** Kotlin `2.4.10`, Jetpack Compose BOM `2026.08.00` (Material 3, Navigation), Room v8, Hilt, Coroutines/Flow, JUnit4, Robolectric, MockK.

**Spec:** [`docs/superpowers/specs/2026-12-09-home-folders-design.md`](../specs/2026-12-09-home-folders-design.md)

## Global Constraints

- **Mandatory JDK 25** for all Gradle commands (`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon <tasks>`).
- **SDK / AGP 9**: `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, Java/Kotlin target `21`; never add `org.jetbrains.kotlin.android` or `kotlinOptions {}`.
- **Icons & Graphics**: Never add `material-icons-extended`; place custom XML vectors in `app/src/main/res/drawable/`; never store `Drawable`/`Bitmap` in Room/models; never use full-screen offscreen FBOs (`CompositingStrategy.Offscreen` + `BlendMode.DstIn`).
- **Database Integrity**: Keep `favorite_apps` schema unaltered (`no FK` constraints on Room tables); verify `MIGRATION_7_8` with a Robolectric test AND update `Migration5To6Test` / `Migration6To7Test` to include `MIGRATION_7_8` when validating against v8 `OpenLauncherDatabase`.
- **Profile Isolation**: Key apps with `packageName|userSerialNumber`; match legacy `userHandleString = ''` ONLY when querying `'0'`; keep paused Work Profile apps in storage while omitting them from resolved display lists; strictly exclude `isPrivateSpace == true` apps from all persistence and folder UIs.
- **UI Copy**: Maintain bilingual EN (`app/src/main/res/values/strings.xml`) and IT (`app/src/main/res/values-it/strings.xml`) resources.

## Review Focus

1. **Sparse top-level `position` PK collision on `toggleFavorite` add**: When folders sit at positions `0` and `1` and favorites only at `2` (or when favorites exist at `0` and `2` around a folder at `1`), pinning a new app from the drawer must compute `nextPosition = max(maxFavPos, maxFolderPos) + 1` and removing a favorite must delete only its row — never renumbering existing `favorite_apps` slots against interleaved folders (pinned in Task 2: `HomeFolderRepositoryTest`, `HomeViewModelFolderTest`).
2. **Legacy `userHandleString = ""` deduplication**: When moving a legacy top-level favorite (`userHandleString = ""`) into a folder (`userSerialNumber = 0L`), `moveAppToFolder` and `createFolderWithApp` must delete the legacy row via `(:u = '0' AND userHandleString = '')` so the app does not appear twice on Home (pinned in Task 1 `FolderDaoTest` & Task 2 `HomeFolderRepositoryTest`).
3. **Paused Work Profile preservation during `EditFolderSheet` Save**: When a folder contains a personal app and a temporarily paused Work Profile app (`isProfilePaused = true`), renaming or adding another app in `EditFolderSheet` must preserve the unresolved paused `FolderApp` rows in storage rather than dropping them (pinned in Task 2 `HomeFolderRepositoryTest` & Task 4/5 draft logic).
4. **Private Space strict exclusion**: Attempting to invoke `createFolderWithApp`, `moveAppToFolder`, `toggleAppInFolder`, `updateFolder`, `ungroupFolder`, or `buildHomeEntries` with an `isPrivateSpace = true` app must never write or retain any Private Space row in `favorite_apps` or `folder_apps` (pinned in Task 1 `HomeFolderModelTest` & Task 2 `HomeFolderRepositoryTest`).
5. **`ungroupFolder` deduplication without PK collisions**: Ungrouping a folder that shares an app already pinned at top-level Home (added via explicit drawer "Add to favorites") must skip re-inserting the duplicate favorite and still compact all top-level positions cleanly (pinned in Task 2 `HomeFolderRepositoryTest`).

---

## File Structure

### Created Files
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/model/HomeFolder.kt` — `HomeFolder`, `FolderApp`, `HomeEntry`, `normalizeFolderName`, `buildHomeEntries`, `aggregateFolderNotifications`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/db/FolderDao.kt` — Room DAO for `home_folders` and `folder_apps` queries/mutations.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/repository/HomeFolderRepository.kt` — `@Singleton` transactional coordinator across `OpenLauncherDatabase`, `FavoriteDao`, and `FolderDao`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/FolderRow.kt` — Home folder row with `38.dp` squircle 2×2 mini-grid icon (`ic_folder` fallback), aggregated notification badge, `showFavoriteLabels`, tap/long-press/swipe-to-action.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/FolderPopupSheet.kt` — `NiagaraBottomSheet` displaying folder header, Edit action, and vertical scrollable app list.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditFolderSheet.kt` — Stateless 2-view folder editor (`AnimatedContent` + `BackHandler`: Editor View & Searchable Multi-Select Add Apps View).
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/AddToFolderSheet.kt` — Compact `NiagaraBottomSheet` picker with existing folders (checkmarks) and inline `+ New folder`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeLayoutDraft.kt` — Pure buffered draft reducer (`HomeEditEntry`, `HomeEditDraft`, `createDraft`, `moveDraftEntry`, `mergeAppIntoFolderDraft`, `addOrUpdateFolderDraft`, `removeFolderDraft`, `ungroupFolderDraft`).
- `app/src/main/res/drawable/ic_folder.xml` & `app/src/main/res/drawable/ic_edit.xml` — 24dp monochrome outline vectors.
- Tests: `HomeFolderModelTest.kt`, `FolderDaoTest.kt`, `Migration7To8Test.kt`, `HomeFolderRepositoryTest.kt`, `HomeViewModelFolderTest.kt`, `HomeLayoutDraftTest.kt`.

### Modified Files
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/db/OpenLauncherDatabase.kt` — bump DB version to `8`, register `HomeFolder`, `FolderApp`, and `folderDao()`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/di/AppModule.kt` — add `MIGRATION_7_8`, register in `Room.databaseBuilder`, provide `FolderDao`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/db/FavoriteDao.kt` — add `insertOne` / `maxPosition` helpers if needed cleanly inside transactions.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModel.kt` — expose `homeEntries`, `folders`, `folderAppsByFolderId`, `folderIdsByAppKey`, folder intents, and sparse-safe `toggleFavorite`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/AppActionModal.kt` — add optional `onAddToFolder` and `onRemoveFromFolder` rows for non-Private-Space apps.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditFavoritesSheet.kt` — upgrade to `HomeEditDraft` (mixed apps & folders, `+ Folder`, drag-app-onto-folder merge via `DragDropList`, per-folder Edit via `EditFolderSheet`, atomic Save).
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeScreen.kt` — render `homeEntries`, extend icon pre-warm to folder icons, wire `FolderPopupSheet`, `EditFolderSheet`, `AddToFolderSheet`, contextual `AppActionModal`.
- `app/src/main/java/io/github/bonfiglioalessio/openlauncher/MainActivity.kt` & `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/settings/SettingsScreen.kt` — pass `HomeFolderRepository` & folder states to upgraded `EditFavoritesSheet`, update `settings_favorites_count`.
- `app/src/main/res/values/strings.xml`, `app/src/main/res/values-it/strings.xml`, `CHANGELOG.md`.
- Existing migration tests: `Migration5To6Test.kt`, `Migration6To7Test.kt`.

---

### Task 1: Folder Models, Room Entities, `FolderDao`, and `MIGRATION_7_8`

**Files:**
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/model/HomeFolder.kt`
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/db/FolderDao.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/db/FavoriteDao.kt:19-33`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/db/OpenLauncherDatabase.kt:1-18`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/di/AppModule.kt:80-122`
- Modify: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/db/Migration5To6Test.kt`
- Modify: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/db/Migration6To7Test.kt:72-75`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/model/HomeFolderModelTest.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/db/FolderDaoTest.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/db/Migration7To8Test.kt`

**Interfaces:**
- Produces:
  - `data class HomeFolder(val id: Long = 0L, val name: String, val position: Int)`
  - `data class FolderApp(val folderId: Long, val position: Int, val packageName: String, val activityClassName: String? = null, val displayName: String, val userHandleString: String = "0")` + `val appKey: String`
  - `sealed interface HomeEntry { val position: Int; val stableKey: String; data class App(...); data class Folder(val id: Long, val name: String, override val position: Int, val apps: List<AppInfo>, val totalStoredCount: Int) }`
  - `const val MAX_FOLDER_NAME_LENGTH = 24`
  - `fun normalizeFolderName(raw: String, fallback: String): String`
  - `fun buildHomeEntries(favorites: List<FavoriteApp>, folders: List<HomeFolder>, folderApps: List<FolderApp>, allApps: List<AppInfo>): List<HomeEntry>`
  - `fun aggregateFolderNotifications(folderApps: List<AppInfo>, previews: Map<String, AppNotificationPreview>, showPreviews: Boolean): Int`
  - `@Dao interface FolderDao` (observe & suspend queries/inserts/deletes with legacy `'' == '0'` handling)
  - `val MIGRATION_7_8: Migration` + `OpenLauncherDatabase` v8.

- [ ] **Step 1: Write failing unit tests for domain models, `FolderDao`, and `MIGRATION_7_8`**
  - In `HomeFolderModelTest.kt`:
    - Test `normalizeFolderName` trims, caps to `24` characters, and returns `fallback` when blank.
    - Test `buildHomeEntries` interleaves apps and folders sorted by `position ASC` (tie-break `App` before `Folder`), preserves empty and paused-Work folders (`totalStoredCount` vs resolved `apps.size`), resolves legacy `userHandleString = ""` as serial `0`, isolates identical package across personal & Work profiles, and drops `isPrivateSpace = true` apps even if injected.
    - Test `aggregateFolderNotifications` sums badge counts across resolved folder apps only when `showPreviews = true`.
  - In `FolderDaoTest.kt`:
    - Robolectric in-memory `OpenLauncherDatabase` v8 verifying `insertFolder`, `insertFolderApps`, PK uniqueness `(folderId, packageName, userHandleString)` across personal `'0'` and Work `'10'`, legacy `'' == '0'` delete behavior (`deleteAppFromFolder` & `FavoriteDao.deleteByPackageAndUser`), and `deleteAllAppsInFolder` + `deleteFolder`.
  - In `Migration7To8Test.kt`:
    - Create SQLite DB at v7 matching `favorite_apps`, `search_history`, `todo_tasks`; insert existing favorite row; run Room migration `[MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8]`; assert `favorite_apps` preserved verbatim and `home_folders` / `folder_apps` CRUD works on migrated v8 DB.
  - Ensure `Migration6To7Test.kt` passes `MIGRATION_7_8` in `.addMigrations(...)` when opening `OpenLauncherDatabase` v8 (and check `Migration5To6Test.kt` for Room builder usage — update if needed).

- [ ] **Step 2: Run tests to verify RED**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeFolderModelTest" --tests "*.FolderDaoTest" --tests "*.Migration7To8Test"`
  Expected: Compilation error (missing `HomeFolder`, `FolderDao`, `MIGRATION_7_8`).

- [ ] **Step 3: Implement `HomeFolder.kt`, `FolderDao.kt`, `FavoriteDao` helpers, `OpenLauncherDatabase` v8, and `MIGRATION_7_8`**
  - Create `HomeFolder.kt` with entities, `HomeEntry`, `normalizeFolderName`, `buildHomeEntries`, and `aggregateFolderNotifications`.
  - Create `FolderDao.kt` with:
    - `observeAllFolders(): Flow<List<HomeFolder>>`
    - `observeAllFolderApps(): Flow<List<FolderApp>>`
    - `getAllFoldersOnce(): List<HomeFolder>`
    - `getFolderById(folderId: Long): HomeFolder?`
    - `getAppsForFolder(folderId: Long): List<FolderApp>`
    - `getAllFolderAppsOnce(): List<FolderApp>`
    - `insertFolder(folder: HomeFolder): Long`
    - `updateFolderName(folderId: Long, name: String)`
    - `updateFolderPosition(folderId: Long, position: Int)`
    - `upsertFolderApps(apps: List<FolderApp>)`
    - `deleteAppFromFolder(folderId: Long, packageName: String, userHandleString: String)`
    - `deleteAppsByPackageAndUser(packageName: String, userHandleString: String)`
    - `deleteAllAppsInFolder(folderId: Long)`
    - `deleteFolder(folderId: Long)`
    - `maxFolderPosition(): Int?`
  - Add `insertOrReplace(favorite: FavoriteApp)` and `maxFavoritePosition(): Int?` to `FavoriteDao.kt` for sparse-position top-level pinning inside transactions.
  - Bump `OpenLauncherDatabase` `version = 8`, add `HomeFolder::class, FolderApp::class`, add `abstract fun folderDao(): FolderDao`.
  - Add `MIGRATION_7_8` in `AppModule.kt`, pass to `addMigrations(...)`, and add `@Provides fun provideFolderDao(database: OpenLauncherDatabase): FolderDao = database.folderDao()`.

- [ ] **Step 4: Run migration & model/DAO tests to verify GREEN**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeFolderModelTest" --tests "*.FolderDaoTest" --tests "*.Migration*"`
  Expected: All migration, DAO, and model tests PASS.

- [ ] **Step 5: Commit**
  ```bash
  git add app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/ app/src/main/java/io/github/bonfiglioalessio/openlauncher/di/ app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/
  git commit -m "feat(folders): add Room v8 folder schema, DAO, and domain models"
  ```

---

### Task 2: `HomeLayoutDraft`, `HomeFolderRepository` Transactional Layer & `HomeViewModel` State

**Files:**
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeLayoutDraft.kt`
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/repository/HomeFolderRepository.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModel.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeLayoutDraftTest.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/repository/HomeFolderRepositoryTest.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModelFolderTest.kt`

**Interfaces:**
- Consumes: `OpenLauncherDatabase`, `FavoriteDao`, `FolderDao`, `HomeFolder`, `FolderApp`, `HomeEntry`, `buildHomeEntries`.
- Produces:
  - `@Immutable sealed interface HomeEditEntry { val stableKey: String; data class App(val favorite: FavoriteApp); data class Folder(val id: Long, val name: String) }` + `data class HomeEditDraft(...)` and pure draft reducers (`fromStored`, `moveEntry`, `removeEntry`, `mergeAppIntoFolder`, `createDraftFolder`, `updateDraftFolder`, `ungroupDraftFolder`) in `HomeLayoutDraft.kt`.
  - `class HomeFolderRepository @Inject constructor(private val database: OpenLauncherDatabase, private val favoriteDao: FavoriteDao, private val folderDao: FolderDao)` with suspend methods inside `database.withTransaction`:
    - `toggleTopLevelFavorite(app: AppInfo)` (Review Focus #1 & #2: deletes only matching row on remove; adds at `max(maxFavPos, maxFolderPos) + 1` on add without renumbering existing rows; no-op for `app.isPrivateSpace`)
    - `saveHomeLayout(draft: HomeEditDraft, folderFallbackName: String)` (atomic commit of top-level apps, new/edited/merged folders, ungrouped folders, deleted folders)
    - `createFolder(name: String, initialApps: List<AppInfo>, fallbackName: String): Long`
    - `moveAppToFolder(app: AppInfo, folderId: Long)`
    - `toggleAppInFolder(app: AppInfo, folderId: Long): Boolean` (returns whether app is now in folder)
    - `removeAppFromFolder(folderId: Long, packageName: String, userSerialNumber: Long)`
    - `updateFolder(folderId: Long, name: String, apps: List<FolderApp>, fallbackName: String)`
    - `deleteFolder(folderId: Long)`
    - `ungroupFolder(folderId: Long)`
    - `pruneRemovedApp(packageName: String, userSerialNumber: Long, isProfilePaused: Boolean)` (deletes persisted `folder_apps` / `favorite_apps` rows on uninstall only when profile is unlocked/active)
  - `HomeViewModel`:
    - Optional backward-compatible constructor param `folderRepository: HomeFolderRepository? = null`, `folderDao: FolderDao? = null` (so existing `HomeViewModelTest` passes unchanged).
    - `val homeEntries: StateFlow<List<HomeEntry>>`
    - `val folders: StateFlow<List<HomeFolder>>`
    - `val folderAppsByFolderId: StateFlow<Map<Long, List<FolderApp>>>`
    - `val folderIdsByAppKey: StateFlow<Map<String, Set<Long>>>`
    - Intent methods: `createFolder`, `moveAppToFolder`, `toggleAppInFolder`, `removeAppFromFolder`, `updateFolder`, `deleteFolder`, `ungroupFolder`, `saveHomeLayout`, plus `toggleFavorite` routing to `folderRepository.toggleTopLevelFavorite(app)` when present.

- [ ] **Step 1: Write failing tests for `HomeLayoutDraft`, `HomeFolderRepository`, and `HomeViewModel` folder behavior**
  - In `HomeLayoutDraftTest.kt`:
    - Verify `HomeEditDraft.fromStored` interleaves apps and folders ordered by `position ASC`.
    - Verify `mergeAppIntoFolder` removes top-level app from `entries` and appends/deduplicates its `FolderApp` inside `folderApps[targetId]` without duplicates.
    - Verify `createDraftFolder` allocates negative temporary IDs (`-1L`, `-2L`), inserts folder into `entries`, and strips any top-level duplicate favorites matching newly added folder apps.
    - Verify `updateDraftFolder` renames and updates `folderApps` in buffer and deduplicates top-level apps added via the folder editor.
    - Verify `ungroupDraftFolder` expands folder apps into the folder's slot (skipping any app already pinned in `entries`) and deletes the folder from `entries` & `folderApps`.
  - In `HomeFolderRepositoryTest.kt` (using real Robolectric `OpenLauncherDatabase` v8 + `HomeFolderRepository`):
    - **Review Focus #1**: With folder at `position = 0` and favorite at `position = 1`, `toggleTopLevelFavorite(newApp)` inserts at `position = 2` without crashing or altering folder/favorite slots; toggling `existingFav` off deletes only its row without shifting folder at `0` or other favorite at `2`.
    - **Review Focus #2**: Moving a legacy favorite (`userHandleString = ""`) into a folder via `moveAppToFolder(app(serial = 0L), folderId)` removes the legacy empty-user favorite row and adds `(folderId, pkg, "0")`.
    - **Review Focus #3**: `updateFolder` preserves unresolved `FolderApp` rows when passed through from `EditFolderSheet` (paused Work Profile apps are never stripped on rename/save).
    - **Review Focus #4**: Calling `createFolder`, `moveAppToFolder`, `toggleAppInFolder`, `toggleTopLevelFavorite`, `updateFolder` with `app.isPrivateSpace = true` writes zero rows to `favorite_apps` and `folder_apps`.
    - **Review Focus #5**: `ungroupFolder` on a folder `[A, B]` when `A` is already pinned at top-level Home restores `[B]` at the folder's slot, skips duplicate `A`, deletes the folder, and normalizes positions `0..n-1` cleanly without PK collision.
    - Test `saveHomeLayout` commits draft reorders, negative-ID new folder inserts, staged App → Folder merges, and folder deletions atomically.
    - Test `pruneRemovedApp` removes entries only when `isProfilePaused == false`.
  - In `HomeViewModelFolderTest.kt`:
    - Verify `homeEntries` combines `favorites`, `folders`, `folderApps`, and `appRepository.appList` reactively, computes `folderIdsByAppKey`, and delegates intents.

- [ ] **Step 2: Run tests to verify RED**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeLayoutDraftTest" --tests "*.HomeFolderRepositoryTest" --tests "*.HomeViewModelFolderTest"`
  Expected: Unresolved references `HomeEditDraft`, `HomeFolderRepository`.

- [ ] **Step 3: Implement `HomeLayoutDraft.kt`, `HomeFolderRepository.kt`, and update `HomeViewModel.kt`**
  - Implement immutable draft state + pure helper reducers in `HomeLayoutDraft.kt`.
  - Implement all transactional methods in `HomeFolderRepository.kt` inside `database.withTransaction { ... }`, enforcing Private Space guard (`filterNot { ... }`), legacy `'' == '0'` normalization, one-way top-level dedupe when adding to folders, and sparse position calculation (`max(maxFavPos, maxFolderPos) + 1`).
  - Note on `updateFolder`: take the explicit `List<FolderApp>` (which in `EditFolderSheet` includes any currently-unresolved/paused Work Profile `FolderApp`s that were loaded with the folder), deduplicate by `appKey`, reindex `position = 0..k-1`, replace `folder_apps` for `folderId`, and delete any matching keys from top-level `favorite_apps`.
  - Wire `FolderDao` and `HomeFolderRepository` into `HomeViewModel` (both `@Inject` constructor and internal test constructor with default `null` so existing `HomeViewModelTest` and `HomeViewModelWidgetTest` remain untouched), expose `homeEntries`, `folders`, `folderAppsByFolderId`, `folderIdsByAppKey`, and folder mutation methods.

- [ ] **Step 4: Run tests to verify GREEN (including existing `HomeViewModelTest`)**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeLayoutDraftTest" --tests "*.HomeFolderRepositoryTest" --tests "*.HomeViewModelFolderTest" --tests "*.HomeViewModelTest"`
  Expected: All PASS.

- [ ] **Step 5: Commit**
  ```bash
  git add app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeLayoutDraft.kt app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/repository/HomeFolderRepository.kt app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModel.kt app/src/test/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeLayoutDraftTest.kt app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/repository/HomeFolderRepositoryTest.kt app/src/test/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModelFolderTest.kt
  git commit -m "feat(folders): add HomeLayoutDraft, HomeFolderRepository, and ViewModel folder state"
  ```

---

### Task 3: Vector Drawables, `FolderRow.kt`, and `FolderPopupSheet.kt`

**Files:**
- Create: `app/src/main/res/drawable/ic_folder.xml`
- Create: `app/src/main/res/drawable/ic_edit.xml`
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/FolderRow.kt`
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/FolderPopupSheet.kt`

**Interfaces:**
- Consumes: `HomeEntry.Folder`, `AppIcon`, `AppRow`, `NiagaraBottomSheet`, `formatNotificationBadge`, `computeSwipeNudgePx`.
- Produces:
  - `@Composable fun FolderPreviewIcon(apps: List<AppInfo>, boxSize: Dp, iconSize: Dp, cornerRadius: Dp)` (shared between `FolderRow` `38.dp`/`14.dp` and `EditFavoritesSheet` `24.dp`/`8.dp`, falling back to `ic_folder`).
  - `@Composable fun FolderRow(folder: HomeEntry.Folder, notificationCount: Int = 0, showLabel: Boolean = true, onClick: () -> Unit, onLongClick: () -> Unit, onSwipeAction: (() -> Unit)? = null, swipeDirection: Float = 1f, modifier: Modifier = Modifier)`
  - `@Composable fun FolderPopupSheet(folder: HomeEntry.Folder, notificationPreviews: Map<String, AppNotificationPreview>, showNotificationPreviews: Boolean, onAppClick: (AppInfo) -> Unit, onAppLongClick: (AppInfo) -> Unit, onEditFolder: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)`

- [ ] **Step 1: Add monochrome outline vectors `ic_folder.xml` and `ic_edit.xml`**
  - Author clean `24dp` × `24dp` Android vector drawables (`#FFFFFFFF` stroke/fill, matching existing `ic_*.xml` weight and viewport `24`).

- [ ] **Step 2: Create `FolderRow.kt` (including reusable `FolderPreviewIcon`)**
  - Implement `FolderPreviewIcon(apps: List<AppInfo>, boxSize: Dp = 38.dp, iconSize: Dp = 14.dp, cornerRadius: Dp = 10.dp)`:
    - Translucent dark container (`Color.White.copy(alpha = 0.08f)`) with `1.dp` border (`Color.White.copy(alpha = 0.14f)`).
    - Empty → centered `ic_folder` vector glyph.
    - Non-empty → 2×2 grid (`Column`/`Row` of `apps.take(4)`) rendering `AppIcon(app = app, size = iconSize)`.
  - Implement `FolderRow`: match `AppRow`'s exact spacing (`horizontal = 16.dp`, `vertical = 10.dp`, `iconSize = 38.dp`, `Spacer(18.dp)`), aggregated `formatNotificationBadge(notificationCount)` pill matching `AppRow`, `showFavoriteLabels` support (`iconOnly` mode), TalkBack semantics, tap ripple + `onLongClick`, and horizontal swipe nudge via `computeSwipeNudgePx` invoking `onSwipeAction`.

- [ ] **Step 3: Create `FolderPopupSheet.kt`**
  - Dark bottom sheet content inside `NiagaraBottomSheet`:
    - Header with `folder.name`, app count pill, and **Edit** (`ic_edit`) button calling `onEditFolder()`.
    - Non-empty body: vertical `LazyColumn(heightIn(max = 420.dp))` rendering each `AppInfo` with `AppRow` (tap launches & calls `onAppClick`, long-press invokes `onAppLongClick`, shows Work badge subtitle if `isWorkProfile`, and individual `notificationPreviews[app.appKey]?.count ?: 0`).
    - Empty body: monochrome empty-state copy explaining empty / paused Work apps + primary **Edit folder / Add apps** CTA button invoking `onEditFolder()`.

- [ ] **Step 4: Compile Kotlin to verify UI components**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:compileDebugKotlin`
  Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**
  ```bash
  git add app/src/main/res/drawable/ic_folder.xml app/src/main/res/drawable/ic_edit.xml app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/FolderRow.kt app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/FolderPopupSheet.kt
  git commit -m "feat(folders): add FolderRow, FolderPreviewIcon, and FolderPopupSheet"
  ```

---

### Task 4: Stateless `EditFolderSheet.kt`, `AddToFolderSheet.kt`, and `AppActionModal` Integration

**Files:**
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditFolderSheet.kt`
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/AddToFolderSheet.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/AppActionModal.kt:39-185`

**Interfaces:**
- Consumes: `FolderApp`, `HomeFolder`, `AppInfo`, `AppIcon`, `NiagaraBottomSheet`, `rememberDragDropListState`, `dragHandle`, `MAX_FOLDER_NAME_LENGTH`.
- Produces:
  - `@Composable fun EditFolderSheet(isNewFolder: Boolean, initialName: String, initialApps: List<FolderApp>, allApps: List<AppInfo>, onSave: (name: String, apps: List<FolderApp>) -> Unit, onUngroup: (() -> Unit)?, onDelete: (() -> Unit)?, onDismiss: () -> Unit, modifier: Modifier = Modifier)`
  - `@Composable fun AddToFolderSheet(app: AppInfo, folders: List<HomeFolder>, memberFolderIds: Set<Long>, folderAppCounts: Map<Long, Int>, onToggleFolder: (folderId: Long) -> Unit, onCreateFolderWithApp: (name: String) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)`
  - Updated `AppActionModal` adding optional `onAddToFolder: (() -> Unit)? = null` and `onRemoveFromFolder: (() -> Unit)? = null`.

- [ ] **Step 1: Create stateless `EditFolderSheet.kt` (2-view Editor + Add Apps picker)**
  - Keep internal draft state `var folderName by remember(initialName) { mutableStateOf(initialName) }`, `val folderAppsList = remember(initialApps) { initialApps.toMutableStateList() }`, `var showingPicker by remember { mutableStateOf(false) }`, and `BackHandler(enabled = showingPicker) { showingPicker = false }`.
  - **Editor View**:
    - Header: Cancel (`onDismiss`), Title (`New folder` vs `Edit folder`), Save (passes trimmed `folderName` + normalized `folderAppsList.mapIndexed { idx, item -> item.copy(position = idx) }`).
    - Single-line dark pill `BasicTextField` limiting `it.take(MAX_FOLDER_NAME_LENGTH)`.
    - Internal `LazyColumn` with `DragDropListState` (`dragHandle` to reorder icons + `ic_close` button to remove). Resolved apps display `AppIcon` + `appLabel` (+ Work badge); unresolved apps (e.g., **Review Focus #3** paused Work Profile `FolderApp`s!) still render cleanly in the list using `item.displayName` + `"Paused"` subtle label so they are preserved on Save unless explicitly removed!
    - `+ Add apps` CTA switching `showingPicker = true`.
    - Footer actions (only when `!isNewFolder`): **Ungroup to Home** (`onUngroup`) and **Delete folder** (`onDelete`).
  - **Add Apps View (`fillMaxHeight(0.82f)`)**:
    - Header: Back arrow (`showingPicker = false`), title (`Select apps`), **Done** applying checked selections while **preserving any unresolved/paused `FolderApp` entries** that were already in `folderAppsList` and maintaining existing relative order for unchanged apps + appending newly checked apps.
    - Search bar pill + vertical `LazyColumn` of `allApps.filterNot { it.isPrivateSpace || it.isProfilePaused }` with `ic_checkbox_checked` / `ic_checkbox_unchecked`.

- [ ] **Step 2: Create `AddToFolderSheet.kt` and update `AppActionModal.kt`**
  - Implement `AddToFolderSheet`: lists existing folders with app count subtitle & membership checkmark (`ic_check` when `folder.id in memberFolderIds`), calling `onToggleFolder(folder.id)` (immediate close or checkmark toggle — close sheet after selecting/toggling or keep responsive; let's support inline `+ New folder` input row with create & add, then dismiss cleanly).
  - Update `AppActionModal.kt`: add `onAddToFolder: (() -> Unit)? = null` and `onRemoveFromFolder: (() -> Unit)? = null`. Show **Add to folder** (`ic_folder`) for `!app.isPrivateSpace && onAddToFolder != null`, and **Remove from folder** (`ic_close`) when `onRemoveFromFolder != null`.

- [ ] **Step 3: Compile Kotlin to verify**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:compileDebugKotlin`
  Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit**
  ```bash
  git add app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditFolderSheet.kt app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/AddToFolderSheet.kt app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/AppActionModal.kt
  git commit -m "feat(folders): add EditFolderSheet, AddToFolderSheet, and AppActionModal actions"
  ```

---

### Task 5: Upgraded `EditFavoritesSheet.kt` (Mixed Apps/Folders, `+ Folder`, and Drag-to-Merge)

**Files:**
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditFavoritesSheet.kt`

**Interfaces:**
- Consumes: `HomeEditEntry`, `HomeEditDraft` (`fromStored`, `moveEntry`, `removeEntry`, `mergeAppIntoFolder`, `createDraftFolder`, `updateDraftFolder`, `ungroupDraftFolder`), `FolderPreviewIcon`, `EditFolderSheet`, `rememberDragDropListState`, `dragHandle`.
- Produces:
  - Updated `EditFavoritesSheet(favorites: List<FavoriteApp>, folders: List<HomeFolder>, folderAppsByFolderId: Map<Long, List<FolderApp>>, allApps: List<AppInfo>, resolveApp: (FavoriteApp) -> AppInfo?, onSave: (HomeEditDraft) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Implement mixed `EditFavoritesSheet.kt` with buffered `HomeEditDraft` and inline `EditFolderSheet`**
  - Initialize `var draft by remember(favorites, folders, folderAppsByFolderId) { mutableStateOf(HomeEditDraft.fromStored(favorites, folders, folderAppsByFolderId)) }` and `var editingDraftFolderId by remember { mutableStateOf<Long?>(null) }` / `var creatingNewDraftFolder by remember { mutableStateOf(false) }`.
  - When `creatingNewDraftFolder` or `editingDraftFolderId != null`, swap content (`AnimatedContent`) to stateless `EditFolderSheet` updating `draft` via `createDraftFolder`, `updateDraftFolder`, `ungroupDraftFolder`, or `removeEntry` (never touching Room until parent Save).
  - Header: Title, **+ Folder** button (`creatingNewDraftFolder = true`), Cancel (`onDismiss`), Save (`onSave(draft)`).
  - `rememberDragDropListState` with:
    - `canAcceptDrop = { index -> draft.entries.getOrNull(index) is HomeEditEntry.Folder }`
    - `onMove = { from, to -> draft = draft.moveEntry(from, to) }`
    - `onDropOnTarget = { from, target -> draft = draft.mergeAppIntoFolder(from, target) }`
  - Highlight folder row when `dragDropState.hoveredDropTargetIndex == index` (`Color.White.copy(alpha = 0.14f)` card fill + border + `"Drop to add"` label).
  - Folder rows render `FolderPreviewIcon(boxSize = 26.dp, iconSize = 10.dp, cornerRadius = 7.dp)`, folder name + app count, Edit (`ic_edit`) button, and Remove (`ic_close`) button.

- [ ] **Step 2: Compile Kotlin to verify `EditFavoritesSheet.kt`**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:compileDebugKotlin`
  Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Commit**
  ```bash
  git add app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditFavoritesSheet.kt
  git commit -m "feat(folders): upgrade EditFavoritesSheet with buffered draft, + Folder, and drag-to-merge"
  ```
---

### Task 6: Screen Integration (`HomeScreen`, `SettingsScreen`, `MainActivity`), Bilingual Strings, Changelog & Full Verification

**Files:**
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeScreen.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/MainActivity.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/settings/SettingsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-it/strings.xml`
- Modify: `CHANGELOG.md`

**Interfaces:**
- Consumes: `HomeViewModel.homeEntries`, `folders`, `folderAppsByFolderId`, `folderIdsByAppKey`, `FolderRow`, `FolderPopupSheet`, `EditFolderSheet`, `AddToFolderSheet`, `EditFavoritesSheet`, `HomeFolderRepository`.

- [ ] **Step 1: Add bilingual EN/IT strings (`strings.xml` + `values-it/strings.xml`) and update `CHANGELOG.md`**
  - Add strings for: `folder_default_name` (`Folder` / `Cartella`), `new_folder` (`+ Folder` / `+ Cartella`), `create_folder_title` (`New folder` / `Nuova cartella`), `edit_folder_title` (`Edit folder` / `Modifica cartella`), `folder_name_hint` (`Folder name` / `Nome cartella`), `folder_select_apps` (`Select apps` / `Seleziona app`), `folder_add_apps` (`Add apps` / `Aggiungi app`), `folder_empty_hint` (`No visible apps in this folder yet.` / `Nessuna app visibile in questa cartella.`), `folder_ungroup` (`Ungroup to Home` / `Separa in Home`), `folder_delete` (`Delete folder` / `Elimina cartella`), `folder_drop_to_add` (`Drop to add` / `Rilascia per aggiungere`), `add_to_folder` (`Add to folder` / `Aggiungi a cartella`), `remove_from_folder` (`Remove from folder` / `Rimuovi dalla cartella`), `folder_edit_cd` (`Edit folder` / `Modifica cartella`), `folder_app_paused_label` (`Paused` / `In pausa`), and `plurals name="folder_apps_count"`; update `settings_favorites_count` plurals to `%1$d item on Home` / `%1$d items on Home` (IT: `%1$d elemento nella Home` / `%1$d elementi nella Home`) so top-level totals combining apps and folders read naturally.
  - Add Home Folders summary under `## [Unreleased]` in `CHANGELOG.md`.

- [ ] **Step 2: Wire `HomeScreen.kt`**
  - Collect `homeEntries`, `folders`, `folderAppsByFolderId`, `folderIdsByAppKey` from `viewModel`.
  - Extend icon pre-warm `LaunchedEffect` to warm top-level `HomeEntry.App` icons + `folder.apps.take(4)` icons per `HomeEntry.Folder` before `delay(250)` + `AppIconCache.prewarmAll(...)`.
  - Replace Home `LazyColumn` rendering of `resolvedFavorites` with `items(items = homeEntries, key = { it.stableKey })`:
    - `HomeEntry.App` → existing `AppRow(...)`.
    - `HomeEntry.Folder` → `FolderRow(...)` using `aggregateFolderNotifications(entry.apps, notificationPreviews, homePrefs.showNotificationPreviews)`, tap setting `openFolderId = entry.id`, long-press/swipe setting `editingFolderId = entry.id`.
  - Empty check switches to `if (homeEntries.isEmpty())` (`home_empty_favorites` message).
  - Manage modal states: `openFolderId: Long?`, `editingFolderId: Long?`, `addToFolderApp: AppInfo?`, `modalFolderContextId: Long?` — all reset cleanly in `MainActivity.homePressed` collector.
  - Host `FolderPopupSheet` (when `openFolderId != null`), `EditFolderSheet` (when `editingFolderId != null`), `AddToFolderSheet` (when `addToFolderApp != null`), and pass `onAddToFolder` + contextual `onRemoveFromFolder` to `AppActionModal`.

- [ ] **Step 3: Wire `MainActivity.kt` & `SettingsScreen.kt`**
  - Inject `HomeFolderRepository` + `FolderDao` into `MainActivity` and pass into `SettingsScreen(...)` (preserving default/optional params if needed).
  - In `SettingsScreen.kt`, collect `folders`, `folderApps`, `homeEntries` (or `folders` + `folderApps` directly via `collectAsState`), update `settings_favorites_count` plural to count total top-level items (`favorites.size + folders.size`), and wire upgraded `EditFavoritesSheet` calling `folderRepository.saveHomeLayout(draft, context.getString(R.string.folder_default_name))` on Save.

- [ ] **Step 4: Run full unit test suite + Debug & Release APK builds**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease`
  Verify exact JUnit XML counts across all suites (`failures=0`, `errors=0`, `skipped=0`) and verify `app-debug.apk` & `app-release-unsigned.apk` exist.

- [ ] **Step 5: Commit integration changes**
  ```bash
  git add app/src/main/java/ app/src/main/res/ CHANGELOG.md
  git commit -m "feat(folders): wire Home folders into HomeScreen and SettingsScreen"
  ```
