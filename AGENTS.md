# AGENTS.md — OpenLauncher Engineering Guide

Canonical reference for AI coding agents working in this repository. Keep [`CLAUDE.md`](CLAUDE.md) and [`README.md`](README.md) aligned with this file.

---

## 1. Project Identity & Language

- **App Name**: `OpenLauncher` (`app/src/main/res/values/strings.xml`).
- **Application ID**: `applicationId = "io.github.bonfiglioalessio.openlauncher"` (`app/build.gradle.kts`). Keep it stable across releases so wireless/USB installs update in-place without resetting the device's default launcher or Notification Access grant.
- **UI Copy Language**: Strings live in `res/values/strings.xml` (English), `res/values-it/strings.xml` (Italian), `res/values-es/strings.xml` (Spanish), `res/values-pt-rBR/strings.xml` (Brazilian Portuguese), `res/values-el/strings.xml` (Greek), `res/values-fi/strings.xml` (Finnish), and `res/values-fr/strings.xml` (French). The in-app language picker applies the choice to the application and activity contexts.
- **Adding a Language**: Create `res/values-<tag>/strings.xml` with the same keys, set `language_supported` to `true`, and add the locale to `localeFilters` in `app/build.gradle.kts`. No Kotlin change is needed: `AppLocale` lists marked locales. Scheduling is explicit today, so there are no date-parser arrays to translate. A future text-based parser may only suggest a date and never rewrite the title or schedule by itself; keep its vocabulary in string resources. Never add language booleans (`isItalian`) or hardcoded word lists in code. See [`translate-guide.md`](translate-guide.md).
- **Design Docs**: See `docs/superpowers/specs/2026-12-01-niagara-style-launcher-design.md` and `docs/superpowers/plans/2026-12-01-niagara-style-launcher.md` for architecture rationale.

---

## 2. Architecture Map

