# Google Play Store Submission Checklist — OpenLauncher

Ready-to-use reference for creating and submitting **OpenLauncher** (`io.github.bonfiglioalessio.openlauncher`) on Google Play Console.

---

## 1. Signing Strategy (Play App Signing + PEPK)

To keep Play Store updates compatible in-place with GitHub Releases and the self-hosted F-Droid repository (same signing certificate, no uninstall needed):

1. In Play Console → **Setup → App signing**, choose **Export and upload a key from Java keystore** (do **not** let Google generate a brand-new App Signing Key if you want cross-source compatibility).
2. Download the **PEPK tool** (`pepk.jar`) and Play Console's encryption public key, then export your existing release keystore (`SIGNING_KEYSTORE_BASE64` / `release.keystore`):
   ```bash
   java -jar pepk.jar \
     --keystore=release.keystore \
     --alias=<KEY_ALIAS> \
     --output=encrypted_private_key.zip \
     --include-cert \
     --rsa-aes-encryption \
     --encryption-key-path=encryption_public_key.pem
   ```
3. Generate a separate **Upload Key** keystore (`upload.keystore`) and register its `.pem` certificate in Play Console (or use your existing release keystore for `.aab` uploads while keeping the same Play App Signing certificate).
4. Once `key.properties` is present locally (or CI secrets are configured), build the `.aab` with:
   ```bash
   just release-all
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab` (also uploaded by CI as `OpenLauncher-AAB`).

---

## 2. Privacy Policy URL

- **URL**: `https://bonfiglioalessio.github.io/openLauncher/privacy-policy.html`
- **Source**: `docs/privacy-policy.html`
- **Publish step**: After pushing to `main`, run the **Update F-Droid Repo** GitHub Actions workflow (`fdroid-repo.yml` via `workflow_dispatch`, or automatically on the next `v*` tag) so GitHub Pages deploys `privacy-policy.html` immediately. Verify it loads with HTTP 200 before submitting in Play Console.

---

## 3. Data Safety Form

- **Does your app collect or share any of the required user data types?** → **No**
- **Rationale**:
  - No `INTERNET` permission in `AndroidManifest.xml`.
  - Zero analytics, crash reporting, ads, or third-party tracking SDKs.
  - Favorites, folders, widget layouts, search history counts, to-dos, and preferences are stored strictly on-device (`Room` + `DataStore`).
  - Notification previews/Hub items and calendar events are processed in RAM / read-only locally and never leave the device.

---

## 4. App Content & Sensitive Permission Declarations

### A. `QUERY_ALL_PACKAGES` (App Visibility)
- **Category**: Home / Launcher app (`android.intent.category.HOME`).
- **Justification**:
  > OpenLauncher is a minimalist Android Home screen replacement (launcher). Its core purpose is discovering, listing alphabetically, searching, organizing into favorites/folders, and launching all user-installed applications across personal, Work, and Private Space profiles. Without `QUERY_ALL_PACKAGES`, the launcher cannot display or open installed apps.

### B. `AccessibilityService` API (`ScreenLockAccessibilityService`)
- **In-app Prominent Disclosure**: Implemented via `AccessibilityDisclosureDialog` (EN/IT) before every entry point to Android Accessibility Settings (`Settings → Gestures → Double-tap to lock screen`, `Settings → Enable accessibility service`, and double-tapping empty Home wallpaper when enabled without the service).
- **Manifest / XML**: `canRetrieveWindowContent="false"`, ignores all accessibility events, executes only `GLOBAL_ACTION_LOCK_SCREEN`.
- **Declaration text**:
  > OpenLauncher uses the AccessibilityService API exclusively to lock the screen (`GLOBAL_ACTION_LOCK_SCREEN`) when the user explicitly enables "Double-tap to lock screen" and double-taps empty wallpaper space on Home. Unlike Device Administration locking, `GLOBAL_ACTION_LOCK_SCREEN` preserves biometric unlock (fingerprint/face) on Android 9+. The service sets `canRetrieveWindowContent="false"`, processes zero accessibility events, and reads or transmits no screen content, keystrokes, or personal data.
- **Required Video Demo (unlisted YouTube link, ~25–30 seconds)**:
  1. Open **OpenLauncher Settings → Gestures**.
  2. Toggle **Double-tap to lock screen** ON → show the **Prominent Disclosure** dialog (`Accessibility Service Disclosure`).
  3. Tap **Continue** → Android Accessibility Settings opens.
  4. Enable **OpenLauncher** in Accessibility Settings.
  5. Return to Home and double-tap empty wallpaper space → show the screen locking.

### C. `READ_CALENDAR` (Runtime Permission)
- Optional, requested only if the user taps **Allow** on the Calendar banner inside Timeline / Glance. Used read-only to display upcoming events alongside local To-Dos.

### D. `READ_CONTACTS` (Runtime Permission)
- Optional, requested only when the user turns on **Settings → Search contacts**. Names are read while Search is open to list matching contacts, held in memory only, never stored or transmitted. Declare it in the Data safety form (Contacts: collected = no, processed on device only).

---

## 5. Store Listing & Assets

All text and graphics are already staged in `fastlane/metadata/android/`:
- **Languages**: `en-US` (default) and `it-IT`
- **Title** (`title.txt`): `OpenLauncher`
- **Short description** (`short_description.txt`): EN 74 chars / IT 73 chars (limit 80)
- **Full description** (`full_description.txt`): EN 2099 chars / IT 2042 chars (limit 4000)
- **App icon**: `fastlane/metadata/android/en-US/images/icon.png` (`512×512`)
- **Feature graphic**: `fastlane/metadata/android/en-US/images/featureGraphic.png` (`1024×500`)
- **Phone screenshots**: `fastlane/metadata/android/en-US/images/phoneScreenshots/*.png` (5 dark-theme screenshots at `1080×2400`: Home, folder with inline notifications, alphabet rail, app shortcuts, Brave web search)
- **App category**: **Personalization**
- **Tags**: Launcher, Minimalist, Productivity
- **Content rating (IARC)**: All-ages / PEGI 3 / Everyone (no ads, no IAP, no user-generated content)

---

## 6. Personal Account Closed Testing Gate

If your personal Play Console developer account was created **after November 2023**, Google requires a **Closed Testing** track with at least **12 opted-in testers for 14 consecutive days** before **Production** access is unlocked for each new app. Accounts created earlier can publish directly to Production (or run an optional Internal/Closed test first).
