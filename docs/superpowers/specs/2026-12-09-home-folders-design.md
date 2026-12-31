# Home Folders Design Specification

**Date**: 2026-12-09
**Branch**: `feat/home-folders` (off `main` at `311af31`)
**Status**: Proposed — awaiting Builder Check & user approval

---

## 1. Intent & Why

Keep OpenLauncher's Home screen short, monochrome, and comfortable for one-handed use when the user's pinned list grows beyond a handful of apps. Grouping related apps (e.g., *Social*, *Finance*, *Travel*) into first-class **Home folders** reduces scrolling alongside the Home Widget Carousel while keeping single-tap access via an ergonomic bottom sheet.

---

## 2. Approaches Considered

| Approach | Summary | Tradeoffs | Verdict |
|---|---|---|---|
| **A — Interleaved Home Folders + Bottom Sheet** | Folders sit alongside favorite apps in Home's list with a 2×2 mini-grid icon and aggregated notification badge. Tapping opens a dark translucent `NiagaraBottomSheet` vertical list. | Requires 1 extra tap vs a direct app launch; keeps Home list short, preserves `AppRow` swipe-to-action, avoids conflicts with the A–Z edge rail, and matches one-handed reachability. | **Selected** |
| **B — Niagara Pro Pop-up Folders (Tap = App, Swipe = Folder)** | No explicit folder rows; swiping an app opens a mini-list attached to that lead app. | Zero extra taps for the lead app, but collides with `AppRow`'s swipe-to-action gesture, suffers low discoverability, and forces arbitrary lead apps for category groups. | Rejected |
| **C — Inline Accordion Folders** | Folders expand inline inside Home's `LazyColumn`, pushing items below downward. | Keeps interactions on the wallpaper layer, but vertical space on Home is tight (clock + widget carousel + bottom bar), causing immediate scrolling and worse one-hand ergonomics. | Rejected |

---

## 3. Goals, Non-Goals & Anti-Goals

### Goals
- **Interleaved Home ordering**: `HomeEntry.App` and `HomeEntry.Folder` share a unified top-level ordering in the Home favorites list (`LazyColumn`).
- **2×2 Mini-Grid Icon & Badge**: Folder row displays a `38.dp` translucent squircle containing up to 4 mini-icons (`14.dp` each) from the folder's resolved apps (falling back to a vector `ic_folder` glyph when empty), plus an aggregated notification count badge when notification previews are enabled.
- **Vertical Folder Sheet (`FolderPopupSheet`)**: Tapping a folder opens a dark `NiagaraBottomSheet` showing folder title, app count badge, **Edit** action, and a vertical list of contained apps (1-tap launch + dismiss; long-press opens `AppActionModal` with a contextual **Remove from folder** action).
- **Full CRUD & Discoverable Creation**:
  - **EditFavoritesSheet**: `+ Folder` creation action + drag-app-onto-folder merge reusing `DragDropList`'s existing `canAcceptDrop` / `onDropOnTarget` hook, plus opening `EditFolderSheet` on folder edit/tap.
  - **AppActionModal + AddToFolderSheet**: **Add to folder** action on non-Private-Space apps (Home or drawer), listing existing folders with membership checkmarks and inline **+ New folder** creation.
  - **EditFolderSheet**: Two-state sheet for renaming (max 24 chars), drag-reordering/removing apps inside the folder, multi-selecting installed apps (`Add apps` sub-view), **Ungroup to Home**, and **Delete folder**.
- **Existing Home Feature Compatibility**:
  - Honors `HomePrefs.showFavoriteLabels` (hides folder name labels alongside app labels while keeping TalkBack/a11y content descriptions and icon-only rows).
  - Isolates apps by `packageName|userSerialNumber` (`userHandleString`) for Work Profile support.
  - Keeps paused Work Profile apps in storage while temporarily omitting them from active launch lists/counts.
  - Strictly excludes **Private Space** apps (`AppInfo.isPrivateSpace == true`) from all persistence, UI pickers, and folder membership.
