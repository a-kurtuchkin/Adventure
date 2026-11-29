# i18n policy

**Status:** evolving. Governs where user-facing strings live and how they
are written. The language rules for documentation itself are in
[`documentation-rules.md §1`](./documentation-rules.md#1-language).

## Where strings live

| Kind of string | Where | Language |
|---|---|---|
| User-facing UI (labels, buttons, toasts, dialog titles, errors) | `app/src/main/res/values/strings.xml` | English default |
| Russian UI | `app/src/main/res/values-ru/strings.xml` | Russian |
| Log-viewer UI | `strings.xml` (`logs_*`) | Both locales |
| Diagnostic payload (`Logger.log(...)`) | inline in `.kt` | English |
| Debug panel | `strings.xml` (`debug_*`) | Both locales; author-facing |
| Adventure content (scene/choice text, tag display names) | quest JSON / future catalogs | Per-author; not translated by 7A |
| Developer-facing strings (internal exceptions, comments, KDoc) | `.kt` inline | English |

`values/` is the English default so an unsupported system locale falls
back to English. `values-ru/` carries Russian. Do not add `values-en/`:
it would duplicate the default and drift.

## Principles

- All user-visible app strings go through Android resources:
  `stringResource(...)` in Compose, `getString(...)` elsewhere.
- `values/` is the source of truth for keys; `values-ru/` must contain
  every translatable key.
- Diagnostic log payload is English technical text, not a resource.
  Log-viewer UI is localized.
- The debug panel is author-facing UI and is translated.
- Adventure content is not app UI. Content localization is 7B.
- Accessibility labels, notifications and content descriptions are UI
  strings and follow the same rules.

## Naming and order

- Keys use `snake_case` with a feature prefix (`reader_*`, `editor_*`,
  `settings_*`, `theme_*`, `dialog_*`, `debug_*`, `logs_*`, etc.).
- `values/strings.xml` has a hard section order enforced by
  `StringResourceOrderTest`; keys are alphabetical inside a section.
- `values-ru/strings.xml` follows the same order.
- Shared actions/dialogs use shared keys (`dialog_ok`, `dialog_cancel`,
  `dialog_apply`) instead of per-screen duplicates.
- Placeholders are positional: `%1$d`, `%2$s`, `%1$.2f`. Every locale
  must keep the same placeholders.

### Plurals

Use Android `<plurals>` with `resources.getQuantityString(...)`.

- English: `one` / `other`.
- Russian: `one` / `few` / `many` / `other`.
- Current plurals: `steps` and the `word_*` counters.
- Do not force a locale at the call site; the active app locale chooses
  the rules.

## What NOT to do

- Do not inline user-facing Russian or English in composables, services
  or dialogs.
- Do not hardcode locale-sensitive dates, numbers or plural forms.
- Do not add `translatable=false` to user-facing strings. The approved
  exceptions are brand/technical symbols and format-only resources in the
  technical section of `strings.xml`.
- Do not translate diagnostic log payload, comments or internal technical
  errors.
- Do not add `values-en/`.

## Adding a language

1. Add `values-<tag>/strings.xml` translated from `values/`.
2. Add the tag to the supported-language list and, when locale switching
   lands, to `res/xml/locales_config.xml`.
3. Run `StringResourceParityTest`, `StringResourceOrderTest`,
   `MissingTranslation` and placeholder checks.
4. Verify the language in the system/app language selection.
5. Ship it with an app update. Dynamic language packs are out of scope.

## Current migration status

- `Ф7A.1e` completed: English default + `values-ru`; 643 strings and
  9 plurals in EN, 621 translatable strings and 9 plurals in RU.
- `Ф7A.1f` completed: `PluralHelper`/`ruQuantityString` removed; call
  sites use `resources.getQuantityString(...)`.
- `Ф7A.2` completed: numbers and dates use the active app locale;
  no static `Locale.getDefault`/`SimpleDateFormat` remains.
- `Ф7A.3a` completed: `locales_config`, AppCompat auto-store,
  supported-language registry, resolver and controller; API 26 and 35
  validation passed.
- `Ф7A.3b` completed: Settings language dropdown (System/English/
  Русский), endonyms, system label from the real system locale.
  Notification channel/title follow the app locale; editor draft, TalkBack,
  D-pad and visual checks are accepted.
- `Ф7A.4` completed: static/unit guards, API 26/35 matrix and manual
  acceptance.
- `Ф7A.5` completed: [`localization.md`](./localization.md) is stable and
  includes the add-language runbook.
- `Ф7B` remains open for adventure-content localization; log 7 stays open
  until 7B closes.
- Adventure content localization remains in 7B.

## See also

- [`documentation-rules.md §1`](./documentation-rules.md#1-language) —
  documentation language rules.
- [`glossary.md`](./glossary.md) — Russian ↔ English terminology.
- [`checklist-tracker.md`](./checklist-tracker.md) §Ф7A — localization
  plan.