```text
app/src/main/java/io/github/bonfiglioalessio/openlauncher/
├── MainActivity.kt                      # Single Activity, edge-to-edge host, NavHost ("home", "settings?focus=<id>"), homePressed bus
├── OpenLauncherApp.kt                   # Hilt Application + onTrimMemory hook -> AppIconCache.trimMemory
├── PinShortcutActivity.kt               # ACTION_CONFIRM_PIN_SHORTCUT: confirm sheet for shortcuts apps pin to Home
├── StandbyPreviewActivity.kt            # Rotatable full-screen StandBy preview launched from Settings
├── StandbySettingsActivity.kt           # Trampoline from Android Screen Saver gear icon to Settings → StandBy
├── di/AppModule.kt                      # Hilt bindings for Room DB (v12), DAOs, DataStore PrefsRepository
├── data/
│   ├── backup/                          # Settings → Backup: versioned JSON (LauncherBackup codec, BackupSetting allow-list,
│   │                                    #   BackupMapping profile remap personal/work + RestorePlan, LauncherBackupRepository via SAF)
│   ├── contacts/ContactsRepository.kt   # Opt-in READ_CONTACTS names for Search (in memory, read when Search opens)
│   ├── files/FileSearchRepository.kt    # Opt-in SAF folder-based file search (in memory, read when Search opens)
│   ├── db/
│   │   ├── OpenLauncherDatabase.kt      # Room DB v12 + MIGRATION_5_6 … MIGRATION_11_12
│   │   ├── HomeShortcutDao.kt           # home_shortcuts rows (profile-scoped deletes)
│   │   ├── FavoriteDao.kt               # Transactional replaceAll/delete/observe (profile-isolated)
│   │   └── SearchHistoryDao.kt          # recordLaunch upsert + observeAll sorted by searchCount/lastSearchedAt
│   ├── media/MediaPlaybackMonitor.kt    # Active MediaSession tracker (PlaybackState + resilient metadata + 160px artwork)
│   ├── notification/NotificationPreviewStore.kt # Ephemeral in-memory notification summaries, action metadata, and live hooks (zero disk storage)
│   ├── standby/StandbyModels.kt         # StandBy Night mode, OLED burn-in drift, Today/Tomorrow Timeline builder
│   ├── weather/                         # Opt-in offline weather (WeatherModels parser/formatter + WeatherBroadcastReceiver for ACTION_GENERIC_WEATHER)
│   ├── model/
│   │   ├── AppInfo.kt                   # @Immutable metadata-only model + normalizeAppLabel / initials / fuzzy scorer
│   │   ├── AppIndex.kt                  # Pre-computed A-Z/'#' sections, railEntries, flatRows, recentInstalls
│   │   ├── FavoriteApp.kt               # Room entity ("favorite_apps", no FK)
│   │   ├── HomeShortcut.kt              # Room entity ("home_shortcuts", PK package+shortcutId+user) + LiveShortcut
│   │   ├── SearchContact.kt             # In-memory contact for Search results + matchSearchContacts scorer
│   │   ├── SearchFile.kt                # In-memory SAF file for Search results + matchSearchFiles scorer
│   │   ├── SearchShortcut.kt            # In-memory shortcut for Search results + matchSearchShortcuts scorer
│   │   └── SearchHistoryEntry.kt        # Room entity ("search_history")
│   └── repository/
│       ├── AppRepository.kt             # Synchronized LauncherApps query + PackageManager callback
│       ├── HomeShortcutRepository.kt    # Live shortcut state, startShortcut, pin requests, pinned-set sync, searchableShortcuts
│       └── PrefsRepository.kt           # Slim DataStore prefs (HomePrefs: hideStatusBar, hideNavBar, leftHandMode, showMediaWidget, iconPackPackage, clockFontPreset, clockFormat, showNotificationPreviews, textSizeScale, separateTextSizes + home/drawer text sp, home/drawer icon dp)
├── service/MediaNotificationListener.kt # Ephemeral in-memory NotificationListenerService (media + Home previews, zero disk storage)
├── service/StandbyDreamService.kt       # Android DreamService hosting StandbyHost with Hilt EntryPoint + Compose lifecycle
├── ui/
│   ├── home/
│   │   ├── HomeViewModel.kt             # HomeUiMode state machine (Home, AlphabetScrubbing, AlphabetBrowse, RecentInstalls, Search)
│   │   ├── HomeScreen.kt                # Wallpaper-first Home, gestures, icon pre-warm, coordinated AnimatedVisibility layers
│   │   ├── AlphabetOverlay.kt           # Single persistent LazyColumn, synchronous scrub scroll, zero-FBO edge fade, Search FAB
│   │   ├── WallpaperBlur.kt             # Opt-in wallpaper blur (API 31+): wallpaperBlurWanted (pure) + WallpaperBlurHost, the one place that writes the blur to the launcher window
│   │   ├── SearchOverlay.kt             # Translucent Search pill, suggestions/fuzzy results, 2-step Back, keyboard FAB
│   │   ├── RecentInstallsOverlay.kt     # Recently installed user apps list
│   │   └── EditFavoritesSheet.kt        # Drag-and-drop favorites reorder modal
│   ├── components/
│   │   ├── OverlayHeader.kt             # Shared header of full-screen overlays (back + actions, then title · count) and their side padding
│   │   ├── NiagaraWaveRail.kt           # GPU wave rail (Y+X thumb tracking, circular pop-out bubble, Pixel haptics, Back-safe exclusion)
│   │   ├── AppRow.kt                    # Lazy AppIcon + remembered TextStyles/ripple (+ optional trailing slot)
│   │   ├── InlineNotifications.kt       # ExpandableAppRow: chevron toggle + newest 3 notifications with action/reply chips under a row (favorites, folder sheet, A–Z)
│   │   ├── NotificationReplySheet.kt    # Ephemeral direct reply (RemoteInput) + quick-reply chips modal for inline notifications and Hub
│   │   ├── InWindowBottomSheet.kt       # Folder containers inside the Home window (bottom sheet, popup, full page): no per-open ModalBottomSheet window/Binder call
│   │   ├── AppActionModal.kt            # Niagara 3-action long-press modal (Preferiti, Info app, Disinstalla)
│   │   ├── ClockBatteryHeader.kt        # BroadcastReceiver-driven clock/date/battery (no polling loop)
│   │   ├── MediaPlayerWidget.kt         # Transparent Spotify/media widget
│   │   └── DragDropList.kt              # Lightweight drag-reorder list for EditFavoritesSheet
│   ├── settings/
│   │   ├── SettingsCatalog.kt           # Every Settings row (Setting: id, title, page/section, prefKeys, availability) + SettingsPage / SettingsSection
│   │   ├── SettingsScreen.kt            # Scaffold: top bar, page transitions, Back, system bars, scroll to the row it was opened on, search query
│   │   ├── SettingsNavState.kt          # Saveable stack of pages + the single route "settings?focus=<id>" (settingsRoute, openSettingsOn)
│   │   ├── SettingsFocus.kt             # Row anchors (rememberSettingAnchor), scroll-to-row and highlight for a deep link or a search result
│   │   ├── SettingsUi.kt                # State holder handed to rows and sheets: prefs, permissions, open sheet, pickers, actions
│   │   ├── SettingsSheet.kt             # Sealed list of the sheets/dialogs; SettingsSheetsHost.kt shows the open one
│   │   ├── HomeSettingsSheets.kt        # The same sheets opened over Home, with an "All settings" link to their row
│   │   ├── SettingsSearch.kt            # Search index and ranking (pure); SettingsSearchUi.kt draws the field and results
│   │   ├── SettingsHub.kt               # Hub page (SettingsCategory rows) + footer
│   │   ├── {Appearance,Home,Clock,Gestures,AppList,Search,Notifications,Standby,SystemAndBackup}Page.kt  # One file per page: an ordered list of row composables
│   │   └── SettingsComponents.kt        # Row components keyed by Setting (SettingsToggle/Action/SliderRow, SettingBlock, SectionHeader)
│   ├── standby/StandbyHost.kt           # Data/actions behind StandbyScreen, shared by the DreamService and the preview (black until prefs and to-dos load)
│   ├── standby/StandbyScreen.kt         # OLED StandBy UI (clock, date/battery, weather, Timeline + open to-dos, media controls, bottom system info line, pixel-shift, Night mode) + Settings preview card
│   ├── theme/{Color,Theme,Type}.kt      # Monochrome dark-friendly palette & font scaling (AreaTextScale: per-area typography for Home / drawer)
│   ├── theme/DynamicColor.kt            # Opt-in Material You (API 31+): sheet colors from the M3 scheme, HomeControlColors tint for chips/Quick button/bottom bar/Home and overlay cards
│   ├── theme/HomeControlSurface.kt      # Modifier.homeControlSurface: the one place that draws fill + rim of controls over the wallpaper, plain or glass; asGlass() sets each fill's alpha from the wallpaper's lightness and text contrast
│   ├── theme/GlassPanel.kt              # Glass for sheets and popups: glassPanels(), tintedContainer (opaque fill with the wallpaper's color, LocalWallpaperColor), GLASS_PANEL_SCRIM_ALPHA + Modifier.glassPanelEdge (sheen and lit edge)
│   └── theme/WallpaperBlurState.kt      # LocalWallpaperBlur (blur as it applies now, off while the system disables it), WallpaperBlurRequest (a screen asks for the blur), pageScrimAlpha and textPageVeil for pages over a blurred wallpaper
└── util/
    ├── AppIconCache.kt                  # 3 MB byte-bounded LRU ImageBitmap cache + icon pack overlay + single-IPC prewarmAll + profile eviction
    ├── Calculator.kt                    # Search calculator: recursive-descent + - * / ^ parser and locale formatting
    ├── AppLauncher.kt                   # LauncherApps.startMainActivity (Work Profile aware)
    ├── ClockFontHelper.kt               # 5 built-in clock font presets + SAF .ttf/.otf import
    ├── Extensions.kt                    # expandNotificationDrawer, openAppInfo (Work Profile), uninstallApp (EXTRA_USER), openDefaultLauncherSettings
    ├── IconPackManager.kt               # ADW/Nova/Apex appfilter.xml parser & installed icon pack resolver
    └── SwipeThresholdTracker.kt         # Frame-by-frame delta accumulator for 120Hz vertical swipes
```