- **Database Upgrade Integrity**: Clean additive Room v7 → v8 migration (`MIGRATION_7_8`) verified by Robolectric migration tests (`Migration7To8Test`).
- **Bilingual Copy**: Complete English (`values/strings.xml`) and Italian (`values-it/strings.xml`) resources.

### Non-Goals
- Nested folders (folders inside folders).
- Folders inside the A–Z drawer or Search suggestions.
- Per-folder custom tint colors or background themes.
- Swipe-to-open-folder attached to a lead app.

### Anti-Goals & Project Invariants
- Never modify, truncate, or drop existing `favorite_apps` rows during migration (`MIGRATION_7_8`).
- Never persist Private Space apps in `favorite_apps` or `folder_apps`.
- Never store `Drawable` or `Bitmap` instances in `HomeEntry`, `HomeFolder`, `FolderApp`, `AppInfo`, or Room entities; rasterize only at display pixel sizes via `AppIconCache`.
- Never add `material-icons-extended`; add needed vector XML drawables (e.g., `ic_folder.xml`, `ic_edit.xml` if needed) under `app/src/main/res/drawable/`.
- Never add full-screen offscreen FBO compositing (`CompositingStrategy.Offscreen` + `BlendMode.DstIn`) on full-screen `LazyColumn` layers.

---

## 4. Data Model & Room Database v8 (`MIGRATION_7_8`)

### Entities
- **`favorite_apps` (unchanged schema)**:
  Keep existing `FavoriteApp(position: Int [PK], packageName: String, activityClassName: String?, displayName: String, userHandleString: String = "0")` 100% intact. Top-level ordering across `favorite_apps` and `home_folders` uses sparse integer `position` slots (`0, 1, 2, ...` assigned across the merged top-level list when saving layout).
- **`home_folders` (new table, no FK)**:
  ```kotlin
  @Immutable
  @Entity(tableName = "home_folders")
  data class HomeFolder(
      @PrimaryKey(autoGenerate = true)
      val id: Long = 0L,
      val name: String,
      val position: Int,
  )
  ```
- **`folder_apps` (new table, no FK)**:
  ```kotlin
  @Immutable
  @Entity(
      tableName = "folder_apps",
      primaryKeys = ["folderId", "packageName", "userHandleString"],
      indices = [Index(value = ["folderId"])],
  )
  data class FolderApp(
      val folderId: Long,
      val position: Int,
      val packageName: String,
      val activityClassName: String? = null,
      val displayName: String,
      val userHandleString: String = "0",
  ) {
      val appKey: String get() = "$packageName|$userHandleString"
  }
  ```

### Room Migration (`OpenLauncherDatabase` v7 → v8)
Add `MIGRATION_7_8` in `AppModule.kt` and register it in `.addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)`:
```sql
CREATE TABLE IF NOT EXISTS home_folders (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    position INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS folder_apps (
    folderId INTEGER NOT NULL,
    position INTEGER NOT NULL,
    packageName TEXT NOT NULL,
    activityClassName TEXT,
    displayName TEXT NOT NULL,
    userHandleString TEXT NOT NULL DEFAULT '0',
    PRIMARY KEY(folderId, packageName, userHandleString)
);

CREATE INDEX IF NOT EXISTS index_folder_apps_folderId ON folder_apps(folderId);
```

