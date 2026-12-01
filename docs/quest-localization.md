# Quest localization

Status: **stable** (7B.7, 2026-12-01).

This document covers adventure-content localization: how translation
files are stored, how `StringId` values are built, how the reader and
editor use them, and how XLIFF exchange works. App-UI localization is
covered by [`localization.md`](./localization.md).

## Scope

In scope:

- source and translated text for adventure title/description, chapter
  titles, scene text, choice text, death text and tag display names;
- sidecar translation catalogs;
- language selection in the quest card/reader;
- translation workspace in the editor;
- XLIFF 2.2 exchange.

Out of scope:

- app UI strings (7A);
- IDs, conditions, effects, variable names and other machine data;
- HUD labels and reader chrome;
- dynamic language packs;
- plural/gender/select content (L5).

## 7B.0a decisions Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р вЂ Р В РІР‚С™Р РЋРЎС™ storage and source locale

### Folder layout

```text
Adventures/<quest>/
  quest.json              # canonical structure + source text
  localization.json       # source locale + format version
  locales/
    en.json               # target translation catalogs
    pt-BR.json
  theme.json
  assets/
```

- `quest.json` is the only source of structure and source text.
- Translations are sidecar catalogs; full localized copies of
  `quest.json` are forbidden.
- Catalog files live directly under `locales/`, not in per-locale
  subfolders.
- Source text is not duplicated in a `locales/<source>.json` file.

### Metadata

`localization.json`:

```json
{
  "version": 1,
  "source_locale": "ru"
}
```

- `source_locale` is a required field once localization is configured.
- BCP-47 tags are used (`en`, `ru`, `de`, `pt-BR`).
- Path-unsafe characters are rejected in locale tags.
- Available locales are discovered by scanning `locales/`; no duplicated
  locale list is stored in metadata.
- Unknown `localization.json` version Р В Р’В Р В РІР‚В Р В Р вЂ Р В РІР‚С™Р вЂ™Р’В Р В Р вЂ Р В РІР‚С™Р Р†РІР‚С›РЎС› localization features are
  disabled for that quest and the source text remains readable.
- Missing `localization.json` means Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р Р‹Р РЋРІвЂћСћsource locale unknownР В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р Р‹Р РЋРЎв„ў: reading
  works; the translation editor asks the author to choose a source before
  creating catalogs.

### Catalog file names

- `locales/<tag>.json`, using the same BCP-47 tag as `localization.json`.
- The `locale` field inside a catalog must match its filename.
- No legacy or Android-resource suffixes (`values-en`, `strings-en`) for
  adventure content.

### Source locale selection

- No in-app legacy migration is required: the only existing adventure is
  the bundled test adventure.
- The test adventure gets `source_locale: "ru"` and an English catalog
  during Р В Р’В Р вЂ™Р’В Р В РІР‚в„ўР вЂ™Р’В¤7B.6.
- New projects choose source explicitly when localization is first
  opened; the app language may be suggested, but the choice is confirmed
  and stored before catalogs are written.

### Export/import layout

ZIP/bundle exports include:

```text
adventure.json
localization.json
locales/
  en.json
assets/
manifest.json
```

No duplicate `quest.<locale>.json` files are exported.

### Non-goals for 0a

- `StringId` grammar Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р вЂ Р В РІР‚С™Р РЋРЎС™ 0b.
- `source_hash`, fallback, stale/orphan rules Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р вЂ Р В РІР‚С™Р РЋРЎС™ 0b/0c.
- Editor screen layout Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р вЂ Р В РІР‚С™Р РЋРЎС™ 0e.
- XLIFF details Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р вЂ Р В РІР‚С™Р РЋРЎС™ 0f/7B.5.
- Test-adventure content rewrite Р В Р’В Р В РІР‚В Р В Р’В Р Р†Р вЂљРЎв„ўР В Р вЂ Р В РІР‚С™Р РЋРЎС™ 7B.6.

## 7B.0b decisions Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ StringId and catalog schema

### Scene and choice IDs

Scene IDs are safe slugs:

```text
[a-z][a-z0-9_-]{0,63}
```

- lower case only;
- no dots, spaces or Unicode;
- dots are reserved for `StringId` separators;
- validated at parse, save, import and editor boundaries.

Choice IDs are local to a scene and are short immutable random IDs:

```text
c[a-z0-9]{4}
```

Example:

```text
scene.forest.text
scene.forest.choice.c7f3k.text
```

- `c7f3k` is generated once when the choice is created;
- persisted in the choice JSON, not derived from index or text;
- unique within its scene (collision check + regenerate);
- not used in graph references or conditions;
- reordering choices does not change IDs;
- deleting a choice never reuses its ID.
- Legacy scene IDs that violate the slug grammar are regenerated on load,
  and scene references are updated before the editor uses them.
