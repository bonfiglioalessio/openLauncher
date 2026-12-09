# Home Widget Carousel Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a Niagara-style unified Home Widget Carousel below `ClockBatteryHeader` hosting real Android `AppWidgetHost` widgets alongside OpenLauncher's Glance (`UP NEXT` / `TO-DO`) page, with uniform configurable height, in-app widget picker/manager, Work Profile safety, and emulator end-to-end verification.

**Architecture:** Profile-aware widget descriptors (`appWidgetId|packageName|userSerial`) and carousel height preset live in DataStore (`PrefsRepository`, zero Room migrations). A `@Singleton HomeWidgetHostManager` owns `OpenLauncherAppWidgetHost`, view caching, sizing, and pending bind/configure state, driven by `MainActivity`'s `onStart`/`onStop` and Activity Result bridges; `HomeWidgetCarousel` renders a `HorizontalPager` isolated from Home's outer drag and double-tap gestures via tracked `carouselBounds`.

**Tech Stack:** Kotlin 2.4.10, Jetpack Compose (BOM 2026.08.00, `HorizontalPager`), Android `AppWidgetHost` / `AppWidgetManager` (`minSdk 26`, `compileSdk 37`), Hilt, DataStore Preferences, JUnit 4 + Robolectric + MockK (JBR 25).

**Spec:** `docs/superpowers/specs/2026-12-09-home-widget-carousel-design.md`

## Global Constraints
- Build & unit tests MUST run under Android Studio JBR 25: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon <tasks>`.
- Zero new dangerous permissions; zero `material-icons-extended`; zero full-screen `CompositingStrategy.Offscreen` FBOs.
- Zero raw `Drawable`/`Bitmap` stored in `AppInfo`, `AppRepository`, or permanent state; picker previews rasterized bounded on `Dispatchers.IO`.
- Private Space widget providers are NEVER listed or persisted.
- Bilingual EN/IT strings in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-it/strings.xml`.
- Work on a dedicated feature branch `feat/home-widget-carousel` off `main` (`f3a8348`).

## Review Focus
1. **Paused/locked Work Profile during reconciliation:** `reconcileStoredWidgets` must preserve stored Work Profile widget IDs (hiding them from active pages without deleting) when the Work Profile is paused/locked.
2. **Cancelled Add vs. Cancelled Reconfigure:** Cancelling initial `ACTION_APPWIDGET_BIND` or initial `ACTION_APPWIDGET_CONFIGURE` must call `deleteAppWidgetId(id)` and not persist; cancelling `Reconfigure` must keep the existing widget untouched.
3. **Malformed, duplicate, or >8 entries in `HOME_WIDGETS_RAW`:** `parseStoredHomeWidgets` must ignore malformed tokens/non-positive IDs, deduplicate by `appWidgetId`, and cap at `MAX_HOME_WIDGETS = 8`.
4. **Private Space exclusion:** `filterWidgetProviders` must drop every provider whose `userSerialNumber` belongs to a Private Space profile.
5. **Cached `AppWidgetHostView` re-attachment:** `attachHostView` must remove the view from any prior `ViewGroup` parent before adding to Compose `AndroidView`, preventing `IllegalStateException`.

---

### Task 1: Widget Data Model, Pure Logic & DataStore Persistence

