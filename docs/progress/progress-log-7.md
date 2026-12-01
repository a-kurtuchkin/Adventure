# Progress log вЂ” Р¤7 onward

Chronological, append-only. Each entry: date + task ID + short result +
verification. This is the **single source of truth** for "what is done".

Continuation from [`progress-log-6.md`](./progress-log-6.md), which was
sealed when the Р¤6 gate closed on 2026-11-29. File structure follows the
**one-phase-per-file** rule in
[`../documentation-rules.md В§2`](../documentation-rules.md#2-file-format-and-naming):
this file covers **Р¤7 (localization)** and only Р¤7.

**Phases in this file:**

- **Р¤7 вЂ” Localization.** App UI localization, language selection, system
  language fallback, and the adventure string catalog/export work
  defined by L1вЂ“L4, L6 and L8.base. Planning only at this point.

## File boundary

Read this file **from the bottom** to see what is currently in progress.
Entry format is the same as in
[`progress-log.md`](./progress-log.md#entry-format).

---

- **2026-11-29 В· Р¤7 planning opened**

  Р¤6 is closed and its log is sealed. Р¤7 remains planning-only: no
  implementation, resource migration or checklist status changes yet.
  The next step is a per-item review of the Р¤7 rows in
  `checklist-tracker.md`.

  **What was NOT done:** no code, resources, tests or localization
  changes.

---

- **2026-11-29 В· Р¤7A.1a localization inventory draft**

  **What changed (1 file).**

  1. `docs/localization-inventory.md` вЂ” new draft inventory: 586 string
     resources, 9 plurals, 90 format strings, 34 duplicate-value groups,
     no `translatable=false`, no `values-ru`/`values-en`; hardcoded
     Compose/debug UI, generated content, log-viewer UI, diagnostic
     payload and technical literals separated; full string-key appendix.

  **Findings.** 50 `Logger.log` calls across 13 files, 8 still Russian;
  log-viewer `logs_*` UI must be translated; the author-facing debug
  panel has 35 hardcoded literal occurrences (28 unique: 27 text + `Г—`
  glyph); `values/` is currently Russian; ordering is grouped but not
  deterministic.

  **What was NOT done.** No extraction, resource move, translation,
  ordering or `translatable=false` decision. No code or tests changed.
  Inventory is pending owner review before Р¤7A.1b.

---

- **2026-11-29 В· Р¤7A.1aвЂ“1b accepted**

  Inventory reviewed. The author-facing debug panel is confirmed for
  translation (27 unique text strings; `Г—` is a glyph). The
  `translatable=false` list is fixed at 13 resource IDs: `app_name`,
  `action_global_menu_symbol`, `icon_plus`, three HUD format strings,
  four contrast badge/format strings, and three format/technical labels.
  No attributes applied yet.

  Р¤7A.1a в†’ `в‘`; Р¤7A.1b в†’ `в‘`. Next: Р¤7A.1c extraction.

---

- **2026-11-29 В· Р¤7A.1c extraction, packages 1вЂ“2**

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
  (`Г—`, `в†»`, `в–¶`, `в–ѕ`, `%`-examples, `#RRGGBB`) are intentionally not
  resources; parser/exception detail text still needs a final review for
  user-visible mixing. No translation, ordering, `values-ru`, plurals or
  locale switch yet. `Р¤7A.1c` is `в—ђ` pending review.

---

- **2026-11-29 В· Р¤7A.1c verified and accepted**

  Technical review complete. Extracted the remaining glyph/code hints as
  `translatable=false` resources: delete `Г—`, dropdown `в–ѕ`, rebuild `в†»`,
  preview `в–¶`, `#RRGGBB`, `min`, `max`, `use_item`, `itemId > 0`.
  Replaced the empty StoryStats spacer with a real `Spacer`.

  Parser/exception review: theme parser errors are English technical
  text; slot/progress user-facing errors use localized generic messages;
  raw exception details remain English diagnostics. Debug-panel text and
  log-viewer UI are resources. Preview-only theme labels are not runtime.

  **Verified:** unit **175/175**; lint **0 errors / 7 warnings** (existing
  unused resources); `:app:compileDebugKotlin` successful. Resources:
  **650 strings + 9 plurals, 22 `translatable=false`**.

  Р¤7A.1c в†’ `в‘`. Next: Р¤7A.1d hard ordering.

---

- **2026-11-29 В· Р¤7A.1d hard string order**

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

  Р¤7A.1d в†’ `в‘`. Next: Р¤7A.1e English default + `values-ru`.

---

- **2026-11-29 В· Р¤7A.1e.1вЂ“1e.3 localization split**

  Created `values-ru/strings.xml` from the Russian source: **628
  translatable strings + 9 plurals**, no `translatable=false`, no
  `values-en`. Key parity with the English default is 628/628.

  Translated default sections 01вЂ“08 to English: 185 strings in
  shared/dialogs/menu/library/reader/debug and 103 in
  statistics/settings/theme. Placeholders were checked by the apply
  script. `values-ru` was not modified by these translations.

  Remaining: section 09 (editor/help/subroutines/templates), sections
  10вЂ“14, plurals and final QA. `Р¤7A.1e.1вЂ“1e.3` в†’ `в‘`; `1e.4` is next.

---

- **2026-11-29 В· Р¤7A.1e English default + values-ru complete**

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
  successful. `Р¤7A.1e.1вЂ“1e.6` в†’ `в‘`. Next: Р¤7A.1f plurals cleanup.

---

- **2026-11-29 В· Р¤7A.1f plurals cleanup**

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
  new issues**; `assembleDebug` successful. `Р¤7A.1f` в†’ `в‘`.

  Next: `Р¤7A.2` locale-aware dates/numbers and remaining static locale
  review.

---

- **2026-11-29 В· Р¤7A.2 locale-aware formatting**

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
  **no new issues**; `assembleDebug` successful. `Р¤7A.2` в†’ `в‘`.

  Next: `Р¤7A.3a` locale resolution, `locales_config` and AppCompat
  persistence.

---

- **2026-11-29 В· Р¤7A.3a locale foundation**

  Added `res/xml/locales_config.xml` (`en`, `ru`), manifest
  `android:localeConfig` with API 33 target annotation, and the
  AppCompat `AppLocalesMetadataHolderService` with
  `autoStoreLocales=true`.

  Added `SupportedLanguage`, pure `LocaleResolver`, and
  `LocaleController` (`system` = empty override, unsupported в†’ English,
  explicit selection independent of system locale). Labels for English
  and Russian are resources.

  Added `LocaleResolverTest` and `LocaleConfigTest`: resolver matrix,
  language fallback, config в†” registry parity. Unit **187/187**; lint
  **no new issues**; `assembleDebug` successful.

  `Р¤7A.3a.1`/`3a.2` в†’ `в‘`; `3a.3` в†’ `в—ђ`: API 26/33 persistence and
  process-death checks still require device/emulator validation before
  `3b`.
---

- **2026-11-29 В· Р¤7A.3a.3 API 35 device check**

  Physical RMX3830, Android 15 / API 35. Installed the debug APK and used
  `adb shell cmd locale set-app-locales com.myapp.adventure --locales ru`.
  UI dump showed Russian menu labels; `force-stop` + relaunch kept
  `[ru]`. Clearing app locales (system mode) restored English on the
  `en-RU` system locale.

  Unit resolver/config tests and API 35 persistence pass. API 26вЂ“32
  AutoStore backport is still unverified: no AVD/system image is
  installed. `3a.3` remains `в—ђ`.
---

- **2026-11-29 В· Р¤7A.3a.3 API 26 persistence verified**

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
  API 26 instrumentation both pass. `Р¤7A.3a.3` в†’ `в‘`; `3b` is next.
---

- **2026-11-29 В· Р¤7A.3b language dropdown implemented**

  Added a Language section in Settings using the existing
  OutlinedButton/DropdownMenu pattern. Options are System
  (resolved system language), English and Р СѓСЃСЃРєРёР№; selected item uses a
  radio indicator. Labels are endonyms; System is localized.

  Selecting an option calls `LocaleController` and lets AppCompat
  recreate the Activity. API 35 check: selecting Р СѓСЃСЃРєРёР№ recreated the
  screen and stayed in Settings with `[ru]`; selecting System cleared the
  override (`[]`) and returned to English. System label now uses
  `LocaleManager.getSystemLocales()` on API 33+ and
  `LocaleList.getDefault()` on older APIs, so it shows the actual system
  language rather than the app override.

  Unit **187/187**; lint **no new issues**; debug APK built. `3b` is
  `в—ђ` pending editor-draft/app-label/notification checks.
---

- **2026-11-29 В· Р¤7A.3b notification channel check**

  Found the existing foreground-notification channel still named in
  Russian while the app was using English. Added
  `StepCounterNotifications.ensureChannel(...)` and call it from both
  `MainActivity` and `StepCounterService`, so the channel name follows the
  active locale on every launch/recreate.

  Verified on the API 35 phone via `dumpsys notification`: channel changed
  `РЁР°РіРѕРјРµСЂ` в†’ `Step counter` when switching to system/English, and back to
  `РЁР°РіРѕРјРµСЂ` under `ru`. Notification title follows too.

  App label is `app_name` with `translatable=false` (вЂњAdventureвЂќ), so it is
  intentionally language-neutral. Editor-draft preservation still needs an
  interactive check in the user's project; `3b` remains `в—ђ`.
---

- **2026-11-29 В· Р¤7A.3b accepted**

  User confirmed all remaining checks: editor draft survives language
  switching, TalkBack/D-pad dropdown works, and both locales look correct
  on phone/tablet. Notification channel/title and Settings recreation were
  verified earlier. `Р¤7A.3b` в†’ `в‘`.

  Next: `Р¤7A.4` full 7A test matrix and gate.
---

- **2026-11-29 В· Р¤7A.4a static/unit guards**

  Added `ComposeHardcodedStringTest`: scans runtime UI sources for literal
  `Text`, `contentDescription`, labels, titles and placeholders. Preview-
  only theme labels and interpolated dynamic labels are explicitly
  exempted.

  Existing guards pass: resource order, EN/RU parity/placeholders,
  locale resolver/config/format, and the new Compose scan. Unit
  **188/188**; lint **0 warnings**; `assembleDebug` successful.
  `Р¤7A.4a` в†’ `в‘`. Next: `4b` runtime/API matrix.
---

- **2026-11-29 В· Р¤7A.4b runtime/API matrix**

  Added `PluralResourcesInstrumentedTest`. API 26: locale controller 1/1,
  plural rules 2/2. API 35: plural rules 2/2; AppCompat backport probes
  are SDK-scoped to API 32 and skipped on newer releases.

  API 35 manual matrix: system/English/Russian switch, Settings
  recreation, Russian UI, System override clear, notification channel
  (`РЁР°РіРѕРјРµСЂ`/`Step counter`) and title. App label is intentionally
  language-neutral. Unsupported-system fallback is covered by
  `LocaleResolverTest`.

  `Р¤7A.4b` в†’ `в‘`; next `4c` manual acceptance/report (gate after 7A.5).
---

- **2026-11-29 В· Р¤7A.4c acceptance matrix**

  | Check | Evidence | Result |
  |---|---|---|
  | Unit/static guards | 188 unit tests, lint 0 warnings | PASS |
  | API 26 locale controller | instrumentation, 1/1 | PASS |
  | API 26 plurals | instrumentation, 2/2 | PASS |
  | API 35 plurals | instrumentation, 2/2 | PASS |
  | API 35 language UI | dropdown System/English/Р СѓСЃСЃРєРёР№ | PASS |
  | Settings recreation | stayed in Settings after switch | PASS |
  | System override clear | `[]` + English fallback | PASS |
  | Process death | API 26 probe; API 35 force-stop | PASS |
  | Notification channel/title | `РЁР°РіРѕРјРµСЂ` в†” `Step counter` | PASS |
  | App label | `Adventure`, intentionally language-neutral | PASS |
  | Draft preservation | user-confirmed | PASS |
  | TalkBack/D-pad | user-confirmed | PASS |
  | Phone/tablet visuals | user-confirmed | PASS |

  Unsupported-system selection is covered by resolver tests; no separate
  system-language device switch was required. `Р¤7A.4c` в†’ `в‘`. The 7A gate
  closes after `7A.5` documentation.
---

- **2026-11-29 В· Р¤7A.5 localization docs stable**

  Added [`docs/localization.md`](../localization.md) as the stable app
  localization guide: resource layout, language selection, fallback,
  ordering/plurals, testing and the add-language runbook. Linked it from
  `docs/index.md`; updated `docs/i18n-policy.md`.

  **Gate 7A closed 2026-11-29.** All 7A tasks are `в‘`, unit/static
  guards pass, API 26/35 runtime matrix and manual acceptance are
  recorded. Adventure-content localization (7B) is still pending, so
  **log 7 remains open and is not sealed**.
---

- **2026-11-29 В· 7B plan recorded**

  Replaced the old F7B.1вЂ“F7B.7 outline with the approved structure:
  `7B.0aвЂ“f` planning, `7B.1` IDs/extraction, `7B.2` sidecar catalogs,
  `7B.3` card/reader language selection, `7B.4aвЂ“e` translation editor,
  `7B.5` XLIFF 2.2, `7B.6` tests + test-adventure rework, `7B.7` docs/gate.

  Decisions recorded: sidecar catalogs with `source_hash`; no full quest
  copies; empty translation is an error; missing falls back to source;
  XLIFF 2.2 core is canonical (PGS reserved for L5); no legacy migration
  beyond the test adventure. No code changes.
---

- **2026-11-29 В· 7B.0a storage decisions**

  Added draft [`docs/quest-localization.md`](../quest-localization.md)
  with the approved storage model: `quest.json` source, sidecar
  `localization.json`, `locales/<tag>.json`, BCP-47 tags, scan-based
  locale discovery, no full quest copies, optional metadata for
  read-only quests, and test-adventure source `ru` reworked in 7B.6.

  `Р¤7B.0a` в†’ `в‘`. Next: `0b` StringId/catalog schema.
---

- **2026-11-29 В· 7B.0b ID/catalog decisions**

  Recorded the ID model in [`docs/quest-localization.md`](../quest-localization.md):

  - scene IDs: safe slug `[a-z][a-z0-9_-]{0,63}`;
  - choice IDs: local immutable `c[a-z0-9]{4}` (`c7f3k` style), persisted;
  - `StringId` dotted path, no escaping;
  - explicit `ids_frozen` consent; global refactor before freeze;
  - catalog `entries` with `text` + `source_hash` (SHA-256, CRLF/trim);
  - exact translated fields and exclusions documented.

  `Р¤7B.0b` в†’ `в‘`. Next: `0c` fallback/stale/validation rules.
---

- **2026-11-29 В· 7B.0c fallback/validation decisions**

  Ratified statuses `MISSING/CURRENT/STALE/UNVERIFIED/EMPTY/ORPHAN/INVALID`,
  per-key fallback (translation в†’ source в†’ UI default), stale/unverified
  translations shown with warnings, empty as error with source fallback,
  orphan retention, catalog-level rejection, and `CURRENT`-only progress.

  `Р¤7B.0c` в†’ `в‘`. Next: `0d` quest-card language selection.
---

- **2026-11-29 В· 7B.0d quest-card language selection**

  Recorded default app-language/source policy, per-quest override storage,
  dropdown options (Same as app / Original / catalogs with progress),
  incomplete-catalog fallback and reader content-locale handoff. App UI
  locale remains independent from content language.

  `Р¤7B.0d` в†’ `в‘`. Next: `0e` translation-editor UX.
---

- **2026-11-29 В· 7B.0e translation-editor UX**

  Recorded the editor contract: separate screen/toolbar, master-detail,
  source-readonly/target editor, structural translation order, status
  filters/progress, copy/jump, external `ACTION_PROCESS_TEXT` via Activity
  Result with confirmation/undo and help dialog, autosave/conflict
  handling, optional two-pane layout (default off), D-pad/TalkBack.

  Split `7B.4aвЂ“e` into `4aвЂ“g`: data/session, persistence/autosave,
  screen/toolbar/languages, list/order/filters, detail editor, Translate/
  help, responsive/a11y/tests. `Р¤7B.0e` в†’ `в‘`. Next: `0f` XLIFF/acceptance.
---

- **2026-11-30 В· 7B.0f XLIFF/acceptance decisions**

  Recorded XLIFF 2.2 as canonical: core namespace 2.0, one file per quest,
  `unit id = StringId`, source/target snapshots, notes context, one
  `translated` state plus stale note, source-derived stale detection,
  core XSD + semantic validation, import preview, PGS deferred, PO Nice.
  Acceptance matrix documented.

  All `7B.0aвЂ“f` planning steps are `в‘`. Next: implementation `7B.1`.
---

- **2026-11-30 В· 7B implementation plan split**

  Split the implementation rows for reviewability:
  `7B.1a/1b` IDs/extraction; `7B.2a/2b` source metadata/catalogs;
  `7B.3a/3b` card/reader; `7B.4aвЂ“g` editor; `7B.5a/5b` XLIFF
  export/import; `7B.6aвЂ“c` tests/device/test adventure; `7B.7` docs/gate.

  Added missing coverage: source-locale lifecycle, add/remove target
  languages, card progress, orphan cleanup, target undo, XLIFF import
  preview, large-catalog performance and expanded test matrix.

  `7B.0f` в†’ `в‘`; all 7B.0 planning is complete. No code changes.
---

- **2026-11-30 В· 7B.1a.1 persisted choice-ID model**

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

  `7B.1a.1` в†’ `в‘`. Next: `1a.2` ID generation and legacy migration.
---

- **2026-11-30 В· 7B.1a.2 ID generation and legacy migration**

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
  legacy loadв†’saveв†’load, template, reorder, collision, untitled-scene and
  rename-before-freeze coverage. Full app unit suite is **203/203**;
  `lintDebug` has no new issues.

  `7B.1a.2` в†’ `в‘`. Next: `1a.3` freeze/global refactor.
---

- **2026-11-30 В· 7B.1a.3a freeze policy/refactor core**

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

  `7B.1a.3a` в†’ `в‘`. `1a.3b` waits for `2a`; `1b` remains independent.
---

- **2026-11-30 В· 7B.1b StringId and IR string extraction**

  Added `com.myapp.adventure.engine.i18n.StringId` with the canonical
  keys for adventure title/description, chapter/scene/choice/death/tag
  units. Added `extractStrings(ir)` returning `ExtractedString(id, text)`
  in structural order: metadata, chapters/scenes/choices, death, tags.

  Extraction omits blank source text, does not mutate the IR, and excludes
  author, IDs, conditions/effects, choice-template text, subroutine data
  and HUD/app strings. Tests cover complete composition, stable keys after
  text edits, exact key construction and blank suppression.

  Engine suite: **390/390**; app suite: **207/207**; no new lint issues.

  `7B.1b` в†’ `в‘`. Next: `2a` source metadata; `1a.3b` then unblocks.
---

- **2026-11-30 В· 7B.2a.1 localization metadata model/codec**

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

  `7B.2a.1` в†’ `в‘`. Next: `2a.2` SAF read/create/update lifecycle.
---

- **2026-11-30 В· 7B.2a.2 SAF localization metadata lifecycle**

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

  `7B.2a.2` в†’ `в‘`. `2b` and `1a.3b` are now unblocked.
---

- **2026-11-30 В· 7B.1a.3b.1 persisted freeze session**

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

  `7B.1a.3b.1` в†’ `в‘`. Next: `1a.3b.2` consent banner/save gates.
---

- **2026-11-30 В· 7B.1a.3b.2a/b freeze gate and editor banner**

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

  `7B.1a.3b.2a`/`2b` в†’ `в‘`. Next: `2b`; `1a.3b.2c` waits for `4c`.
---

- **2026-11-30 В· 7B.2b sidecar catalogs**

  Split `2b` and implemented all three layers:

  - `2b.1`: `LocalizationCatalog`/`CatalogEntry`, SHA-256 source hash with
    CRLFв†’LF and outer trim, sorted JSON keys, `StringId` key validation,
    duplicate-key detection and catalog-level diagnostics;
  - `2b.2`: `resolveCatalog` for MISSING/CURRENT/STALE/UNVERIFIED/EMPTY/
    ORPHAN/INVALID, per-key source fallback and current-only progress;
  - `2b.3`: SAF `locales/<tag>.json` discovery/read/write/delete and
    source/target/locale validation; missing catalog falls back cleanly.

  Added codec/hash, resolution/fallback and SAF round-trip tests. App
  suite: **236/236**; engine suite **391/391**; `lintDebug` no new issues.

  `7B.2b.1вЂ“2b.3` в†’ `в‘`. Next: `3a` card language selector; `4c` later
  delivers `1a.3b.2c` consent UI.
---

- **2026-11-30 В· 7B.3a.1 content-language preference/resolver**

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

  `7B.3a.1` в†’ `в‘`. Next: `3a.2` language options/progress.
---

- **2026-11-30 В· 7B.3a.2 language options/progress**

  Added `ContentLanguageOptionsLoader`:

  - builds Same-as-app, Original and every catalog option;
  - extracts source units from the IR for total/current progress;
  - reads source metadata and catalogs, marking
    SOURCE/AVAILABLE/INCOMPLETE/INVALID/UNSUPPORTED/MISSING;
  - keeps invalid catalogs visible without breaking option building;
  - clears a stale stored locale when the catalog is missing and
    resolves back to same-as-app;
  - handles app locale == source and app locale without a catalog.

  Tests cover progress/status, invalid catalog markers, app==source and
  deleted-catalog override clearing. App suite: **245/245**;
  `lintDebug` no new issues.

  `7B.3a.2` в†’ `в‘`. Next: `3a.3` card selector UI.
---

- **2026-11-30 В· 7B.3a.3a details language integration**

  Split `3a.3` into VM integration and card UI. Implemented `3a.3a`:

  - `AdventureDetailsUiState` carries language options and update state;
  - options load off the main thread after the adventure parses, without
    turning a catalog error into a card error;
  - selecting a language persists it by quest id and reloads options;
  - the details screen remains usable while options are unavailable.

  Added `AdventureDetailsViewModelTest` for load в†’ options в†’ select в†’
  persisted selection. App suite: **246/246**; `lintDebug` no new issues.

  `7B.3a.3a` в†’ `в‘`. Next: `3a.3b` dropdown/progress UI.
---

- **2026-11-30 В· 7B.3a.3b card language dropdown**

  Added the details-card text-language selector:

  - dropdown lists Same as app, Original and every catalog;
  - catalog rows show translated/total progress and
    invalid/unsupported/missing warnings;
  - invalid catalogs remain visible but explicitly state that source
    text is used;
  - selection uses the persisted VM path and disables while updating;
  - EN/RU strings and `LocalLocale`-aware language labels.

  Added a Compose test for selected label, progress, invalid marker and
  option selection. App suite: **247/247**; `lintDebug` no new issues.

  `7B.3a.3b` в†’ `в‘`; `3a` is complete. Next: `3b` reader localization.
---

- **2026-11-30 В· 7B.3b reader content localization**

  Added `localizeReaderAdventure`:

  - resolves the per-quest content language and catalog;
  - translates adventure/chapter/scene/choice/death/tag text by
    `StringId`, leaving UI locale untouched;
  - keeps source text per key for missing, empty or invalid entries;
  - shows stale/unverified translations while current entries win;
  - returns the original IR when the catalog is missing or broken.

  The reader initializes its visible `adventure` with this localized copy
  while compiling/executing against the original IDs. Tests cover
  translated keys, stale text, per-key fallback and invalid catalogs.
  App suite: **249/249**; `lintDebug` no new issues.

  `7B.3b` в†’ `в‘`; `3` is complete. Next: `4a` translation editor
  data/session.
---

- **2026-11-30 В· 7B.4a.1 translation units/session**

  Split `4a` into units/session and target-catalog lifecycle. Implemented
  `4a.1`:

  - extraction builds translation units in structural order with
    adventure/chapter/scene/choice/death/tag context;
  - source metadata and target catalog resolve per-unit
    CURRENT/STALE/UNVERIFIED/EMPTY/MISSING/ORPHAN;
  - missing target catalog still yields a usable empty session;
  - progress counts current/missing/stale/empty/unverified/orphans and
    current-only percentage;
  - missing/invalid source, invalid target, target==source and invalid
    catalog are diagnosed.

  Tests cover unit order/context, statuses, progress, missing catalog,
  orphan retention and validation errors. App suite: **254/254**;
  `lintDebug` no new issues.

  `7B.4a.1` в†’ `в‘`. Next: `4a.2` target catalog lifecycle.
---

- **2026-11-30 В· 7B.4a.2 target catalog lifecycle**

  Added `TranslationTargetCatalogManager`:

  - lists target catalogs excluding source;
  - creates empty `locales/<tag>.json` only with valid source metadata
    and `ids_frozen=true`;
  - rejects duplicate catalogs, invalid tags, source-as-target and
    missing/invalid source metadata;
  - selects a target by loading its session and deletes catalogs safely.

  Tests cover create/list/select/delete, duplicate rejection, freeze
  prerequisite and metadata/target validation. App suite: **257/257**;
  `lintDebug` no new issues.

  `7B.4a.2` в†’ `в‘`; `4a` is complete. Next: `4b` autosave/conflict.
---

- **2026-11-30 В· 7B.4b.1 conflict-safe catalog snapshots**

  Split `4b` into snapshot/save and autosave. Implemented `4b.1`:

  - `loadSnapshot` returns the decoded catalog plus a SHA-256 hash of the
    exact JSON bytes;
  - `saveIfUnchanged` requires the baseline hash (or no file for create)
    and returns `Conflict` for external edits, deletion or accidental
    overwrite;
  - successful saves return the new snapshot/hash;
  - existing force-save APIs remain for creation/import paths.

  Added conditional-save/conflict tests. App suite: **259/259**;
  `lintDebug` no new issues.

  `7B.4b.1` в†’ `в‘`. Next: `4b.2` dirty/autosave/back flush.
---

- **2026-11-30 В· 7B.4b.2 dirty/autosave/conflict resolution**

  Added `TranslationCatalogEditor`:

  - dirty state and 700 ms debounced autosave;
  - explicit `flush()` for blur/back and `cancelAutosave()`;
  - conflict state keeps edits dirty and stops silent retries;
  - `reload()` adopts the external snapshot, `overwrite()` explicitly
    force-saves local edits;
  - save success replaces baseline hash and clears dirty.

  Coroutine/Robolectric tests cover debounce boundaries, flush, conflict,
  reload and overwrite. App suite: **262/262**; `lintDebug` no new issues.

  `7B.4b.2` в†’ `в‘`; `4b` is complete. Next: `4c` translation editor
  screen/toolbar/languages.
---

- **2026-11-30 В· 7B.4c.1 translation editor entry/scaffold**

  Split `4c` into entry/scaffold and language/consent work. Implemented
  `4c.1`:

  - added `EditorDestination.Translation` and toolbar action; entering
    saves the quest first;
  - added typed `translation_editor` route and a standalone screen/toolbar;
  - `TranslationEditorViewModel` loads quest IR, source metadata, target
    catalogs and the initial translation session;
  - target dropdown switches sessions, with progress summary;
  - source-required/error/loading states have dedicated UI.

  Added VM integration coverage. App suite: **263/263**;
  `lintDebug` no new issues.

  `7B.4c.1` в†’ `в‘`. Next: `4c.2` source picker, freeze consent,
  add/remove language and back guard.
---

- **2026-11-30 В· 7B.4c.2a source/freeze/add/remove languages**

  Implemented translation language management:

  - source picker for missing metadata, with BCP-47 validation;
  - explicit freeze-consent dialog and metadata `ids_frozen` update;
  - target add only after freeze, duplicate/source-equal checks surfaced;
  - target remove with confirmation and automatic reload;
  - target switching and per-action errors/messages.

  Back guard for dirty translation edits was split to `4c.2b` because
  editable units arrive in `4d`/`4e`. VM tests cover source choice,
  freeze prerequisite and target add. App suite: **266/266**;
  `lintDebug` no new issues.

  `7B.4c.2a` в†’ `в‘`. Next: `4d` master-detail list; `4c.2b` follows
  `4e`.
---

- **2026-11-30 В· 7B.4d.1 translation list state**

  Split `4d` into list state and master-detail UI. Implemented `4d.1`:

  - visible units preserve structural order;
  - filters All/Untranslated/Stale/Unverified/Orphan/Invalid;
  - case-insensitive search over id/source/translation;
  - selected unit kept visible when filters/search change;
  - Next untranslated wraps through missing/empty units;
  - source-identical translations exposed as a flag.

  Tests cover unit filtering, search, selection and next-untranslated.
  App suite: **267/267**; `lintDebug` no new issues.

  `7B.4d.1` в†’ `в‘`. Next: `4d.2` master-detail UI and orphan cleanup.
---

- **2026-11-30 В· 7B.4d.2 master-detail translation list**

  Added `TranslationUnitBrowser`:

  - search field, filter dropdown and progress/Next-untranslated row;
  - lazy unit list with status and source-identical markers;
  - selected unit read-only detail with source/translation preview;
  - orphan cleanup with confirmation and conflict-safe save;
  - EN/RU labels for filters/statuses/actions.

  Added VM orphan-removal test and Compose list/cleanup test. App suite:
  **269/269**; `lintDebug` no new issues.

  `7B.4d.2` в†’ `в‘`; `4d` is complete. Next: `4e` editable detail.
---

- **2026-11-30 В· 7B.4e editable translation detail**

  Added `4e.1` editing state and `4e.2` detail UI:

  - target edits go through `TranslationCatalogEditor` with debounced
    autosave, conflict surfacing and explicit flush;
  - local status/progress update immediately, undo restores/removes the
    original entry;
  - Previous/Next move through the visible unit order;
  - source is read-only with Copy; target has an editor and Copy;
  - context, empty validation, reader fallback preview, source-identical
    marker and jump-to-scene are shown;
  - jump returns to the editor and selects the related scene.

  Tests cover edit/flush/undo, previous/next and the detail list UI. App
  suite: **271/271**; `lintDebug` no new issues.

  `7B.4e.1`/`4e.2` в†’ `в‘`; `4e` is complete. Recommended next:
  `4c.2b` back guard before `4f`.
---

- **2026-11-30 В· 7B.4c.2b translation back guard**

  Added dirty-leave protection:

  - back and jump-to-scene route through one leave request;
  - dirty edits show Save and exit / Discard / Cancel;
  - save uses `flushEdits`, exits only on success, otherwise keeps the
    screen and surfaces conflict/storage errors;
  - discard cancels pending autosave and exits;
  - clean screens still leave immediately.

  Existing flush/edit tests cover the save path; app suite:
  **271/271**; `lintDebug` no new issues.

  `7B.4c.2b` в†’ `в‘`; `4c` is complete. Next: `4f` Translate/help.

---

- **2026-11-30 - 7B.4f Translate/help/placeholder validation**

  Added ACTION_PROCESS_TEXT integration: manifest queries, intent builder,
  availability check, OK-result extraction (cancel/blank no-op), per-unit
  Translate button, replacement confirmation, undo, help dialog and
  placeholder-count validation. No mass translation.

  Tests cover process-text intent/result and placeholder validation.
  App suite: **277/277**; lintDebug no new issues.

  `7B.4f` done. Next: `4g` responsive/a11y/performance.
---

- **2026-11-30 - 7B.4g.1 responsive translation editor**

  Split 4g into responsive, accessibility and performance/tests.
  Implemented responsive layout:

  - `BoxWithConstraints` detects wide (>=720dp);
  - side-by-side toggle is visible only wide and defaults off;
  - stacked phone layout keeps list + scrollable detail;
  - two-pane mode gives list/detail independent height and scroll;
  - detail max height retained in stacked mode.

  App suite: **277/277**; lintDebug no new issues.

  `7B.4g.1` done. Next: `4g.2` accessibility.
---

- **2026-11-30 - 7B.4g.2 translation editor accessibility**

  Improved translation editor a11y:

  - unit rows use selectable semantics with button role and 48dp minimum
    height, so D-pad/TalkBack can navigate and announce selection;
  - search/filter/two-pane controls have explicit content descriptions;
  - source/translation copy buttons and help have distinct descriptions;
  - target field, filter labels and search keyboard action are labelled;
  - list and detail remain scrollable, focusable and keyboard usable.

  Accessibility assertions added to Compose UI test. App suite:
  **277/277**; lintDebug no new issues. Device TalkBack smoke remains in 6b.

  `7B.4g.2` done. Next: `4g.3` performance/final tests.
---

- **2026-11-30 - 7B.4g.3 editor performance and final tests**

  Added editor robustness coverage:

  - 10k-unit catalog filter/search test with a bounded response check;
  - autosave no-op flush, debounce-to-latest, external-delete conflict
    and reload-missing tests;
  - final app suite includes editor, list, detail, autosave, conflict,
    translation and accessibility tests.

  App suite: **281/281**; lintDebug no new issues.

  `7B.4g.3` done; `4g` is complete. Next: `5a` XLIFF 2.2 export.
---

- **2026-11-30 - 7B.5a.1 XLIFF 2.2 export core**

  Split 5a into XML export core and SAF export. Implemented core:

  - XLIFF 2.2 root/namespace with srcLang/trgLang and one quest file;
  - unit id = StringId, human context in name/notes;
  - source snapshot, target, translated/initial state;
  - stale/unverified/orphan/source-hash notes;
  - XML escaping for text/attributes, preserving multiline, RTL, emoji;
  - deterministic `quest-<locale>.xliff` file name.

  DOM parse tests verify structure, states, contexts, escaping and special
  text. App suite: **282/282**; lintDebug no new issues.

  `7B.5a.1` done. Next: `5a.2` SAF export action.
---

- **2026-11-30 - 7B.5a.2 XLIFF SAF export**

  Added SAF export:

  - `CreateDocument(application/xliff+xml)` with deterministic
    `quest-<locale>.xliff` name;
  - export action flushes pending edits before opening the picker;
  - `XliffSafExport` validates XML before writing, writes UTF-8 in one
    stream and deletes on write failure;
  - cancel/leave-picker is a no-op; success/error is toasted;
  - VM export checks save success and maps invalid/storage failures.

  Added SAF writer tests (valid file + invalid XML no overwrite). App
  suite: **283/283**; lintDebug no new issues.

  `7B.5a.1`/`5a.2` done; `5a` is complete. Next: `5b` XLIFF import.
---

- **2026-11-30 - 7B.5b.1 XLIFF import core**

  Split 5b into core and SAF/UI. Implemented core:

  - secure DOM parse, core namespace/version and srcLang/trgLang checks;
  - one-file, duplicate-ID, missing/invalid unit, segment/state checks;
  - PGS rejection;
  - source snapshot comparison -> CURRENT/STALE, empty target -> EMPTY,
    unknown valid IDs -> ORPHAN;
  - preview counts for additions/changes/stale/empty/orphan/unchanged;
  - proposed merged catalog without writing anything.

  Tests cover preview/status/counts, language/namespace/version/PGS,
  malformed XML, duplicate/missing/invalid IDs. App suite: **286/286**;
  lintDebug no new issues.

  `7B.5b.1` done. Next: `5b.2` SAF OpenDocument + preview confirmation.
---

- **2026-11-30 - 7B.5b.2 XLIFF SAF import UI**

  Added SAF import flow:

  - OpenDocument action in translation header;
  - previewImport flushes edits, reads XML, loads existing snapshot and
    runs XliffImporter without writing;
  - preview dialog shows additions/changes/stale/empty/orphan/unchanged;
  - confirm applies proposed catalog with baseline hash and reloads the
    session; cancel/leave-picker is a no-op;
  - conflict keeps the preview and reports CATALOG_CONFLICT; invalid
    files report import failure; existing catalog is never silently
    overwritten.

  Added SAF read tests. App suite: **287/287**; lintDebug no new issues.

  `7B.5b.2` done; `5b` and `5` are complete. Next: `6a` final
  engine/data tests.
---

- **2026-11-30 - 7B.6a final engine/data tests**

  Closed final data coverage gaps:

  - hash normalization: CRLF/outer trim, internal whitespace, Unicode,
    RTL, emoji, exact content hash;
  - real add-catalog -> select -> remove-catalog lifecycle clearing the
    per-quest content override;
  - all prior ID, extraction, catalog, fallback, stale, metadata and
    language lifecycle suites run together.

  Final suite: app **291/291**, engine **391/391**; lintDebug no new
  issues.

  `7B.6a` done. Next: `6b` UI/device smoke.
---

- **2026-11-30 - 7B.6b.1 base device smoke**

  Ran device smoke on physical RMX3830 / Android 15:

  - installed debug app and launched MainActivity without crash;
  - navigation Library and SAF file picker work;
  - added TranslationUnitBrowserInstrumentedTest for device rendering and
    orphan confirmation;
  - fixed ReaderSlots instrumentation test to read the localized empty
    state from resources instead of assuming Russian;
  - connected instrumentation suite: **10/10 passed** on API35;
  - no screenshots used; verified via UI hierarchy dumps.

  Full 7B flow smoke with seeded test quest is split to `6b.2` because it
  needs the `6c` test adventure/catalog. App unit: **291/291**, engine:
  **391/391**.

  `7B.6b.1` done. Next: `6c` test adventure; then `6b.2`.
---

- **2026-11-30 - 7B.3a.4 source-known Same as app policy**

  Implemented card language availability:

  - `ContentLanguageOptions.sameAsAppAvailable` is false when source
    metadata is missing or the app locale has no catalog;
  - effective selection falls back to Original in that state;
  - Same as app remains enabled when app locale equals source;
  - content-language dropdown disables the Same as app row when
    unavailable; selected label reflects Original.

  Tests cover missing source, app catalog absence and disabled UI row.
  App suite: **294/294**; lintDebug no new issues.

  `7B.3a.4` done. Next: `6c` seed source `ru` for test adventure.
---

- **2026-11-30 - 7B.3a.5 editor quest language**

  Added source language to the normal editor:

  - EditMeta now has a Quest language field with BCP-47 validation;
  - choosing a language is the explicit confirmation; it is not inferred
    from app locale;
  - source is carried in editor state/drafts and persisted into
    localization.json on quest save;
  - the field is locked once localization IDs are frozen;
  - translation uses the saved source and no longer needs to ask for it.

  Added save/reload source metadata test. App suite: **295/295**;
  lintDebug no new issues.

  `7B.3a.5` done. Next: `6c` seed source ru for test adventure, then
  verify card Same as app disabled on device.
---

- **2026-11-30 - 7B.6c.1 test adventure source + card smoke**

  Seeded source locale for the test quest:

  - fresh setup writes `localization.json` with source `ru` after
    creating/updating `test_adventure`;
  - existing test folder is checked and gets metadata if missing;
  - on physical API35 (app language English) the details card showed
    `Original (Russian)` by default;
  - opening the language dropdown showed `Same as app (English)` as
    disabled (`enabled=false`) because no `locales/en.json` exists.

  Verified through UI hierarchy dumps, no screenshots. App suite:
  **295/295**; lintDebug no new issues.

  `7B.6c.1` done. Next: `6c.2` stable IDs + English catalog for full
  editor/reader/XLIFF smoke.

---

- **2026-12-01 - 7B.6c.2 test adventure stable IDs + EN catalog**

  Reworked the reference test adventure:

  - all 46 choices now have stable local IDs (`c0001`... per scene);
  - added `test_adventure_en.json` with 78 English catalog entries and
    matching source hashes;
  - fresh setup seeds `locales/en.json` for `test_adventure`; the
    installed device copy matches the repo by SHA-256.

  Device smoke on RMX3830/API35:

  - card language menu shows `Same as app (English)` and `English`, both
    `Translated: 78/78`;
  - selecting English persisted as `locale:en`;
  - reader initially still rendered source text: the VM localized
    `state.adventure`, but `state.compiled` kept the original scenes and
    choices used by the reader UI. Fixed by recompiling the localized
    adventure for reader state; added a red-first regression test;
  - after reinstall, reader shows English title/scene/choices, and the
    first transition loads the next English scene.

  Final app suite: **297/297**; lintDebug no new issues. Verified through
  UI hierarchy dumps, no screenshots.

  `7B.6c.2` done. Next: `3a.6` library language badge/sort, then `6b.2`
  full editor/XLIFF/freeze smoke and `7B.7`.

---

- **2026-12-01 - 7B.3a.7 global quest language + localized headers**

  Added the app-wide content-language fallback and localized card data:

  - new `ContentLanguageSelection.Default` means "no per-quest override";
    explicit `Same as app` is now stored separately;
  - resolution priority is card -> Settings -> app UI language -> source;
  - Settings > Quest text language offers Same as app, Original, app
    languages and catalog locales discovered in the library;
  - library rows and the details header now localize title/description;
  - preference listeners refresh both screens when Settings or a card
    changes the language, without requiring a restart;
  - library sorting/filtering moved to `docs/roadmap.md` as `L8.sort`.

  Unit coverage: global fallback, card override, missing-catalog fallback,
  header localization, list VM and details VM. App suite: **305/305**;
  lintDebug no new issues.

  Device smoke on RMX3830/API35 (no screenshots):

  - library changed from Russian to `Test Adventure` / English
    description when global changed from Original to English;
  - details header and `Default (English)` updated immediately after
    returning from Settings;
  - explicit `Same as app (English)` stayed English after global was set
    back to Original.

  `7B.3a.7` done. `7B.3a.6` now covers badge/status only; sorting remains
  roadmap. Next: `3a.6` badge/status, then `6b.2` full editor/XLIFF/freeze
  smoke and `7B.7`.

---

- **2026-12-01 - 7B.3a.6 library language badge/status**

  Added compact language badges to library rows:

  - source locale badge (`RU`) with the full language name as its
    accessibility description; missing source metadata shows
    `Language unknown` instead of hiding the quest;
  - selected target badge with completeness (`EN · 78/78`) or
    missing/invalid/unsupported catalog status;
  - status colors: success for complete, warning for incomplete, error
    for broken/missing; badges follow card and Settings changes through
    the existing preference listeners.

  Detail/header localization now also returns source locale, selected
  catalog status and counts. Untranslated quests skip full string
  extraction; translated quests extract once for the status.

  Unit coverage: header status/counts, list VM badge data, badge rendering
  for source+target, unknown source, invalid catalog. App suite:
  **308/308**; lintDebug no new issues.

  Device smoke on RMX3830/API35 (UI hierarchy dumps, no screenshots):

  - test adventure showed `RU` + `EN · 78/78` when card language was
    English;
  - switching the card to Original removed the target badge and left only
    `RU`;
  - language selector and localized header still behaved correctly.

  `7B.3a.6` done. Next: `6b.2` full editor/XLIFF/freeze smoke, then
  `7B.7`.

---

- **2026-12-01 - 7B.6b.2 full device smoke**

  Library/editor polish and UI smoke:

  - library author line now uses a localized byline (`by ...` /
    `Автор: ...`) instead of a bare name;
  - library badges show source language and selected catalog status;
  - card/reader English catalog and localized headers rechecked on
    RMX3830/API35.

  Full editor/freeze/XLIFF smoke on a temporary copy of `test_adventure`:

  - editor loaded the quest, translation screen showed source Russian,
    target English and freeze consent; freeze completed and source/target
    remained correct;
  - smoke found that editor save inferred tags from compound conditions
    (`has_x && ...`), producing invalid localization IDs. Fixed to infer
    tags only from a single `has_<identifier>` / `!has_<identifier>`
    condition; added a regression test;
  - XLIFF export produced 78 valid units; import preview initially failed
    with `MALFORMED_XML`. Device logcat showed Android's parser rejects
    `isXIncludeAware = false` with `UnsupportedOperationException`; fixed
    by guarding the setting and added an Android instrumentation test;
  - after the fix, import preview showed 0 additions, 0 changes, 78
    unchanged, and apply completed; translation screen reached 77/77;
  - temporary editor copy and exported file were removed after the smoke.

  Verification: app unit tests **309/309**, instrumentation **11/11**,
  lintDebug no new issues. UI checks used hierarchy dumps, no screenshots.

  `7B.6b.2` done. Next: `7B.7` final documentation/gate.

---

- **2026-12-01 - 7B.3a.8 translation editor layout**

  Reworked the translation editor chrome and working area:

  - replaced the crowded title row with a compact `TopAppBar`: back,
    single-line `Translations` title with ellipsis, localized `Actions`,
    and the shared global `⋮` menu on the right;
  - moved Export XLIFF, Import XLIFF, Help and Languages into Actions;
    source/target/add/remove/freeze now live in a Languages modal bottom
    sheet;
  - removed source/target metadata from the editing body; selected unit
    detail with Previous/Next/Undo comes first, then the search field,
    filter/progress and result rows;
  - all body content now lives in one `LazyColumn`, so detail,
    navigation, search, progress and results scroll as one screen while
    the top bar stays fixed;
  - added keyboard `imePadding`, global-menu route scope, and
    Actions/language-sheet/search-order Compose tests.

  Device smoke on RMX3830/API35: title renders on one line at 320dp-class
  width; both `Actions` and the shared global `⋮` are visible; Languages
  sheet shows Russian source, English target and add/remove; and
  Previous/Next/Undo sit above the search/results. A swipe moved detail,
  navigation, search, progress and results together while the top bar
  stayed fixed.

  Verification: app unit tests **311/311**, instrumentation **11/11**,
  lintDebug no new issues. Temporary smoke project removed.

  `7B.3a.8` done. Next: `7B.7` final documentation/gate.

---

- **2026-12-01 - 7B.1a.3b.2c freeze consent gate**

  Closed the remaining freeze-consent checklist item:

  - translation editor freeze now calls the shared
    `freezeLocalizationIds` gate instead of writing `ids_frozen` directly;
    the gate saves the quest first, validates source/metadata and only then
    freezes IDs;
  - after successful consent the translation VM reloads and switches to
    the editor;
  - added a Compose test for the Freeze IDs entry point in the Languages
    sheet; existing `IdFreezePersistenceTest` covers consent, save and
    metadata validation.

  Device smoke on a temporary unfrozen copy (not an app reinstall):

  - freeze setup showed the consent dialog;
  - confirm produced `ids_frozen: true` in `localization.json` and the
    translation browser opened at 74/77;
  - only the temporary copy was removed; app data and chosen SAF folder
    were preserved.

  Verification: app unit tests **312/312**, instrumentation **11/11**,
  lintDebug no new issues.

  `7B.1a.3b.2c` done. Next: `7B.7` final documentation/gate.

---

- **2026-12-01 - 7B.3a.9 Projects translation shortcut**

  Added a Translate action to every project row on the Projects screen:

  - the action opens the translation editor for that project directly,
    without opening the editor first;
  - the selected project is loaded into the activity editor VM; if a
    pending draft exists it is applied and saved before navigation so the
    translation view and freeze gate use the same quest content;
  - row clicks still open the editor; Translate/Duplicate/Delete stay as
    separate actions;
  - added project-row Compose coverage and EN/RU strings.

  Device smoke on RMX3830/API35: Projects shows Translate on each row;
  tapping it opened TranslationEditor for that project (source-required
  state for the test copy), with Back returning to Projects.

  Verification: app unit tests **313/313**, lintDebug no new issues.

  `7B.3a.9` done. Next: `7B.7` final documentation/gate.

---

- **2026-12-01 - 7B.7 documentation + gate**

  Finalized the localization documentation and closed the 7B gate:

  - `docs/quest-localization.md` is now **stable**;
  - added implementation status, 7B scope summary, test-adventure
    description and the deferred `L8.sort` boundary;
  - linked the quest-localization guide from `docs/index.md`;
  - marked `7B.7` and the 7B gate closed in the checklist.

  Final gate checks:

  - refreshed `engine/src/test/resources/golden_ir.json` for the stable
    test-adventure choice IDs (`c0001`...); the diff contains only ID
    changes;
  - engine tests **391/391**;
  - app unit tests **313/313**;
  - lintDebug no new issues;
  - last instrumentation run on RMX3830/API35 was **11/11** before the
    Projects shortcut; it was not rerun afterward to avoid the known
    connectedAndroidTest uninstall behavior without the leave-installed
    flag.

  **Гейт 7B закрыт.** Next phase: **Фаза 8 — экспорт**.