### DAO & Transactional Mutations (`FolderDao` + `HomeFolderRepository`)
- `FolderDao` observes `home_folders` (`ORDER BY position ASC, id ASC`) and `folder_apps` (`ORDER BY folderId ASC, position ASC`).
- All multi-table mutations execute atomically inside `OpenLauncherDatabase.withTransaction` via a `@Singleton` `HomeFolderRepository` (wrapping `db`, `favoriteDao`, and `folderDao`):
  - `saveHomeLayout(entries, folderContents)`: atomically commits the entire `EditFavoritesSheet` draft in a single Room transaction: rewrites top-level `favorite_apps` (`0..n-1`), inserts any newly created folders (assigning real Room IDs), updates renamed/reordered/merged folders and their `folder_apps` (cleaning up any top-level favorite duplicates), ungroups any draft-ungrouped folders, and deletes any removed folders and their `folder_apps`.
  - `moveAppToFolder(app: AppInfo, folderId: Long)` / `toggleAppInFolder(...)`: ignores `app.isPrivateSpace`; normalizes `userHandleString = app.userSerialNumber.toString()`; inserts/keeps `FolderApp` at the next `position` in that folder (`MAX(position) + 1`, or no-op if already present), and deletes any matching top-level row from `favorite_apps` using the legacy `userHandleString = ''` == `'0'` SQL predicate.
  - `createFolderWithApp(name: String, initialApp: AppInfo?)`: normalizes folder name (`trim().take(24)` with localized `"Folder"` / `"Cartella"` fallback on blank), places folder at `max(topLevelPosition) + 1`, and if `initialApp != null` (non-Private) adds it to `folder_apps` and removes any matching top-level favorite row.
  - `removeAppFromFolder(folderId: Long, packageName: String, userHandleString: String)`: deletes matching `folder_apps` row (with `''` == `'0'` check) and compacts remaining positions `0..k-1`.
  - `updateFolder(folderId: Long, name: String, apps: List<FolderApp>)`: updates folder `name` and replaces its `folder_apps` list with normalized `position = index` (`0..k-1`), deduplicated by `appKey`. Also removes any newly added apps from top-level `favorite_apps` so top-level duplicates do not linger when adding apps inside `EditFolderSheet`.
  - `deleteFolder(folderId: Long)`: deletes `folder_apps` for `folderId` and deletes `home_folders` row.
  - `ungroupFolder(folderId: Long)`: replaces the folder's slot in the interleaved Home layout with its contained apps (preserving folder internal order, skipping any app already pinned at top-level or belonging to Private Space), normalizes `favorite_apps` and `home_folders` positions, and removes the folder.
- On package uninstall / removal (`PackageManager` removal callback in `HomeViewModel` / repository), clean up uninstalled `(packageName, userSerialNumber)` entries only when the app's profile is active/unlocked (mirroring existing favorites cleanup rules so paused Work Profile apps are never wiped).

---

## 5. Domain Model & `HomeViewModel` State

- Define `@Immutable sealed interface HomeEntry` (`app/.../data/model/HomeEntry.kt`):
  - `HomeEntry.App(val position: Int, val appInfo: AppInfo)` with `stableKey = "app:${appInfo.appKey}"`
  - `HomeEntry.Folder(val id: Long, val name: String, val position: Int, val apps: List<AppInfo>, val totalStoredCount: Int)` with `stableKey = "folder:$id"`
- Pure mapper `buildHomeEntries(favorites, folders, folderApps, allApps): List<HomeEntry>`:
  - Builds a lookup map `appsByKey` from `allApps` (already excludes locked/hidden Private Space apps, plus explicit guard `if (!app.isPrivateSpace)`).
  - Resolves top-level `favorites` via `appsByKey` (same behavior as today).
  - Groups `folderApps` by `folderId`, resolves each `FolderApp` via `appsByKey` in `position ASC` order, and tracks `totalStoredCount`.
  - Keeps folders even when `apps` is empty (newly created empty folder or all apps temporarily hidden because Work Profile is paused) so folders never silently disappear.
  - Merges top-level `HomeEntry.App` and `HomeEntry.Folder` sorted by `compareBy<HomeEntry> { it.position }.thenBy { if (it is HomeEntry.App) 0 else 1 }.thenBy { it.stableKey }`.
- `HomeViewModel` exposes `val homeEntries: StateFlow<List<HomeEntry>>` alongside existing `favorites` / `resolvedFavorites` (retaining clean folder CRUD intents and opening `openFolderId` state or sheet state cleanly in `HomeScreen` / `SettingsScreen`).
- Notification badge aggregation for `HomeEntry.Folder`: sum `notificationPreviews[app.appKey]?.count ?: 0` across `folder.apps` whenever `homePrefs.showNotificationPreviews` is enabled.
- Icon pre-warm in `HomeScreen`: warm top-level favorite icons plus up to the first 4 icons of each folder (`folder.apps.take(4)`) after primary favorites warm.