**Files:**
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/model/HomeWidget.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/repository/PrefsRepository.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/model/HomeWidgetModelTest.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/repository/PrefsRepositoryTest.kt`

**Interfaces:**
- Produces in `data/model/HomeWidget.kt`:
  - `const val MAX_HOME_WIDGETS = 8`
  - `enum class WidgetCarouselHeight(val id: String, val heightDp: Int)` (`COMPACT("compact", 112)`, `MEDIUM("medium", 152)`, `LARGE("large", 200)`) with `companion object { fun fromId(id: String?): WidgetCarouselHeight }`
  - `@Immutable data class StoredHomeWidget(val appWidgetId: Int, val packageName: String, val userSerialNumber: Long)`
  - `fun parseStoredHomeWidgets(raw: String?): List<StoredHomeWidget>`
  - `fun serializeStoredHomeWidgets(widgets: List<StoredHomeWidget>): String`
  - `data class WidgetReconcileResult(val keptStored: List<StoredHomeWidget>, val activeWidgets: List<StoredHomeWidget>, val prunedIds: List<Int>)`
  - `fun reconcileStoredWidgets(stored: List<StoredHomeWidget>, pausedProfileSerials: Set<Long>, privateProfileSerials: Set<Long>, isBound: (Int) -> Boolean): WidgetReconcileResult`
  - `sealed interface CarouselSlot { data object Glance : CarouselSlot; data class Widget(val appWidgetId: Int) : CarouselSlot }`
  - `fun buildCarouselSlots(hasGlanceContent: Boolean, activeWidgetIds: List<Int>): List<CarouselSlot>`
- Produces in `PrefsRepository.kt`:
  - `HomePrefs.homeWidgets: List<StoredHomeWidget> = emptyList()`
  - `HomePrefs.widgetCarouselHeight: String = WidgetCarouselHeight.MEDIUM.id`
  - `suspend fun setHomeWidgets(widgets: List<StoredHomeWidget>)`
  - `suspend fun addHomeWidget(widget: StoredHomeWidget)`
  - `suspend fun removeHomeWidget(appWidgetId: Int)`
  - `suspend fun setWidgetCarouselHeight(heightId: String)`

- [ ] **Step 1: Create feature branch `feat/home-widget-carousel` off `main`**
  Run: `git checkout main && git checkout -b feat/home-widget-carousel`

- [ ] **Step 2: Write failing tests in `HomeWidgetModelTest.kt` and `PrefsRepositoryTest.kt`**
  - In `HomeWidgetModelTest.kt`:
    - `parseStoredHomeWidgets` handles null/blank, valid pipe-delimited rows, strips malformed/negative IDs, deduplicates by `appWidgetId`, and caps at `MAX_HOME_WIDGETS` (8).
    - `serializeStoredHomeWidgets` round-trips cleanly.
    - `WidgetCarouselHeight.fromId` resolves `compact`/`medium`/`large` and defaults unknown/null to `MEDIUM`.
    - `reconcileStoredWidgets` preserves paused Work Profile entries in `keptStored` while omitting them from `activeWidgets` (never in `prunedIds`), prunes unbound Personal entries into `prunedIds`, and drops Private Space entries.
    - `buildCarouselSlots` returns empty list when `activeWidgetIds` is empty (zero-widget fast path), puts `Glance` first when `hasGlanceContent == true`, and omits `Glance` when `hasGlanceContent == false`.
  - In `PrefsRepositoryTest.kt`:
    - Assert defaults: `homeWidgets.isEmpty()`, `widgetCarouselHeight == WidgetCarouselHeight.MEDIUM.id`.
    - Test `addHomeWidget` (dedup + cap at 8), `removeHomeWidget`, `setHomeWidgets`, and `setWidgetCarouselHeight` (including unknown ID fallback to `MEDIUM`).

- [ ] **Step 3: Run tests to verify they fail**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeWidgetModelTest" --tests "*.PrefsRepositoryTest"`
  Expected: FAIL (missing symbols).