---

## 3. Toolchain & Build Commands

- **Toolchain**: Gradle `9.7.1`, AGP `9.3.2`, Kotlin `2.4.10`, Compose BOM `2026.08.00`, `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, Java/Kotlin target `21`.
- **Mandatory JDK 25**: System default Java (`17`) is too old and Homebrew `openjdk` (`26`/`27`) fails 19 MockK unit tests (`IllegalArgumentException at ClassReader.java:200` — ASM cannot parse class file v70+ and final-field reflection warns/fails). Always pin Android Studio's JBR 25:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
ANDROID_HOME="$HOME/Library/Android/sdk" \
./gradlew --no-daemon <tasks>
```

- **Verification commands**:
  - Unit tests (697 tests across 103 suites): `:app:testDebugUnitTest`
  - Android Lint: `:app:lintDebug`
  - R8 release APK (~1.7 MB): `:app:assembleRelease` (`app/build/outputs/apk/release/app-release.apk`)
  - Debug APK: `:app:assembleDebug` (`app/build/outputs/apk/debug/app-debug.apk`)
  - Play Store bundle: `:app:bundleRelease` (`app/build/outputs/bundle/release/app-release.aab`)
- **AGP 9 constraints**:
  - Never apply `org.jetbrains.kotlin.android` and never add a `kotlinOptions {}` block (`compileOptions` controls JVM target).
  - Keep `org.jetbrains.kotlin.plugin.compose` applied so KGP stays at the version catalog's `2.4.10`.
  - Keep `targetSdk = 36` unless deliberately testing Android 17 behavioral changes on-device.