---

## 6. UX Flows & UI Components

### Home List (`FolderRow.kt`)
- Matches `AppRow` layout geometry, row height, horizontal/vertical padding, label typography (`MaterialTheme.typography.titleMedium` + `WallpaperTextShadow`), ripple, swipe-to-action nudge gesture (`computeSwipeNudgePx`, respecting `leftHandMode`), and `showFavoriteLabels`.
- **2×2 Folder Preview Icon (`38.dp` × `38.dp`)**:
  - `RoundedCornerShape(10.dp)`, subtle dark translucent fill (`Color.White.copy(alpha = 0.08f)`) with thin border (`Color.White.copy(alpha = 0.14f)`).
  - When `folder.apps.isNotEmpty()`: displays a 2×2 grid of `AppIcon(app, size = 14.dp)` for the first 4 resolved apps (`Arrangement.spacedBy(2.dp)`).
  - When `folder.apps.isEmpty()`: centered monochrome `ic_folder` vector icon (`20.dp`, `Color.White.copy(alpha = 0.72f)`).
- **Interactions**:
  - Tap → opens `FolderPopupSheet` for that folder.
  - Long-press or swipe action → opens `EditFolderSheet` directly for that folder.

### Folder Body (`FolderPopupSheet.kt`) and Open-Style Containers
- One shared body (`FolderPopupSheet`) renders a folder inside one of three in-window containers chosen by `Settings → Appearance → Folders` (`FolderOpenStyle`: `bottom_sheet` / `popup` / `full_page`, stored in DataStore and included in backups). The original Niagara bottom sheet was replaced by these in-window containers to avoid a per-open window/Binder call.
  - **Bottom sheet** (`InWindowBottomSheet`): slides up from the bottom; app list capped at 420dp (280dp with a folder widget).
  - **Popup window** (`InWindowPopup`): centered card; app list capped at 380dp (240dp with a widget).
  - **Full page** (`InWindowFullPage`): opened as `HomeUiMode.FolderPage(folderId, returnTo)`, so it is a full-screen layer of the Home state machine like Search: wallpaper-drawn page over a flat 58% black scrim (matching the other overlay pages) with white wallpaper text; status bar shown, Home content, A–Z drawer and wave rail hidden while open; the list fills the screen (two columns on tablets, capped at `TWO_COLUMN_MAX_CONTENT_DP` with the wide icon scale) and the folder widget scrolls with it. It uses the shared overlay header (back arrow, folder name · count, edit icon action), overlay horizontal padding and `overlayTopFade`. Closing restores `returnTo` (Home or the A–Z list it was opened from); the A–Z list returns to its initial target because the drawer is unmounted while the page is open. Dismisses on Back, the back arrow, a tap on an empty wallpaper area (rows and buttons consume their own taps; the header consumes taps), or a downward swipe from the top of the list. No solid surface.
