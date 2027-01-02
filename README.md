<p align="center">
  <img src="docs/icon.png" width="88" height="88" alt="OpenLauncher icon" />
</p>

<h1 align="center">OpenLauncher</h1>

<p align="center">
  Minimalist, fast Niagara-inspired Android launcher built with Kotlin and Jetpack Compose<br />
  <sub>Forked and heavily redesigned from <a href="https://github.com/ykatchou/ylauncher">yLauncher</a> · Immersive wallpaper-first home · Dynamic wave alphabet rail · Ranked fuzzy search · Bottom media dock</sub>
</p>

<p align="center">
  <a href="https://github.com/bonfiglioalessio/openLauncher/releases/latest"><img src="https://img.shields.io/github/v/release/bonfiglioalessio/openLauncher?include_prereleases&label=Release&color=111111" alt="Latest Release" /></a>
  <a href="https://f-droid.org/packages/io.github.bonfiglioalessio.openlauncher/"><img src="https://img.shields.io/f-droid/v/io.github.bonfiglioalessio.openlauncher?label=F-Droid&color=1976D2" alt="F-Droid" /></a>
  <a href="https://github.com/bonfiglioalessio/openLauncher/actions/workflows/build-apk.yml"><img src="https://github.com/bonfiglioalessio/openLauncher/actions/workflows/build-apk.yml/badge.svg" alt="Build & Release APK" /></a>
  <a href="https://github.com/bonfiglioalessio/openLauncher/discussions"><img src="https://img.shields.io/github/discussions/bonfiglioalessio/openLauncher?label=Discussions&color=111111" alt="GitHub Discussions" /></a>
  <a href="https://www.producthunt.com/products/openlauncher/launches/openlauncher"><img src="https://img.shields.io/badge/Product%20Hunt-OpenLauncher-DA552F?logo=producthunt&logoColor=white" alt="OpenLauncher on Product Hunt" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License: GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0+" />
</p>

## Download

<p>
  <a href="https://play.google.com/store/apps/details?id=io.github.bonfiglioalessio.openlauncher"><img src="docs/badges/google-play.svg" height="54" alt="Get it on Google Play" /></a>&nbsp;
  <a href="https://f-droid.org/packages/io.github.bonfiglioalessio.openlauncher/"><img src="docs/badges/fdroid.svg" height="54" alt="Get it on F-Droid" /></a>&nbsp;
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.bonfiglioalessio.openlauncher%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fbonfiglioalessio%2FopenLauncher%22%2C%22author%22%3A%22bonfiglioalessio%22%2C%22name%22%3A%22OpenLauncher%22%7D"><img src="docs/badges/obtainium.svg" height="54" alt="Get it on Obtainium" /></a>&nbsp;
  <a href="https://github.com/bonfiglioalessio/openLauncher/releases/latest"><img src="docs/badges/github.svg" height="54" alt="Direct APK on GitHub" /></a>
</p>