---

## 4. Non-Negotiable Architecture & Performance Invariants

1. **Zero `Drawable`/`Bitmap` in `AppInfo` or `AppRepository`**: Store metadata only (`@Immutable`). Rasterize icons strictly at `sizePx` inside `AppIconCache` (capped at `3072 KB`). Keep single-IPC `AppIconCache.prewarmAll` in `HomeScreen` after favorites warm.
2. **Never add `material-icons-extended`**: All icons live as small XML vector drawables in `app/src/main/res/drawable/`.
3. **Zero Full-Screen Offscreen FBOs**: Never put `CompositingStrategy.Offscreen` + `BlendMode.DstIn` on full-screen `LazyColumn` layers (it balloons Vulkan `Graphics` memory from ~7.5 MB to >150 MB). Use per-row `computeRowEdgeAlpha` inside `graphicsLayer` instead.
4. **GPU-Phase Animations & Scrubbing**: Read `homeAlphaState`, `homeScaleState`, `homeOffsetYState`, `otherSectionsAlphaState`, `displayedScrubEntryState`, `railAlphaState`, and `waveProgressState` ONLY inside `graphicsLayer { }` lambdas so 120Hz transitions and wave scrubbing cause zero recompositions.
5. **No WindowManager IPC During Scrub**: Keep `HomeScreen`'s system-bars `DisposableEffect` keyed on `showSystemStatusBar`, which is the single `isFullScreenLayer` predicate over the full-screen modes (Search, Recent Installs, Timeline, Hub, Widgets and `HomeUiMode.FolderPage`), never on the full `uiMode`, so scrubbing between letters never triggers synchronous `WindowInsetsControllerCompat` Binder calls. The one window write a scrub may make is the wallpaper blur, once, with the first list it shows (invariant 15).
6. **Zero-Jump, Zero-Blank A–Z Scrubbing**:
   - Keep `AlphabetOverlay` as one persistent `LazyColumn` for `AlphabetScrubbing` and `AlphabetBrowse`.
   - Keep `listState.requestScrollToItem(targetIndex)` inside synchronous `SideEffect` during scrubbing.
   - Keep `resolveDisplayedScrubEntry` ignoring negative-offset top-padding items (`offset >= 0` check + `firstVisibleItemIndex` fallback) and `snap()` when entering scrub mode so previous sections never leak at the top or leave blank frames.
7. **Right-Edge System Back Gesture Compatibility**:
   - Keep `BackHandler(enabled = isActive)` active in `AlphabetOverlay` regardless of temporary scrub states.
   - Only attach `Modifier.systemGestureExclusion` on `NiagaraWaveRail` when `!isVisible || isScrubbing` (detach during `AlphabetBrowse`), and wait for `6.dp` slop (or clean finger-up tap, NOT `ACTION_CANCEL`) when `isVisible == true` so Android's native right-edge Back gesture always works.
8. **Work Profile / Private Space Isolation**:
   - Key apps and favorites with `"$packageName|$userSerialNumber"`.
   - In `FavoriteDao` / `SearchHistoryDao`, match legacy `userHandleString = ''` ONLY when querying `'0'` (`(:userHandleString = '0' AND userHandleString = '')`).
   - Open App Info via `LauncherApps.startAppDetailsActivity` and uninstall via `Intent.EXTRA_USER` (`Extensions.kt`).
   - Classify profiles with `resolveProfileKind` (`AppRepository.kt`): Work and Private Space get dedicated drawer sections (letters → Work → Private → footer), never mixed into A–Z.
   - Private Space apps (`AppInfo.isPrivateSpace`) are **never persisted**: no favorites, `search_history`, recent installs or gesture bindings. While locked they are not loaded at all and their icons are evicted; honor `PRIVATE_SPACE_ENTRYPOINT_HIDDEN` (API 36+) by hiding the section entirely. Requires `ACCESS_HIDDEN_PROFILES` and enumerating profiles via `LauncherApps.getProfiles()`.
   - Hidden apps: `PrefsRepository.hiddenAppKeys` holds `AppInfo.appKey`s (`package|userSerial`, profile-scoped). `buildAppIndex(..., hiddenAppKeys)` drops them from A–Z, Work and recent installs; `HomeViewModel.searchSuggestions` drops them and `filteredApps` shows them only on an exact full-name match (`normalizedLabel == normalizedQuery`). Favorites still resolve them. Never add Private Space keys (`HomeViewModel.setAppHidden` guards it).