- Sheet and popup keep the sheet palette: `SheetInk` for the header and empty-state copy, `SheetAccent` / `SheetOnAccent` for the empty-state CTA. The full page uses the wallpaper overlay palette (`LocalOverlayText` and `LocalHomeControlColors.active` / `onActive`), so Material You colors stay intact in all three styles.
- Header: sheet and popup show the folder name (`titleLarge`, Bold), item count (`· N apps`, or `· N items` with shortcuts), and an **Edit** icon button (`ic_edit`); the full page uses `OverlayHeader` with a back arrow, folder name, bare `· N` count and the edit action in its actions slot. Editing closes the folder and opens `EditFolderSheet`.
- Body:
  - Folder widget, when configured, is hosted through `HomeWidgetHostManager`: pinned above the list in the sheet and popup, and the first row of the full-page list so it scrolls with the apps.
  - When non-empty: vertical `LazyColumn` of folder apps and shortcuts (two-column on wide screens), apps using `ExpandableAppRow` (inline notifications, `36.dp` `AppIcon`, app label, Work badge if `isWorkProfile`, notification badge count), with the list height capped per container as above.
    - Tap app → dismisses the folder and launches the app (`AppLauncher`).
    - Long-press app → opens `AppActionModal` over the still-open folder; dismissing the modal returns to the folder in all three styles. The modal shows shortcuts, the standard Favorite toggle (**Add to favorites** / **Remove from favorites**), **Add to folder**, contextual **Remove from folder** (which removes only from this folder and updates the still-mounted folder live), **App info**, **Uninstall**, and **Hide from drawer**. Long-pressing a shortcut likewise keeps the folder mounted under `ShortcutActionModal`.
  - When empty: concise monochrome empty message (explaining folder is empty or apps belong to a paused profile) + **Add apps** CTA button opening `EditFolderSheet`; vertically centred on the full page.