Install from **[Google Play](https://play.google.com/store/apps/details?id=io.github.bonfiglioalessio.openlauncher)**, the official **[F-Droid](https://f-droid.org/packages/io.github.bonfiglioalessio.openlauncher/)** repository (reproducible builds, also available in Droid-ify and Neo Store), via **Obtainium**, or grab the ~3.2 MB signed APK & SHA-256 checksum from [GitHub Releases](https://github.com/bonfiglioalessio/openLauncher/releases/latest) ([`CHANGELOG.md`](CHANGELOG.md)). All channels use the same signing certificate, so you can switch or update in-place without losing your setup.

<details>
<summary>Optional: self-hosted F-Droid repository (faster updates)</summary>

Updates on the self-hosted repository publish immediately after each GitHub release (one-tap setup & QR code on the [download page](https://bonfiglioalessio.github.io/openLauncher/)).

**Repository URL**
```text
https://bonfiglioalessio.github.io/openLauncher/fdroid/repo?fingerprint=6A0D9E829EC012DA03BB9F218E2DB2AEA42386047DD10FE6808BF165500D8AA6
```

**SHA-256 Fingerprint**
```text
6A0D 9E82 9EC0 12DA 03BB 9F21 8E2D B2AE A423 8604 7DD1 0FE6 808B F165 500D 8AA6
```

</details>

> [!NOTE]
> Notification Access is optional and only required for the bottom media player widget and privacy-first in-memory notification count badges (no analytics, no network permission, zero disk persistence).

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="180" alt="Home screen" /><br /><sub><b>Home</b></sub></td>
    <td align="center"><img src="docs/screenshots/folder.png" width="180" alt="Popup folder window" /><br /><sub><b>Popup Folder</b></sub></td>
    <td align="center"><img src="docs/screenshots/clock.png" width="180" alt="Clock settings screen" /><br /><sub><b>Clock Settings</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/timeline.png" width="180" alt="Daily timeline & calendar view" /><br /><sub><b>Timeline</b></sub></td>
    <td align="center"><img src="docs/screenshots/drawer.png" width="180" alt="A-Z drawer and alphabet rail" /><br /><sub><b>A-Z Drawer</b></sub></td>
    <td align="center"><img src="docs/screenshots/profiles.png" width="180" alt="Work and Private Space sections in the drawer" /><br /><sub><b>Work &amp; Private</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/search.png" width="180" alt="Ranked fuzzy search with separated sections" /><br /><sub><b>Fuzzy Search</b></sub></td>
    <td align="center"><img src="docs/screenshots/settings.png" width="180" alt="Settings" /><br /><sub><b>Settings</b></sub></td>
    <td align="center"><img src="docs/screenshots/appearance.png" width="180" alt="Appearance and font settings" /><br /><sub><b>Appearance &amp; Fonts</b></sub></td>
  </tr>
</table>

---

## Features

- **Wallpaper-first home screen**: transparent layout with adjustable wallpaper dimming, dedicated Clock settings screen (4 styles, font weight, vertical position, Hide Clock, custom `.ttf`/`.otf` fonts), vertical favorites (Default, Icons only, or Names only, plus one-tap Sort A-Z), folders (Home, Drawer, or Both; bottom sheet, floating sheet, centered popup window, or full page over the wallpaper; embedded Android widgets), and pinned app shortcuts.
- **Wave alphabet rail & A-Z drawer**: one-handed edge scrubbing with GPU wave animation, optional dual-edge scrolling (both sides), adjustable vertical height, left-hand mode, recently installed list, and full Android edge Back gesture support.
- **Instant fuzzy search**: diacritic-aware prefix, initials, and subsequence app search with separated Apps, Contacts, Shortcuts, and Web search sections, recent/frequent results, built-in calculator, opt-in contacts search, and zero-permission web search handoff.
- **Home widgets & daily glance**: swipeable Android widget carousel (with optional monochrome styling and consistent corner radius), swipe-to-dismiss bottom-docked media player controls, and an integrated calendar & to-do timeline with a Displayed calendars filter.
- **Icons & theming**: built-in Outline icon pack, external icon pack (`appfilter.xml`) support, per-app icon overrides and custom labels, launcher-wide App Font (presets including Roboto Mono + custom `.ttf`/`.otf`), independent Home/drawer text and icon sizes, light/dark/system themes, opt-in Material You dynamic color (Android 12+), and opt-in wallpaper blur (Android 12+; behind the app list, Search, Settings and other pages, or behind Home too) done by the system compositor with no extra permission, plus an opt-in glass style for Home controls, menus, sheets and folders.
- **Work Profile & Private Space**: dedicated Work and Android 15+ Private Space drawer sections with monochrome badges, live pause/lock states, and zero persistence for Private Space apps.
- **Privacy-first notifications**: optional numeric badges (Home & A-Z drawer), expandable inline notifications per surface (opening the notification destination with auto-dismiss), and Notification Hub powered by an in-memory `NotificationListenerService` with zero disk storage.
- **Gestures, Quick Button & drawer hygiene**: optional Niagara-style floating Quick Button (independent tap and swipe-up actions), configurable Home swipes in all four directions (by default down for notifications and up for Search), optional double-tap to lock, and hidden apps revealed only on exact search match.
- **Local backup & restore**: export and restore settings, favorites, folders, and optional to-dos via the system file picker with automatic Work Profile remapping.
- **Fast, lightweight, multilingual & private**: ~3.2 MB R8-minified APK with bundled Baseline & Startup Profiles for fast cold starts, responsive row hit targets on tablets/wide screens, zero `INTERNET` permission, no ads or analytics, and full English, Italian, Spanish, Brazilian Portuguese, Greek, Finnish, and French localization.

---

## Building & Testing

Requires **JDK 25** (e.g. Android Studio's bundled JBR) and the **Android SDK** (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).

```bash
git clone git@github.com:bonfiglioalessio/openLauncher.git
cd openLauncher

# Run all JVM unit tests
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
ANDROID_HOME="$HOME/Library/Android/sdk" \
./gradlew --no-daemon :app:testDebugUnitTest

# Build R8-minified & resource-shrunk release APK (~3.2 MB)
# Uses key.properties if present, otherwise builds unsigned (matching F-Droid);
# pass -PdebugSignRelease=true for a local debug-signed release build
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
./gradlew --no-daemon :app:assembleRelease -PdebugSignRelease=true

# Build debug APK
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
./gradlew --no-daemon :app:assembleDebug
```

If you have [`just`](https://github.com/casey/just) installed:

```bash
just test            # JVM unit tests
just build-release   # R8 release APK (debug-signed locally)
just deploy-release  # Build release APK & adb install -r
just update-profiles # Regenerate Baseline & Startup Profile rules
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| UI | Jetpack Compose (`composeBom 2026.08.00`) · Material 3 · GPU `graphicsLayer` animations |
| Architecture | Single-Activity MVVM · `StateFlow` · `HomeViewModel` state machine |
| Persistence | Room `2.8.4` (v11: `favorite_apps`, `search_history`, `todo_tasks`, `home_folders` with placement/customIcon/widget columns, `folder_apps`, `home_shortcuts`) · DataStore Preferences `1.2.1` |
| Performance | ProfileInstaller `1.4.1` · Baseline Profile & Startup Profile (R8 DEX layout optimization) |
| DI | Hilt `2.60.1` · KSP `2.3.11` |
| Navigation | Navigation Compose `2.9.8` (`home`, `settings`) |
| Toolchain | Kotlin `2.4.10` · AGP `9.3.2` · Gradle `9.7.1` · JDK 25 (JVM target 21) |
| Testing | JUnit 4 · MockK · Robolectric · Coroutines Test · Room Testing |

---

## Contributing

Contributions are welcome: bug reports, feature ideas, new translations, built-in Outline icon mappings, and performance improvements! See [`CONTRIBUTING.md`](CONTRIBUTING.md) for local setup instructions (JDK 25), architecture invariants, and the pull request workflow.

For general feedback, feature ideas, Q&A, and Home screen setups, join [GitHub Discussions](https://github.com/bonfiglioalessio/openLauncher/discussions).

All pull requests run automated CI checks ([`PR Checks`](.github/workflows/pr-check.yml)) and require maintainer approval before merging into `main`.

---

## Support

OpenLauncher is free and open source (GPL-3.0), with no ads, no tracking, and no locked features. If you enjoy using it and want to support ongoing development, you can buy me a coffee on [Ko-fi](https://ko-fi.com/abonfiglio) or visit the [support page](https://bonfiglioalessio.github.io/openLauncher/support.html). Contributions are completely voluntary and do not unlock extra features.

---

## License & Credits

Licensed under the [GNU General Public License v3.0](LICENSE).

Forked from [yLauncher](https://github.com/ykatchou/ylauncher) by Yoann Katchourine and inspired by [Niagara Launcher](https://play.google.com/store/apps/details?id=bitpit.launcher).
