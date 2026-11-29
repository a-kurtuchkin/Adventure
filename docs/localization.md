# Application localization

Status: **stable** (Ф7A.5, 2026-11-29).

This document describes the shipped English/Russian application UI,
language selection, fallback rules and the runbook for adding another
language. Adventure-content localization is a separate track (7B).

## Scope

In scope:

- every user-facing app string: Compose UI, dialogs, errors, toasts,
  accessibility labels, notifications and app chrome;
- runtime language selection: system / English / Russian;
- persistence, fallback and system-language integration.

Out of scope:

- scene, choice, death and ending text inside adventures (7B);
- dynamic download of language packs;
- RTL layout audit (English/Russian are the shipped locales).

## Resource layout

| Path | Content |
|---|---|
| `app/src/main/res/values/strings.xml` | English default |
| `app/src/main/res/values-ru/strings.xml` | Russian |
| `app/src/main/res/xml/locales_config.xml` | `en`, `ru` |
| `app/src/main/AndroidManifest.xml` | `android:localeConfig`, AppCompat auto-store service |

There is no `values-en/`: English is the default, so an unsupported
system language falls back to English through Android resources.

`values/strings.xml` has 14 fixed sections (shared, dialogs, menu,
library/projects, reader/debug, statistics, settings, theme, editor,
setup, logs, services/import, technical, plurals). Keys are alphabetical
inside a section and enforced by `StringResourceOrderTest`.
`values-ru/strings.xml` follows the same order.

## String rules

- All user-visible text goes through `stringResource(...)` or
  `getString(...)`.
- `values-ru` must contain every translatable key from `values`; the
  parity/placeholder test enforces this.
- Placeholders are positional and must be preserved: `%1$s`, `%2$d`,
  `%1$.2f`.
- Plurals use Android `<plurals>` and `resources.getQuantityString(...)`:
  English `one`/`other`; Russian `one`/`few`/`many`/`other`.
- `translatable=false` is limited to language-neutral/technical
  resources in the technical section: brand, glyphs, format-only HUD
  strings, technical labels and code hints. It must not be used for
  buttons, errors, notifications, accessibility labels or other
  user-facing copy.
- Diagnostic `Logger.log(...)` payload is English inline text; the log
  viewer UI is localized.

## Language selection

Settings exposes:

- System (resolved system language in the label, e.g.
  `System (English)`);
- English;
- Русский.

Selecting a language calls `LocaleController` / `AppCompatDelegate`.
AppCompat recreates the activity; the current Settings route and editor
draft are preserved. Selecting System clears the app override
(`LocaleListCompat.getEmptyLocaleList()`), so the app follows the system
again.

Platform behavior:

- API 26–32: AppCompat backport with `autoStoreLocales`; the in-app
  selector is the per-app language control.
- API 33+: AppCompat delegates to the framework; the system per-app
  language screen sees both languages through `localeConfig`.
- System language changes follow automatically while System is selected;
  an explicit English/Russian choice stays fixed.
- Unsupported system language: English default.
- The step-counter notification channel name and title are refreshed on
  app launch/recreation.

## Adding a new language

1. Pick a BCP-47 tag, for example `de`.
2. Add `res/values-de/strings.xml` translated from `values/`.
3. Add the language to `SupportedLanguage` in
   `app/src/main/java/com/myapp/adventure/utils/SupportedLanguage.kt`
   with its display label resource.
4. Add the tag to `res/xml/locales_config.xml`.
5. Add translated labels; language names are endonyms (`English`,
   `Русский`, `Deutsch`), while the System label stays localized.
6. Run:

   ```text
   .\gradlew.bat :app:testDebugUnitTest
   .\gradlew.bat :app:lintDebug
   .\gradlew.bat :app:assembleDebug
   ```

7. Check `StringResourceParityTest`, `StringResourceOrderTest`,
   `LocaleConfigTest` and the new plural/placeholder parity.
8. Verify the language in Settings and in Android 13+ system app-language
   settings.
9. Ship with an app update. Dynamic language packs are not supported.

Adding a language does not require changes to reader, editor or
navigation code.

## Tests

Automated:

- `StringResourceOrderTest` — section/order contract.
- `StringResourceParityTest` — EN/RU keys, placeholders, plurals and
  locale integrity.
- `ComposeHardcodedStringTest` — no literal runtime Compose UI strings.
- `LocaleResolverTest`, `LocaleConfigTest`, `LocaleFormattingTest`.
- `LocaleControllerInstrumentedTest` — API 26–32 backport.
- `PluralResourcesInstrumentedTest` — EN/RU plural rules.
- `ReaderSlotsScreenTest` and existing reader/editor tests.

Manual matrix:

- system RU/EN/unsupported and explicit RU/EN;
- first launch, process death, Settings recreation;
- notification channel/title, app label;
- TalkBack, D-pad, phone/tablet, draft preservation and mixed-ui check.

The acceptance matrix is recorded in
`docs/progress/progress-log-7.md` (Ф7A.4c).

## Known limitations

- Adventure content is not translated by 7A; it remains author-owned.
- The app name is intentionally language-neutral (`Adventure`).
- No dynamic language-pack download; new languages ship with the app.
- English/Russian only; RTL locales require a separate layout audit.

## See also

- [`i18n-policy.md`](./i18n-policy.md) — string and logging policy.
- [`checklist-tracker.md`](./checklist-tracker.md) §Ф7A — task history.
- `docs/progress/progress-log-7.md` — acceptance matrix and phase log.