9. **Database (Room v12)**: `home_folders` has a `placement` column (`home`/`drawer`/`both`, see `FolderPlacement`) so folders can live on Home, in the drawer, or both, a nullable `customIcon` column (an `AppIconOverride` id: outline glyph or icon pack drawable) that replaces the app preview, and nullable widget columns (`widgetId`, `widgetPackageName`, `widgetUserSerial`, `widgetHeight`) so each folder can host an Android widget (`HomeWidgetHostManager` keeps them out of orphan cleanup and deletes their host ID when cleared/deleted/ungrouped). `home_shortcuts` holds `placement` (`ShortcutPlacement`: `home`/`drawer`/`both`/`folder_only`), `customLabel`, and `customIcon`; `folder_shortcuts` stores shortcut memberships inside folders (multiple shortcuts per package supported). `folder_icon_style` (`FolderIconStyle`: `card`/`bare`) controls folder icon backdrop, and `folder_open_style` (`FolderOpenStyle`: `bottom_sheet`/`floating_sheet`/`popup`/`full_page`) controls whether folders open in `InWindowBottomSheet` (`floating` detaches it from the screen edges, as it always is on tablets), centered `InWindowPopup`, or the full-screen `InWindowFullPage` over the dimmed wallpaper (one shared `FolderPopupSheet` body; long-pressing an app or shortcut keeps the folder open under its action modal; the full page uses `OverlayHeader`, `overlayTopFade`, the overlay horizontal padding capped at the two-column width on tablets, and scrolls the folder widget with the list). A full-page folder is `HomeUiMode.FolderPage(folderId, returnTo)`: a wallpaper-drawn layer like Search that `HomeScreen`'s `isFullScreenLayer` predicate drives (Home content, A–Z drawer and wave rail hidden, status bar shown), and closing restores `returnTo` (Home or `AlphabetBrowse`). `HomeModals` resolves the folder from `uiMode` for the page and from modal `openFolderId` for sheet/popup; `HomeScreen` routes folder taps to `HomeViewModel.openFolderPage` or `modals.openFolderId` from `FolderOpenStyle`. `buildAppIndex` lists drawer folders either sorted into the A–Z sections or in their own Folders section (`DrawerFoldersMode`), and merges drawer shortcuts into A–Z / Work sections. `favorite_apps` has no foreign keys; `search_history` tracks `searchCount` and `lastSearchedAt`. Favorites, `home_folders` and `home_shortcuts` share one Home position space (`HomeFolderRepository.nextHomePosition`). Any schema change requires an explicit `Migration` + Robolectric migration test (pattern: `Migration11To12Test`), and the older migration tests' chains must reach the new version.
10. **Home Shortcuts**: `home_shortcuts` is the source of truth; `HomeShortcutRepository` re-pins/unpins with `LauncherApps.pinShortcuts` whenever the rows change, so never pin or unpin elsewhere. Shortcut icons live in `ShortcutIconCache`, never in models. Private Space shortcuts are never stored, and everything needs `hasShortcutHostPermission()` (default launcher). Search reads shortcuts (`HomeShortcutRepository.searchableShortcuts`, one query per profile) only while `HomeUiMode.Search` is open and on `changes` ticks, never per keystroke; hidden apps and Private Space are excluded.
11. **Security & Permissions**:
    - `MediaNotificationListener` and `NotificationPreviewStore` must store **zero** notifications on disk (no Room/DataStore/file persistence, no `Bitmap`/`PendingIntent` retention) — ephemeral single-line summaries in RAM only. Titles and texts are read (`Notification.extras`) only while `NotificationPreviewStore.needsDetails` is true (Hub chip/overlay or an inline-notifications surface on); the count-only badges never read them.
    - Backups (`data/backup/`) go through the system file picker only (no storage permission, no network). Never export search history, notifications, widget ids or Private Space apps; a new persisted setting must be added to `BackupSetting.all` (or the app-key settings in `BackupMapping`) or deliberately left out.
    - Contacts in Search are opt-in (`HomePrefs.searchContacts` + `READ_CONTACTS`): `ContactsRepository` reads names only while `HomeUiMode.Search` is open, once per opening (never per keystroke), and they stay in memory only: never Room/DataStore, search history or backups.
    - File search is opt-in via SAF (`HomePrefs.searchFileFolders`, zero storage permissions): `FileSearchRepository` scans user-picked folders via `DocumentsContract` only while `HomeUiMode.Search` is open, once per opening (never per keystroke), keeping filenames in memory only (never Room/DataStore, search history or backups). `SEARCH_FILE_FOLDERS` stays device-local and is excluded from backups because persistable URI grants are device-local.
    - Widgets overlay (`HomeUiMode.Widgets`, `WidgetsOverlay.kt`, `OVERLAY_WIDGETS_RAW`) hosts up to 12 Android widgets outside the Home screen via `WidgetTarget.Overlay`, accessible from Home swipes, Quick button, and Quick chips (`QuickButtonAction.Widgets`, `QuickChipAction.WIDGETS`). `HomeViewModel.reconcileHomeWidgets()` must include kept overlay widget IDs in `allKeptIds` passed to `deleteOrphanedHostIds`. `OVERLAY_WIDGETS_RAW` stays device-local and is excluded from backups.
    - Full-screen overlays (Notification Hub, Timeline, Widgets, Recently installed, and any new one) must use `OverlayHeader` with `OverlayHorizontalPadding` (`ui/components/OverlayHeader.kt`), putting their buttons in its `actions` slot, and `Modifier.overlayTopFade(state)` on the scrolling content so it fades under the header; never hand-roll a header row.
    - Weather in Home header is opt-in (`HomePrefs.showWeather`, off by default, zero `INTERNET`/location permissions): `WeatherBroadcastReceiver` ignores `ACTION_GENERIC_WEATHER` broadcasts while off, caches only the latest snapshot in local DataStore (never exported in backups), and clears it when turned off.
    - Never bypass Android permission checks or grant `enabled_notification_listeners` via `adb shell cmd notification allow_listener` or similar; users grant Notification Access in system Settings.
