# Changelog

All notable changes to **OpenLauncher** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

### Added

- **Floating folder sheet**: A new **Folder open style** option, **Floating sheet**, under `Settings -> Appearance -> Folders`. The folder slides up from the bottom as the bottom sheet does, but stays detached from the screen edges, with rounded corners all around. On tablets the bottom sheet already floats, so the two look the same there. Included in backups.
- **Separate icon sizes for Home and the drawer**: Two sliders, **Home icons** and **Drawer icons**, under `Settings -> Appearance -> Style`, from 24 to 48 dp (32 dp by default, as before). The drawer size also applies to Search and Recently installed, and a folder follows the place it was opened from. Included in backups (#125).
- **Wallpaper blur (Android 12+)**: Optional frosted wallpaper under `Settings -> Appearance -> Screen -> Blur wallpaper`, off by default, with three choices (**Off**, **App list, Search and other pages**, **Everywhere, Home included**) and a **Blur strength** slider (Light, Medium, Strong). The system compositor blurs the wallpaper behind the launcher window, so text, icons and cards stay sharp, scrolling costs nothing extra, the APK and the launcher's graphics memory do not grow, no permission is added, and live wallpapers keep working. Bottom sheets blur everything behind them (with Glass controls they leave it sharp instead), and the Notification Hub, Widgets and Timeline pages use a lighter scrim over the blurred wallpaper. With only the pages blurred, the blur comes in with the first letter of a scrub on the letter bar, not when the finger lifts. Settings in the dark theme shows the blurred wallpaper too, under a veil dark enough for its text; the light theme keeps its solid background. The blur pauses by itself in Battery Saver or when the device turns window blur off, and both settings are included in backups (#42).
- **Glass controls**: Optional glass style for the controls drawn over the wallpaper, under `Settings -> Appearance -> Glass controls`, off by default and available on every Android version. Quick chips, the Quick button, the bottom bar, the media and To-Do cards, the Search field and the Timeline and Notification Hub cards let more of the wallpaper through, with a soft sheen and an edge lit from the top left. Where the wallpaper behind them is blurred, or dimmed by a page (Timeline, the Notification Hub, Widgets), they are almost clear, so a bright wallpaper keeps its colors; on a Home that is not blurred they keep a darker glass that protects their text; a control with something new (unread notifications, an event due now) gets a brighter edge. The round buttons of Edit favorites, the Add widget button of the empty Widgets page and the Timeline's Now marker get the same edge. Menus, sheets, folders and the Mindful delay card follow in the dark theme: they get the lit edge, take a tint of the wallpaper's dominant color and dim the screen behind them less, leaving it sharp (their fill stays opaque, so their text never competes with what is behind). A folder opened as a full page and the Recently installed page become glass as a whole, with no panel: they dim the wallpaper by 32% instead of 58%, so the wallpaper, blurred or not, comes through behind their apps; over a light wallpaper they keep the darker scrim that white text needs. The Expanded media card gets the glass edge too. The fills adapt to the wallpaper: clearly see-through when it takes white text, where text on a control is never less readable than the Home labels beside it, and on a light wallpaper only as see-through as white text allows (4.5:1, worked out per color, also with Dynamic color). It is drawn with plain gradients inside each control (no blur of its own, no offscreen layer) and pairs with **Blur wallpaper -> Everywhere, Home included**. Included in backups (#42).
- **Next Alarm (Home & StandBy)**: Displays the next scheduled alarm within 24 hours (via `AlarmManager.nextAlarmClock`, zero extra permissions, updated live via `ACTION_NEXT_ALARM_CLOCK_CHANGED`) in the system-info slot beside the date on Home when system info is turned off, or below the date when system info is active (keeping the swipe row on a single line) and inline with date and battery in StandBy. Added independent **Next alarm** toggles (on by default, included in backups) under `Settings -> Home -> Clock & complications` and `Settings -> StandBy`, plus a live preview in StandBy settings.
- **Search in Settings**: A search field at the top of Settings finds any option by its title, description, section or common synonyms ("dark" finds **Theme**, "dock" finds **Bottom bar on Home**), ignoring accents. Results show where each option lives; tapping one opens its page, scrolls to the row and tints it for a moment. An option hidden behind a switch leads to the switch.
- **Settings for What Was Only a Long-Press Away**: New rows list the apps with a **custom name or icon** (`App list`) and the **apps muted in the Hub** (`Notifications & Focus`), each with a way to undo it, and open the **Widgets page** (`Home -> NOW & widgets`).
- **StandBy Charging Mode (`DreamService`)**: Added an official Android screen saver displaying OpenLauncher's minimalist clock (reusing Home clock style, font, weight, and 12h/24h format, with a small AM/PM beside the time in 12-hour format), text scale, Dynamic color tinting, side padding, battery/charging ETA, an offline weather card styled after the StandBy media player (shown when enabled on Home, placed at the bottom above media controls in portrait and clock-only StandBy or below the clock in landscape, with rounded-square icon tile, condition label, location, today's min/max range, right-aligned temperature, and tap-to-expand feels-like temperature, humidity, and sunrise/sunset times), a line of system info at the bottom (RAM, storage, temperature, uptime), today's or tomorrow's calendar events with a `NOW` marker, a separate To-Do list (overdue, due by tomorrow, and undated; on busy days both lists stay visible with a `+N` count and open in full when scrolled), and optional active media controls with album art. To-Dos can be completed (tap again within 5 seconds to undo) and the player can be paused, skipped, or swiped away right from StandBy; date, each system info entry, Timeline, and media can be turned on or off in its settings. Supports rotatable landscape and portrait layouts, OLED pure-black burn-in pixel shift, automatic/manual red low-light Night mode, lock-screen Timeline privacy toggle, dedicated StandBy Settings (also reachable from Android's Screen Saver gear icon), and a full-screen preview. Zero new permissions required; all preferences are included in backups.
- **Notification Badge Style (Number / Dot)**: Added a **Badge style** selector (**Number**, **Dot**) under Settings -> Notifications & Focus -> Notifications (included in backups) across Home favorites, folders, folder popups, the A-Z app drawer, and Quick chips (both app and Hub chips), preserving count-only privacy with zero notification text reading.
- **French Localization**: Added a complete French (`values-fr`) translation and registered `fr` in `localeFilters`.
- **Dual-Edge Alphabet Customization**: Added a **Single-side alphabet only** toggle (keeps the visible rail on your preferred side while scrubbing from either edge) and an **Edge swipe size** slider (16-64 dp) under Settings -> App list -> Alphabet bar (#76).
- **Disable Web Search** (#70): Added a **Web search** toggle under `Settings -> Search` (included in backups) to hide the web search action and disable the keyboard Search fallback to the browser. The web search engine picker stays visible while web search is on or assigned to the Quick button, and the Home search bar placeholder updates accordingly.
- **Open Private Space from Search** (#70): Typing **Private space** (localized) in Search now opens or unlocks Android Private Space directly. When Android hides Private Space while locked, only an exact name match surfaces it so partial typing never reveals it.
- **Private Space Placeholder Before Default Home** (#70): On Android 15+, when OpenLauncher is not yet set as the default launcher, the app drawer and Search now show a Private Space placeholder that opens Default Home settings directly.
- **Notification Badges on App Quick Chips** (#67): Single-app Quick Chips now show inline unread counts and highlighted styling when Notification badges are enabled, matching the Hub chip.
- **Quick Button Long-Press & Expand Notifications** (#65): Added a configurable **Long press** action on the Quick button (defaulting to **Edit quick button** so existing behavior stays unchanged, included in backups) and a new **Expand notifications** action available for tap, swipe up, and long press.
- **Configurable Assistant & Calendar Apps** (#68): Added **Assistant app** (under Settings -> Gestures & quick actions) and **Calendar app** (under Settings -> Home -> NOW & widgets) pickers so Ask Gemini, voice/assistant actions, and Up Next / Timeline calendar taps can target a preferred app directly instead of triggering the system chooser (included in backups).
- **Configurable Clock App**: Added a **Clock app** picker (under Settings -> Home -> Clock & complications) to choose which installed clock app opens when tapping the Home clock or next alarm (including Work profile apps), with **System default** keeping the automatic choice and automatic fallback if the chosen app is removed or cannot launch. Search's quick timer and alarm actions target the chosen personal-profile clock app when possible. Included in backups.
- **Configurable AI Assistant Search**: Added an **Assistant search** option alongside web search in Search, with a selectable provider (**Gemini**, **ChatGPT**, **Perplexity**, **Claude**, **Duck.ai**, **Mistral**) under Settings -> Search (included in backups). Gemini sends the query via the Gemini app share intent when installed and falls back to Google AI Mode in the browser.
- **Unified Assistant Provider Picker**: The Home assistant bar, voice button long-press, and **Assistant app** setting now show the curated AI providers (**Gemini**, **ChatGPT**, **Perplexity**, **Claude**, **Duck.ai**, **Mistral**), launching the official app when installed or the web app otherwise, with a **Custom app** fallback to pick any installed app.
- **Quick Timer & Alarm in Search**: Type durations (such as `5m`, `90s`, `1h30m`, `10m pasta`) or times (such as `7:30`, `14:00`, `7:30 palestra`, `8:15 pm gym`) directly in Search to start a timer or set an alarm instantly via standard `AlarmClock` intents with `EXTRA_SKIP_UI = true`.
- **Expanded Media Widget**: Added an optional **Media widget style** picker under `Settings -> Home` (under **Media widget on Home**, or by long-pressing the media widget on Home, `Default` compact card or `Expanded` with **Compact**, **Medium**, and **Large** height presets), included in backups. The **Expanded** card shows high-resolution local album art, a lockscreen-style pastel palette and accent-tinted app badge, a morphing play/pause button, a squiggly seek bar (tracks with a known length and seek support) and up to three custom action buttons published by the media app (for example Favorite, Repeat or Shuffle), with its extra animations and position updates paused while Home is hidden or the app is in the background.
- **Favorites Vertical Spacing** (#57): Added a **Favorites spacing** setting (**Compact**, **Default**, **Relaxed**) under Settings -> Home -> Favorites (included in backups) to adjust the vertical spacing of favorite apps, folders, and shortcuts on Home.
- **Quick Chips Position, Shape & Alignment** (#57): Added configurable **Position** (**Top**, **Below clock**, **Above favorites**, **Bottom**), **Shape** (**Square**, **Rounded**, **Pill**), and **Alignment** (**Start**, **Center**) options inside the Quick chips editor (accessible from Settings or by long-pressing any chip, included in backups).
- **Configurable Home Swipes in All Four Directions** (#57): **Swipe up** and **Swipe down** on Home can now be customized alongside left and right under Settings -> Gestures & quick actions -> Gestures, and all four directions share the Quick button actions (**Search**, **Web search**, **Assistant**, **Lock screen**, **Expand notifications**, **All apps**, **Timeline**, **Hub**, **Torch**, **Add To-Do**, **Settings**, any app, or **Off**). Defaults and existing choices are unchanged, up and down still fire only when the favorites list is at its edge, and everything is included in backups.
- **Wallpaper Picker & Dynamic Color** (#57): Added a **Wallpaper** action under Settings -> Appearance that opens the system wallpaper chooser (no new permissions), an opt-in **Dynamic color** toggle on Android 12+ (included in backups) that applies Material You wallpaper colors to Settings, sheets, dialogs and overlays with a light tint on Home controls (Quick chips, Quick button, bottom bar, media and To-Do cards), and shortcuts to the system lock screen and notification settings. The monochrome theme stays the default.
- **Offline Weather in Home Header** (#74, #80): Added an opt-in **Weather in Home header** setting under Settings -> Home -> Clock & complications (off by default, zero `INTERNET` or location permissions) that receives local broadcasts (`ACTION_GENERIC_WEATHER`) from Breezy Weather and Gadgetbridge-compatible apps. Shows a compact weather icon and temperature next to date/battery, opens the selected or detected weather app on tap, supports Automatic / Celsius / Fahrenheit units, and backs up preferences while keeping cached weather data local.
- **Inline Notification Actions & Quick Reply** (#73): Inline app notifications (favorites, folder popup, A-Z drawer) and the Notification Hub now expose up to 3 live notification action buttons and direct `RemoteInput` reply (free-form input plus one-tap quick replies) via an ephemeral in-memory reply sheet. Zero disk persistence, zero `PendingIntent`/`RemoteInput` retention, and actions are read only when notification details are needed.
- **Shortcuts in Folders & App List, Rename & Custom Icons** (#35): Pinned shortcuts (including PWAs) can now be placed on **Home**, in the **App list**, in **Both**, or inside **Folders** (with folder preview tiles and `EditFolderSheet` support), and support custom labels and custom icons (outline glyphs or icon pack drawables). `PinShortcutActivity` now lets you pick **Home**, **App list**, or **Both** when pinning.
- **Header System Info & Details Sheet** (#93): The battery slot next to the date in the Home clock header can now be tapped or swiped horizontally to cycle through **Battery**, **RAM**, **Storage**, **Battery temperature**, and **Device uptime** (defaulting to Battery, active metric persisted). Long-pressing opens a minimal System Info sheet with usage bars, battery health/temperature/charge ETA, uptime, and shortcuts to Android Battery and Storage settings. Customizable (or completely hideable) under `Settings -> Home -> Clock & complications`, included in backups, offline with zero extra permissions and zero background polling.
- **Left Padding with Live Preview** (#94): Added a **Left padding** slider (`12-64 dp`, default `24 dp`, included in backups) with a live visual preview under `Settings -> Appearance`. Adjusts the left margin of Home favorite rows and the A-Z app list while keeping the clock, widgets, Quick chips (full-bleed scrollable), and bottom bar at their balanced standard margins.
- **Home Long-Press Menu & Multi-Select App Picker** (#94): Long-pressing empty space on Home now opens a minimal menu (**Edit favorites**, **Widgets**, **Wallpaper**, **Settings**) even when there are no favorites yet. Both inline Home edit mode and **Manage favorites** in Settings now include a searchable multi-select **Add apps** picker to build and organize your Home screen in one place (Private Space apps excluded).
- **Coherent Shortcut Outline Icons, Subtitles & Folder Counts**: Pinned shortcuts now render with synthesized monochrome outlines when the built-in Outline icon pack is active (keeping manual custom icon overrides intact and placing the small owning-app badge on a crisp contrasting circle). Shortcut rows on Home, in folders, and in the A-Z drawer (plus the shortcut long-press modal) now show a subtle `<App> · Shortcut` subtitle, Edit Favorites shortcut rows match with badge and custom icon support, and folder counts switch to **items** when a folder includes shortcuts.
- **Folder-Based File Search** (#56): Added opt-in file search using Android's Storage Access Framework (`Settings -> Search -> Search files`, zero extra manifest permissions). Pick folders to scan by filename for any file format in memory only while Search is open (never saved to disk or exported in backups), and tap a match to open it with the default app. Android 11+ blocks selecting the internal storage root or top-level `Download` folder directly.
- **Widgets Overlay** (#36): Added an optional full-screen **Widgets** overlay (like Timeline and Notification Hub) accessible from any Home swipe direction, the Quick button, or a Quick chip. Host up to 12 Android widgets vertically with per-widget height presets (**Compact**, **Medium**, **Large**, **Extra large**), reordering, reconfiguration, and removal so large widgets can stay off the main Home screen. Widget IDs stay device-local and are excluded from backups.
- **Mindful Opening Delay** (#49): Added an opt-in **Mindful delay** setting under `Settings -> Notifications & Focus -> Focus` (off by default, zero new permissions, included in backups) to pause selected distracting apps behind a minimal countdown overlay (**Cancel** / **Open anyway**) with a configurable duration (`2s` to `15s`, default `3s`). Works across Home, folders, drawer, recent installs, Search, and shortcuts, uses wall-clock elapsed time, cancels on Back/scrim/Home/screen-lock, never persists Private Space apps, and adds a quick toggle to each app's long-press menu when enabled.
- **Drawer, Search & Quick Chips Display Modes**: Added independent **Drawer display mode** and **Search display mode** settings (**Default**, **Icons only**, **Names only**) under `Settings -> Home`, `App list` and `Search`, plus **Display** (**Default**, **Icons only**, **Text only**) inside the Quick chips editor (included in backups), matching Favorites display mode on Home. Opened folders follow the surface they were opened from (Home or drawer), and Recently installed follows the drawer display mode.
- **Auto Night Wallpaper Dimming**: Added an **Auto night dim** toggle below **Dim wallpaper** under `Settings -> Appearance` (off by default, included in backups) to darken the wallpaper automatically during a configurable evening/night schedule (default `21:00` to `07:00`, `40%` dim level), fading smoothly in the Draw phase, updating Home text contrast automatically, and driven by system time broadcasts with zero polling and zero new permissions.
- **Full-Page Folder**: Added a third **Folder open style** option, **Full page** (under `Settings → Appearance → Folders`), that opens folders as a full-screen page over the wallpaper dimmed by the same 58% scrim as the other overlay pages, with the shared overlay header (back arrow, folder name · count, edit action), white wallpaper text and shadow, the list filling the screen and scrolling with any folder widget, and wide-screen content capped at the two-column overlay width with the wide icon scale; Back, the back arrow, a tap on empty wallpaper or a downward swipe from the top closes it; included in backups. Long-pressing an app or shortcut inside a folder now keeps the folder open underneath its action sheet so dismissing it returns to the folder in all three styles.

### Changed

- **Long-Press Opens the Same Editors as Settings**: Quick chips, Quick button, widget carousel, assistant, search engines, weather, system info and calendars now open the same sheet from Home and from Settings, and from Home each one ends with an **All settings** link to its row. Long-pressing the Home clock opens the clock settings.
- **Reorganized Settings**: The hub now has eight short entries, one per surface: **Appearance**, **Home** (rows in the order they appear on screen), **Gestures & quick actions**, **App list**, **Search**, **Notifications & Focus**, **StandBy mode** (no longer hidden under Appearance) and **System & Backup**, which now lists the four permissions the launcher can use and their state. Saved values are unchanged.
- **Recently Installed Window & Clear All**: Limited **Recently installed** apps to the last 30 days and added a **Clear all** button with an empty state (the clear timestamp stays device-local and is excluded from backups).
- **Consistent Overlay Headers**: **Notification Hub**, **Timeline**, **Widgets**, and **Recently installed** now share the same header (back and actions on top, title and count below), and scrolled content fades out softly under it instead of being cut off.

### Fixed

- **Reordering Favorites Around Folders** (#128): In **Manage favorites**, an app can now be placed above or below a folder, even at the top or bottom of the list or next to another folder. Only the middle of a folder row adds the app to it; dragging further moves past it. Pinned shortcuts, which folders cannot hold, now move past folders too, and the list no longer scrolls away when its first row changes.
- **Media Widget Opens What Is Playing**: Tapping the media widget on Home now opens the same screen as the system media player, such as Spotify's player, instead of the app's start screen. It follows the media notification of the session shown in the widget and falls back to opening the app when there is none. No new permissions, and nothing is stored.
- **French Translation** (#110): Reviewed and refined French UI strings by @JulienJBO for more natural and consistent wording, added CLDR `many` plural forms, fixed truncated labels, and documented the French terminology glossary in `translate-guide.md`.
- **Tomorrow Label in Italian and Finnish**: To-Dos and events due tomorrow now say `Domani` and `Huomenna` instead of `Dom` (also short for Sunday) and `Huom.` (also short for "note").
- **Widget Touch & Scrolling**: Dragging or flicking across a widget no longer opens it by accident. In the Widgets overlay, dragging on a widget header or on a widget list already at its edge now scrolls the overlay instead of getting stuck, and widgets ignore touches while editing, with one outline around each widget and its controls.
- **Live Light/Dark Switching**: The launcher now follows the system light/dark switch right away when an app language is selected, instead of at the next launch.

---

## [1.7.0] - 2026-12-26

### Added

- **Hide Clock & Clock Position** (#41): Added toggles inside `Settings → Appearance → Clock` (included in backups) to hide the Home clock/date header for an apps-only Home screen and adjust its vertical height when shown.
- **Greek Localization** (#47): Added complete Greek (`values-el`) translation and registered `el` in `localeFilters` so it ships in release builds and appears in the in-app language picker.
- **Finnish Localization** (#60): Added a complete Finnish (`values-fi`) translation contributed by @Raitsa and registered `fi` in `localeFilters` so it ships in release builds and appears in the in-app language picker.
- **One-Tap Sort A–Z in Manage Favorites** (#50): Added a **Sort A–Z** button alongside `+ Folder` inside Manage favorites (`EditFavoritesSheet`) to sort apps, folders, and shortcuts alphabetically using locale-aware comparison before saving.
- **Swipe-to-Dismiss Bottom Media Card** (#48): Horizontal swipe on the bottom media player card temporarily dismisses it until the next track or playback session, with TalkBack dismiss support.
- **Quick Button**: Optional Niagara-style floating corner button on Home (off by default, configured under `Settings → Navigation & Search → Gestures → Quick button` or by long-pressing the button). Supports independent **Tap** (default: Search) and **Swipe up** (default: Web search) actions—including Search, Web search, Assistant, Lock screen, All apps, Timeline, Hub, Torch, Add To-Do, Settings, or any non-Private-Space app—clears the alphabet rail, follows left-hand mode, and is included in backups.
- **Popup Folder Window**: New `Settings → Home & Notifications → Favorites → Folder open style` option (**Bottom sheet** / **Popup window**, included in backups) to open folders as a centered in-window card with GPU-only animation for easier one-handed reach.
- **Widgets in Folders**: Any folder can now host an Android widget above its app list (configured in **Edit folder → Widget** with **Compact** / **Medium** / **Large** height, reconfigure, and remove), sharing `HomeWidgetHostManager` monochrome/corner-radius styling, Work Profile pause isolation, and orphan cleanup (Room v11 with `MIGRATION_10_11`; widget IDs are excluded from backups).
- **Show-in Picker in Add to Folder**: Creating a new folder from an app's long-press **Add to folder** sheet now lets you choose **Home**, **Drawer**, or **Both** directly (defaulting to **Drawer** when opened from the app list/search), and existing drawer-only/both folders display their placement badge.
- **App Font**: Added `Settings → Appearance → Text → Font` to choose the launcher-wide font (**Default**, **System**, **Work Sans**, **Josefin Sans**, **Serif**, **Monospace**, or a custom `.ttf`/`.otf` file) across Home, drawer, search, sheets, and Settings while keeping the Home clock font independent; included in backups.
- **Report an Issue from Settings** (#62): The Settings footer now has **Report an issue**, which opens GitHub's bug report form in the browser with the OpenLauncher version, device, Android version, app language and key enabled settings pre-filled, and **Copy environment details** for pasting them into an existing thread. No new permissions; nothing is sent until the user submits the issue.
- **Support OpenLauncher**: Added a **Support OpenLauncher** link in the Settings footer and an info bottom sheet that opens the project's static support page (`https://bonfiglioalessio.github.io/openLauncher/support.html`). No new permissions, no ads, and no locked features.
- **Displayed Calendars Filter**: Added a **Displayed calendars** picker (available from `Settings → Home & Notifications → Widgets & Quick Bar` and from the calendar filter chip inside **Timeline**) so you can untick specific visible calendars without changing system Calendar settings. Selections apply instantly across NOW and Timeline and are excluded from backups because calendar IDs are device-local.

### Changed

- **Baseline Profile & Cold-Start Optimizations**: Bundled `androidx.profileinstaller` with targeted Baseline Profile and Startup Profile rules (`baseline-prof.txt` and `startup-prof.txt`) for faster cold start and smoother first-minutes scrolling/scrubbing. Also started app-list scanning earlier and deduplicated concurrent refreshes, consolidated root `MainActivity` DataStore collectors into one `RootUiPrefs` flow, gated initial icon prewarming until persisted icon pack preferences load (avoiding wasted rasterization and cache eviction), removed duplicate frame-1 wallpaper/battery Binder IPCs, and skipped repeated empty-widget reconciliation work on resume.
- **Dedicated Clock Settings Screen**: Moved Clock customization from a tall bottom sheet to its own `Settings → Appearance → Clock` sub-screen with a pinned live preview, 2×2 style preview cards, a 3-pill **Font weight** selector (**Light**, **Regular**, **Bold**), a 3-pill format selector, a compact **Clock font** sheet (with unified **Josefin Sans**, **Follow app font**, and 7-segment **Digital** presets), and the vertical position slider.
- **Separated Search Result Sections**: Search now groups **Apps**, **Contacts**, **Shortcuts**, and **Web search** under dedicated section headers and hairline dividers when multiple result types appear.

### Fixed

- **Monospace Clock & App Font**: Bundled multi-weight **Roboto Mono** (`Light`, `Regular`, `Bold`) so the **Monospace** preset renders consistently across all Clock styles (**Classic**, **Minimal light**, **Outline**, **Stacked**) and app-wide typography instead of falling back on single-weight system `DroidSansMono`.
- **Bottom Sheet Status-Bar Overlap**: Added status-bar top inset padding to `NiagaraBottomSheet` so tall modal bottom sheets stay cleanly below the status bar and cutout instead of colliding with the system clock and icons.
- **Notification Badges in A–Z App List**: Count-only notification badges now also appear on apps in the A–Z drawer whenever **Notification badges** is enabled, without requiring inline notifications to be turned on for the app list.
- **Duplicate Search Shortcuts**: Deduplicated Search shortcuts sharing the same label within the same app and profile (such as apps declaring repeated manifest shortcuts across activity aliases) while keeping matching shortcuts from different apps or profiles.
- **Bottom Media Card Overlap on Home** (#48): Measured the actual bottom dock height dynamically for the Home list's bottom padding so the media player card and bottom controls never overlap the lowest favorite item.
- **Drawer-Only Folders Keep Favorites**: Adding apps to a **Drawer**-only folder no longer removes those apps from top-level Home favorites.
- **Inline Notification Alignment**: Home favorites and the A–Z app list now share the same horizontal list insets (`44.dp` on the alphabet-rail side, `24.dp` on the other) whenever the rail is shown, so inline notification controls and row chevrons end at the same right edge while keeping the alphabet rail's touch strip clear; Home keeps its symmetric `24.dp` margins when the alphabet is hidden.
- **Notification Taps Open Their Destination**: Tapping a notification in the Notification Hub or an inline notification list now opens the screen its `contentIntent` targets instead of the app's home page, falling back to the app when the notification is no longer live or cannot be opened.
- **Opened Notifications Dismiss**: Auto-cancel notifications tapped from the Hub or inline lists are now dismissed after their destination opens, while ongoing and non-clearable notifications stay.
- **Media Card Swipe Pauses and Comes Back** (#61): Swiping the bottom media card away now pauses playback, and the card reappears as soon as playback resumes, the track or media app changes, or a new session starts, instead of staying hidden while music keeps playing.
- **Deleted Google Calendar Events on Home** (#58): Hardened Calendar queries by observing `CalendarContract.CONTENT_URI`, filtering soft-deleted/canceled/declined rows, and cross-checking `Instances` against `Calendars` and `Events` to drop rows from deleted or unsynced calendars, `LAST_SYNCED` duplicates, stale recurring rows past `LAST_DATE`/`RRULE` `UNTIL`/`EXDATE`, non-recurring start-time drift, uncanceled recurring exceptions, and orphaned exceptions whose master series was deleted.
- **App List Refresh After Uninstall**: Fixed uninstalled apps staying visible in the app list by reference-counting `AppRepository` callback registration across activity and ViewModel recreations, adding a `BroadcastReceiver` fallback for `ACTION_PACKAGE_*` broadcasts, and reconciling pending uninstalls on resume.
- **App List & Icon Cache Refresh Triggers**: Reconciled pending package checks after opening App Info (for disables, uninstalls, or system app downgrades), forced a refresh on resume after opening Private Space settings, cleared icons and refreshed app labels on `ACTION_LOCALE_CHANGED`, and reloaded or cleared the active icon pack on package update or removal via a reactive `AppIconCache.iconGeneration` signal.
- **Row Hit Targets on Wide Screens**: On wide screens (600 dp and above, such as tablets and unfolded foldables), app, folder, shortcut, and drawer-footer rows on Home, the A-Z app list, and Recent Installs now wrap their icon and label instead of spanning the full screen width, while phones keep full-width rows for one-handed use.
- **Tap Clock to Open System Clock App** (#71): Tapping the Home clock now resolves the installed Clock app and launches its main activity directly instead of firing `AlarmClock.ACTION_SHOW_ALARMS` (which OEMs gate behind `SET_ALARM`), so it opens reliably with no new permissions.
- **Immediate Profile Refresh After Setting Default Launcher** (#70): `AppRepository` now refreshes apps and profiles immediately on resume when the `ROLE_HOME` default launcher state changes or after returning from Default Home settings, instead of waiting for the 15-second resume throttle.

---

## [1.6.0] - 2026-12-19

### Added

- **Brazilian Portuguese Localization** (#37): Complete `values-pt-rBR` translation covering Home, the A–Z drawer, Search, Settings, Timeline, notifications, widgets, folders, backup/restore and app shortcuts, registered in `localeFilters` so it ships in release builds and appears in the in-app language picker.
- **Alphabet Scroll on Both Sides** (#28): Added `Settings → Alphabet scroll on both sides` to keep A–Z edge scrolling active on both the left and right edges simultaneously so either thumb can open and scrub the app list; on Home only the preferred side renders visibly while the opposite edge stays an invisible touch zone, scrubbing shows and clears padding on the side being used, and single-hand settings and backups preserve the toggle state.
- **Favorites Display Mode** (#27): Replaced the **Show app names** toggle under `Settings → Favorites` with a 3-option **Favorites display mode** selector (**Default**, **Icons only**, **Names only**), migrating existing preferences cleanly and including the setting in backups.

### Changed

- **Grouped Settings Hub & Sub-screens**: Reorganized Settings into a 4-category hub (**Appearance**, **Home & Notifications**, **Navigation & Search**, **System & Backup**) with dedicated sub-screens, consolidated subsections, a unified **Clock** settings sheet with live preview, a compact **Inline notifications** sheet, and unified attention indicators for missing permissions.
- **Pre-release APK Workflow**: SemVer pre-release tags (`vX.Y.Z-rc.N` / `-beta.N`) now publish GitHub **Pre-releases** with signed APK/AAB artifacts using `## [Unreleased]` notes while skipping F-Droid updates and preserving full stable release changelogs.
- **Icon Launch & Gesture-Return Transitions**: Launching an app from Home, folders, the A–Z drawer, or Search now animates from its icon bounds with Android 13+ icon splash styling (`SPLASH_SCREEN_STYLE_ICON`), and returning Home via Android 11+ gesture navigation reports the matching Home icon bounds and surface so closing apps settle into their icon (Private Space icons excluded).
- **Icon Cache Headroom & Accounting**: `AppIconCache` now measures bitmap bytes via `allocationByteCount` and reserves a 20% headroom budget during background `prewarmAll` so large app lists no longer evict already-warmed Home favorites.
- **Uncompressed Bundled Fonts**: Kept `.ttf` font resources uncompressed in APKs (`noCompress += "ttf"`) so Android memory-maps them directly without UI-thread decompression.

### Fixed

- **Search List Scroll Position**: Fixed Search jumping past matching apps down to shortcuts or the web search row while typing; keeping a fixed top anchor in the results list and resetting scroll on query changes ensures matching apps always stay at the top.
- **Media Widget Opens the Media App** (#43): Tapping the media widget on Home now opens the app that is playing, on the screen its media notification opens. Home sent the session's launch `PendingIntent` without the sender-side start-mode opt-in, which Android 14+ blocks while `send()` still returns normally, so taps did nothing; the whole card is one tap target with press feedback.
- **Consistent Widget Corner Radius** (#26): Home widgets now enforce uniform rounded outlines matching widget previews by default (**Auto**, following the system widget radius), with a global **Corner radius** slider (`0–32 dp` or **Auto**) in the Home widgets sheet included in backups.
- **Home Scrolling & Boundary Swipes** (#25): Unified the Home clock, widgets/glance cards, and favorites into a single scrollable list so favorite rows no longer slide behind widgets or the status bar, and added boundary-aware swipe protection so scrolling to the top or bottom of a long favorites list does not accidentally open Search or pull down the notification drawer.
- **Android 14–16 Widget Configuration & Sizing**: Added `MODE_BACKGROUND_ACTIVITY_START_*` launch options when starting widget configuration activities, updated widget sizes directly via `AppWidgetManager.updateAppWidgetOptions` without platform default padding subtraction, and cleared padding whenever `AppWidgetHostView.setAppWidget` runs.

---

## [1.5.0] - 2026-12-16

### Added

- **Clock Format** (#22): `Settings → Clock format` picks how the Home clock shows hours: **Follow system** (the phone's 24-hour setting, the default), **24-hour** or **12-hour** (`1:45`, no AM/PM, like most minimal clocks). The choice also applies to times on Home: the glance row, Timeline, to-do editor and Search quick-add. It is included in backups.
- **Calculator in Search** (#22): Type arithmetic in Search (`+ - * / ^`, parentheses, `×` `÷`, `.` or `,` for decimals) and the result shows above the app results, in the app language's number style. Tap it, or press the keyboard's Search key, to copy it. Plain numbers and app names never show a result.
- **Contacts in Search** (#22): Turn on `Settings → Search contacts` to list up to 5 contacts whose name matches the query under the app results; tap one to open it in your contacts app, and the keyboard's Search key opens the first one when no app matches. Off by default and it asks for the contacts permission (`READ_CONTACTS`) only when turned on. Names are read once each time Search opens, kept in memory only and never saved, backed up or sent anywhere; the on/off setting is part of backups.

### Changed

- **Off-Main-Thread Loading & Faster Search**: Moved Home widget resolution, icon-pack queries, profile checks and `MediaNotificationListener` sync off the main thread, and isolated Search/Timeline state collection so typing in Search no longer recomposes the Home layer.

### Fixed

- **In-App Language Picker on Play Store**: Disabled App Bundle language splits (`bundle.language.enableSplit = false`) so Play Store installs keep all shipped locales (`en`, `it`, `es`).
- **Uninstalled App Shortcuts & Pin Sync**: Uninstalling an app now also cleans up its `home_shortcuts` rows, and accepting a pin request is serialized against pinned-shortcut sync to prevent a race before `request.accept()`.
- **Home Reset, Clock Format & Denied Permissions**: Pressing Home now closes shortcut, rename, change-icon and accessibility dialogs too; `LocalUse24hClock` picks up system 24-hour format changes without restarting; permanently denied Contacts or Calendar permissions now open App info so they can be granted directly.

---

## [1.4.0] - 2026-12-14

### Added

- **App Shortcuts on Home** (#2): Long-press an app and tap **+** next to any of its shortcuts to put it on Home, where it sits alongside favorites and folders (tap ✓ to take it off). Apps can also add their own shortcuts: OpenLauncher now answers `ShortcutManager.requestPinShortcut` (`ACTION_CONFIRM_PIN_SHORTCUT`) with an **Add shortcut to Home?** sheet, and the long-press menu lists an app's shortcut creation screens (`ACTION_CREATE_SHORTCUT`, e.g. MacroDroid macros). Long-press a Home shortcut to remove it, open its app or see App info; reorder or remove shortcuts in **Settings → Favorites**. Shortcuts are stored per app and profile (`home_shortcuts`, Room v9 with `MIGRATION_8_9`), keep the system's pinned set in sync, follow the app's live label and disabled state, and need OpenLauncher to be the default launcher. Private Space shortcuts are never stored, and backups do not include shortcuts.
- **Search App Shortcuts** (#2): Search now lists the app shortcuts whose name matches the query (for example "Scan QR code" or a MacroDroid macro on Home), under the app results with the owning app as subtitle; tap one to open it. One- and two-letter queries match the start of a word or the initials, longer ones anywhere in the shortcut's short or long label, and up to 8 shortcuts are shown. When no app matches, the keyboard's Search key opens the first shortcut. Long-press a result to open its app's menu, where **+** puts the shortcut on Home. Shortcuts are read once each time Search opens and again when an app changes them, never kept on disk; hidden apps and Private Space are left out, and it needs OpenLauncher to be the default launcher.
- **Change App Icons**: Long-press any app and pick **Change icon** to give it its own icon: one of the built-in Outline glyphs, any icon from the active icon pack (searchable, with the pack's own match first), or the app's original icon. **Default** goes back to following the icon pack. Private Space apps keep their default icon, since nothing about them is stored.
- **Backup & Restore**: `Settings → Backup` exports the launcher setup to a versioned JSON file and imports it back (#12), through Android's file picker: no storage permission, still no internet access. The file holds settings, theme and language, hidden apps, app names and icons, quick chips, gesture bindings, favorites and folders, plus the to-do list when **Include to-dos** is checked. App references store the profile as `personal`/`work` instead of the per-install user serial, so a restore on a new phone maps them to its own profiles. Import validates the file first (format, version, value ranges and ids), asks before replacing the current setup, skips apps that aren't installed and reports how many. Widgets, the imported clock font file, search history, notifications and Private Space apps are never exported.
- **Separate Home and Drawer Text Sizes** (#14): `Settings → Appearance → Separate Home and drawer sizes` sets the app-name size of Home and of the drawer (A–Z list, recent installs, search) on their own, in sp from 12 to 32, with the value shown at its real size. The other text in each area scales with it; Settings, menus and sheets keep **Text size**. Turning it on starts from the sizes on screen, so nothing jumps (`separate_text_sizes`, `home_text_size_sp`, `drawer_text_size_sp` in DataStore).
- **Notifications Where the App Is** (#16): `Settings → Notifications → Where to show notifications` adds three independent switches, all off by default, for **Favorites**, **Folders** and the **App list**. On those surfaces a chevron next to an app with notifications opens its three newest ones under the row (title, text, relative time), each opening the app on tap and with its own dismiss button, plus **Clear all** for that app; tapping the app still launches it. The A–Z list gains badges and keeps one row open at a time, and scrubbing closes it. Rows close when their notifications are dismissed, muted Hub apps stay hidden, and TalkBack gets Expand/Collapse actions, a "3 notifications, collapsed" state, a list of items and a Dismiss action on each. The Hub is unchanged. Texts stay in RAM only and are read only while the Hub or one of these surfaces is on (`inline_notifications_favorites`, `inline_notifications_folders`, `inline_notifications_app_list` in DataStore and backups).

### Changed

- **Notification Settings**: Notification badges and the notification-access prompt moved from **Appearance** to the new **Notifications** section of Settings.
- **Larger Text Size**: **Text size** now goes up to 150% (was 130%), and line heights grow with the text so large sizes no longer crowd rows.

### Fixed

- **Folder Opening Stutter**: The folder sheet on Home now opens inside the Home window instead of a new one, removing a ~50 ms WindowManager call that made the first frames stutter. It still closes with a tap outside, Back or a downward drag (also from the top of the app list), and the status bar no longer reappears while it is open.

---

## [1.3.0] - 2026-12-11

### Added
- **Rename Apps**: Long-press an app and pick **Rename** to give it a different name (#7), handy when two apps share the same label and icon. The new name is used in the A–Z list, favorites, folders, search and Settings, the app stays searchable by its original name, and **Use original name** restores it. Names are stored per app and profile (`custom_app_labels` in DataStore); Private Space apps cannot be renamed since their data is never persisted.
- **Theme Picker**: New `Settings → Appearance → Theme` option (**System default** / **Dark** / **Light**, EN/IT/ES) persisted in DataStore (`theme_mode`), overriding the system light/dark mode for Settings, menus and sheets.
- **Dark Home Text on Light Wallpapers**: Home clock, date, favorites, folders, widget-carousel indicator, alphabet rail, A–Z app list and the built-in Outline icons switch to dark ink with a soft light halo when the wallpaper supports dark text (`WallpaperColors.HINT_SUPPORTS_DARK_TEXT` on Android 12+, primary-color luminance on 8.1–11; live-updated on wallpaper change), with dark status/navigation bar icons. Stays white when the user's wallpaper dim is ≥ 30% and on Android 8.0; dark-glass cards and the Search, Timeline, Notification Hub and Recent installs overlays keep white text (Search uses a stronger scrim over light wallpapers).
- **Spanish Localization & In-App Language Picker**: Complete Spanish (`values-es`) translation and a Settings language picker that lists translated languages by autonym, wraps the app context with the saved locale, and needs no Kotlin change to add a language: a new `values-<tag>` folder appears in the picker once it sets `bool/language_supported` to `true`. `es` is registered in `androidResources.localeFilters` so Gradle keeps it in release APKs. Picking a language closes the sheet and starts a fresh activity instead of `recreate()`: MIUI's local relaunch throws `ClassCastException: BinderProxy cannot be cast to ClientTransaction`, leaves the window without focus and retries until Android reports an ANR.
- **Translation Guide**: Step-by-step [`translate-guide.md`](translate-guide.md) for humans and agents covering locale tags, string translation, `language_supported`, `localeFilters`, verification and docs.
- **Explicit Scheduling**: Tasks and events no longer guess dates from natural language. Write the title and pick an optional date and time from the shared Material 3 pickers; quick add in Search offers `No date`, `Today`, `Tomorrow`, a custom date and an optional time. The title is stored exactly as typed. Date badges and countdowns use compact string resources (`Tmrw`, `in 1h 59m`), so they follow the selected language.
- **Home Folders (Option A Interleaved Layout)**: Group Home favorite apps into folders (`home_folders` & `folder_apps`, Room v8 with `MIGRATION_7_8`) interleaved freely alongside single favorite apps, rendered with 2×2 mini-icon previews (`FolderPreviewIcon`), aggregated notification badges, a vertical Niagara-style `FolderPopupSheet`, 2-view `EditFolderSheet` (drag reorder, search-filter multi-select picker, ungroup to Home, delete), `AddToFolderSheet` with inline creation, Work Profile pause isolation + Private Space exclusion, and buffered `EditFavoritesSheet` support (`+ Folder` and drag-app-onto-folder merge).
- **Niagara-Style Home Widget Carousel**: Pin real Android AppWidgets in a horizontally swipeable carousel below the clock (merging `UP NEXT` / `TO-DO` Glance as Page 0 when active), featuring uniform height presets (`Compact` / `Medium` / `Large`), an optional OpenLauncher dark monochrome theme, a 2-step manager and app-grouped widget picker with large previews (`Settings → Widgets & Quick Bar → Widget carousel`, or long-press directly on any widget or the pill indicator), Work Profile pause isolation, Private Space exclusion, and gesture isolation.
- **Hide Favorite App Labels**: Optional **Show app names** toggle under `Settings → Favorites` to display icon-only favorites on Home while preserving notification badges, gestures, and TalkBack labels (#1).
- **Play Store Compliance & AAB Packaging**: Added an EN/IT **Accessibility Service Prominent Disclosure** dialog (`AccessibilityDisclosureDialog`) before opening Android Accessibility Settings from `Settings` or double-tap-to-lock on Home, linked the Privacy Policy in the Settings footer and GitHub Pages landing page, added Play Store `.aab` bundle builds + SHA-256 artifacts to CI (`build-apk.yml`) and `justfile` (`release-all`), and added `docs/play-store-checklist.md`.

### Changed
- **Light Theme for Sheets & Settings**: With the system light theme, every launcher-drawn bottom sheet (folders, app actions, favorites/folder/widget/quick-chip editors, to-do editor and quick-add date/time pickers, swipe-action, language and Settings pickers) now uses a light opaque surface with dark text via new theme-driven `SheetColors` (`LocalSheetColors`), the built-in Outline icon pack is inverted to dark strokes inside light sheets, clock-style previews follow the sheet colors, and Settings switches the status/navigation bar icons to dark so they stay visible. Dark theme and everything drawn over the wallpaper (Home, drawer, clock) are unchanged.
- **Localized Notification Previews**: Empty notification badge summaries now come from pluralized string resources instead of a hardcoded Italian message, so counts follow the selected language.
- **Empty Home Drawer Hint**: The empty Home screen now adds a short EN/IT hint under the favorites prompt explaining that the same edge (alphabet rail) also opens the app list, improving first-run gesture discovery.
- **Privacy Policy & GitHub Pages**: Updated `docs/privacy-policy.html` to document `ACCESS_HIDDEN_PROFILES`, `READ_CALENDAR`, in-RAM notification previews/Hub, no `INTERNET` permission, and the Accessibility prominent disclosure, and published `privacy-policy.html` in `fdroid-repo.yml`.
- **Official F-Droid & Reproducible Build Prep**: Plain `:app:assembleRelease` without `key.properties` now outputs `app-release-unsigned.apk` (pass `-PdebugSignRelease=true` for local debug-signed release builds) and disables `vcsInfo` metadata (`META-INF/version-control-info.textproto`) in release APKs; added official `fdroiddata` recipe template.

### Removed
- **Natural-Language Scheduling**: Quick add (`- <task>`) and the To-Do editor no longer read dates and times from the typed text (introduced in 1.2.0, e.g. `- dentist tomorrow 3pm`). The title is now kept exactly as typed; pick the date and time with the new chips and pickers instead.

### Fixed
- **All-Day Events in Google Calendar**: All-day events sent from the editor now end one full day after they start in every timezone, instead of following the local day boundary (23 hours in Italy, 5 hours in New York).

---

## [1.2.0] - 2026-12-07

### Added
- **Home Glance Widgets (UP NEXT & To-Do)**: Monochrome translucent `UP NEXT` banner and compact `TO-DO` list above favorites, merging read-only Google Calendar events (optional `READ_CALENDAR`) with local Room v7 tasks (`todo_tasks`), plus quick-add `- <task>` support in Search.
- **Daily Timeline Overlay**: Month/week calendar with day indicators and a 3-column vertical timeline spine with `NOW` divider, countdowns, and a unified Event / To-Do editor featuring Material 3 date/time pickers and Google Calendar insert handoff.
- **In-RAM Notification Hub**: Privacy-first monochrome notification center with swipe-to-dismiss and per-app mute, kept strictly in RAM with zero disk persistence.
- **Customizable Quick Chips Bar**: Off by default; scrollable action and app shortcut strip docked above the media player / bottom bar, configured from a single unified `Settings → Widgets & Quick Bar → Quick chips` entry (Private Space apps excluded).
- **Updated GitHub & Fastlane Screenshots**: Regenerated `home.png`, `settings.png`, and added `timeline.png` with original sample tasks/events alongside a balanced 3×2 screenshot gallery in `README.md`.

---

## [1.1.0] - 2026-12-04

### Added
- **Work Profile Isolation**: Dedicated **Work** / **Lavoro** section at the bottom of the A–Z drawer with a monochrome briefcase entry on the wave alphabet rail (auto-shown only while the Work Profile is active), live profile availability updates, and dimmed (`Work · Paused` / `Lavoro · In pausa`) results in fuzzy search when the profile is paused.
- **Private Space Isolation (Android 15+)**: OpenLauncher now sees the Private Space and isolates it in a dedicated **Private** / **Privato** section below Work (same typographic header style as Work, no filled surfaces), with a lock entry on the wave alphabet rail, a footer-style **Lock** row closing the section, tap-to-unlock (system biometric/PIN challenge) that scrolls straight to the revealed apps, and long-press for Private Space settings. While locked it collapses into a single "Private · Tap to unlock" row (or nothing, if "Hide private space when it's locked" is enabled); Private Space apps are searchable only while unlocked and are never stored in favorites, search history, recent installs or gesture bindings.
- **Hide Apps from Drawer**: Long-press any app → **Hide from drawer** / **Nascondi dal drawer** to keep it out of the A–Z list, the Work section, the rail letters, recent installs and search suggestions. Fuzzy search reveals a hidden app only when its full name is typed (e.g. `chrome`, not `chr`), tagged `Hidden` / `Nascosta`. Pinned favorites stay on Home, and hidden apps can be restored from the modal or from `Settings → Drawer → Hidden apps`. Stored per profile in DataStore; Private Space apps cannot be hidden (they are never persisted).
- **Configurable Home Horizontal Swipes**: Swipe left and right on Home can now be bound independently to **All apps**, any installed app (profile-isolated), or **Off** in `Settings → Gestures`.
- **Alphabet Rail Vertical Position**: Adjustable `0%–100%` resting height slider (`Settings → Appearance`) with smooth spring return-to-rest on Home for easier one-handed reach.
- **Self-Hosted F-Droid Repository & Obtainium Support**: Automated F-Droid repository on GitHub Pages with one-tap `fdroidrepos://` setup and QR code, plus direct Obtainium tracking.

### Improved
- **Profile Badges with Icon Packs**: Work and Private Space apps now show a crisp monochrome briefcase / lock badge on icon-pack and built-in Outline icons, replacing the system badge that was rendered mis-scaled in the top-left corner.
- **Alphabet Rail Accessibility & Font Scaling**: Full TalkBack slider/custom-action semantics on `NiagaraWaveRail` and dynamic rail sizing that prevents clipping under large system font scales.
- **README Download Section**: Pixel-aligned local SVG badges for Obtainium, F-Droid, and GitHub Releases with collapsible manual F-Droid details.

---

## [1.0.2] - 2026-12-03

Packaging and metadata release for IzzyOnDroid / F-Droid verification.

### Changed
- **APK Dependency Metadata Disabled**: Added `dependenciesInfo { includeInApk = false; includeInBundle = false }` in `app/build.gradle.kts` to omit AGP's encrypted `DEPENDENCY_INFO_BLOCK` (`0x504B4453`) from release artifacts.
- **Fastlane Metadata**: Added bilingual English (`en-US`) and Italian (`it-IT`) Fastlane store metadata (`title`, `short_description`, `full_description`, `changelogs/20.txt`), app icon (`512x512`), feature graphic (`1024x500`), and phone screenshots.

---

## [1.0.1] - 2026-12-03

Community feedback update focused on ergonomics, discoverability, and search.

### Added
- **Show Alphabet Bar on Home**: Optional toggle in `Settings → Appearance` (off by default) to keep the A–Z edge index visible on Home at subtle opacity for direct jumping while preserving Android's right-edge Back gesture when browsing.
- **Swipe Actions & Android App Shortcuts**: Swiping horizontally on any app row (right, or left in left-hand mode) now opens the app action sheet, which also loads dynamic/manifest Android **App Shortcuts** (`LauncherApps.getShortcuts`, Work Profile aware, zero extra permissions) when OpenLauncher is set as the default launcher.
- **In-App Web Search & Configurable Bottom Bar**:
  - Typing in `Search` now offers a clickable **Search web for "..."** row (and runs web search on keyboard Search/Enter when no app matches) using the browser without requiring `INTERNET` permission.
  - Added a **Web search engine** selector (**DuckDuckGo**, **Google**, **Startpage**, **Brave Search**, **Kagi**).
  - Replaced the single Gemini toggle with a **Bottom bar on Home** selector (**Off** / **Search bar** / **Ask Gemini**).
- **App List Refresh**: Added a manual **Refresh app list** action in `Settings → System` (reloading installed apps and clearing `AppIconCache`) alongside a throttled (`15s`) automatic refresh on `ON_RESUME`.

### Fixed
- **Gemini Intent Priority**: `Ask Gemini` now prefers launching the standalone Gemini app (`com.google.android.apps.bard`) before falling back to `ACTION_ASSIST`, avoiding landing on the Google feed on devices where Gemini is not the default assistant.
- **Recently Installed Top Safe Area**: Restored the status bar and applied `WindowInsets.statusBars.union(displayCutout)` padding in `RecentInstallsOverlay` so the header never overlaps the display cutout/punch-hole.

### Testing
- Expanded unit test coverage to 76 JVM unit tests across 19 suites (`PrefsRepositoryTest`, `ExtensionsTest`, `HomeViewModelTest`, `AppRowSwipeMathTest`).

---

## [1.0.0] - 2026-12-02

Initial public **OpenLauncher** release (forked and extensively redesigned from [yLauncher](https://github.com/ykatchou/ylauncher)).

### Added
- **Wallpaper-First Minimalist Home**:
  - Full-screen edge-to-edge layout over your system or live wallpaper with an adjustable `0%–70%` **Dim wallpaper** scrim for legibility.
  - Optional hidden status bar and navigation bar on Home (`Settings → Appearance`).
  - Live `BroadcastReceiver`-driven clock paired with a Pixel-style date & battery line (`Wed 2 dec · 100%`).
  - Simple home gestures: swipe down for the notification shade, swipe up for app search, swipe sideways for the A–Z drawer, and optional **Double-tap empty space to lock screen** (`ScreenLockAccessibilityService`, `canRetrieveWindowContent="false"`, Android 9+).
- **Customizable Clock Styles & Typography**:
  - 4 selectable clock styles: **Outline** (default, using Skia `Path.Op.UNION` contour simplification for crisp stroke joints with zero overlapping lines), **Classic**, **Minimal light**, and **Stacked**.
  - 5 built-in typography presets (**Josefin Bold**, **Josefin Light**, **Work Sans**, **Serif**, **Monospace**) plus custom `.ttf` / `.otf` font import with live previews.
- **Dynamic Wave Alphabet Rail & Zero-Jump A–Z Drawer**:
  - Invisible edge rail at rest on Home that blooms horizontally into a GPU-driven wave arc with a circular pop-out bubble and Pixel haptic ticks while scrubbing past `☆` (Home) and `°` (OpenLauncher footer).
  - Single persistent `LazyColumn` shared across scrubbing and browsing (zero layout jump on release), per-row edge fade (`graphicsLayer`), quick-search floating button, **Recently installed** list, and Android edge-back gesture compatibility.
- **Bottom-Docked Compact Media Player Widget**:
  - Symmetric dark-glass single-row media controller anchored cleanly at the bottom of Home (directly above the **Ask Gemini** bar when enabled, without shifting the clock or favorites).
  - Downscaled album art (`<=160px`) and thumb-sized **Previous / Play-Pause / Next** controls driven by active Android media sessions.
- **Optional "Ask Gemini" Quick Bar**:
  - Translucent bottom pill (toggleable in Settings) for one-tap access to Gemini text, voice, or the Gemini app.
- **Privacy-First Notification Count Badges**:
  - Optional numeric notification badge (`1`–`99`, `99+`) on favorite app icons on Home.
  - Zero message content reading, zero sender/title retention, and zero disk storage (`MediaNotificationListener` counts active notifications strictly in RAM while Home is visible).
- **Ranked Fuzzy & Initials Search**:
  - Instant diacritic-normalized app search with **`Last result`**, up to 5 **`Frequent searches`**, and ranking across exact prefix → word prefix → initials (e.g. `ft` → *Foody Tracker*, `wa` → *WhatsApp*) → substring → anchored subsequence, plus 2-step Back navigation.
- **Icon Packs & Work Profile / Private Space Support**:
  - Built-in minimalist white **Outline (built-in)** icon pack and support for external ADW/Nova/Apex icon packs (`appfilter.xml`).
  - Drag-and-drop favorites organizer (`Manage favorites`) and 3-action bottom sheet (`Add/Remove favorites`, `App info`, `Uninstall`) isolated per Android `UserHandle`.
  - Full EN/IT settings screen with an **Open-source (GPL-3.0) · Alessio Bonfiglio** footer and repository link.
- **Full Bilingual Localization & Open-Source Tooling**:
  - Complete **English** (`res/values/strings.xml`) and **Italian** (`res/values-it/strings.xml`) localization.
  - GitHub Actions CI (`PR Checks`) and automated tagged APK release workflow (`Build & Release APK`).

### Architecture & Performance
- Standalone application ID `io.github.bonfiglioalessio.openlauncher` (`OpenLauncherApp`, Room DB v6 `OpenLauncherDatabase`, DataStore `openlauncher_prefs`).
- ~1.8 MB R8-minified release APK, zero `Drawable`/`Bitmap` retention in `AppInfo`/`AppRepository`, 3 MB byte-bounded `AppIconCache` with single-IPC pre-warming, zero full-screen offscreen FBOs, and 70 JVM unit tests across 18 suites.

[1.1.0]: https://github.com/bonfiglioalessio/openLauncher/compare/v1.0.2...v1.1.0
[1.0.2]: https://github.com/bonfiglioalessio/openLauncher/compare/v1.0.1...v1.0.2
[1.0.1]: https://github.com/bonfiglioalessio/openLauncher/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/bonfiglioalessio/openLauncher/releases/tag/v1.0.0