- [ ] **Step 4: Implement `HomeWidget.kt` and update `PrefsRepository.kt`**
  - Serialize `StoredHomeWidget` as `"$appWidgetId|$packageName|$userSerialNumber"` joined by `"\n"` (newline-delimited so package names and commas can't collide; parser splits on `'\n'` and `','`).
  - Add `HOME_WIDGETS_RAW` and `WIDGET_CAROUSEL_HEIGHT` keys and setters to `PrefsRepository`.

- [ ] **Step 5: Run tests to verify they pass, then commit**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeWidgetModelTest" --tests "*.PrefsRepositoryTest"`
  Expected: PASS (0 failures). Commit: `feat(widgets): add home widget carousel model and DataStore prefs`.

---

### Task 2: `HomeWidgetHostManager` & `OpenLauncherAppWidgetHostView`

**Files:**
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/widget/HomeWidgetHostManager.kt`
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/data/widget/HomeWidgetHostLogicTest.kt`

**Interfaces:**
- Consumes: `StoredHomeWidget`, `WidgetCarouselHeight`, `reconcileStoredWidgets`, `AppRepository` profile classification (`resolveProfileKind`).
- Produces in `data/widget/HomeWidgetHostManager.kt`:
  - `const val OPEN_LAUNCHER_WIDGET_HOST_ID = 0x4F4C_5748`
  - `const val REQUEST_CONFIGURE_WIDGET = 9002`
  - `@Immutable data class WidgetProviderItem(val provider: ComponentName, val profile: UserHandle, val userSerialNumber: Long, val isWorkProfile: Boolean, val appLabel: String, val widgetLabel: String, val minWidthDp: Int, val minHeightDp: Int, val spanX: Int, val spanY: Int, val description: String?, val providerInfo: AppWidgetProviderInfo)`
  - `sealed interface PendingWidgetOp { val appWidgetId: Int; data class AddBind(override val appWidgetId: Int, val info: AppWidgetProviderInfo, val userSerialNumber: Long) : PendingWidgetOp; data class AddConfigure(override val appWidgetId: Int, val info: AppWidgetProviderInfo, val userSerialNumber: Long) : PendingWidgetOp; data class Reconfigure(override val appWidgetId: Int) : PendingWidgetOp }`
  - Pure testable helpers:
    - `internal fun needsInitialConfiguration(hasConfigureComponent: Boolean, widgetFeatures: Int, sdkInt: Int): Boolean`
    - `internal fun isWidgetReconfigurable(hasConfigureComponent: Boolean, widgetFeatures: Int, sdkInt: Int): Boolean`
    - `internal fun estimateWidgetCellSpan(minSizeDp: Int): Int`
    - `internal fun shouldDisallowParentIntercept(dx: Float, dy: Float, touchSlop: Float, hasScrollableChild: Boolean): Boolean`
    - `internal fun filterWidgetProviders(providers: List<WidgetProviderItem>, query: String, privateProfileSerials: Set<Long>): List<WidgetProviderItem>`
  - `@Singleton class HomeWidgetHostManager @Inject constructor(@ApplicationContext context: Context)`:
    - `val pendingOp: PendingWidgetOp?`
    - `fun startListening()`, `fun stopListening()`
    - `fun allocateAppWidgetId(): Int`, `fun deleteAppWidgetId(appWidgetId: Int)`
    - `fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo?`
    - `fun bindAppWidgetIdIfAllowed(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean`
    - `fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent`
    - `fun startConfigureActivity(activity: Activity, appWidgetId: Int): Boolean` (calls `host.startAppWidgetConfigureActivityForResult(activity, appWidgetId, 0, REQUEST_CONFIGURE_WIDGET, null)`)
    - `fun setPendingOp(op: PendingWidgetOp?)`, `fun consumePendingOp(): PendingWidgetOp?`
    - `fun getOrCreateHostView(appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView` (cached + detaches from prior `ViewGroup` parent)
    - `fun updateHostViewSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int)` (API 31+ `SizeF` / API 26–30 min/max)
    - `fun deleteOrphanedHostIds(validStoredIds: Set<Int>)` (skips `pendingOp?.appWidgetId`)
    - `suspend fun loadInstalledProviders(privateProfileSerials: Set<Long>, pausedProfileSerials: Set<Long>): List<WidgetProviderItem>` (`Dispatchers.IO`)
    - `suspend fun loadPreviewBitmap(info: AppWidgetProviderInfo, maxWidthPx: Int, maxHeightPx: Int): ImageBitmap?` (`Dispatchers.IO`)

- [ ] **Step 1: Write failing unit tests in `HomeWidgetHostLogicTest.kt`**
  - Test `needsInitialConfiguration` (null configure -> false; API 28+ with `CONFIGURATION_OPTIONAL` -> false; API 28+ without flag -> true; API 26–27 with configure -> true).
  - Test `isWidgetReconfigurable` (API 28+ requires `WIDGET_FEATURE_RECONFIGURABLE`; API 26–27 true when configure != null).
  - Test `estimateWidgetCellSpan` (e.g. `40 -> 1`, `110 -> 2`, `180 -> 3`, `250 -> 4`, clamped `1..4`).
  - Test `shouldDisallowParentIntercept` (vertical drag > slop with scrollable child -> true; horizontal drag > slop -> false; vertical drag without scrollable child -> false).
  - Test `filterWidgetProviders` (excludes `privateProfileSerials`, matches normalized app label or widget label).
  - Test `OpenLauncherAppWidgetHostView` parent detach safety (re-attaching to a second `FrameLayout` via helper does not throw `IllegalStateException`).

- [ ] **Step 2: Run test to verify it fails**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeWidgetHostLogicTest"`
  Expected: FAIL.

- [ ] **Step 3: Implement `HomeWidgetHostManager.kt` and `OpenLauncherAppWidgetHostView`**
  - Ensure `startListening`/`stopListening` wrap calls in `runCatching` and guard with `@Volatile isListening`.
  - Use `View.canScrollVertically(1) || View.canScrollVertically(-1)` recursively on children to detect vertically scrollable descendants inside `OpenLauncherAppWidgetHostView`.

- [ ] **Step 4: Run tests to verify they pass, then commit**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeWidgetHostLogicTest"`
  Expected: PASS. Commit: `feat(widgets): add HomeWidgetHostManager and touch-aware AppWidgetHostView`.

---

### Task 3: `MainActivity` Widget Bridge & `HomeViewModel` Widget State

**Files:**
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/MainActivity.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModel.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/data/repository/AppRepository.kt` (expose `pausedProfileSerials()` and `privateProfileSerials()` read-only helpers)
- Test: `app/src/test/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeViewModelWidgetTest.kt`

**Interfaces:**
- Produces in `MainActivity.kt`:
  - `interface WidgetActionController { fun addWidget(item: WidgetProviderItem); fun reconfigureWidget(appWidgetId: Int) }`
  - `val LocalWidgetActionController = staticCompositionLocalOf<WidgetActionController?> { null }`
  - Provided via `CompositionLocalProvider` at `MainActivity` root so both `"home"` and `"settings"` routes can initiate bind/configure/reconfigure identically.
  - `MainActivity.onStart()` -> `widgetHostManager.startListening()`; `MainActivity.onStop()` -> `widgetHostManager.stopListening()`.
  - Handles `ActivityResultContracts.StartActivityForResult()` for `ACTION_APPWIDGET_BIND` and `onActivityResult(REQUEST_CONFIGURE_WIDGET, ...)` for `startAppWidgetConfigureActivityForResult`, cleanly deleting `appWidgetId` on initial Add cancel/failure and preserving `appWidgetId` on Reconfigure cancel.
- Produces in `HomeViewModel.kt`:
  - `@Immutable data class ResolvedHomeWidget(val stored: StoredHomeWidget, val info: AppWidgetProviderInfo, val isReconfigurable: Boolean)`
  - `val resolvedHomeWidgets: StateFlow<List<ResolvedHomeWidget>>`
  - `fun reconcileHomeWidgets()`
  - `fun reorderHomeWidgets(reordered: List<StoredHomeWidget>)`
  - `fun removeHomeWidget(appWidgetId: Int)`
  - `fun setWidgetCarouselHeight(heightId: String)`
  - `suspend fun loadWidgetProviders(): List<WidgetProviderItem>`

- [ ] **Step 1: Write failing unit tests in `HomeViewModelWidgetTest.kt`**
  - Verify `reconcileHomeWidgets()` preserves paused Work Profile widgets in `PrefsRepository` while excluding them from `resolvedHomeWidgets`.
  - Verify `reconcileHomeWidgets()` prunes unbound Personal widgets from `PrefsRepository` and calls `deleteAppWidgetId(id)`.
  - Verify `reconcileHomeWidgets()` skips orphan deletion when `pendingOp != null`.
  - Verify `removeHomeWidget(id)` calls `deleteAppWidgetId(id)` and removes from `PrefsRepository`.

- [ ] **Step 2: Run test to verify it fails**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeViewModelWidgetTest"`
  Expected: FAIL.

- [ ] **Step 3: Implement `AppRepository` helpers, `MainActivity` bridge, and `HomeViewModel` widget methods**
  - Keep existing `HomeViewModel` constructors/tests compiling cleanly (provide default/mockable `HomeWidgetHostManager` in test constructor).

- [ ] **Step 4: Run tests to verify they pass, then commit**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest --tests "*.HomeViewModelWidgetTest"`
  Expected: PASS. Commit: `feat(widgets): wire MainActivity bind/configure bridge and HomeViewModel state`.

---

### Task 4: `HomeGlanceSection` Carousel Mode & `HomeWidgetCarousel` Component

**Files:**
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/HomeGlanceSection.kt`
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/components/HomeWidgetCarousel.kt`

**Interfaces:**
- Consumes: `WidgetCarouselHeight`, `ResolvedHomeWidget`, `buildCarouselSlots`, `HomeWidgetHostManager.getOrCreateHostView`, `HomeWidgetHostManager.updateHostViewSize`.
- Produces in `HomeGlanceSection.kt`:
  - Add `inCarousel: Boolean = false` parameter to `HomeGlanceSection` and `TodoGlanceCard`; when `true`, omit `.heightIn(max = 152.dp).verticalScroll(scrollState)` inside `TodoGlanceCard`.
- Produces in `HomeWidgetCarousel.kt`:
  - `@Composable fun HomeWidgetCarousel(hasGlanceContent: Boolean, glanceContent: @Composable () -> Unit, widgets: List<ResolvedHomeWidget>, hostManager: HomeWidgetHostManager, carouselHeight: WidgetCarouselHeight, onOpenWidgetManager: () -> Unit, onBoundsChanged: (Rect) -> Unit, modifier: Modifier = Modifier)`

- [ ] **Step 1: Update `HomeGlanceSection.kt`**
  - Add `inCarousel: Boolean = false` (default `false` preserves zero-widget Home identically).

- [ ] **Step 2: Implement `HomeWidgetCarousel.kt`**
  - Use `HorizontalPager(state = pagerState, pageSpacing = 12.dp, beyondViewportPageCount = 1)` sized to `carouselHeight.heightDp.dp`.
  - Report root bounds via `Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }` and reset via `DisposableEffect { onDispose { onBoundsChanged(Rect.Zero) } }`.
  - Glance slot: `Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).verticalScroll(rememberScrollState())) { glanceContent() }`.
  - Android widget slot: transparent clip-only `Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).onSizeChanged { ... })` hosting `AndroidView` with `hostManager.getOrCreateHostView(widget.stored.appWidgetId, widget.info)` and calling `hostManager.updateHostViewSize(...)` on layout size changes.
  - Dots footer when `slots.size > 1`: monochrome `6.dp`/`5.dp` circles + `combinedClickable(onClick = {}, onLongClick = onOpenWidgetManager)` (plus TalkBack contentDescription).

- [ ] **Step 3: Verify compilation**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:compileDebugKotlin`
  Expected: PASS. Commit: `feat(widgets): add HomeWidgetCarousel and Glance single-scroll mode`.