12. **Device Deployment**: Always check `adb devices -l`, pass `-s <serial>` explicitly, verify `ro.product.model`, and never run `adb uninstall` automatically on signature mismatch.
13. **No Proprietary Assets**: Never read, inspect, or copy code/assets from third-party APK dumps.
14. **Settings catalog**: every Settings row is a `Setting` entry in `ui/settings/SettingsCatalog.kt` (title, page, section, the `PrefsRepository` keys it writes, where it is available) and is drawn with the row components that take that entry, so add the entry before the row. Open Settings on a row with `settingsRoute(Setting.X)` (`settings?focus=<id>`), never with a new route. A sheet or dialog is a `SettingsSheet` case shown by `SettingsSheetsHost`, opened with `ui.open(...)`: no `show…` booleans. Every option has a row in Settings; a long-press on Home is a shortcut that opens the very same sheet with `modals.open(SettingsSheet.X)` (`HomeSettingsSheets`), never a copy, and `SettingsSheet.setting` names the row its "All settings" link leads to. Settings search reads the catalog, so a new row is found by its texts; add `keywordsRes` (comma-separated, in every language) only for words those texts do not contain. `SettingsCatalogTest` fails when a `BackupSetting.all` key has neither a row nor an entry in `Setting.backupKeysWithoutRow`.
15. **Wallpaper blur goes through the window only** (opt-in, `WallpaperBlurMode`: off / pages / everywhere, Android 12+):
    - SurfaceFlinger does the blur. `WallpaperBlurHost` sets `FLAG_BLUR_BEHIND` + `blurBehindRadius` on the launcher window together with `FLAG_DIM_BEHIND` at 1%: Android 17 drops a blur layer that is fully transparent, and `Window.setBackgroundBlurRadius` does nothing on a window that is not translucent. Measured on a Pixel 11 Pro at 120 Hz: scrolling is free (the compositor reuses the blurred wallpaper while it stands still) and the launcher's graphics memory does not change.
    - Never blur with `RenderEffect`, an offscreen layer or a library, and never read the wallpaper (`WallpaperManager` needs a storage permission and breaks live wallpapers). Only the wallpaper is blurred, never a rectangle behind one card.
    - The window is written only when the radius changes, and a scrub writes it once at most. With pages only, `wallpaperBlurWanted` turns the blur on with the first list a scrub shows (any entry but `RailEntry.Favorites`), so the list never sits on the sharp wallpaper, and then keeps its value until the finger lifts: moving between letters never writes the window (invariant 5). Measured on a Pixel 11 Pro at 120 Hz, release build, 12 scrubs each: the first 24 frames after the touch were no later with the blur starting there (10 late of 288, worst frame 17 ms median) than with the blur waiting for the release (15 and 13 of 288, 24 and 21 ms). Keep the write keyed on the radius, never on `uiMode`.
    - The window has one writer. A screen asks with `WallpaperBlurRequest(radiusPx)` and `WallpaperBlurHost`, at the root above the navigation, applies the largest request: Home and Settings hand over without one clearing the blur the other still wants. Never write the blur flags from a screen.
    - Anything that depends on the blur reads `LocalWallpaperBlur`, which is off while the option is off or the system has blur disabled (Battery Saver, reduced effects, unsupported GPU): the launcher then looks exactly as it does without the option. Full-screen page scrims go through `pageScrimAlpha`, and `NiagaraBottomSheet` blurs behind its own dialog window.
    - Settings in the dark theme sits on the blurred wallpaper too: its background is `textPageVeil`, the theme background made see-through, and over a light wallpaper only as see-through as its secondary text allows (4.5:1 over white). Home's wallpaper dim is not under Settings, so it takes the wallpaper's own lightness, not `LocalHomeDarkText`. The light theme keeps its solid fill.