- Legacy choices without an ID (or with invalid/duplicate IDs) receive one
  on load; the generated IDs are persisted on the next save.

### Freeze policy

`localization.json` may carry:

```json
{
  "version": 1,
  "source_locale": "ru",
  "ids_frozen": false
}
```

- Loading a quest whose IDs were generated or migrated sets an
  `idsNeedSave` flag without marking the file dirty or auto-saving it.
- Saving the quest normally assigns/persists missing IDs but does **not**
  set `ids_frozen`.
- Freeze, creating/editing a catalog, and XLIFF export require the quest
  file to contain the current IDs; if `idsNeedSave` is set, save first.
- Starting the first translation requires explicit confirmation that IDs
  will be frozen.
- After confirmation, `ids_frozen` becomes `true`.
- Scene/choice IDs and tag names cannot be renamed while frozen.
- Deleting a catalog does not unfreeze.
- Before freezing, rename is a global refactor of all references.
- After freezing, a rename requires a separate explicit migration that
  also updates catalog keys, progress and slots.

### StringId fields

Translated content keys:

```text
adventure.title
adventure.description
chapter.<chapterId>.title
scene.<sceneId>.text
scene.<sceneId>.choice.<choiceId>.text
death.<deathSceneId>.text
tag.<tagName>.display_name
```

Not translated:

- IDs, conditions, effects, variable names;
- HUD and app UI strings;
- adventure author;
- `ChoiceTemplate.text`, subroutine names and parameters;
- technical values such as `@self`.

### Catalog schema

```json
{
  "version": 1,
  "locale": "en",
  "entries": {
    "scene.forest.text": {
      "text": "The forest is quiet.",
      "source_hash": "sha256:..."
    }
  }
}
```

- `entries` is a map keyed by `StringId`;
- each entry has `text` and `source_hash`;
- keys are sorted when writing;
- `source_hash` is SHA-256 over the normalized source text;
- normalization is CRLF Р В Р вЂ Р Р†Р вЂљР’В Р Р†Р вЂљРІвЂћСћ LF and outer trim; internal whitespace is
  preserved;
- source hash uses the `sha256:` prefix;
- empty source text has no translation entry;
- unknown catalog version means the catalog is not applied; source text
  remains readable.

### Rename policy

- Before freeze: global refactor of scene/choice IDs and all references.
- After freeze: no rename in the base 7B flow.
- A future explicit migration may update IDs plus catalog keys, progress
  and slots.
- No automatic ID remap from title changes.


## 7B.0c decisions Р Р†Р вЂљРІР‚Сњ fallback, stale and validation

### Translation statuses

| Status | Meaning |
|---|---|
| `MISSING` | No catalog entry |
| `CURRENT` | Entry exists and `source_hash` matches |
| `STALE` | Entry exists but source changed |
| `UNVERIFIED` | Entry exists but has no `source_hash` |
| `EMPTY` | Entry text is blank/whitespace-only |
| `ORPHAN` | Key no longer exists in source |
| `INVALID` | Malformed catalog or entry |

### Reader fallback

Fallback is per key, not per locale:

1. `CURRENT`, `STALE`, `UNVERIFIED` Р Р†РІР‚В РІР‚в„ў show translation.
2. `MISSING`, `EMPTY`, `INVALID` Р Р†РІР‚В РІР‚в„ў show source text.
3. Empty source Р Р†РІР‚В РІР‚в„ў use the UI fallback (for example, default death text).
4. `ORPHAN` Р Р†РІР‚В РІР‚в„ў never shown.

A structurally invalid catalog or unknown catalog version is ignored as a
whole; source remains readable. A single broken entry may be treated as
invalid without hiding the rest only if the implementation can do so
safely; otherwise the whole catalog is rejected.

### Stale and unverified translations

- `STALE` is shown to the reader, but the card/editor reports that the
  translation may be outdated.
- `UNVERIFIED` is shown, with a warning that the source hash is missing.
- Missing hashes do not count as current progress.
- Source fallback is not used merely because the source changed.

### Empty and orphan entries

- `EMPTY` is a validation error; reader falls back to source.
- Saving an incomplete catalog is allowed; autosave must not discard
  drafts.
- `ORPHAN` entries are retained, ignored by the reader and shown in the
  editor with an explicit cleanup action.
- Orphan keys are not deleted automatically.

### Validation levels

Catalog-level errors:

- invalid JSON;
- unknown version;
- `locale` mismatch with filename;
- target locale equals source locale;
- duplicate keys;
- invalid entry structure or invalid `StringId`;
- non-translatable key in a content catalog.

Catalog-level errors reject that catalog and fall back to source.