---

### Task 5: `EditWidgetsSheet`, `HomeScreen`, `SettingsScreen`, Strings & Changelog

**Files:**
- Create: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/EditWidgetsSheet.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/home/HomeScreen.kt`
- Modify: `app/src/main/java/io/github/bonfiglioalessio/openlauncher/ui/settings/SettingsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-it/strings.xml`
- Modify: `CHANGELOG.md`

**Interfaces:**
- Consumes: `LocalWidgetActionController`, `HomeWidgetHostManager`, `DragDropListState`, `NiagaraBottomSheet`, `HomeWidgetCarousel`, `HomeViewModel` widget methods.
- Produces in `EditWidgetsSheet.kt`:
  - `@Composable fun EditWidgetsSheet(activeWidgets: List<StoredHomeWidget>, carouselHeight: WidgetCarouselHeight, hostManager: HomeWidgetHostManager, providers: List<WidgetProviderItem>, isLoadingProviders: Boolean, onHeightChange: (WidgetCarouselHeight) -> Unit, onReorder: (List<StoredHomeWidget>) -> Unit, onReconfigure: (Int) -> Unit, onRemove: (Int) -> Unit, onAddWidget: (WidgetProviderItem) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)`

- [ ] **Step 1: Add bilingual EN/IT strings (`strings.xml` and `values-it/strings.xml`)**
  - Add strings for: `settings_widget_carousel`, `settings_widget_carousel_empty`, `settings_widget_carousel_summary` (plurals), `edit_widgets_title`, `edit_widgets_height`, `widget_height_compact`, `widget_height_medium`, `widget_height_large`, `edit_widgets_active`, `edit_widgets_empty`, `edit_widgets_add`, `edit_widgets_search_hint`, `edit_widgets_max_reached`, `edit_widgets_reconfigure_cd`, `edit_widgets_carousel_dots_cd`, `toast_widget_add_failed`.

- [ ] **Step 2: Implement `EditWidgetsSheet.kt`**
  - Height preset pills (`Compact` / `Medium` / `Large`), active widgets list with `DragDropListState` + `ic_drag_handle` + optional `ic_settings` (Reconfigure) + `ic_close` (Remove), and searchable app-grouped widget picker loading bounded previews asynchronously on `Dispatchers.IO`.

- [ ] **Step 3: Wire `HomeScreen.kt` and `SettingsScreen.kt`**
  - In `HomeScreen.kt`:
    - Track `carouselBounds: Rect` and guard outer `detectDragGestures` (`startedInCarousel = carouselBounds.contains(startOffset)`) and `detectTapGestures(onDoubleTap = { if (!carouselBounds.contains(it)) ... })`.
    - Adjust `topSpacerFraction` when `resolvedHomeWidgets.isNotEmpty()` (`COMPACT -> 0.19f`, `MEDIUM -> 0.16f`, `LARGE -> 0.12f`).
    - Render `HomeGlanceSection` directly when `resolvedHomeWidgets.isEmpty()`, or `HomeWidgetCarousel` when non-empty.
    - Host `EditWidgetsSheet` in `NiagaraBottomSheet(sheetGesturesEnabled = false)` when `showEditWidgets` is true, and trigger `viewModel.reconcileHomeWidgets()` on `ON_RESUME`.
  - In `SettingsScreen.kt`:
    - Pass `widgetHostManager: HomeWidgetHostManager` (injected in `MainActivity`), add **Widget carousel** `SettingsAction` right below **Show NOW & To-Do widgets**, and host `EditWidgetsSheet` in `NiagaraBottomSheet(sheetGesturesEnabled = false)`.
  - Update `CHANGELOG.md` under `## [Unreleased] → ### Added`.

