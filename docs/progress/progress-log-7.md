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
