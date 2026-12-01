# Design Spec: OpenLauncher — Niagara-Style Ultra-Light Launcher

**Date:** 2026-12-01  
**Target device:** Google Pixel 11 Pro (Android 17, SDK 36/37; `minSdk = 26`)  
**Base repo:** Fork of `openLauncher` (`yLauncher`), pruned and redesigned with Approach A.

---

## 1. Intent & Why

Transform this cloned launcher into a personal, minimal, Niagara-style Android home screen with zero in-app purchases, zero donation/review prompts, and zero clutter.

**Primary engineering goal:** minimal RAM usage, buttery 60/120fps animations with zero lag or frame drops, instant responsiveness, and a clean wallpaper-first aesthetic.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
1. **Immersive Wallpaper-First Home**:
   - Full-screen over the live system wallpaper: status bar hidden and navigation bar hidden/transparent on Home (`WindowInsetsControllerCompat` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`), zero bottom bars or floating buttons, alphabet rail completely invisible at rest.
   - Clock + short localized date + live battery percentage (e.g. `21:40` and `mar 1 dic  35%`) positioned with top breathing room (~24–26% from top), left-aligned with favorites. Tap clock → system Clock app; tap date → system Calendar app.
   - Vertical list of favorite apps (app icon + label, generous spacing), left-aligned.
2. **Dynamic Niagara-Style Wave Alphabet Rail & A–Z App List**:
   - Invisible touch strip along the right edge (or left edge in left-hand mode) on Home (`~44.dp` wide, spanning the vertical middle ~78% to avoid system corner gestures).
   - Touching or dragging reveals the vertical index containing:
     - `☆` (Home / Favorites) at the top
     - Only the letters that have ≥ 1 installed app (`A`–`Z`, plus `#` if non-letter apps exist)
     - `°` (Launcher section) at the bottom
   - Letters around the finger curve inward in a smooth wave/arc driven entirely in the GPU/`graphicsLayer` phase (no layout passes per touch frame), with crisp haptic feedback (`TextHandleMove` / clock tick) on letter change.
   - While scrubbing: Home cross-fades out smoothly (`alpha`) and the content area displays the active letter header + its apps; scrubbing to `°` displays the launcher section (**OpenLauncher** header with **Installate recenti** and **Impostazioni**); scrubbing back to `☆` cross-fades back to Home.
   - On release:
     - Released on `☆`: returns to Home and rail fades out cleanly.
     - Released on a letter or `°`: transitions to scrollable `AlphabetBrowse` (`LazyColumn` of all A–Z sections + `°` section at bottom), scrolled to that section, with the rail visible flat on the edge for instant re-scrubbing. Tapping an app launches it and resets to Home; Back or tapping/dragging to `☆` returns to Home.
   - **Installate recenti**: opens a translucent wallpaper-backed view (`HomeUiMode.RecentInstalls`) listing up to 15 most recently installed user apps sorted by `LauncherActivityInfo.firstInstallTime` descending (non-system apps, falling back to all launchable apps if none). Back returns to `AlphabetBrowse`; Home button returns to `Home`.
3. **Niagara-Style App Long-Press Modal**:
   - Long-pressing any app anywhere (Home, A–Z list, Installate recenti, Search) opens a clean, dark rounded modal with app icon + name header and exactly three actions:
     1. **Preferiti** (`Aggiungi ai preferiti` / `Rimuovi dai preferiti` — adding places the app directly on Home; removing removes it from Home)
     2. **Info app** (opens Android app info screen)
     3. **Disinstalla** (opens system uninstall dialog)
4. **App Search Overlay (Swipe Up on Home)**:
   - Translucent dark scrim over the wallpaper, dark rounded pill search bar (`"Cerca app"`), keyboard opens automatically.
   - Empty query: shows the last search-launched app with subtitle `"Ultimo risultato"`, followed by up to 5 most frequently search-launched apps (excluding the first) with subtitle `"Ricerche frequenti"`.
   - Non-empty query: instant live filter on app label and diacritic-normalized label; IME Search/Go launches the top match. Launching an app from Search records it in `search_history` and returns to Home.
   - Back behavior: first Back dismisses the IME keyboard while keeping results visible; second Back (or swipe down at top of list) closes Search back to Home.
5. **Notification Shade Gesture (Swipe Down on Home)**:
   - Vertical swipe down on Home expands the system notification panel (`expandNotificationDrawer()`).
6. **Essential Settings (`°` → "Impostazioni")**:
   - System bars are restored inside Settings.
   - Controls:
     - **Gestisci preferiti** (reorder by drag & remove)
     - **Nascondi barra di stato in Home** (default ON)
     - **Nascondi barra di navigazione in Home** (default ON)
     - **Modalità mano sinistra** (moves alphabet rail to left edge, default OFF)
     - **Dimensione testo** (`85%` – `130%`)
     - **Imposta come launcher predefinito**
7. **Home Button Reset**:
   - Pressing the system Home gesture/button (`MainActivity.onNewIntent`) from any mode (`AlphabetBrowse`, `Search`, `RecentInstalls`, `Settings`) immediately returns to `Home` and closes the keyboard.

### Non-Goals (deferred to later iterations)
- External icon packs and monochrome/custom icon rendering (user: *"per ora no"*).
- Custom clock font picker / `.ttf` import (user: *"per ora no"*).
- Hidden apps feature (kept out of v1 to keep app modal & Settings minimal).
- Inline home notifications (`NotificationListenerService`), third-party Android widgets (`AppWidgetHost`), folders/pop-ups, multi-panels, HAL button, custom left/right swipe actions, JSON backup/export, Play Billing, donation/review prompts, onboarding tour.

### Anti-Goals
- Retaining `Drawable` references for every installed app inside `AppRepository` (eliminated — huge RAM saver).
- Running layout passes or recomposing the full list on every touch frame of the wave rail.
- Keeping unused system permissions (`BILLING`, `BIND_APPWIDGET`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `PACKAGE_USAGE_STATS`) or background services.
- Leaving any persistent chrome (fixed alphabet strip, bottom dock/buttons, fixed search bar) cluttering the wallpaper at rest.

---

## 3. Approaches Considered

- **Approach A — Deep Pruning + Unified State-Driven Home (Selected)**:
  Delete all unused features, dependencies (`billing-ktx`), permissions, background services, and legacy DB tables (`panels`, `folders`). Simplify Room to `favorite_apps` (no FK) + `search_history`, refactor `AppRepository` & `AppIconCache` for lazy byte-bounded icon loading, and build a single state-driven `HomeScreen` (`Home` ↔ `AlphabetScrubbing` ↔ `AlphabetBrowse` ↔ `RecentInstalls` ↔ `Search`) for seamless 60/120fps wallpaper-backed transitions.
- **Approach B — Conservative Pruning (Rejected)**:
  Keep `NotificationService`, `LauncherWidgetHost`, and `panels`/`folders` tables dormant. Rejected because it keeps sensitive unused permissions, fragile foreign keys, and unnecessary RAM/maintenance overhead, working directly against the user's top priority.

---

## 4. Architecture & Technical Decisions

### 4.1 Low-RAM & 120fps Design
- **Metadata-only `@Immutable AppInfo`**:
  Fields: `appLabel`, `packageName`, `activityClassName`, `userHandle`, `userSerialNumber`, `normalizedLabel`, `sectionChar` (`'A'..'Z'` or `'#'`), `firstInstallTime`, `isSystemApp`. **No `Drawable` field.**
- **Lazy Byte-Bounded `AppIconCache`**:
  `LruCache<String, ImageBitmap>` capped at **3 MB** (`3072` KB, `sizeOf` = `width * height * 4 / 1024`). Keyed by `"$packageName|$userSerialNumber|$sizePx"`. Icons are decoded lazily on `Dispatchers.IO` via `LauncherApps.getActivityList(packageName, userHandle)` + `LauncherActivityInfo.getBadgedIcon(densityDpi)` rasterized directly to exact display pixels (`36.dp`), supporting Personal & Work profiles cleanly without retaining any `Drawable`. Only favorite icons are pre-warmed at startup. `YLauncherApp.onTrimMemory` evicts/trims the cache under memory pressure.
- **Pre-indexed `@Immutable AppIndex`**:
  Computed once on `Dispatchers.Default` whenever `appList` changes:
  - `sections: List<Char>` (sorted distinct section chars present in `appList`)
  - `railEntries: List<RailEntry>` (`Favorites` + `sections` + `Launcher`)
  - `appsBySection: Map<Char, List<AppInfo>>` (O(1) lookup during scrubbing)
  - `flatAlphabetRows` / section start indices for instant `LazyColumn.scrollToItem` on release
  - `recentInstalls: List<AppInfo>` (top 15 non-system apps by `firstInstallTime` desc, fallback to all apps)
- **Event-Driven Clock & Battery**:
  `BroadcastReceiver` inside a `DisposableEffect` listening to `ACTION_TIME_TICK`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, and sticky `ACTION_BATTERY_CHANGED`. Zero coroutine `delay()` polling loops.
- **GPU-Driven Wave Rail**:
  Pointer Y is stored in a `MutableFloatState` and read inside each rail letter's `Modifier.graphicsLayer { translationX = ...; scaleX = ...; scaleY = ...; alpha = ... }` using a smooth raised-cosine curve (`radius ≈ 120.dp`, peak inward shift `≈ 44.dp`, peak scale `≈ 1.35f`). Dragging triggers zero Compose layout passes; only active index transitions notify state + trigger haptic feedback.
- **Left-Hand Mode (Engineering Call)**:
  Home at rest stays cleanly left-aligned (since the rail is invisible at rest). When `leftHandMode` is enabled, the invisible hit strip and wave rail move to the left edge curving rightward, and `AlphabetScrubbing` / `AlphabetBrowse` add start padding (`56.dp`) so the rail never obscures app icons/labels.

### 4.2 Data Layer & Migration
- **Identity (Engineering Call)**:
  Keep `applicationId = "com.ykatchou.ylauncher"` so builds update in-place on the user's Pixel 11 Pro without resetting default launcher settings; rename `app_name` in `strings.xml` to `OpenLauncher`.
- **Room `YLauncherDatabase` (v5 → v6)**:
  - `FavoriteApp` (`favorite_apps`): `position: Int` (PK), `packageName: String`, `activityClassName: String?`, `displayName: String`, `userHandleString: String`. No `panelId`, `folderId`, `iconEmoji`, or foreign keys.
  - `SearchHistoryEntry` (`search_history`): `appKey: String` (PK = `"$packageName|$userHandleString"`), `packageName: String`, `activityClassName: String?`, `userHandleString: String`, `searchCount: Int`, `lastSearchedAt: Long`.
  - `MIGRATION_5_6`: preserves existing non-folder favorites from the lowest `panelId` re-indexed `0..N-1`, drops `panels`, `folders`, `folder_apps`, creates `search_history`. Keep `.fallbackToDestructiveMigration(dropAllTables = true)` as safety fallback.
  - On app uninstall (`onPackageRemoved`), remove matching `(packageName, userHandleString)` rows from both `favorite_apps` and `search_history` and evict its entries from `AppIconCache`.
- **DataStore `PrefsRepository` (Pruned)**:
  Single `HomePrefs` snapshot: `hideStatusBar: Boolean = true`, `hideNavBar: Boolean = true`, `leftHandMode: Boolean = false`, `textSizeScale: Float = 1f`.

### 4.3 Pruning Scope
- **Dependencies & Manifest**:
  - Remove `billing-ktx` from `app/build.gradle.kts` and `gradle/libs.versions.toml`.
  - Remove `BILLING`, `BIND_APPWIDGET`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `PACKAGE_USAGE_STATS` and `<service NotificationService>` from `AndroidManifest.xml`.
  - Keep `QUERY_ALL_PACKAGES`, `EXPAND_STATUS_BAR`, `REQUEST_DELETE_PACKAGES`.
- **Deleted modules/files**:
  - `billing/*`, `service/NotificationService.kt`, `widget/*`, `ui/hal/*`, `ui/onboarding/*`, `ui/about/*`, `ui/drawer/*`
  - `ui/components/{AllAppsButton,AppWidgetContainer,CoffeeFab,NotificationBubble,RateFab,ReviewPromptDialog,WidgetPickerDialog}.kt`
  - `ui/home/{EditFolderDialog,EditPanelsDialog,FolderPickerDialog,FolderPopup,PanelPickerDialog}.kt`
  - `data/db/{FolderDao,PanelDao}.kt`, `data/model/{AppNotification,Folder,Panel,SwipeAction}.kt`, `data/repository/ConfigBackupRepository.kt`
  - `util/{FeedbackMailer,FlashlightHelper,PlayStoreLauncher,ReviewEligibility,TimeConstants,UsageStatsHelper}.kt`
  - Corresponding obsolete unit/instrumented tests.

---

## 5. Left to the Builder
- Exact Compose animation specs (`spring` / `tween` durations and damping), wave radius/amplitude tuning in `dp`, exact padding/font weights, Italian string resources in `strings.xml`, and unit tests covering `AppIndex`, `AppIconCache`, `SearchHistoryDao`/`HomeViewModel`, and `MIGRATION_5_6`.
