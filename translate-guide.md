# Translation Guide

OpenLauncher reads every user-facing string from Android resources. Adding a language means adding one XML file and registering the locale for release builds. No Kotlin changes are needed. Scheduling uses explicit pickers today: the user writes the task and picks a date and time, so there are no date-parser word lists to translate. A future text-based parser may only suggest a date, taking its vocabulary from string resources.

This guide works for humans and coding agents. Follow the steps in order.

---

## 1. Choose the locale tag and folder

Use a [BCP 47](https://developer.android.com/guide/topics/resources/providing-resources#AlternativeResources) language tag. Resource folder names follow Android qualifier rules:

| Language | Tag | Resource folder |
| --- | --- | --- |
| French | `fr` | `values-fr` |
| German | `de` | `values-de` |
| Portuguese (Brazil) | `pt-BR` | `values-pt-rBR` |
| Serbian (Latin) | `sr-Latn` | `values-b+sr+Latn` |

- Language codes are lowercase.
- Region codes are uppercase and prefixed with `r` (`pt-rBR`, not `pt-BR`).
- The language picker groups variants by base language, so `pt` and `pt-BR` produce one entry. Use the regional folder only when the translation really differs.

## 2. Copy the English source file

```bash
cp app/src/main/res/values/strings.xml app/src/main/res/values-<tag>/strings.xml
```

Do not start from an existing translation. The English file is the source of truth for keys and placeholders.

## 3. Translate the strings

Edit only the text between the tags. Keep every `name` attribute unchanged.

- Keep format specifiers exactly as they are: `%1$s`, `%2$s`, `%1$d`, `%s`.
- Keep the same number of placeholders in each string.
- Escape apostrophes as `\'` (`L\'app`). Escape a leading `@` or `?` as `\@` and `\?`.
- Escape XML special characters: `&` becomes `&amp;`, `<` becomes `&lt;`.
- Leave product names, URLs and package names untranslated (`OpenLauncher`, `Gemini`, `github.com/...`).
- Do not rename, remove or add keys. Untranslated keys fall back to English at runtime, but the goal is a complete file.

Verify that the key sets match:

```bash
rg -o 'name="[^"]+"' app/src/main/res/values/strings.xml | sort > /tmp/en.keys
rg -o 'name="[^"]+"' app/src/main/res/values-<tag>/strings.xml | sort > /tmp/new.keys
diff /tmp/en.keys /tmp/new.keys
```

`diff` must print nothing.

## 4. Translate the schedule labels

The To-Do editor, the quick-add row in Search and the glance cards show text you must translate:

```text
todo_schedule_none          todo_schedule_pick_date      todo_schedule_date_label
todo_schedule_no_date       todo_schedule_pick_time      todo_schedule_time_label
todo_schedule_today         todo_schedule_duration_label
todo_schedule_tomorrow      glance_all_day
```

Date badges and countdowns use these compact labels:

```text
schedule_badge_today        schedule_badge_tomorrow      schedule_badge_yesterday
schedule_now                schedule_in                  schedule_ago
schedule_unit_hours         schedule_unit_minutes        schedule_unit_join
```

Rules:

- Keep the format specifiers and placeholders of every string.
- `schedule_badge_*` must stay short (`Tmrw`, `Dom`, `Mañ.`): they sit in glance chips and timeline rows.
- `schedule_in` and `schedule_ago` wrap a compact duration; keep `%1$s` and put it where the language needs it.
- `schedule_unit_hours`, `schedule_unit_minutes` and `schedule_unit_join` build `1h 59m`; `schedule_unit_join` controls the space or separator between the two units.
- `todo_schedule_none` means "no time" and `todo_schedule_no_date` means "no date". Do not translate them as the same word.
- `glance_all_day` labels an all-day entry; keep it short enough for a chip.
- There are no date words to translate today. The user picks a date and time from the system pickers, and the selected language formats them. Any future suggestion parser would add its vocabulary as string resources.

## 5. Mark the language and register it for release builds

Set the picker marker in the translated file:

```xml
<bool name="language_supported">true</bool>
```

The default file keeps `false`; English is always listed. The picker reads this marker, so a German or Dutch translation that also uses `in` still appears. The marker is not UI copy: never display it.

Add the language code to `localeFilters` in `app/build.gradle.kts`:

```kotlin
androidResources {
    localeFilters += listOf("it", "en", "es", "<tag>")
}
```

Use the base language code (`pt` for `values-pt-rBR`). Without this line, Gradle strips the translation from release builds even though debug builds show it.

The fork also builds locally with `rain`, which packages every `values-*` folder and ignores `localeFilters`. Keep the Gradle entry anyway: the upstream author, CI and F-Droid ship with Gradle, so `rain` alone would hide the problem.

## 6. Build and verify

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then check:

1. Settings → Language lists the new language by its autonym and only languages with a real translation.
2. Selecting it closes the sheet immediately and reopens Settings; no frozen window or ANR.
3. Home, drawer, Search, Settings and Timeline show translated text.
4. Type `- Buy milk` in Search. The quick-add row shows the raw text and the optional date chips. Pick `Today`, `Tomorrow`, a custom date and a time, then add the task and confirm the timeline shows that exact date.
5. Open the To-Do editor: the text stays exactly as typed, and the date and time chips can be changed without altering it.
6. Long text, plurals and placeholders render correctly. Rotate the device and open a small screen if possible.

## 7. Keep the docs in sync

- `README.md`: add the language to the localization bullet.
- `AGENTS.md` and `CLAUDE.md`: add it to the localization lists.
- `CHANGELOG.md`: add an entry under `[Unreleased]`.
- Optional: add store metadata under `fastlane/metadata/android/<tag>/` if the listing should be translated too.

Commit with a conventional message, for example:

```text
feat(i18n): add French translation
```

## Checklist

- [ ] `values-<tag>/strings.xml` copied from `values/strings.xml`.
- [ ] All keys and placeholders preserved.
- [ ] `todo_schedule_*` and `glance_all_day` translated.
- [ ] `language_supported` is `true` in the translated file.
- [ ] Locale added to `localeFilters` in `app/build.gradle.kts`.
- [ ] `:app:testDebugUnitTest` and `:app:assembleDebug` pass.
- [ ] Picker shows the language and switching it causes no ANR.
- [ ] Quick add and the To-Do editor show dates and times in the new language.
- [ ] No Kotlin language lists or booleans added.
- [ ] README, AGENTS.md, CLAUDE.md and CHANGELOG.md updated.

## Common mistakes

| Symptom | Cause |
| --- | --- |
| Language missing from Settings | `language_supported` is not `true` in `values-<tag>/strings.xml`, or the locale is missing from `localeFilters`. |
| Language visible in debug but missing in release | Missing `localeFilters` entry. |
| Build fails with an XML error | Unescaped apostrophe, `&` or `<`. |
| Text shows raw `%1$s` | Placeholder changed or duplicated. |
| Separate `pt` and `pt-BR` entries expected | The picker groups variants by base language; only one entry is shown. |
