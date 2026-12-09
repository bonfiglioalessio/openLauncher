# Design: Niagara-Style Home Widget Carousel

**Date:** 2026-12-09  
**Status:** Proposed (awaiting approval)  
**Target branch (implementation):** dedicated feature branch off `main`

---

## 1. Intent & Why

Users want to pin real third-party Android home screen widgets (weather, calendar, notes, fitness, etc.) inside OpenLauncher without sacrificing its minimalist, single-column Niagara-style layout. A compact, horizontally swipeable **Widget Carousel** directly below `ClockBatteryHeader` (above pinned favorites) provides glanceable third-party widgets while keeping Home clean, one-handed, and distraction-free.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- **Unified Carousel Slot**: Sits directly under `ClockBatteryHeader` and above favorites. When `homePrefs.showHomeWidgets` is enabled and `HomeGlanceSection` has content (`UP NEXT` and/or `TO-DO`), Glance is Page 0 and user-added Android widgets follow in user-defined order.
- **Zero-Widget Fast Path**: When no Android widgets are pinned, Home renders `HomeGlanceSection` directly exactly as today (no pager wrapper, no page dots, no fixed height constraint).
- **Uniform Configurable Height**: User picks one carousel height preset (`COMPACT` = `112.dp`, `MEDIUM` = `152.dp` default, `LARGE` = `200.dp`) so the favorites list below never jumps vertically while swiping between pages.
- **Native Android `AppWidgetHost` Support**: Full bind + configure + reconfigure + delete lifecycle with zero extra dangerous permissions (Android prompts interactively for per-widget bind consent).
- **In-App Widget Manager & Picker (`EditWidgetsSheet`)**: Built inside `NiagaraBottomSheet` (consistent with `EditFavoritesSheet` and `EditQuickChipsSheet`), offering height presets, drag-to-reorder (`DragDropList`), reconfigure action (for reconfigurable widgets), remove, and a searchable app-grouped widget picker.
- **Work Profile & Private Space Isolation**: Supports Personal and unlocked Work Profile widgets; pauses/hides Work Profile widgets while the Work Profile is paused/locked without deleting their IDs; excludes Private Space providers completely (never persisted).
- **Clean Gesture Coexistence**: Horizontal swipes inside the carousel switch pages; vertical swipes inside scrollable widgets scroll the widget; double-tap inside a widget never locks the screen; gestures outside the carousel keep triggering Home's Search, Notification Drawer, `swipeLeftAction`, `swipeRightAction`, and `doubleTapToLock`.

### Non-Goals
- Freeform 2D widget grid or arbitrary home placement.
- Per-widget individual height resizing (uniform carousel height chosen explicitly).
- Replacing `ClockBatteryHeader` with a third-party widget.
- Cross-device backup/restore of Android `appWidgetId` bindings (OS IDs are install-local; stale IDs are pruned cleanly).

### Anti-Goals
- Never use the deprecated system `ACTION_APPWIDGET_PICK` dialog (broken/inconsistent across OEMs).
- Never leak `Activity` contexts or `AppWidgetHostView`s, and never retain raw `Drawable`/`Bitmap` objects in `AppInfo`, `AppRepository`, or long-lived state (`AGENTS.md` rule 1).
- Never add full-screen offscreen FBOs (`CompositingStrategy.Offscreen`) or trigger WindowManager IPC during carousel swipes.
- Never permanently delete Work Profile widgets when the Work Profile is paused or temporarily locked after reboot.

---

## 3. Approaches Considered

