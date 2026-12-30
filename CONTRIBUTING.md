# Contributing to OpenLauncher

Thank you for your interest in contributing to **OpenLauncher**! Contributions of all sizes — bug fixes, translations, built-in Outline icon mappings, performance optimizations, and thoughtful features — are welcome.

All contributions are reviewed before merging. Only repository maintainers can merge pull requests into `main`.

---

## Ways to Contribute

- **Report bugs & edge cases**: Open a [Bug Report](.github/ISSUE_TEMPLATE/bug_report.md) with device model, Android version, and clear reproduction steps.
- **Propose features**: Open a [Feature Request](.github/ISSUE_TEMPLATE/feature_request.md) describing the use case before starting large changes so we keep the launcher fast and focused.
- **Add or refine translations**:
  - Strings live in [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml) (English default), [`app/src/main/res/values-it/strings.xml`](app/src/main/res/values-it/strings.xml) (Italian), [`app/src/main/res/values-es/strings.xml`](app/src/main/res/values-es/strings.xml) (Spanish) and [`app/src/main/res/values-pt-rBR/strings.xml`](app/src/main/res/values-pt-rBR/strings.xml) (Brazilian Portuguese).
  - New language folders (`values-<lang>/strings.xml`) are very welcome! Follow the step-by-step [`translate-guide.md`](translate-guide.md), set `language_supported` to `true` in that file, and add the locale code to `androidResources.localeFilters` in [`app/build.gradle.kts`](app/build.gradle.kts) so Gradle packages it into release builds.
- **Improve built-in Outline icon coverage**: Add clean vector mappings in [`BuiltInOutlineIcons.kt`](app/src/main/java/io/github/bonfiglioalessio/openlauncher/util/BuiltInOutlineIcons.kt).
- **Submit code & UI improvements**: Fix bugs, add unit tests, or refine animations while preserving the project's architecture invariants below.

---

## Development Setup

### Prerequisites

- **JDK 25** (mandatory — e.g. Android Studio JBR 25 or Temurin 25; JDK 17 is too old and JDK 26+ breaks ASM/MockK unit tests)
- **Android SDK** (`compileSdk = 37`, `platforms;android-37.0`, `build-tools;37.0.0`)

### Build & Test Commands

```bash
# Run all JVM unit tests (618 tests across 92 suites)
./gradlew --no-daemon :app:testDebugUnitTest

# Build debug APK
./gradlew --no-daemon :app:assembleDebug

# Build R8-minified & resource-shrunk release APK
./gradlew --no-daemon :app:assembleRelease
```

---

## Architecture & Review Guidelines

Please keep these core principles intact in every Pull Request:

1. **Privacy First**: Zero analytics, zero telemetry, zero network permissions, and zero disk storage for notification data (`MediaNotificationListener` and `NotificationPreviewStore` keep badge counts strictly in RAM while Home is visible).
2. **Low RAM & Lightweight APK**:
   - Store metadata only in `AppInfo` / `AppRepository` (never hold `Drawable` or `Bitmap` instances).
   - Never add `material-icons-extended`; add lightweight XML vector drawables in `app/src/main/res/drawable/`.
3. **Smooth Animations & Gesture Safety**:
   - Keep scrub/transition state reads inside `graphicsLayer { }` lambdas so gestures avoid unnecessary recompositions.
   - Do not wrap full-screen `LazyColumn` layers in `CompositingStrategy.Offscreen`.
   - Preserve Android system Back gesture compatibility along the edge.
4. **Localized Strings**: Keep `res/values/strings.xml` (EN), `res/values-it/strings.xml` (IT), `res/values-es/strings.xml` (ES) and `res/values-pt-rBR/strings.xml` (PT-BR) in sync for any new user-facing text.
5. **Work Profile / Private Space & Room DB**: Scope app/favorite queries with `userSerialNumber` / `userHandleString`, and include an explicit Room `Migration` + Robolectric test for any schema change.

---

## Pull Request Workflow

1. Fork this repository on GitHub and create a focused branch from `main` (`git checkout -b fix/my-change`).
2. Make your changes and add/update unit tests where appropriate.
3. Verify `./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug` passes locally.
4. Push to your fork and open a Pull Request against `main`.
5. GitHub Actions (`PR Checks`) will automatically run tests and the debug build on your PR. Wait for maintainer review — PRs cannot be merged without maintainer approval.

---

## License

By contributing to OpenLauncher, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).
