# Translation Guide

OpenLauncher reads every user-facing string from Android resources. Adding a language means adding one XML file, translating the date-parser arrays and registering the locale for release builds. No Kotlin changes are needed.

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

## 4. Translate the date-parser arrays

The Search bar and To-Do editor parse phrases such as `tomorrow at 18:30`, `in 2 hours` or `next Friday`. The parser contains no language words: it reads these `string-array` entries.

Translate every array:

```text
schedule_relative_prefixes      schedule_day_after_tomorrow   schedule_week_next
schedule_hour_units             schedule_day_tomorrow         schedule_week_this
schedule_minute_units           schedule_day_today            schedule_time_prefixes
schedule_unit_connectors        schedule_date_prefixes        schedule_special_time_prefixes
schedule_period_am              schedule_date_connectors      schedule_am_markers
schedule_period_am              schedule_date_connectors      schedule_pm_markers
schedule_period_afternoon                                     schedule_noon_words
schedule_period_pm                                            schedule_midnight_words
schedule_period_prefixes                                      schedule_ordinal_suffixes
schedule_weekday_aliases                                      schedule_month_aliases
```

Also translate the six badge strings:

```text
schedule_badge_today  schedule_badge_tomorrow  schedule_badge_yesterday
schedule_now          schedule_ago             schedule_in
```

Rules:

- Include the common short forms people type, not only the dictionary form (`hr`, `hrs`, `m`, `min`, `tmrw`).
- The parser ignores case and accents, so `Mañana`, `manana` and `MAÑANA` match the same entry. One spelling per meaning is enough.
- `schedule_relative_prefixes` no longer controls the picker. List the words people actually type, including a lone `in` if the language uses it.
- Watch ambiguous words. In Spanish `mañana` means both `tomorrow` and `morning`; keep `mañana` in `schedule_day_tomorrow` and the morning form in `schedule_period_am`. The parser already masks prepositional phrases such as `por la mañana`.
- Full weekday names win over short forms. A CLDR short weekday (`mar`, `vie`) needs a date prefix (`el`, `para`, `on`) or a modifier (`next`, `próximo`) because it can also be a common word. When the short form is also a month name (`mar`), it needs an explicit time plus that weekday cue, so `El mar está tranquilo` stays a sentence. A manual alias (`tues`, `tue`) may also rely on an explicit time. Keep the full name in the dropdown; no array entry is needed.
- `schedule_ordinal_suffixes` lists the date suffixes (`15th`, `15º`). Leave the array empty if the language has none.
- `schedule_special_time_prefixes` holds words accepted only before noon or midnight words, such as Italian and Spanish `a` in `a mezzogiorno` / `a medianoche`. Do not add them to `schedule_time_prefixes`: a bare `a` would read `a 20 persone` as 20:00. Keep `a las`, `alle` and similar full prefixes in the normal array.
- `schedule_weekday_aliases` and `schedule_month_aliases` add spellings CLDR does not provide. Each item is `alias:value`: weekdays use `Calendar` constants (`1` Sunday … `7` Saturday), months use `1`–`12`. For example `tues:3` and `sett:9`. Malformed items are ignored.
- Keep the same keys as `values/strings.xml`: release checks compare them. Android resolves each array on its own, so a translated file replaces the English entries. Use an empty `schedule_weekday_aliases` or `schedule_month_aliases` when the language adds none: `ScheduleVocabulary` merges the shipped aliases at runtime.
- The parser merges every shipped language after the active one, so mixed input such as `Pranzo tomorrow at 18:30` keeps working in every language. English comes first. Translate the arrays; do not remove English words from the default file.

## 5. Mark the language and register it for release builds

Set the picker marker in the translated file:

```xml
<bool name="language_supported">true</bool>
```

The default file keeps `false`; English is always listed. The picker reads this marker instead of comparing parser arrays, so a German or Dutch translation that also uses `in` still appears. The marker is not UI copy: never display it.

Add the language code to `localeFilters` in `app/build.gradle.kts`:

```kotlin
androidResources {
    localeFilters += listOf("it", "en", "es", "<tag>")
}
```

Use the base language code (`pt` for `values-pt-rBR`). Without this line, Gradle strips the translation from release builds even though debug builds show it.

The fork also builds locally with `rain`, which packages every `values-*` folder and ignores `localeFilters`. Keep the Gradle entry anyway: the upstream author, CI and F-Droid ship with Gradle, so `rain` alone would hide the problem.

## 6. Do not add month or weekday lists

Months and weekdays come from CLDR through `java.time`, using the selected locale plus English as fallback. Full, short and standalone forms are already accepted. Add only the spellings CLDR misses through `schedule_weekday_aliases` and `schedule_month_aliases`.

Do not add per-language word lists, `isItalian`-style booleans or `Locale` checks in Kotlin. If CLDR lacks a common spelling, open an issue instead of hardcoding it; the parser already folds accents and punctuation.

## 7. Build and verify

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then check:

1. Settings → Language lists the new language by its autonym and only languages with a real translation.
2. Selecting it closes the sheet immediately and reopens Settings; no frozen window or ANR.
3. Home, drawer, Search, Settings and Timeline show translated text.
4. Search removes parsed words from the query and shows the detected date:
   - relative time (`in 30m`, `in 2 hours 15 minutes`)
   - day words (`today`, `tomorrow`, `day after tomorrow`)
   - weekdays with `next` / `this`
   - month dates (`25 December`, `25/12`)
   - times (`18:30`, `6:30 pm`, `noon`, `midnight`)
5. Long text, plurals and placeholders render correctly. Rotate the device and open a small screen if possible.

## 8. Keep the docs in sync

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
- [ ] All `schedule_*` arrays and badge strings translated.
- [ ] `language_supported` is `true` in the translated file.
- [ ] Locale added to `localeFilters` in `app/build.gradle.kts`.
- [ ] `:app:testDebugUnitTest` and `:app:assembleDebug` pass.
- [ ] Picker shows the language and switching it causes no ANR.
- [ ] Search parses dates in the new language.
- [ ] No Kotlin language lists or booleans added.
- [ ] README, AGENTS.md, CLAUDE.md and CHANGELOG.md updated.

## Common mistakes

| Symptom | Cause |
| --- | --- |
| Language missing from Settings | `language_supported` is not `true` in `values-<tag>/strings.xml`, or the locale is missing from `localeFilters`. |
| Language visible in debug but missing in release | Missing `localeFilters` entry. |
| Build fails with an XML error | Unescaped apostrophe, `&` or `<`. |
| Text shows raw `%1$s` | Placeholder changed or duplicated. |
| Dates parse in English only | `schedule_*` arrays were not translated. |
| Separate `pt` and `pt-BR` entries expected | The picker groups variants by base language; only one entry is shown. |