### Approach A — DataStore (`PrefsRepository`) + `HomeWidgetHostManager` + `EditWidgetsSheet` *(Selected)*
- **Storage**: Ordered list of profile-aware widget descriptors (`appWidgetId|packageName|userSerial`) and `widgetCarouselHeight` stored in DataStore (`PrefsRepository`), matching the existing `QuickChips` pattern with **zero Room migrations**.
- **Trade-offs**: Lightweight, zero DB migration boilerplate, fits a 1–8 item carousel cleanly; does not store rich per-widget styling options (which aren't needed with uniform height and transparent clip-only framing).

### Approach B — Room v8 (`home_widgets` table) + `MIGRATION_7_8` *(Rejected)*
- **Storage**: Dedicated Room entity, DAO, migration `7 -> 8`, and Robolectric migration test for per-widget metadata (custom height, frame style, etc.).
- **Why rejected**: Unnecessary schema migration and boilerplate for a small ordered list with uniform carousel height.

---

## 4. Architecture & Detailed Design

### 4.1 Data Model (`data/model/HomeWidget.kt`)
- `enum class WidgetCarouselHeight(val id: String, val heightDp: Int)`:
  - `COMPACT("compact", 112)`
  - `MEDIUM("medium", 152)` *(default)*
  - `LARGE("large", 200)`
  - `companion object { fun fromId(id: String?): WidgetCarouselHeight }`
- `@Immutable data class StoredHomeWidget(val appWidgetId: Int, val packageName: String, val userSerialNumber: Long)`
  - Pure serialization helpers: `parseStoredHomeWidgets(raw: String?): List<StoredHomeWidget>` and `serializeStoredHomeWidgets(widgets: List<StoredHomeWidget>): String` (pipe-delimited entries separated by newlines or commas with strict validation, deduplicated by `appWidgetId`, capped at `MAX_HOME_WIDGETS = 8`).
  - Storing `packageName` and `userSerialNumber` alongside `appWidgetId` lets reconciliation distinguish an uninstalled app from a temporarily paused/locked Work Profile *(builder-check call)*.
- `@Immutable data class WidgetProviderItem(...)` (ephemeral picker model, never persisted):
  - `provider: ComponentName`, `profile: UserHandle`, `userSerialNumber: Long`, `isWorkProfile: Boolean`, `appLabel: String`, `widgetLabel: String`, `minWidthDp: Int`, `minHeightDp: Int`, `description: String?`, `isReconfigurable: Boolean`, `providerInfo: AppWidgetProviderInfo`.

### 4.2 Preferences (`data/repository/PrefsRepository.kt`)
- Keys:
  - `HOME_WIDGETS_RAW = stringPreferencesKey("home_widgets_raw")`
  - `WIDGET_CAROUSEL_HEIGHT = stringPreferencesKey("widget_carousel_height")`
- `HomePrefs` additions:
  - `val homeWidgets: List<StoredHomeWidget> = emptyList()`
  - `val widgetCarouselHeight: String = WidgetCarouselHeight.MEDIUM.id`
- Setters:
  - `setHomeWidgets(widgets: List<StoredHomeWidget>)`
  - `addHomeWidget(widget: StoredHomeWidget)` (dedupes by `appWidgetId`, enforces `MAX_HOME_WIDGETS = 8`)
  - `removeHomeWidget(appWidgetId: Int)`
  - `setWidgetCarouselHeight(heightId: String)`
- **Semantics of existing `showHomeWidgets` *(builder-check call)***:
  - Remains strictly **"Show NOW & To-Do widgets"** (controls only Glance). Turning it off hides `UP NEXT` / `TO-DO` while pinned Android widgets remain visible in the carousel.

### 4.3 `HomeWidgetHostManager` (`data/widget/HomeWidgetHostManager.kt`)
- `@Singleton` injected with `@ApplicationContext context: Context`.
- Stable `HOST_ID = 0x4F4C_5748`.
- **Lifecycle owned by `MainActivity` (`onStart()` / `onStop()`) *(builder-check call)***:
  - Driven from `MainActivity` rather than `HomeScreen`'s `NavBackStackEntry` so navigating to `SettingsScreen` or launching bind/configure dialogs never prematurely stops listening or triggers orphan cleanup mid-flow.
  - `startListening()` / `stopListening()` guarded by an `isListening` flag and `runCatching` (protects against OEM `DeadObjectException` / `TransactionTooLargeException`).
- **Custom `OpenLauncherAppWidgetHostView`**:
  - Subclass of `AppWidgetHostView` returned by `OpenLauncherAppWidgetHost.onCreateView(...)`.
  - Tracks `(downX, downY)` on `ACTION_DOWN` and checks whether any descendant view can scroll vertically (`canScrollVertically(1) || canScrollVertically(-1)`).
  - On `ACTION_MOVE`, when vertical drag dominates (`abs(dy) > touchSlop && abs(dy) > abs(dx)`) and a scrollable child exists, calls `parent?.requestDisallowInterceptTouchEvent(true)` so `HorizontalPager` does not steal vertical list scrolling. When horizontal drag dominates, leaves interception enabled so `HorizontalPager` swipes smoothly.
- **View cache & sizing**:
  - Caches created `AppWidgetHostView` instances by `appWidgetId`; before attaching inside Compose `AndroidView`, detaches from any previous parent `(view.parent as? ViewGroup)?.removeView(view)`.
  - Calls `updateWidgetSize(view, widthDp, heightDp)` on size change (API 31+: `updateAppWidgetSize(Bundle.EMPTY, listOf(SizeF(w, h)))`; API 26–30: `updateAppWidgetSize(null, w, h, w, h)`).
  - Evicts and removes from cache on `deleteAppWidgetId(id)`.
- **Bind, Configure & Reconfigure Orchestration *(builder-check call)***:
  - `@Singleton HomeWidgetHostManager` tracks `pendingOperation: PendingWidgetOp?` (`AddBind(id, info, userSerial)`, `AddConfigure(id, info, userSerial)`, `Reconfigure(id)`), surviving sheet dismissal or configuration changes.
  - `MainActivity` exposes two clean bridges:
    1. `ActivityResultLauncher<Intent>` (`StartActivityForResult`) for `AppWidgetManager.ACTION_APPWIDGET_BIND`.
    2. `startAppWidgetConfigureActivityForResult(activity, appWidgetId, 0, REQUEST_CONFIGURE_WIDGET, null)` bridged through `MainActivity.onActivityResult` (required by Android so **non-exported** third-party configure activities launch without `SecurityException`).
  - **Add flow**:
    1. Allocate `id = allocateAppWidgetId()`.
    2. Try `bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)`. If `false`, launch `ACTION_APPWIDGET_BIND` with `EXTRA_APPWIDGET_ID`, `EXTRA_APPWIDGET_PROVIDER`, `EXTRA_APPWIDGET_PROVIDER_PROFILE`. On cancel/failure -> `deleteAppWidgetId(id)`.
    3. Once bound, if `needsInitialConfiguration(info)` (`info.configure != null` and on API 28+ `(widgetFeatures and WIDGET_FEATURE_CONFIGURATION_OPTIONAL) == 0`), launch `startAppWidgetConfigureActivityForResult`. On cancel/failure -> `deleteAppWidgetId(id)`.
    4. On success -> `prefsRepository.addHomeWidget(StoredHomeWidget(id, info.provider.packageName, userSerial))`.
  - **Reconfigure flow** (for already-bound widgets where `info.configure != null` and on API 28+ `WIDGET_FEATURE_RECONFIGURABLE` is set):
    - Launches `startAppWidgetConfigureActivityForResult` in `Reconfigure(id)` mode; cancelling leaves the widget untouched and **never** deletes `id`.
- **Profile-aware Reconciliation & Orphan Cleanup *(builder-check call)***:
  - Runs only when `pendingOperation == null`.
  - For each stored widget:
    - If its `userSerialNumber` belongs to a **paused/locked Work Profile**, keep the stored entry intact and simply omit it from the active resolved list until unlocked.
    - If its `userSerialNumber` belongs to an active unlocked profile and `appWidgetManager.getAppWidgetInfo(id) == null`, prune it from DataStore and call `deleteAppWidgetId(id)`.
    - Delete any `host.appWidgetIds` not in stored IDs (and not `pendingOperation.appWidgetId`) to avoid leaking host slots.
- **Provider Discovery & Previews**:
  - `loadInstalledProviders(privateProfileSerials: Set<Long>)` runs on `Dispatchers.IO`, iterating `LauncherApps.getProfiles()` (skipping Private Space profiles and paused/locked profiles), querying `appWidgetManager.getInstalledProvidersForProfile(profile)`, and sorting by `appLabel` then `widgetLabel`.
  - `loadPreviewBitmap(info, maxWidthPx, maxHeightPx)` runs on `Dispatchers.IO`, loading `info.loadPreviewImage(context, densityDpi) ?: info.loadIcon(context, densityDpi)` downsampled into a bounded `ImageBitmap` (cached briefly only while the picker sheet is open).

### 4.4 Home Carousel & Gesture Coexistence (`ui/components/HomeWidgetCarousel.kt` & `HomeScreen.kt`)
- **Zero-widget fast path**: If `resolvedWidgets.isEmpty()`, `HomeScreen` renders `HomeGlanceSection(...)` identically to today.
- **Carousel mode (`resolvedWidgets.isNotEmpty()`)**:
  - Builds `pages: List<CarouselPage>` (`CarouselPage.Glance` first if `hasGlanceContent`, followed by each active `CarouselPage.AndroidWidget`).
  - Renders `HorizontalPager(state = pagerState, pageSpacing = 12.dp, beyondViewportPageCount = 1)` at fixed height `WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight).heightDp.dp`.
  - **Glance page *(builder-check call)***: `HomeGlanceSection` accepts `inCarousel: Boolean = false`. When `true`, `TodoGlanceCard` disables its internal `heightIn(max = 152.dp).verticalScroll(...)` so the entire Glance page scrolls cleanly inside one single outer `verticalScroll` clipped to `RoundedCornerShape(18.dp)` (zero nested scroll-trapping, zero double-boxing).
  - **Android widget page *(builder-check call)***: Transparent, **clip-only** `Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)))` hosting `AndroidView` with the cached `OpenLauncherAppWidgetHostView` (no forced dark scrim/border so Material You and minimalist widgets sit naturally on the wallpaper).
  - **Footer strip**: When `pages.size > 1`, displays subtle centered monochrome page dots (`6.dp` white active, `5.dp` `White.copy(alpha = 0.30f)` inactive); long-pressing the dots strip opens `EditWidgetsSheet`.
  - **Gesture isolation in `HomeScreen.kt` *(builder-check call)***:
    - Track `carouselBounds: Rect` via `Modifier.onGloballyPositioned { carouselBounds = it.boundsInRoot() }` (reset to `Rect.Zero` when carousel is absent).
    - In `HomeScreen`'s outer `Box`:
      - `detectTapGestures(onDoubleTap = { offset -> if (!carouselBounds.contains(offset)) ... })` so rapid taps inside an interactive widget **never** lock the screen.
      - `detectDragGestures(onDragStart = { startOffset -> startedInCarousel = carouselBounds.contains(startOffset) }, onDrag = { change, dragAmount -> if (startedInCarousel || change.isConsumed) return@detectDragGestures; ... })` so vertical widget scrolls and horizontal pager swipes are **never** stolen by Home's outer `Main`-pass gesture detector.
      - Gestures outside the carousel bounds keep working identically (Search, Notification Drawer, horizontal swipe actions, double-tap to lock).
  - **`topSpacerFraction`**: When carousel is visible, use `COMPACT -> 0.19f`, `MEDIUM -> 0.16f`, `LARGE -> 0.12f` so pinned favorites keep comfortable vertical space.

### 4.5 Management Sheet & Settings Entry (`ui/home/EditWidgetsSheet.kt` & `SettingsScreen.kt`)
- **`Settings → Widgets & Quick Bar`**:
  - Add `SettingsAction` **Widget carousel** / **Carosello widget** right below **Show NOW & To-Do widgets**, showing count + height summary (e.g., `2 widgets · Medium` or `None · Tap to add Android widgets`).
- **`EditWidgetsSheet`** (inside `NiagaraBottomSheet(sheetGesturesEnabled = false)`):
  - **Height preset pills**: `Compact` / `Medium` / `Large` (`Compatto` / `Medio` / `Ampio`).
  - **Active widgets list**: Reorderable via `DragDropListState`, showing app icon, widget label, app name, optional **Reconfigure** icon button (for reconfigurable widgets), and **Remove** (`×`) button.
  - **Add widget picker**: Searchable (`Filter widgets…`) list grouped by app (Work Profile apps badged, Private Space excluded), showing compact async preview + widget title + grid size (`W×H`). Shows cap message if `MAX_HOME_WIDGETS` (8) is reached.

---

## 5. Verification Plan

1. **Unit & Robolectric Tests (JBR 25, `:app:testDebugUnitTest`)**:
   - `HomeWidgetModelTest`: serialization/deserialization edge cases, `MAX_HOME_WIDGETS` cap, `WidgetCarouselHeight.fromId`, carousel page list assembly.
   - `PrefsRepositoryTest`: default values and persistence of `homeWidgets` and `widgetCarouselHeight`.
   - `HomeWidgetReconcileTest`: pruning uninstalled widgets while preserving paused/locked Work Profile widgets, and excluding Private Space profiles.
2. **Release & Debug Builds (JBR 25)**:
   - `:app:assembleDebug` and `:app:assembleRelease`.
3. **Android Emulator End-to-End Verification**:
   - Boot available AVD, install debug APK, set OpenLauncher as Home (or launch directly).
   - Add multiple system widgets (e.g., Clock / Calendar / Search / Settings widgets), verify bind consent dialog, verify horizontal carousel swipe with dots, verify vertical scroll & taps inside widgets do not trigger Home swipe or double-tap lock, verify height presets (`Compact` / `Medium` / `Large`), drag-reorder, and widget removal cleanly update Home without leaks or crashes.
