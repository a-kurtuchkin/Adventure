# Progress log — Ф7 onward

Chronological, append-only. Each entry: date + task ID + short result +
verification. This is the **single source of truth** for "what is done".

Continuation from [`progress-log-6.md`](./progress-log-6.md), which was
sealed when the Ф6 gate closed on 2026-11-29. File structure follows the
**one-phase-per-file** rule in
[`../documentation-rules.md §2`](../documentation-rules.md#2-file-format-and-naming):
this file covers **Ф7 (localization)** and only Ф7.

**Phases in this file:**

- **Ф7 — Localization.** App UI localization, language selection, system
  language fallback, and the adventure string catalog/export work
  defined by L1–L4, L6 and L8.base. Planning only at this point.

## File boundary

Read this file **from the bottom** to see what is currently in progress.
Entry format is the same as in
[`progress-log.md`](./progress-log.md#entry-format).

---

- **2026-11-29 · Ф7 planning opened**

  Ф6 is closed and its log is sealed. Ф7 remains planning-only: no
  implementation, resource migration or checklist status changes yet.
  The next step is a per-item review of the Ф7 rows in
  `checklist-tracker.md`.

  **What was NOT done:** no code, resources, tests or localization
  changes.

---

- **2026-11-29 · Ф7A.1a localization inventory draft**

  **What changed (1 file).**

  1. `docs/localization-inventory.md` — new draft inventory: 586 string
     resources, 9 plurals, 90 format strings, 34 duplicate-value groups,
     no `translatable=false`, no `values-ru`/`values-en`; hardcoded
     Compose/debug UI, generated content, log-viewer UI, diagnostic
     payload and technical literals separated; full string-key appendix.

  **Findings.** 50 `Logger.log` calls across 13 files, 8 still Russian;
  log-viewer `logs_*` UI must be translated; the author-facing debug
  panel has 35 hardcoded literal occurrences (28 unique: 27 text + `×`
  glyph); `values/` is currently Russian; ordering is grouped but not
  deterministic.

  **What was NOT done.** No extraction, resource move, translation,
  ordering or `translatable=false` decision. No code or tests changed.
  Inventory is pending owner review before Ф7A.1b.

---

- **2026-11-29 · Ф7A.1a–1b accepted**

  Inventory reviewed. The author-facing debug panel is confirmed for
  translation (27 unique text strings; `×` is a glyph). The
  `translatable=false` list is fixed at 13 resource IDs: `app_name`,
  `action_global_menu_symbol`, `icon_plus`, three HUD format strings,
  four contrast badge/format strings, and three format/technical labels.
  No attributes applied yet.

  Ф7A.1a → `☑`; Ф7A.1b → `☑`. Next: Ф7A.1c extraction.

---

- **2026-11-29 · Ф7A.1c extraction, packages 1–2**

  **Package 1.** Extracted the author-facing debug panel (27 unique text
  values, reusing `dialog_ok`/`dialog_cancel`/`dialog_apply`) and the 12
  theme-editor color-token labels into `strings.xml`.

  **Package 2.** Normalized the remaining Russian diagnostic
  `Logger.log` payloads to English; extracted project defaults and copy
  suffix, theme-editor state/error messages, reader story-end, scene-not-
  found, slot errors and progress-read fallback, and `Logger.getLogContent`
  UI errors. Applied the 13 approved `translatable=false` attributes.

  **Verified:** `:app:compileDebugKotlin` successful; unit **175/175**;
  lint **0 errors / 7 warnings** (existing unused-resource warnings).
  No emulator/device UI pass was run in this step.

  Slot/progress dialogs now show localized generic messages while full
  exception details stay in English diagnostics.

  **Remaining before 1c acceptance:** technical glyphs/placeholders
  (`×`, `↻`, `▶`, `▾`, `%`-examples, `#RRGGBB`) are intentionally not
  resources; parser/exception detail text still needs a final review for
  user-visible mixing. No translation, ordering, `values-ru`, plurals or
  locale switch yet. `Ф7A.1c` is `◐` pending review.

---

- **2026-11-29 · Ф7A.1c verified and accepted**

  Technical review complete. Extracted the remaining glyph/code hints as
  `translatable=false` resources: delete `×`, dropdown `▾`, rebuild `↻`,
  preview `▶`, `#RRGGBB`, `min`, `max`, `use_item`, `itemId > 0`.
  Replaced the empty StoryStats spacer with a real `Spacer`.

  Parser/exception review: theme parser errors are English technical
  text; slot/progress user-facing errors use localized generic messages;
  raw exception details remain English diagnostics. Debug-panel text and
  log-viewer UI are resources. Preview-only theme labels are not runtime.

  **Verified:** unit **175/175**; lint **0 errors / 7 warnings** (existing
  unused resources); `:app:compileDebugKotlin` successful. Resources:
  **650 strings + 9 plurals, 22 `translatable=false`**.

  Ф7A.1c → `☑`. Next: Ф7A.1d hard ordering.

---

- **2026-11-29 · Ф7A.1d hard string order**

  Reordered `values/strings.xml` into 14 fixed sections:
  shared, dialogs, menu, library/projects, reader/debug, statistics,
  settings, theme, editor, setup, logs, services/import, technical
  `translatable=false`, plurals. Keys are alphabetical inside each
  section; plurals are last.

  Added `StringResourceOrderTest` to enforce section order, alphabetical
  keys, one-section membership, technical placement and plurals-last.
  A one-off generator verified the string/plural counts and that all
  values and key names were preserved.

  **Verified:** unit **176/176** (including validator); lint **0 errors /
  7 existing warnings**; **650 strings + 9 plurals, 22
  `translatable=false`**.

  Ф7A.1d → `☑`. Next: Ф7A.1e English default + `values-ru`.

---

- **2026-11-29 · Ф7A.1e.1–1e.3 localization split**

  Created `values-ru/strings.xml` from the Russian source: **628
  translatable strings + 9 plurals**, no `translatable=false`, no
  `values-en`. Key parity with the English default is 628/628.

  Translated default sections 01–08 to English: 185 strings in
  shared/dialogs/menu/library/reader/debug and 103 in
  statistics/settings/theme. Placeholders were checked by the apply
  script. `values-ru` was not modified by these translations.

  Remaining: section 09 (editor/help/subroutines/templates), sections
  10–14, plurals and final QA. `Ф7A.1e.1–1e.3` → `☑`; `1e.4` is next.

---

- **2026-11-29 · Ф7A.1e English default + values-ru complete**

  Translated the remaining default sections: editor UI, help,
  subroutines, templates, validation, setup, logs, services and
  plurals. English plurals use `one`/`other`; Russian `values-ru` keeps
  `one`/`few`/`many`/`other`.

  Removed dead resources reported by lint: `dialog_yes`,
  `reader_choice_disabled`, `reader_error_compile_fmt`,
  `reader_error_no_adventure_data`, `reader_error_parse_fmt`,
  `editor_scene_text_expand`, `editor_title_untitled`. Removed the
  ineffective typography suppression and reworded the two template-ID
  hints to avoid false-positive dash warnings.

  **Final state:** `values/` = English default, **643 strings + 9
  plurals** (621 translatable, 22 `translatable=false`); `values-ru/` =
  **621 strings + 9 plurals**; no `values-en`; key parity 621/621;
  placeholders match; no Russian translatable strings in default.

  Added `StringResourceParityTest` (keys/placeholders/plurals/locale
  integrity). Unit **178/178**; lint **no new issues**; `assembleDebug`
  successful. `Ф7A.1e.1–1e.6` → `☑`. Next: Ф7A.1f plurals cleanup.

---

- **2026-11-29 · Ф7A.1f plurals cleanup**

  Deleted `utils/PluralHelper.kt` and removed every
  `ruQuantityString`/`ruResources` call. Step-counter notification,
  editor `pluralWithNumber`, and statistics now call
  `resources.getQuantityString(...)`, so Android selects the active
  locale's plural rules.

  Kept the nine plural resources (they are used by editor/statistics).
  English uses `one`/`other`; Russian keeps `one`/`few`/`many`/`other`.
  Statistics now reads `LocalResources.current` instead of
  `LocalContext.current.resources`, fixing the configuration-aware lint
  warning.

  Updated `docs/i18n-policy.md` to the current English-default policy and
  removed references to the deleted helper. Unit **178/178**; lint **no
  new issues**; `assembleDebug` successful. `Ф7A.1f` → `☑`.

  Next: `Ф7A.2` locale-aware dates/numbers and remaining static locale
  review.

---

- **2026-11-29 · Ф7A.2 locale-aware formatting**

  `formatInt(n, locale)` now uses `NumberFormat` with the supplied locale;
  `pluralWithNumber` reads the active configuration locale. Story stats
  numbers use `LocalLocale`.

  Editor draft-restore, project list and reader slot timestamps now use
  `DateFormat.getDateTimeInstance(..., locale)` with `LocalLocale` or the
  active context configuration. Statistics already used localized
  date/number formats.

  Removed all `Locale.getDefault` and `SimpleDateFormat` call sites.
  Remaining `Locale.ROOT`/`Locale.US`/ISO formats are intentional:
  storage keys, log timestamps and machine-readable validation output.

  Added `LocaleFormattingTest` for EN/RU grouping. Unit **179/179**; lint
  **no new issues**; `assembleDebug` successful. `Ф7A.2` → `☑`.

  Next: `Ф7A.3a` locale resolution, `locales_config` and AppCompat
  persistence.

---

- **2026-11-29 · Ф7A.3a locale foundation**

  Added `res/xml/locales_config.xml` (`en`, `ru`), manifest
  `android:localeConfig` with API 33 target annotation, and the
  AppCompat `AppLocalesMetadataHolderService` with
  `autoStoreLocales=true`.

  Added `SupportedLanguage`, pure `LocaleResolver`, and
  `LocaleController` (`system` = empty override, unsupported → English,
  explicit selection independent of system locale). Labels for English
  and Russian are resources.

  Added `LocaleResolverTest` and `LocaleConfigTest`: resolver matrix,
  language fallback, config ↔ registry parity. Unit **187/187**; lint
  **no new issues**; `assembleDebug` successful.

  `Ф7A.3a.1`/`3a.2` → `☑`; `3a.3` → `◐`: API 26/33 persistence and
  process-death checks still require device/emulator validation before
  `3b`.
---

- **2026-11-29 · Ф7A.3a.3 API 35 device check**

  Physical RMX3830, Android 15 / API 35. Installed the debug APK and used
  `adb shell cmd locale set-app-locales com.myapp.adventure --locales ru`.
  UI dump showed Russian menu labels; `force-stop` + relaunch kept
  `[ru]`. Clearing app locales (system mode) restored English on the
  `en-RU` system locale.

  Unit resolver/config tests and API 35 persistence pass. API 26–32
  AutoStore backport is still unverified: no AVD/system image is
  installed. `3a.3` remains `◐`.
---

- **2026-11-29 · Ф7A.3a.3 API 26 persistence verified**

  Installed the Android SDK command-line tools and API 26 Google APIs
  x86_64 image, created `Adventure_API_26` (Pixel, Android 8.0), and
  booted it with WHPX.

  `LocaleControllerInstrumentedTest` launches `MainActivity` and verifies
  AppCompat set/get on API 26. A seed run leaves `ru`, `force-stop`
  kills the process, and `LocalePersistenceInstrumentedTest` launches the
  activity again and confirms `[ru]`; it then clears to system. The
  opt-in probe is skipped in the normal suite via an instrumentation
  argument.

  API 35 shell check (set ru, force-stop/relaunch, clear to system) and
  API 26 instrumentation both pass. `Ф7A.3a.3` → `☑`; `3b` is next.
---

- **2026-11-29 · Ф7A.3b language dropdown implemented**

  Added a Language section in Settings using the existing
  OutlinedButton/DropdownMenu pattern. Options are System
  (resolved system language), English and Русский; selected item uses a
  radio indicator. Labels are endonyms; System is localized.

  Selecting an option calls `LocaleController` and lets AppCompat
  recreate the Activity. API 35 check: selecting Русский recreated the
  screen and stayed in Settings with `[ru]`; selecting System cleared the
  override (`[]`) and returned to English. System label now uses
  `LocaleManager.getSystemLocales()` on API 33+ and
  `LocaleList.getDefault()` on older APIs, so it shows the actual system
  language rather than the app override.

  Unit **187/187**; lint **no new issues**; debug APK built. `3b` is
  `◐` pending editor-draft/app-label/notification checks.
---

- **2026-11-29 · Ф7A.3b notification channel check**

  Found the existing foreground-notification channel still named in
  Russian while the app was using English. Added
  `StepCounterNotifications.ensureChannel(...)` and call it from both
  `MainActivity` and `StepCounterService`, so the channel name follows the
  active locale on every launch/recreate.

  Verified on the API 35 phone via `dumpsys notification`: channel changed
  `Шагомер` → `Step counter` when switching to system/English, and back to
  `Шагомер` under `ru`. Notification title follows too.

  App label is `app_name` with `translatable=false` (“Adventure”), so it is
  intentionally language-neutral. Editor-draft preservation still needs an
  interactive check in the user's project; `3b` remains `◐`.
---

- **2026-11-29 · Ф7A.3b accepted**

  User confirmed all remaining checks: editor draft survives language
  switching, TalkBack/D-pad dropdown works, and both locales look correct
  on phone/tablet. Notification channel/title and Settings recreation were
  verified earlier. `Ф7A.3b` → `☑`.

  Next: `Ф7A.4` full 7A test matrix and gate.
---

- **2026-11-29 · Ф7A.4a static/unit guards**

  Added `ComposeHardcodedStringTest`: scans runtime UI sources for literal
  `Text`, `contentDescription`, labels, titles and placeholders. Preview-
  only theme labels and interpolated dynamic labels are explicitly
  exempted.

  Existing guards pass: resource order, EN/RU parity/placeholders,
  locale resolver/config/format, and the new Compose scan. Unit
  **188/188**; lint **0 warnings**; `assembleDebug` successful.
  `Ф7A.4a` → `☑`. Next: `4b` runtime/API matrix.
---

- **2026-11-29 · Ф7A.4b runtime/API matrix**

  Added `PluralResourcesInstrumentedTest`. API 26: locale controller 1/1,
  plural rules 2/2. API 35: plural rules 2/2; AppCompat backport probes
  are SDK-scoped to API 32 and skipped on newer releases.

  API 35 manual matrix: system/English/Russian switch, Settings
  recreation, Russian UI, System override clear, notification channel
  (`Шагомер`/`Step counter`) and title. App label is intentionally
  language-neutral. Unsupported-system fallback is covered by
  `LocaleResolverTest`.

  `Ф7A.4b` → `☑`; next `4c` manual acceptance/report (gate after 7A.5).
---

- **2026-11-29 · Ф7A.4c acceptance matrix**

  | Check | Evidence | Result |
  |---|---|---|
  | Unit/static guards | 188 unit tests, lint 0 warnings | PASS |
  | API 26 locale controller | instrumentation, 1/1 | PASS |
  | API 26 plurals | instrumentation, 2/2 | PASS |
  | API 35 plurals | instrumentation, 2/2 | PASS |
  | API 35 language UI | dropdown System/English/Русский | PASS |
  | Settings recreation | stayed in Settings after switch | PASS |
  | System override clear | `[]` + English fallback | PASS |
  | Process death | API 26 probe; API 35 force-stop | PASS |
  | Notification channel/title | `Шагомер` ↔ `Step counter` | PASS |
  | App label | `Adventure`, intentionally language-neutral | PASS |
  | Draft preservation | user-confirmed | PASS |
  | TalkBack/D-pad | user-confirmed | PASS |
  | Phone/tablet visuals | user-confirmed | PASS |

  Unsupported-system selection is covered by resolver tests; no separate
  system-language device switch was required. `Ф7A.4c` → `☑`. The 7A gate
  closes after `7A.5` documentation.
---

- **2026-11-29 · Ф7A.5 localization docs stable**

  Added [`docs/localization.md`](../localization.md) as the stable app
  localization guide: resource layout, language selection, fallback,
  ordering/plurals, testing and the add-language runbook. Linked it from
  `docs/index.md`; updated `docs/i18n-policy.md`.

  **Gate 7A closed 2026-11-29.** All 7A tasks are `☑`, unit/static
  guards pass, API 26/35 runtime matrix and manual acceptance are
  recorded. Adventure-content localization (7B) is still pending, so
  **log 7 remains open and is not sealed**.
---

- **2026-11-29 · 7B plan recorded**

  Replaced the old F7B.1–F7B.7 outline with the approved structure:
  `7B.0a–f` planning, `7B.1` IDs/extraction, `7B.2` sidecar catalogs,
  `7B.3` card/reader language selection, `7B.4a–e` translation editor,
  `7B.5` XLIFF 2.2, `7B.6` tests + test-adventure rework, `7B.7` docs/gate.

  Decisions recorded: sidecar catalogs with `source_hash`; no full quest
  copies; empty translation is an error; missing falls back to source;
  XLIFF 2.2 core is canonical (PGS reserved for L5); no legacy migration
  beyond the test adventure. No code changes.
---

- **2026-11-29 · 7B.0a storage decisions**

  Added draft [`docs/quest-localization.md`](../quest-localization.md)
  with the approved storage model: `quest.json` source, sidecar
  `localization.json`, `locales/<tag>.json`, BCP-47 tags, scan-based
  locale discovery, no full quest copies, optional metadata for
  read-only quests, and test-adventure source `ru` reworked in 7B.6.

  `Ф7B.0a` → `☑`. Next: `0b` StringId/catalog schema.
---

- **2026-11-29 · 7B.0b ID/catalog decisions**

  Recorded the ID model in [`docs/quest-localization.md`](../quest-localization.md):

  - scene IDs: safe slug `[a-z][a-z0-9_-]{0,63}`;
  - choice IDs: local immutable `c[a-z0-9]{4}` (`c7f3k` style), persisted;
  - `StringId` dotted path, no escaping;
  - explicit `ids_frozen` consent; global refactor before freeze;
  - catalog `entries` with `text` + `source_hash` (SHA-256, CRLF/trim);
  - exact translated fields and exclusions documented.

  `Ф7B.0b` → `☑`. Next: `0c` fallback/stale/validation rules.
---

- **2026-11-29 · 7B.0c fallback/validation decisions**

  Ratified statuses `MISSING/CURRENT/STALE/UNVERIFIED/EMPTY/ORPHAN/INVALID`,
  per-key fallback (translation → source → UI default), stale/unverified
  translations shown with warnings, empty as error with source fallback,
  orphan retention, catalog-level rejection, and `CURRENT`-only progress.

  `Ф7B.0c` → `☑`. Next: `0d` quest-card language selection.
---

- **2026-11-29 · 7B.0d quest-card language selection**

  Recorded default app-language/source policy, per-quest override storage,
  dropdown options (Same as app / Original / catalogs with progress),
  incomplete-catalog fallback and reader content-locale handoff. App UI
  locale remains independent from content language.

  `Ф7B.0d` → `☑`. Next: `0e` translation-editor UX.
---

- **2026-11-29 · 7B.0e translation-editor UX**

  Recorded the editor contract: separate screen/toolbar, master-detail,
  source-readonly/target editor, structural translation order, status
  filters/progress, copy/jump, external `ACTION_PROCESS_TEXT` via Activity
  Result with confirmation/undo and help dialog, autosave/conflict
  handling, optional two-pane layout (default off), D-pad/TalkBack.

  Split `7B.4a–e` into `4a–g`: data/session, persistence/autosave,
  screen/toolbar/languages, list/order/filters, detail editor, Translate/
  help, responsive/a11y/tests. `Ф7B.0e` → `☑`. Next: `0f` XLIFF/acceptance.
---

- **2026-11-30 · 7B.0f XLIFF/acceptance decisions**

  Recorded XLIFF 2.2 as canonical: core namespace 2.0, one file per quest,
  `unit id = StringId`, source/target snapshots, notes context, one
  `translated` state plus stale note, source-derived stale detection,
  core XSD + semantic validation, import preview, PGS deferred, PO Nice.
  Acceptance matrix documented.

  All `7B.0a–f` planning steps are `☑`. Next: implementation `7B.1`.
---

- **2026-11-30 · 7B implementation plan split**

  Split the implementation rows for reviewability:
  `7B.1a/1b` IDs/extraction; `7B.2a/2b` source metadata/catalogs;
  `7B.3a/3b` card/reader; `7B.4a–g` editor; `7B.5a/5b` XLIFF
  export/import; `7B.6a–c` tests/device/test adventure; `7B.7` docs/gate.

  Added missing coverage: source-locale lifecycle, add/remove target
  languages, card progress, orphan cleanup, target undo, XLIFF import
  preview, large-catalog performance and expanded test matrix.

  `7B.0f` → `☑`; all 7B.0 planning is complete. No code changes.
---

- **2026-11-30 · 7B.1a.1 persisted choice-ID model**

  Split `7B.1a` into `1a.1` (model/wire), `1a.2` (generation/migration)
  and `1a.3` (freeze/global refactor). Implemented `1a.1`:

  - app `Choice` now reads/writes `choices[].id` (nullable for legacy);
  - `EditorChoice` carries the persisted ID separately from its session
    `uid`, and `deepCopy` preserves it;
  - load, save, draft and IR mapping keep the ID, with the old
    index-based value only as a temporary fallback for blank IDs.

  `:app:compileDebugKotlin` is successful; full app unit suite is
  **194/194** with no failures; `lintDebug` reports no new issues.
  `ChoiceIdSerializationTest` covers wire round-trip, legacy absence and
  editor-draft/deep-copy retention. `EditorChoiceIdSaveTest` exercises
  the real editor path with a fake SAF provider: `saveAdventureToFile`
  followed by `loadAdventureFromUri` keeps `choices[].id`, and the IR
  build uses it.

  `7B.1a.1` → `☑`. Next: `1a.2` ID generation and legacy migration.
---

- **2026-11-30 · 7B.1a.2 ID generation and legacy migration**

  Added `EditorIdRules` with the canonical scene grammar
  `[a-z][a-z0-9_-]{0,63}` and local choice IDs `c[a-z0-9]{4}`:

  - scene slugs are prefixed when needed, capped at 64 chars, and
    collision-suffixed without exceeding the limit;
  - new hand-written and template choices get unique IDs; editing or
    reordering choices leaves them unchanged;
  - loading validates scene/choice IDs, migrates legacy or duplicate IDs,
    and updates `next_scene`, `merge_sources` and template targets;
  - save-time freezing now assigns missing/invalid choice IDs and handles
    untitled auto scenes.

  Added `EditorIdRulesTest` and expanded `EditorChoiceIdSaveTest` with
  legacy load→save→load, template, reorder, collision, untitled-scene and
  rename-before-freeze coverage. Full app unit suite is **203/203**;
  `lintDebug` has no new issues.

  `7B.1a.2` → `☑`. Next: `1a.3` freeze/global refactor.
---

- **2026-11-30 · 7B.1a.3a freeze policy/refactor core**

  Split `1a.3` into `1a.3a` (core) and `1a.3b` (persistence/consent).
  Implemented `1a.3a`:

  - added `idsFrozen` and `idsNeedSave` to editor state, preserved in
    editor drafts; loading migrated IDs sets `idsNeedSave` without
    marking the file dirty or auto-saving;
  - `idsFrozen` guards scene freeze/rebuild/preview; ordinary save no
    longer turns on global freeze;
  - one simultaneous `applySceneIdRenames` helper updates
    `next_scene`, `merge_sources` and template targets; the derived start
    is mapped separately during load. It is shared by freeze, rebuild and
    load migration;
  - saving to file clears `idsNeedSave`.

  Added coverage for freeze guards, simultaneous rename collisions,
  template targets, clean legacy load, draft migration and draft flag
  round-trip. Full app unit suite is **207/207**; `lintDebug` has no new
  issues.

  `7B.1a.3a` → `☑`. `1a.3b` waits for `2a`; `1b` remains independent.
---

- **2026-11-30 · 7B.1b StringId and IR string extraction**

  Added `com.myapp.adventure.engine.i18n.StringId` with the canonical
  keys for adventure title/description, chapter/scene/choice/death/tag
  units. Added `extractStrings(ir)` returning `ExtractedString(id, text)`
  in structural order: metadata, chapters/scenes/choices, death, tags.

  Extraction omits blank source text, does not mutate the IR, and excludes
  author, IDs, conditions/effects, choice-template text, subroutine data
  and HUD/app strings. Tests cover complete composition, stable keys after
  text edits, exact key construction and blank suppression.

  Engine suite: **390/390**; app suite: **207/207**; no new lint issues.

  `7B.1b` → `☑`. Next: `2a` source metadata; `1a.3b` then unblocks.
---

- **2026-11-30 · 7B.2a.1 localization metadata model/codec**

  Split `2a` into `2a.1` (model/validation/codec) and `2a.2` (SAF
  lifecycle). Implemented `2a.1`:

  - `LocalizationMetadata` with required canonical source locale and
    optional `ids_frozen`;
  - BCP-47 canonicalization and path-safety validation;
  - source display label and source-change helper;
  - JSON encode/decode with `Loaded/Missing/Invalid/UnsupportedVersion`
    results and explicit error reasons.

  Tests cover round-trip, canonicalization, path traversal rejection,
  source changes, labels, malformed/unsupported metadata and invalid
  `ids_frozen`. App suite: **214/214**; `lintDebug` no new issues.

  `7B.2a.1` → `☑`. Next: `2a.2` SAF read/create/update lifecycle.
---

- **2026-11-30 · 7B.2a.2 SAF localization metadata lifecycle**

  Added `QuestStorage` sidecar APIs for `localization.json`:
  read, create-or-overwrite, locate and delete. Added
  `LocalizationMetadataStore`:

  - `load` returns `Missing` for an absent file, and
    `Invalid`/`UnsupportedVersion` for bad metadata;
  - `create` refuses to overwrite existing metadata and rejects invalid
    source tags;
  - `updateSource` preserves `ids_frozen`;
  - `updateIdsFrozen` changes only editable metadata;
  - all writes serialize the full metadata JSON in one stream.

  Robolectric SAF tests cover missing metadata, create/load round-trip,
  source/freeze updates, overwrite protection, invalid source and
  malformed/unsupported files. App suite: **220/220**; `lintDebug` no new
  issues.

  `7B.2a.2` → `☑`. `2b` and `1a.3b` are now unblocked.
---

- **2026-11-30 · 7B.1a.3b.1 persisted freeze session**

  Split `1a.3b` into `1a.3b.1` (session) and `1a.3b.2`
  (consent/UI gates). Implemented `1a.3b.1`:

  - opening a quest reads `localization.json` and applies `ids_frozen`;
  - when frozen, scene migration and choice-ID migration are skipped, so
    IDs are not changed behind the metadata contract;
  - missing, malformed or unsupported metadata keeps localization
    read-only fallback and does not block opening the quest;
  - non-frozen legacy files continue to migrate and set `idsNeedSave`.

  Added `IdFreezePersistenceTest` for frozen/no-migration, non-frozen
  migration and malformed-metadata fallback. App suite: **223/223**;
  `lintDebug` no new issues.

  `7B.1a.3b.1` → `☑`. Next: `1a.3b.2` consent banner/save gates.
---

- **2026-11-30 · 7B.1a.3b.2a/b freeze gate and editor banner**

  No translation screen exists yet, so `1a.3b.2` was split instead of
  creating a premature screen:

  - `2a`: `localizationIdGate` reports Save/Source/Invalid/Unsupported/
    NeedsFreeze/Ready; `freezeLocalizationIds` requires explicit consent,
    saves the quest first, then writes `ids_frozen` and updates editor
    state;
  - `2b`: the main editor shows an `idsNeedSave` banner with a Save-file
    action; EN/RU strings added;
  - `2c`: freeze-consent dialog/entry moves into the future translation
    editor (`4c`).

  Tests cover consent refusal, save-before-freeze, source-pending
  behavior, metadata write and gate transitions. App suite: **224/224**;
  `lintDebug` no new issues.

  `7B.1a.3b.2a`/`2b` → `☑`. Next: `2b`; `1a.3b.2c` waits for `4c`.
---

- **2026-11-30 · 7B.2b sidecar catalogs**

  Split `2b` and implemented all three layers:

  - `2b.1`: `LocalizationCatalog`/`CatalogEntry`, SHA-256 source hash with
    CRLF→LF and outer trim, sorted JSON keys, `StringId` key validation,
    duplicate-key detection and catalog-level diagnostics;
  - `2b.2`: `resolveCatalog` for MISSING/CURRENT/STALE/UNVERIFIED/EMPTY/
    ORPHAN/INVALID, per-key source fallback and current-only progress;
  - `2b.3`: SAF `locales/<tag>.json` discovery/read/write/delete and
    source/target/locale validation; missing catalog falls back cleanly.

  Added codec/hash, resolution/fallback and SAF round-trip tests. App
  suite: **236/236**; engine suite **391/391**; `lintDebug` no new issues.

  `7B.2b.1–2b.3` → `☑`. Next: `3a` card language selector; `4c` later
  delivers `1a.3b.2c` consent UI.
---

- **2026-11-30 · 7B.3a.1 content-language preference/resolver**

  Split `3a` into preference/resolver (`3a.1`), options/progress
  (`3a.2`) and card UI (`3a.3`). Implemented `3a.1`:

  - `SameAsApp` / `Original` / specific locale selection per quest;
  - SharedPreferences storage keyed by quest folder id, so selection
    survives process death;
  - default resolves app locale only when its catalog exists, otherwise
    source;
  - deleted, invalid or source-equal catalog selections fall back and
    request clearing the stale override;
  - source-tag display labels via BCP-47 display names.

  Unit/Robolectric tests cover defaults, original/catalog choices,
  deleted-catalog fallback, canonical storage, clearing and labels. App
  suite: **242/242**; `lintDebug` no new issues.

  `7B.3a.1` → `☑`. Next: `3a.2` language options/progress.