Entry-level errors:

- empty text;
- invalid text type or invalid hash format;
- placeholder mismatch when the content has placeholders.

Warnings:

- stale, unverified, missing, orphan, or source-identical text.

Load in the reader must never crash. Load in the editor shows the full
validation report. Import blocks structural errors; missing/stale data is
reported as warnings. Export may proceed with warnings but must show the
error count.

### Progress

Progress is reported as:

```text
current / total
missing: N
stale: N
empty: N
unverified: N
orphan: N
```

Only `CURRENT` counts toward the completion percentage. The quest card
may show Р Р†Р вЂљРЎС™EN Р Р†Р вЂљРІР‚Сњ 84% (12 stale)Р Р†Р вЂљРЎСљ and keep incomplete languages selectable.


## 7B.0d decisions РІР‚вЂќ quest-card language selection

### Default policy

Content language resolution uses this priority:

1. explicit per-quest selection in the quest card;
2. app-wide quest-content language from Settings;
3. app UI language;
4. quest source locale.

- The app-wide setting has three forms: Same as app, Original, or a
  specific locale. A specific locale falls through to the app UI language
  and then the source when that quest has no matching catalog.
- A card selection overrides the app-wide setting. "Default" in the card
  means "no per-quest override" and follows the app-wide setting.
- "Same as app" in the card is an explicit override that always uses the
  app UI language.
- Changing the app UI language does not overwrite an explicit per-quest
  override.
- Changing the app-wide quest-content setting does not overwrite an
  explicit per-quest override.

### Persistence

Selected content language is stored per quest, keyed by the quest folder
document ID, in app preferences. It is not written to `quest.json`,
`localization.json`, catalogs or export files. The app-wide quest-content
language is stored separately in the same preference store.

### Card UI

- Language selector lives in `AdventureDetailsScreen` before the read
  action.
- Use the same dropdown pattern as Settings → Language.
- Options:
  - "Default (resolved language)";
  - "Same as app (English)";
  - "Original (Russian)";
  - available catalogs with progress, e.g. "English — 84%".
- Do not offer a separate "System" option; "Same as app" uses the
  resolved app locale.
- If source locale is unknown, show "Original" without a language name.
- Incomplete translations remain selectable; missing/empty entries fall
  back to source.
- Invalid catalogs are marked and not offered as a working choice.
- If the selected catalog disappears, clear the per-quest override and
  fall back to the app-wide setting, then app language, then source.

### Settings UI

`Settings → Quest text language` controls the app-wide fallback. Its
locale list is the union of app UI languages and catalog locales found in
the library; "Original" is a separate item. Changing this setting affects
quests that use "Default" in their card.

### Runtime

The reader receives the selected content locale together with the quest
URI. It applies translated title/description/chapter/scene/choice/tag/
death text and falls back per key. Content language never changes the app
UI language. Live switching while the reader is already open is not
required; returning to the card is the place to change it.

The library rows and the details header show the localized title and
description for the resolved content language. Library rows also show a
source-language badge and, when a target is selected, its catalog status
and completeness (`EN · 78/78`); missing source metadata is shown as
`Language unknown`, never hidden. They reload when returning from the
card, so a card or Settings change is visible without reopening the app.

### Translation editor layout

The translation editor uses a compact top app bar: back, the title on one
line with ellipsis, and an `Actions` menu. The menu uses its own label so
it is not confused with the global three-dot menu. Export, import, help
and language management live there, not in the editing body. The Languages
bottom sheet holds source language, target selection and
add/remove/freeze actions. Once configured, the selected unit and its
Previous/Next/Undo row come first; the search field, filter/progress and
result rows sit below that navigation row. Everything below the top bar is
one scroll container: detail, navigation, search and results move together,
while the top bar stays fixed.

The translation editor is reachable from the editor toolbar and directly
from each row on the Projects screen via the Translate action. The
Projects action loads the selected project, saves any pending draft, and
opens the translation editor for that file.

## 7B.0e decisions вЂ” translation editor UX

### Screen and toolbar

- Separate translation-editor screen with its own toolbar.
- Entry from the quest editor, with project context.
- Target-language selector and вЂњAdd languageвЂќ action.
- Content languages are independent of the app UI: any valid BCP-47
  target is allowed; empty `locales/<tag>.json` is created on demand.
- Source locale is required; import of an unannotated quest asks for it
  before translation.
- First catalog creation requires explicit `ids_frozen` consent.
- Back guard for dirty state.
- Toolbar overflow holds вЂњTwo-pane layoutвЂќ (wide screens only, default
  off) and the Translate help entry.

### Layout

- Master-detail: grouped list в†’ selected unit.
- Phone: list в†’ detail.
- Tablet/wide: list/detail by default; optional two-pane source/target,
  default off.