### Folder Editor (`EditFolderSheet.kt`)
- Stateless UI (`folderId`, `initialName`, `initialApps`, `allApps`, `onSave`, `onUngroup`, `onDelete`, `onDismiss`) so it can commit directly to `HomeFolderRepository` when launched from Home (`FolderRow` / `FolderPopupSheet`) OR mutate `EditFavoritesSheet`'s in-memory draft when launched from **Manage favorites**.
- Two-view `NiagaraBottomSheet` (using `AnimatedContent` + `BackHandler` mirroring `EditWidgetsSheet`):
  1. **Editor View**:
     - Header: Back/Cancel, Title (**Edit folder** / **New folder**), **Save** button.
     - Name input field (single-line dark pill input, max 24 chars, blank defaults to localized `"Folder"` / `"Cartella"`).
     - Internal app list (`LazyColumn` + `DragDropList`) with drag handles to reorder icons (changes the 2×2 preview order too!) and remove (`×`) button per row.
     - **+ Add apps** button opening View 2.
     - Footer secondary actions (when editing an existing folder): **Ungroup to Home** (restores apps to Home favorites at the folder's position) and **Delete folder**.
  2. **Add Apps View (`fillMaxHeight(0.82f)`)**:
     - Header: Back arrow (`<-`), title (**Select apps**), **Done** button applying selected apps.
     - Search input pill + vertical `LazyColumn` of non-Private-Space installed apps (`allApps.filter { !it.isPrivateSpace }`) with toggle checkboxes (`ic_checkbox_checked` / `ic_checkbox_unchecked`).

### Manage Favorites (`EditFavoritesSheet.kt`)
- Accessible from **Settings → Favorites → Manage and reorder favorites** (the existing entry point; Home itself uses direct folder gestures on `FolderRow`, `FolderPopupSheet`, and `AppActionModal` rather than adding a new Home entry point for `EditFavoritesSheet`).
- Upgraded from `List<FavoriteApp>` to a fully buffered draft of `HomeEditEntry` (mixed top-level apps and folders, using temporary negative IDs `-1L, -2L, ...` for unsaved draft folders):
  - Header adds a **+ Folder** action button that opens `EditFolderSheet` in draft mode to name/populate a new folder into the in-memory draft (no DB write until Save).
  - Row rendering:
    - App rows: drag handle, `AppIcon`, label, remove (`×`).
    - Folder rows: drag handle, mini `2×2` preview icon (`24.dp`), folder name + app count subtitle, **Edit** (`ic_edit`) button (opens `EditFolderSheet` updating the in-memory draft), remove (`×`).
  - **Drag-to-Merge (`DragDropList`)**:
    - `canAcceptDrop = { index -> editList.getOrNull(index) is HomeEditEntry.Folder }` (App → Folder merge only; dragging App over App continues normal reordering).
    - While `hoveredDropTargetIndex == index`, the target folder row renders a highlighted translucent border/background + subtle `"Drop to add"` label.
    - Releasing calls `onDropOnTarget(from, target)`: removes the dragged top-level app from `editList` and stages its move into the target folder draft (updating the target folder's count/preview in the edit buffer).
  - Tapping **Cancel** discards all draft changes cleanly; tapping **Save** commits all top-level reorders, draft folder creations/edits/ungroups/deletions, and staged folder moves atomically inside a single Room transaction (`saveHomeLayout`).

### Contextual App Actions (`AppActionModal.kt` + `AddToFolderSheet.kt`)
- For any non-Private-Space app (`!app.isPrivateSpace`):
  - **Add to folder** row opens `AddToFolderSheet` (a compact `NiagaraBottomSheet`) listing all existing folders with app count and membership checkmark; tapping a folder toggles membership (or adds and removes top-level duplicate) with immediate toast/UI feedback; includes an inline **+ New folder** row creating a folder with the app inside.
  - When `AppActionModal` is opened from inside `FolderPopupSheet`, include a contextual **Remove from folder** row.

---

## 7. Explicit Design Decisions (Our Calls)

1. **One-way top-level deduplication (our call)**: Moving or adding an app into a folder (`moveAppToFolder`, `createFolderWithApp`, `updateFolder`, drag-to-merge) removes any top-level `favorite_apps` entry so dragging/moving into folders never leaves a duplicate on Home. Conversely, explicitly tapping **Add to favorites** (from Drawer, Search, or `FolderPopupSheet`) pins the app to Home *without* removing it from any folder, and the same app may belong to multiple thematic folders if explicitly added.
2. **Unified Cancel/Save boundary in `EditFavoritesSheet` (our call)**: Because `EditFavoritesSheet` exposes explicit **Cancel** / **Save**, `+ Folder` and per-folder **Edit** / **Ungroup** / **Delete** inside `EditFavoritesSheet` mutate only its in-memory draft (using temporary negative folder IDs for new folders) and commit atomically on **Save** via `saveHomeLayout` (`Cancel` discards everything). Direct edits launched from Home (`FolderPopupSheet → Edit`, `FolderRow` long-press/swipe, `AppActionModal → Add to folder / Remove from folder`) commit immediately on confirmation.
3. **Existing `EditFavoritesSheet` entry point preserved (our call)**: `EditFavoritesSheet` continues to launch from **Settings → Favorites → Manage and reorder favorites**; Home surfaces folder interactions directly via `FolderRow`, `FolderPopupSheet`, and `AppActionModal` without adding another Home entry point for `EditFavoritesSheet`.
4. **Drag-to-merge scope**: Dragging an app over a folder in `EditFavoritesSheet` stages a move into that folder (`canAcceptDrop = folder`). Dragging an app over another app reorders normally (does *not* auto-create a folder) so quick reordering never creates unwanted folders by accident.
5. **Name normalization**: Folder names are trimmed and capped at 24 characters; saving an empty/whitespace name defaults to localized `"Folder"` / `"Cartella"`.
6. **Empty & Paused Work Profile folders**: Deleting the last app inside a folder does not auto-delete the folder; it renders the `ic_folder` vector icon until the user adds apps or explicitly taps **Delete folder**. Paused Work Profile apps remain persisted in `folder_apps` and reappear automatically when unlocked.
7. **Settings summary (our call)**: Under `Settings → Favorites → Manage and reorder favorites`, `settings_favorites_count` continues to count total top-level items (`homeEntries.size`, or `favorites.size + folders.size`) as "%1$d items on Home" / apps summary without adding separate folder counters.

---

## 8. Left to the Builder

- Exact spacing, border alpha values, divider padding, and spring/tween durations matching `NiagaraBottomSheet`, `AppRow`, and `EditWidgetsSheet`.
- Exact XML vector paths for `ic_folder.xml` (24dp monochrome outline) and `ic_edit.xml` (if not already present; use existing drawables wherever appropriate).
- Unit/Robolectric test fixture layout across `HomeFolderModelTest`, `FolderDaoTest`, `Migration7To8Test`, and `HomeViewModelFolderTest`.
