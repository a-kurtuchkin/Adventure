# Quest localization

Status: **draft** (Р В Р’В Р вЂ™Р’В¤7B.0a, 2026-11-29).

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

## 7B.0a decisions Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ storage and source locale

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
- Unknown `localization.json` version Р В Р вЂ Р Р†Р вЂљР’В Р Р†Р вЂљРІвЂћСћ localization features are
  disabled for that quest and the source text remains readable.
- Missing `localization.json` means Р В Р вЂ Р В РІР‚С™Р РЋРЎв„ўsource locale unknownР В Р вЂ Р В РІР‚С™Р РЋРЎС™: reading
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
  during Р В Р’В Р вЂ™Р’В¤7B.6.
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

- `StringId` grammar Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ 0b.
- `source_hash`, fallback, stale/orphan rules Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ 0b/0c.
- Editor screen layout Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ 0e.
- XLIFF details Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ 0f/7B.5.
- Test-adventure content rewrite Р В Р вЂ Р В РІР‚С™Р Р†Р вЂљРЎСљ 7B.6.

## 7B.0b decisions Р Р†Р вЂљРІР‚Сњ StringId and catalog schema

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

### Freeze policy

`localization.json` may carry:

```json
{
  "version": 1,
  "source_locale": "ru",
  "ids_frozen": false
}
```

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
- normalization is CRLF Р Р†РІР‚В РІР‚в„ў LF and outer trim; internal whitespace is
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


## 7B.0c decisions РІР‚вЂќ fallback, stale and validation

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

1. `CURRENT`, `STALE`, `UNVERIFIED` РІвЂ вЂ™ show translation.
2. `MISSING`, `EMPTY`, `INVALID` РІвЂ вЂ™ show source text.
3. Empty source РІвЂ вЂ™ use the UI fallback (for example, default death text).
4. `ORPHAN` РІвЂ вЂ™ never shown.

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
may show РІР‚СљEN РІР‚вЂќ 84% (12 stale)РІР‚Сњ and keep incomplete languages selectable.


## 7B.0d decisions вЂ” quest-card language selection

### Default policy

- If the resolved app UI language has a valid catalog for this quest, use
  it by default.
- Otherwise use the quest source locale.
- A per-quest user override wins over the default.
- Changing the app UI language does not overwrite an explicit per-quest
  override; with no override, content follows the app language.

### Persistence

Selected content language is stored per quest, keyed by the quest folder
document ID, in app preferences. It is not written to `quest.json`,
`localization.json`, catalogs or export files.

### Card UI

- Language selector lives in `AdventureDetailsScreen` before the read
  action.
- Use the same dropdown pattern as Settings в†’ Language.
- Options:
  - вЂњSame as app (English)вЂќ;
  - вЂњOriginal (Russian)вЂќ;
  - available catalogs with progress, e.g. вЂњEnglish вЂ” 84%вЂќ.
- Do not offer a separate вЂњSystemвЂќ option; content follows the resolved
  app locale.
- If source locale is unknown, show вЂњOriginalвЂќ without a language name.
- If only source is available, hide the selector.
- Incomplete translations remain selectable; missing/empty entries fall
  back to source.
- Invalid catalogs are marked and not offered as a working choice.
- If the selected catalog disappears, clear the override and fall back to
  the default policy with a notice.

### Runtime

The reader receives the selected content locale together with the quest
URI. It applies translated title/description/chapter/scene/choice/tag/
death text and falls back per key. Content language never changes the app
UI language. Live switching while the reader is already open is not
required; returning to the card is the place to change it.

## 7B.0e decisions — translation editor UX

### Screen and toolbar

- Separate translation-editor screen with its own toolbar.
- Entry from the quest editor, with project context.
- Target-language selector and “Add language” action.
- Content languages are independent of the app UI: any valid BCP-47
  target is allowed; empty `locales/<tag>.json` is created on demand.
- Source locale is required; import of an unannotated quest asks for it
  before translation.
- First catalog creation requires explicit `ids_frozen` consent.
- Back guard for dirty state.
- Toolbar overflow holds “Two-pane layout” (wide screens only, default
  off) and the Translate help entry.

### Layout

- Master-detail: grouped list → selected unit.
- Phone: list → detail.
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

- Grouping: chapter → scene → unit.
- Previous/Next follows the current filtered list.
- “Next untranslated” skips current/stale/unverified.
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
- Autosave debounce 600–800 ms; save on blur/back.
- Dirty/saving/saved/error indicator.
- External file conflict offers Reload/Overwrite; never overwrite
  silently.
- SAF errors are shown without discarding the editor state.

### Accessibility

- D-pad/TalkBack for list, toolbar, dialog and detail.
- Target field keyboard focus and scroll-to-error.
- Responsive phone/tablet verification.


## Open sections

The remaining 7B decisions will be added as they are approved:
`StringId`/catalog schema (0b), fallback/stale (0c), card language
selection (0d), editor UX (0e), XLIFF 2.2/acceptance (0f).