- Detail: source read-only above, target field below.
- Source and target can be copied.

### Order and navigation

Structural order, independent of the graph:

1. adventure title/description;
2. chapter title;
3. scene text;
4. choices in author order;
5. death text;
6. tag display names.

- Grouping: chapter в†’ scene в†’ unit.
- Previous/Next follows the current filtered list.
- вЂњNext untranslatedвЂќ skips current/stale/unverified.
- Search matches source and target.
- Filters: All, Untranslated, Stale, Unverified, Orphan, Invalid.
- Source-identical is an informational marker, not a filter.
- Progress shows current/total and counts for missing/stale/empty/
  unverified/orphan.
- Jump to scene from the detail.

### Translation toolbar

- `Translate` uses Android `ACTION_PROCESS_TEXT` through Activity Result.
- If no handler exists, the action is disabled with copy/paste fallback.
- Cancel/null result leaves the target unchanged.
- Replacing non-empty target requires confirmation and supports undo.
- The `?` button opens a dialog explaining external translator privacy,
  language-pair limitations, return behavior and copy fallback.
- Returned text is validated for placeholders/empty content.
- Long-text limits are deferred; copy/paste remains the fallback.
- No mass translation.

### Persistence and robustness

- Atomic catalog write via `QuestStorage`.
- Autosave debounce 600вЂ“800 ms; save on blur/back.
- Dirty/saving/saved/error indicator.
- External file conflict offers Reload/Overwrite; never overwrite
  silently.
- SAF errors are shown without discarding the editor state.

### Accessibility

- D-pad/TalkBack for list, toolbar, dialog and detail.
- Target field keyboard focus and scroll-to-error.
- Responsive phone/tablet verification.


## 7B.0f decisions — XLIFF 2.2 and acceptance

### Exchange format

- Canonical exchange format is XLIFF 2.2.
- Core namespace remains `urn:oasis:names:tc:xliff:document:2.0`; root
  uses `version="2.2"` and `srcLang`/`trgLang`.
- One `<file>` per quest; `original="quest.json"`.
- One XLIFF document per quest + target locale.
- `unit id` is the `StringId`; human context is in `unit name` and
  `<notes>`.
- `source` is the exported source snapshot; `target` is the translation.
- Missing/empty target uses `state="initial"`.
- Current/stale target uses `state="translated"`; stale is described in a
  note.
- `reviewed`/`final` are reserved for future review workflow.
- PGS is not emitted in 7B; PGS input is rejected until L5.
- PO is not canonical; it remains Nice.

### Import and validation

- Validate XML and the XLIFF 2.2 core namespace.
- Use core XSD validation plus semantic checks; Schematron/NVDL is future.
- Reject malformed XML, wrong namespace/version, wrong `srcLang`/
  `trgLang`, duplicate unit IDs and unsupported PGS.
- Unknown `StringId` becomes an orphan warning, not silent deletion.
- Empty target becomes `EMPTY`.
- Source mismatch between exported source and current quest source marks
  the entry `STALE`.
- Import shows a preview/count of additions, changes, stale, empty and
  orphan units before overwriting the catalog.
- Import never silently overwrites an existing catalog.

### Acceptance matrix

- XLIFF with current, stale, missing, empty, invalid, orphan units.
- Unicode, RTL, emoji, multiline and XML-special characters.
- Correct and incorrect `srcLang`/`trgLang`.
- Duplicate and unknown unit IDs.
- Malformed XML/namespace/version.
- PGS input rejection.
- Export → import round-trip.
- Empty quest and no-catalog fallback.
- Large catalog performance.


## Implementation status

All seven 7B.0 planning decisions (0a–0f) are recorded and implemented.
`test_adventure` is the reference localized quest:

- source locale `ru` with stable scene and choice IDs;
- `locales/en.json` with 78 English catalog entries and source hashes;
- the English catalog is seeded for fresh test adventures;
- card selection, English reader text, language badges, Projects
  Translate shortcut and XLIFF export/import are exercised against it.

Implemented end to end:

- `localization.json`, sidecar `locales/<tag>.json`, source hashes and
  stable `StringId` keys;
- freeze consent with save gate, source/target language management and
  add/remove confirmation;
- card language selection with Default / Same as app / Original /
  catalog options and source → app → original fallback;
- settings-wide quest text language, localized library/details headers,
  language badges and reader localization;
- translation editor with search/filter/progress, freeze and XLIFF 2.2
  export/import preview;
- Android-safe XLIFF parsing and compound-condition tag inference fixes
  found during the full 6b.2 smoke.

The 7B gate is closed. Library language sorting/filtering is deliberately
deferred to roadmap item `L8.sort`.
