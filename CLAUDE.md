# CLAUDE.md — OpenLauncher

This file provides quick-reference instructions for Claude Code and other agents. **Read [`AGENTS.md`](AGENTS.md) first** — it is the canonical engineering guide covering the full architecture map, performance/UX invariants, Work Profile isolation rules, and Room database rules.

## Critical Build Rules (Do Not Skip)

- **Toolchain**: Gradle `9.7.1`, AGP `9.3.2`, Kotlin `2.4.10`, JDK 25, `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, Java/Kotlin language level `21`.
- **Always pin JDK 25** for every Gradle invocation:

  ```bash
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ANDROID_HOME="$HOME/Library/Android/sdk" \
  ./gradlew --no-daemon <tasks>
  ```

  Do not use JDK 17 (too old) or JDK 26/27 (breaks 19 MockK unit tests at `ClassReader.java:200` and final-field reflection).
- **AGP 9**: Do **not** apply `org.jetbrains.kotlin.android` and do **not** add `kotlinOptions {}` (`compileOptions` drives the Kotlin JVM target). Keep `org.jetbrains.kotlin.plugin.compose` applied. Keep `targetSdk` at `36` unless specifically testing Android 17 changes on-device.
- **Localization**: Keep `values/`, `values-it/`, `values-es/`, `values-pt-rBR/`, `values-el/`, `values-fi/`, and `values-fr/` in sync. Adding a language needs a new `values-<tag>/strings.xml` with `language_supported` set to `true` plus its locale in `localeFilters` (`app/build.gradle.kts`): the picker lists marked locales. Scheduling is explicit by default: the user writes the title and picks the date and time. A future text-based parser may only suggest a date (for example a tappable "Tomorrow 15:00?" chip) and must never rewrite the title or schedule by itself. Keep any date vocabulary in string resources and never add language booleans in Kotlin. Follow [`translate-guide.md`](translate-guide.md).

## Key Commands

- Unit tests (695 tests across 103 suites): `:app:testDebugUnitTest`
- Android Lint: `:app:lintDebug`
- R8 release APK (~1.7 MB, auto-uses `key.properties` or local debug keystore): `:app:assembleRelease`
- Debug APK: `:app:assembleDebug`
- Signed Play Store bundle: `:app:bundleRelease` (`app/build/outputs/bundle/release/app-release.aab`; mapping & baseline profile are embedded)

## Releases

Uses pragmatic SemVer (`1.X.0` for feature batches, `1.X.Y` for fixes/packaging, `2.0.0` for breaking/major overhauls) and an `## [Unreleased]` section at the top of `CHANGELOG.md`. Every public release gets a lightweight `v`-prefixed git tag (`v<versionName>`):

1. Promote `CHANGELOG.md` `## [Unreleased]` to `## [<versionName>] - YYYY-MM-DD` and add `fastlane/metadata/android/{en-US,it-IT}/changelogs/<code>.txt` (max 500 chars each).
2. For stable feature releases, update `fastlane/metadata/android/{en-US,it-IT}/{short_description,full_description}.txt`, `fastlane/metadata/android/en-US/images/phoneScreenshots/` (if needed), and `README.md` features **before tagging** (official F-Droid reads Fastlane metadata from the exact tagged commit).
3. Bump `versionCode` (+1) and `versionName` in `app/build.gradle.kts` (or `just bump <versionName>`).
4. Run `:app:testDebugUnitTest :app:bundleRelease` with JDK 25 before `clean` wipes `app/build/`.
5. Commit as `Bump version to <versionName> (versionCode <code>)`.
6. Push `main`, then `git tag v<versionName> && git push origin v<versionName>`.
7. Release notes come from `scripts/release-notes.sh <tag>`: the `## [<versionName>]` CHANGELOG section plus a Contributors list (maintainer included) built from the PRs merged since the previous tag, and an "Ideas & reports" list crediting the authors of the issues those PRs close (`Closes #N`; maintainer and bots left out). Fix a published release with `just release-notes-publish v<versionName>`.
8. **Pre-releases (`v<version>-rc.1` / `v<version>-beta.1`)**: Any `v`-tag containing `-` publishes a GitHub **Pre-release** (`make_latest: false`), skips `update-fdroid-repo`, and falls back to `## [Unreleased]` notes in `scripts/release-notes.sh` (stable releases ignore pre-release tags when picking the previous tag). Always bump `versionCode` again for the final stable release so pre-release APK testers upgrade in-place.

## Database & Permissions Notes

- Room DB is at **v11** (`favorite_apps` with no foreign keys, `search_history`, `todo_tasks`, `home_folders` + `folder_apps`, and `home_shortcuts`, migrated up to `MIGRATION_10_11`; `home_folders.placement` stores `FolderPlacement` — home/drawer/both, and nullable `widgetId`/`widgetPackageName`/`widgetUserSerial`/`widgetHeight` store an optional Android widget per folder). Always scope profile queries/deletes by `(packageName, userHandleString)` without cross-profile collisions, and add a Robolectric migration test for any future schema bump.
- Never grant `NotificationListenerService` access or bypass OS checks via ADB; `MediaNotificationListener` and `NotificationPreviewStore` keep all notification data strictly in-memory with zero disk storage.
- Opt-in SAF file search (`data/files/FileSearchRepository.kt`, `data/model/SearchFile.kt`) uses `DocumentsContract` with zero manifest storage permissions, indexes filenames in memory only while Search is open, and never exports `SEARCH_FILE_FOLDERS` in backups (device-local URI grants).
- Widgets overlay (`HomeUiMode.Widgets`, `ui/home/WidgetsOverlay.kt`, `OVERLAY_WIDGETS_RAW`) hosts up to 12 independent Android widgets via `WidgetTarget.Overlay`, with kept overlay IDs included in `reconcileHomeWidgets()` orphan cleanup and excluded from backups.