16. **Controls over the wallpaper draw through `Modifier.homeControlSurface`** (`ui/theme/HomeControlSurface.kt`): Quick chips, Quick button, bottom bar, media and To-Do cards, Search field and button, Timeline cards, Hub cards, the drawer's Search button, the round buttons of a row in Edit favorites, the Add widget button of the empty Widgets page, the Timeline's Now marker.
    - It clips to the shape and draws the fill and the rim, so the plain and the glass style (opt-in `GLASS_CONTROLS`, every Android version) live in one place. Never repeat `clip + background + border` on a new control over the wallpaper: call it, and pass `HomeControlState.Lit` for "something new" or `Active` for a switched-on control.
    - Glass is two gradients inside the control's own bounds (a sheen and a rim lit from the top left). No `RenderEffect`, no offscreen layer, no blur per control: the frosted backdrop comes from the wallpaper blur of invariant 15.
    - Sheets and popups follow the same option in the dark theme (`ui/theme/GlassPanel.kt`, `glassPanels()`): all of them (`NiagaraBottomSheet`, `InWindowBottomSheet`, `InWindowPopup`, the `MindfulDelayOverlay` card) look the same: `Modifier.glassPanelEdge` (sheen and lit edge), an opaque fill that takes the wallpaper's color (`tintedContainer`: the dominant color from `rememberWallpaperLook()`, at one lightness and with its chroma held back, so text loses about 0.2 of contrast whatever the wallpaper) and a 32% scrim (`GLASS_PANEL_SCRIM_ALPHA`) instead of 50%, with what is behind left sharp. The fill is opaque because nothing behind a panel is blurred: folders, weather, system info and the Home menu are drawn inside the launcher's window, where only the wallpaper is blurred, and the Home text behind them would show through; a glass `NiagaraBottomSheet` skips `SheetBlurBehind` to match them. Never make a panel see-through, and never blur Home behind one, be it a sheet's own window or a folder moved to a window to get the blur: both were tried (the folder window cost about 17 ms more before it moved and 6-9 late frames in four opens against 0-1 on a Pixel 11 Pro) and Home blurred behind a panel did not look right at any radius. Light sheets stay plain, and plain sheets keep `SheetBlurBehind`.
    - A page of rows is not a panel: a full-page folder (`HomeUiMode.FolderPage`, `InWindowFullPage`) and Recently installed hide Home, have only the wallpaper behind them and put their rows on the scrim. In the glass style the whole page is the glass, with no card or slab inside it (one was tried in the folder and read as a popup inside a page): both take their scrim from `rowsPageScrim`, where `glassPageScrimAlpha` lowers it to the 32% of the glass panels (`GLASS_PANEL_SCRIM_ALPHA`) in both themes, so the wallpaper, blurred or not, comes through and the text is still easier to read than the Home labels on the bare wallpaper. Over a light wallpaper (`LocalHomeDarkText`) the page keeps the scrim of invariant 15, because white text needs it. Timeline, the Hub and Widgets keep their darker scrims: their dense text, cards and third-party widgets depend on them.
    - `HomeControlColors.asGlass(lightWallpaper)` sets each fill's alpha. Over a wallpaper that takes white text the fills go down to one fixed alpha: they are darker than any backdrop on which white text is hard to read, so text on a control is never less readable than the Home labels beside it. Over a light wallpaper (`LocalHomeDarkText`: Home labels turn dark, controls keep white content) the fill carries the contrast alone, so the alpha is worked out per color to keep white text at 4.5:1 over white, because Dynamic color tints the fills lighter. Never hard-code a lower alpha; `HomeControlSurfaceTest` checks both rules for the monochrome and the tinted palettes.
    - Glass is clear where the wallpaper behind is frosted, that is blurred or under the dark scrim of a page: there a fill only has to mark the control, so `HomeControlColors.asClearGlass` makes it a 5% white veil (10% for something new) with a fainter sheen, a quieter rim and a soft band inside it, and the wallpaper keeps its colors. The dark fills of `asGlass` read lighter than a dark wallpaper but dim a bright one, so they stay where they are needed: on Home when its wallpaper is sharp, and over a light wallpaper. `OpenLauncherTheme(frostedHome = blur mode is ALWAYS)` picks Home's palette; Search and the drawer's Search button (frosted whenever the blur is on) and Timeline, the Hub and Widgets (always, they have their scrim) provide theirs with `homeControlColorsOver(frosted)`. Each place provides a constant palette, so nothing is recomposed when a page opens. `HomeControlSurfaceTest` checks that white text on the veil keeps at least 80% of the contrast it has on the frosted wallpaper beside it (70% under the top of the sheen, 68% for something new).
    - A control on a page with a dark scrim of its own (the Hub, Timeline, Widgets) that has a light tint in the plain style takes its fill from `pageControlFill(tint)`: the tint in the plain style, the card fill of that page in the glass one. Hub cards (no rim in the plain style, `rim = Color.Transparent`), the Add widget button and the Now marker use it. Over a light wallpaper a tall card has text right under the top of the sheen of its dark fill, and `HomeControlSurfaceTest` checks white text there over a white wallpaper under the page scrim.
    - No glass inside glass. What sits inside a glass control keeps its flat tint (the To-Do card's add button, the media buttons, the Timeline's Today chip, Grant button, Week/Month segment and selected day, the Hub's Open settings button), and so does a chip whose fill shows a selection (the widget height presets).
    - StandBy has its own `OpenLauncherTheme` and stays plain.

---

## 5. Release Process

- **Pragmatic SemVer**: Batch commits freely on `main` and cut tags when a cohesive set of changes is ready for users:
  - `1.X.0` (**minor**): new user-facing features / cohesive feature batches.
  - `1.X.Y` (**patch**): bug fixes or packaging/metadata updates.
  - `2.0.0` (**major**): breaking changes or major overhauls.
- **Keep `[Unreleased]` updated**: Maintain `## [Unreleased]` at the top of `CHANGELOG.md` as changes land on `main`.
- **Pre-release testing (`-rc.N` / `-beta.N`)**: Any `v`-tag containing `-` (e.g. `just bump 1.6.0-rc.1`, commit, and tag `v1.6.0-rc.1`) publishes a GitHub **Pre-release** with signed APK/AAB artifacts while skipping F-Droid and falling back to `## [Unreleased]` notes. Leave `## [Unreleased]` intact for the `-rc`, then bump `versionCode` again for the final stable tag (`v1.6.0`) so testers upgrade in-place and F-Droid builds only the stable release.

Steps to cut a release:
1. Promote `## [Unreleased]` in `CHANGELOG.md` to `## [<versionName>] - YYYY-MM-DD` (leaving an empty `## [Unreleased]` header above), and add `fastlane/metadata/android/{en-US,it-IT}/changelogs/<code>.txt` (max 500 chars each).
2. For stable feature releases, update `fastlane/metadata/android/{en-US,it-IT}/{short_description,full_description}.txt` (max 80 / 4000 chars), refresh `fastlane/metadata/android/en-US/images/phoneScreenshots/` if needed, and update `README.md` features **before tagging**: official F-Droid reads Fastlane metadata and screenshots from the exact tagged commit, so edits committed after the tag do not appear until the next release.
3. Bump `versionCode` (+1) and `versionName` in `app/build.gradle.kts` (or `just bump <versionName>`).
4. Run `:app:testDebugUnitTest :app:bundleRelease` (or `:app:assembleRelease`) under JDK 25; release signing uses `key.properties` when present, or the local debug keystore otherwise.
5. Commit as `Bump version to <versionName> (versionCode <code>)`.
6. Push `main`, then create and push a lightweight `v`-prefixed tag: `git tag v<versionName> && git push origin v<versionName>`. Official F-Droid auto-updates from stable `vX.Y.Z` tags once GitHub Actions publishes the signed `OpenLauncher-v<versionName>.apk`.