- [ ] **Step 4: Run full unit test suite and debug build**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug`
  Expected: BUILD SUCCESSFUL, 0 test failures. Commit: `feat(widgets): add EditWidgetsSheet, HomeScreen carousel, and Settings integration`.

---

### Task 6: Release Build Verification & Android Emulator End-to-End Test

**Files:**
- Verify only (fix any issues discovered during emulator testing before committing).

- [ ] **Step 1: Verify unsigned and debug-signed release APKs under JBR 25**
  Run: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleRelease`
  Expected: BUILD SUCCESSFUL, `app-release-unsigned.apk` generated cleanly with 0 warnings/errors.

- [ ] **Step 2: Boot `Medium_Phone_API_37.0` AVD and install debug APK**
  - Start emulator in background (`"$HOME/Library/Android/sdk/emulator/emulator" -avd Medium_Phone_API_37.0 -no-snapshot-load` if not already booted), wait for `adb -s <emu-serial> shell getprop sys.boot_completed` == `1`, verify `ro.product.model` (explicit `-s <emu-serial>` per `AGENTS.md` rule 11, never touching any other attached device!).
  - Install: `adb -s <emu-serial> install -r app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 3: Run end-to-end widget carousel checks on emulator**
  - Launch OpenLauncher (`adb -s <emu-serial> shell am start -n io.github.bonfiglioalessio.openlauncher/.MainActivity`).
  - Navigate to `Settings → Widgets & Quick Bar → Widget carousel`.
  - Add 2 real Android widgets (e.g., Clock / Calendar / Search), confirm bind consent dialog works, verify both appear in the Home carousel with page dots.
  - Swipe horizontally between pages (verify smooth pager transition without triggering Home swipe actions); tap inside widget (verify no crash or unwanted lock); test height presets (`Compact` / `Medium` / `Large`); test removing a widget.
  - Capture screenshots via `adb -s <emu-serial> exec-out screencap -p` into `<artifactDir>/scratch/` and inspect visually with `read_file`, plus check `adb -s <emu-serial> logcat -d` for zero fatal exceptions / `AppWidgetHost` errors.
  - Shut down emulator cleanly (`adb -s <emu-serial> emu kill`) when done.
