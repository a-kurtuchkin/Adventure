# Roadmap вЂ” post-Р¤10

**Status:** evolving. Planning document, not a promise. Priorities may
change; the current contract is [`checklist-tracker.md`](./checklist-tracker.md).

This is the **detailed** roadmap for everything **after** the checklist
2.1 is accepted (after gate Р¤10). It covers three groups:

1. **Gamebook mechanics** (Р¤12вЂ“Р¤18) вЂ” support for more formats and
   mechanics from [`research/gamebook-mechanics.md`](./research/gamebook-mechanics.md).
   Which mechanics are supported today and which gap blocks each one is
   recorded in [`gamebook-mechanics-coverage.md`](./gamebook-mechanics-coverage.md).
2. **Nice-to-have** items from Appendix B of the checklist (S3 undo,
   PWA, Steam, plugins, analytics, вЂ¦).
3. **Distribution / community** вЂ” how the app reaches people once the
   core is stable.

**Not to be confused with:**
- [`../ROADMAP.md`](../ROADMAP.md) вЂ” one-page "current focus / next /
  later", human-readable for newcomers. It points here for depth.
- [`checklist-tracker.md`](./checklist-tracker.md) вЂ” the contract for
  Р¤0вЂ“Р¤10. This file starts where that one ends.
- [`research/gamebook-mechanics.md`](./research/gamebook-mechanics.md) вЂ”
  the source classification of gamebook mechanics. This roadmap does
  **not** redefine mechanics; it schedules them.
- [`gamebook-mechanics-coverage.md`](./gamebook-mechanics-coverage.md) вЂ”
  which mechanics are supported **today**. This roadmap says when the
  unsupported ones arrive.

## Where we are

The checklist 2.1 closes at gate Р¤10 with 40 Must and 19 explicit Nice
items. See [`checklist-tracker.md`](./checklist-tracker.md). Everything
in this roadmap is **after** that point and is **not** required for
acceptance.

## Part 1 вЂ” Gamebook mechanics (Р¤12вЂ“Р¤18)

Seven phases. Six architectural gaps (RNG, PROC, EXT, CROSS, MULTI, APP)
from [`gamebook-mechanics-coverage.md`](./gamebook-mechanics-coverage.md)
close all 21 unsupported mechanics. The foundation that makes these
phases tractable without re-architecting already exists:

- sealed `Condition`/`Effect` (Р¤1.2) вЂ” new variants are additive;
- N6 subroutines (Р¤4.7вЂ“Р¤4.8) вЂ” scaffolding for `Procedure`;
- versioned IR + migrations (Р¤5.3) вЂ” every phase bumps
  `Adventure.CURRENT_VERSION`;
- `CompiledAdventure` O(1) lookup (Р¤1.5.5.1) вЂ” the runtime does not
  change shape, only what happens inside a step.

**Ordering rationale:** RNG is first because most other gaps depend on
it (combat, character init, hybrid, boost). Procedures are second
because combat is the largest single feature. External outcomes and
cross-adventure state are independent and can be reordered. Authoring UI
is last, after the engine mechanics exist, mirroring the pattern of Р¤9
(author tools after the engine and reader are stable).

### Р¤12 вЂ” RNG foundation

**Goal:** a `RandomSource` abstraction + first IR nodes that consume it.

**Unlocks:** `M-NAV-RANDOM`, `M-NAV-EVENT`, `M-RES-RNG*` (HIGH / LOW /
DVD), `M-RES-HYBRID` (partial вЂ” with PROC in Р¤13),
`M-RES-BOOST`.

**Depends on:** Р¤10 (stable engine); no dependency on Р¤13вЂ“Р¤17.

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤12.1 | `RandomSource` interface + `Engine.step(randomSource, вЂ¦)` overload. Production: `SecureRandom`; tests: deterministic `SeededRandomSource`. | 2 | `Engine.step` accepts `RandomSource`; existing tests unchanged (overload with default); one test proves two runs with the same seed produce the same outcomes |
| Р¤12.2 | `Effect.Roll` / `Condition.Roll` вЂ” the three roll directions (HIGH, LOW, DVD). IR v3 + migration v2 в†’ v3 (identity вЂ” old files simply have no rolls). | 3 | `ConditionParser` accepts `roll_high(2d6 + skill >= 10)`, `roll_low(2d6 <= luck)`, `roll_dvd(2d6 + spd vs 2d6 + spd)`; golden updated; analyzer rejects malformed roll specs |
| Р¤12.3 | `M-RES-HYBRID` вЂ” a roll combined with a condition (`if has_sword && roll_high(...)`) | 1.5 | A scene with `has_sword` AND a roll works; analyzer warns when the roll depends on a stat that is never set |
| Р¤12.4 | `M-RES-BOOST` вЂ” resource-spending reroll / modifier (`spend 1 luck to reroll`) | 2 | A choice with `boost(luck, 1, reroll)` either spends and rerolls, or is `Rejected(Blocked(...))` when the resource is missing |
| Р¤12.5 | `M-NAV-RANDOM` вЂ” random link: `next_scene` determined by a roll | 1 | A scene's exit rolls a die, result indexes into a list of scene ids; both branches playable; `test_adventure.json` has a demo |
| Р¤12.6 | `M-NAV-EVENT` вЂ” random content event: RNG picks an **effect list**, not a transition | 1.5 | A scene rolls, applies one of two effect lists; state differs measurably between seeds |
| Р¤12.7 | Docs + `test_adventure.json` extended with one demo per roll type + `docs/engine-rng.md` | 1.5 | All M-RNG mechanics in `gamebook-mechanics-coverage.md` marked Supported; golden updated; `docs/engine-rng.md` stable |

**Gate Р¤12:** all six sub-mechanics work end-to-end on `test_adventure.json`; `RandomSource` is injectable; the same seed produces byte-identical `PlayerState` after a full playthrough.

**Scope guard.** Do **not** add "fudge" / "reroll entire playthrough" / hidden luck counters. Only what the coverage map lists under RNG. Anything else is a new mechanic в†’ new roadmap row.

### Р¤13 вЂ” Procedures and advanced navigation

**Goal:** a first-class `Procedure` node in IR, plus open-world / hub navigation.

**Unlocks:** `M-COMBAT-ROUND`, `M-COMBAT-CMP`, `M-COMBAT-DRAIN`,
`M-META-CRAFT` (atomicity), `M-NAV-FREE`.

**Depends on:** Р¤12 (combat needs RNG for to-hit rolls).

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤13.1 | `Procedure` node in IR (call / return with local state, bounded loop count). Reuses the stack idea from N6 but adds local variables and a step counter. | 4 | A `Procedure` with a loop and local state compiles, runs, and is testable in isolation; analyzer rejects unbounded loops |
| Р¤13.2 | `M-COMBAT-ROUND` вЂ” one round: attacker roll, defender roll, loser takes damage. Implemented as a `Procedure`. | 3 | A combat scene runs until one side reaches 0; each round visible in tests; `test_adventure.json` has a demo combat with a win and a loss path |
| Р¤13.3 | `M-COMBAT-CMP` вЂ” combat-ratio table (Lone Wolf style): a `Procedure` that maps `(attacker_skill в€’ defender_skill, roll)` to damage | 2.5 | Table-driven combat works; the table is IR data (not code); analyzer checks the table is complete for all ratios |
| Р¤13.4 | `M-META-CRAFT` вЂ” atomic crafting: a `Procedure` that checks ingredients, consumes them, produces the result, or rolls back on failure | 2 | A failed craft leaves the state unchanged (test: 3 ingredients, fail, 3 remain); a successful craft is atomic |
| Р¤13.5 | `M-NAV-FREE` вЂ” open-world / hub navigation: a scene with a list of "rooms" (scene ids) reachable from it; a persistent "current room" in progress | 3 | A hub scene with 4 rooms playable; returning to the hub remembers where the player was; `docs/engine-navigation.md` |
| Р¤13.6 | Docs + `test_adventure.json` combat + hub demos + golden | 2 | All PROC + `M-NAV-FREE` mechanics marked Supported; `docs/engine-procedures.md` stable |

**Gate Р¤13:** combat, crafting, and open-world navigation all work on `test_adventure.json`; the `Procedure` node is analysable (no infinite loops, no unbounded locals); analyzer reports combat-table gaps as errors, not warnings.

**Scope guard.** Combat is **single-player, turn-based**. No real-time, no grid, no spell-crafting loop. `M-COMBAT-MULTI` is Р¤17. Crafting is **atomic one-step**, not a tree of recipes.

### Р¤14 вЂ” Character initialization

**Goal:** build the starting `PlayerState` from rolls / choices, not from a hardcoded `initial_state`.

**Unlocks:** `M-STATE-BUILD`.

**Depends on:** Р¤12 (rolls).

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤14.1 | `Adventure.startBuild: BuildSpec?` in IR вЂ” rolls and/or choice menus (`roll 1d6+6 for skill`, `choose one of 4 disciplines`); replaces `InitialState` when present, augments when absent | 3 | A v4 adventure with `start_build` produces a `PlayerState` from rolls/choices; legacy `initial_state` still works unchanged |
| Р¤14.2 | Editor UI: "Character creation" tab in `AdventureEditorFragment` | 2 | Author can add rolls / choice menus; preview shows a sample `PlayerState` generated by three different seeds |
| Р¤14.3 | Docs + `test_adventure.json` demo + golden | 1.5 | `M-STATE-BUILD` marked Supported; migration v3 в†’ v4 (identity: old files have no `start_build`) |

**Gate Р¤14:** a new adventure can define `start_build` with a stat roll and a choice menu; three different seeds produce three different, valid starting states; a legacy adventure without `start_build` is unchanged.

### Р¤15 вЂ” External outcomes and real-time pacing

**Goal:** hooks for mechanics that the engine cannot decide on its own вЂ”
physical dexterity, puzzles, wall-clock timing.

**Unlocks:** `M-RES-PHYS`, `M-RES-PUZZLE`, `M-META-REALTIME`.

**Depends on:** Р¤10 only (independent of Р¤12вЂ“Р¤14).

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤15.1 | `Condition.ExternalOutcome(name)` вЂ” a condition the engine treats as "decided by the caller"; `:app` provides the boolean (mini-game result, drawn line, found object) | 2 | A scene gated by `external_outcome("draw_line")` plays: `:app` shows the mini-game, returns the result, engine advances. Test uses a stubbed outcome |
| Р¤15.2 | `M-META-REALTIME` вЂ” wall-clock pacing (delay before a choice, timer countdown) as an `:app`-level feature that gates the `StepResult` | 2 | A choice with `delay_seconds(120)` is disabled until the timer expires; `:app` shows countdown; engine knows nothing about wall clock |
| Р¤15.3 | Docs + `test_adventure.json` demo + golden | 1.5 | `M-RES-PHYS`, `M-RES-PUZZLE`, `M-META-REALTIME` marked Supported; `docs/engine-external.md` |

**Gate Р¤15:** an external outcome can gate a choice; the engine never sees the mini-game code; a wall-clock timer can gate a choice without keeping the app awake.

### Р¤16 вЂ” Cross-adventure state

**Goal:** state that survives across adventures and playthroughs.

**Unlocks:** `M-META-XFER`, `M-META-PERSIST`, `M-META-LEGACY`.

**Depends on:** Р¤10 (saves, S1вЂ“S6) + Р¤13 (procedures, for skill carry-over if any).

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤16.1 | `LibraryState` (separate from `ProgressData`) вЂ” per-library, not per-adventure. Fields: which books finished, which endings seen, per-book "persistent" flags | 3 | Two adventures in a library share `LibraryState`; progress of one does not overwrite the other |
| Р¤16.2 | `M-META-XFER` вЂ” character transfer between adventures of a series: `Adventure.accepts_transfer_from: List<String>` | 2 | Playing "Book 2" can import the final `PlayerState` of "Book 1"; conflicts (skill missing) reported, not silently defaulted |
| Р¤16.3 | `M-META-PERSIST` / `M-META-LEGACY` вЂ” flags set in one playthrough that persist to the next; legacy modifiers | 3 | A flag set in run 1 changes the start of run 2 (test with two linked runs) |
| Р¤16.4 | Docs + `test_adventure.json` demo (two-adventure series) + `docs/engine-library-state.md` | 2 | `M-META-XFER` / `PERSIST` / `LEGACY` marked Supported; migration of any new IR fields |

**Gate Р¤16:** two adventures in one library can transfer a character; a persistent flag set in one is visible in the next; `LibraryState` is not lost on app restart.

### Р¤17 вЂ” Meta-mechanics

**Goal:** the remaining exotic mechanics.

**Unlocks:** `M-COMBAT-MULTI`, `M-META-MOD`, `M-META-TIME` (turn counter as first-class).

**Depends on:** Р¤12 (RNG), Р¤13 (combat), Р¤16 (library).

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤17.1 | `M-META-TIME` вЂ” a first-class turn / day counter with an author-visible action cost per step; exhaustion is `StepResult.Rejected(Blocked(...))` or `Success(isDead = true)` per author spec | 2 | A playthrough with a 30-day limit ends correctly; the analyzer shows estimated "days to finish" per branch |
| Р¤17.2 | `M-META-MOD` вЂ” modular content: a side IR fragment (`Module`) that an adventure can opt into; collision on ids reported | 2.5 | A small module adds one scene and one item to a base adventure; test verifies the merge and a collision report |
| Р¤17.3 | `M-COMBAT-MULTI` вЂ” two-player simultaneous combat | 5 | Two devices, one match, both see the same outcome. **Only if** Р¤17.1 / Р¤17.2 land and there is demand. Otherwise parked. |
| Р¤17.4 | Docs + `test_adventure.json` demo + `docs/engine-meta.md` | 2 | All `M-META-*` marked Supported (except multi, which may stay Partial) |

**Gate Р¤17:** `M-META-TIME`, `M-META-MOD` work end-to-end; `M-COMBAT-MULTI` either lands or is explicitly parked in `gamebook-mechanics-coverage.md` with a rationale.

**Scope guard.** Multiplayer is **offline two-device** (local network, no server). If it needs a backend, it moves out of the roadmap into a separate product decision.

### Р¤18 вЂ” Authoring UI for new mechanics

**Goal:** bring the author tools up to date with Р¤12вЂ“Р¤17, mirroring what
Р¤9 did for the base feature set.

**Depends on:** Р¤12вЂ“Р¤17.

| ID | Task | Days | Done when |
|---|---|---|---|
| Р¤18.1 | Editor for `Procedure` (combat and crafting): a visual loop editor, not a text DSL | 4 | Author builds a 3-round combat with two effects in one scene; preview shows the effect on `PlayerState` |
| Р¤18.2 | Editor for rolls: choose direction, dice, threshold; live preview with a "roll 10 times" button | 2 | Author sees the distribution of outcomes before playing |
| Р¤18.3 | Editor for cross-adventure links: pick `accepts_transfer_from`; show `LibraryState` keys available | 2 | Author links book 2 to book 1; a "test transfer" button shows the resulting state |
| Р¤18.4 | Editor for external outcomes: pick mini-game template; define the boolean mapping | 2 | Author picks "draw line" mini-game, defines "success = line does not intersect"; preview stubs the result |
| Р¤18.5 | End-to-end audit: a full authoring scenario covering RNG + combat + transfer | 2 | The scenario runs without leaving the app; results in `docs/authoring-tools.md` |
| Р¤18.6 | Docs | 1.5 | `docs/authoring-tools.md` and `docs/authoring-guide.md` cover every new mechanic |

**Gate Р¤18:** the editor exposes every mechanic that Р¤12вЂ“Р¤17 added; the end-to-end authoring scenario succeeds; the analyzer is up to date (all new checks surface inline, per A5 from Р¤9).

## Part 2 вЂ” Nice-to-have from Appendix B

17 explicit Nice items + 10 `.advanced` extensions. Grouped by domain;
each row says what makes it actionable (the "entry trigger"). None of
these block acceptance.

| ID | Item | Trigger |
|---|---|---|
| S3 | Undo | After Р¤5 (delta model exists) |
| S4 | Backlog (history viewer) | After S3 |
| S7 | Compact history | After S5 + P2 (i.e. after Р¤5) |
| P3 | Compact snapshots | After S5 + P2 |
| U1 | Themes (dark / light, separately from system) | After U9.base (Р¤6) |
| U17 | Start-screen preference: Menu / Library / last-read scene | After U12 menu stabilizes |
| U18-C | Full project workspace: metadata, versions, history/backups, draft DB; successor to U18-A | After U18-A; optional |
| U8 | Reduced motion (extended) | After U9.base |
| U10 | Lint-choice | After A5 (Р¤9) |
| L5 | Plurals | After L1вЂ“L4; StringId already designed for plural forms |
| L7 | Incremental localization | After L4, when the catalog exceeds ~500 strings |
| L8.sort | Library language sorting/filtering (sort by source/catalog language, Unknown last) | After L8.base language badge/status; when the library has enough multilingual quests to need it |
| E2 | PWA | If E1.base returns to scope, or as a standalone export once Р¤7 stable |
| E3 | Mobile distribution (Play Store / F-Droid) | After Р¤10, once the app is stable |
| E4 | Steam | Only if E1.base returns to scope (needs JS runtime) |
| E6 | Embedding (integrate the reader into another app) | After E5 (schema + round-trip) |
| A2 | Graph visualisation | After A5 (realtime linter); it is a visualisation of the analyzer, not the other way around |
| A7 | Merge tool | After N5 (explicit merge) and A2 |
| X1 | Plugins | After X3.base (stable docs) and A5 |
| Q3 | Analytics | вљ  Conflicts with Q2.base (no telemetry). Only opt-in, local, with explicit consent |

### S3a вЂ” Step back from any scene

**Status:** shipped in Р¤1.7.1b-followup (2026-11-08). Recorded here
for traceability.

**Goal:** the player can step back one scene at any point, not
only after death вЂ” e.g. walked into a gated scene, decided not to
walk N steps, wants to undo.

**What it needed (small вЂ” ~30 lines):**
- **Single-level undo.** `previousStepSnapshot` already holds the
  previous scene's state (saved in `updateChoices` before the
  transition). No `ArrayDeque` is needed: a book-game allows only
  one step back, plus "to chapter start" and "restart adventure"
  вЂ” all three snapshots already exist.
- **`previousStepSnapshot = null` after a step back.** Prevents
  chaining. Done in `restoreSnapshot` (single source of truth for
  any caller).
- **UI:** menu item "в†© РЁР°Рі РЅР°Р·Р°Рґ", visible only when
  `previousStepSnapshot != null`, not in preview mode, and not on
  the death screen (the death screen has its own button).
- **Gate interaction:** `restoreSnapshot` already called
  `resetGate()` вЂ” with this feature, that call became functional
  (no longer a no-op). Leaving a gated scene discards its gate
  progress; returning re-engages the gate (repeatable) or shows it
  already passed (non-repeatable).

**Depends on:** nothing new вЂ” the state was already there.

**Entry trigger:** shipped alongside Р¤1.7.1b (persistence of
`passedGates`) вЂ” the two are complementary: without persistence,
a non-repeatable gate's "passed" state would not survive a step
back across app restarts; without step back, the gate progress
could only be reset by restarting the adventure.

**`.advanced` extensions** (do not have separate rows; they are extensions
of the parent Must and are picked up opportunistically):

| Extension | Parent | When it becomes actionable |
|---|---|---|
| N6.advanced (loops in subroutines) | N6 | With Р¤13 (`Procedure` already needs bounded loops) |
| N7.advanced (beyond AND/OR/count) | N7.base | If authors ask; needs an ADR |
| U4.advanced (automatic contrast adjustment) | U4.base | If users ask |
| L8.advanced (dynamic language loading) | L8.base | If more than 3 languages are needed |
| E1.advanced (full PWA offline) | E1 | If E2 (PWA) enters scope |
| A6.advanced (random-walk test generator) | A6 | If authoring needs more test data than the sample file |
| P1.advanced (10k+ scenes) | P1.base | If a real adventure hits the 2k ceiling; needs a measurement first |
| P4.advanced (incremental / cancellable analysis) | P4.base | If the analyzer becomes a UI bottleneck on a 2k-scene project |
| X3.advanced (community docs) | X3.base | If contributors ask for an external wiki |
| Q2.advanced (IndexedDB / local cache) | Q2.base | Only with Q3 (analytics), which is opt-in and unlikely |

### Additional Nice items (identified 2026-11-07)

These two blocks were identified during the UI/UX foundation (U11вЂ“U14)
and localization (L1вЂ“L4) discussions in the checklist. They are Nice-class
work **after** Р¤10 and do **not** block acceptance. They live here rather
than in Appendix B because Appendix B is the **frozen** checklist 2.1 list
вЂ” new items found later belong to the roadmap, not to the contract.

#### Author themes (U15)

**Goal:** let an author attach a visual style to their adventure вЂ”
fonts, colours, background, spacing вЂ” so that a horror adventure looks
different from a cozy one, without the user having to change system
settings per book.

**What U13/U14 (Must, Р¤6.3/Р¤6.4) already provide:** the **mechanism** вЂ”
`theme.json` schema, `ThemeManager`, levels (user / author / default),
priority rules (especially with reduced motion and high contrast),
whether the theme travels with the adventure or lives separately. U13/U14
are Must because they define **how** theming works. U15 is the **author
feature** built on top.

**Not to be confused with:** U1 (dark/light as a user preference) вЂ” that
is a per-user setting, part of the default theme, not an author feature.

| ID | Task | Days | Depends on |
|---|---|---|---|
| U15.0 | **Minimal author theme editor (MVP):** choose a preset, edit core reader tokens/font, save/delete `<project>/theme.json`, preview via the existing reader preview | 3 | U14 |
| U15.1 | Editor UI: author picks a theme (from a shipped set), overrides individual properties (font, colours, background), previews the reader with the theme applied | 3 | U14 (must), Р¤9.3 (preview) |
| U15.2 | Theme distribution: package `theme.json` inside the adventure ZIP (E7), or as a sidecar file `Themes/<adventure-id>.json` вЂ” pick one, document in `docs/theming.md` (U13 already reserves the decision) | 1.5 | U13, U14 |
| U15.3 | Inheritance and precedence tests: user's reduced motion and high contrast **win** over the author's theme (accessibility cannot be silently overridden); document the exact rules; automated tests | 2 | U15.1 |
| U15.4 | Docs: extend `docs/theming.md` and `docs/authoring-guide.md` with the author-facing workflow | 1.5 | U15.3 |

**Gate U15:** author can attach a theme to an adventure; the reader uses
it; the user's accessibility settings still win where they should; a
"default" adventure and a "themed" adventure side by side demonstrate the
difference; documentation is stable.

**Entry trigger:** after Р¤10 (checklist accepted) **and** after U14 has
shipped and seen at least one release cycle вЂ” otherwise we would be
designing the author UI against an unstable user-facing theme mechanism.

#### Translation workflow (T1вЂ“T4)

**Goal:** let an adventure be translated into multiple languages, shipped
with all of them, and updated when the source changes вЂ” without the
translator needing to work inside the Android app.

**What L1вЂ“L4 (Must, Р¤7) already provide:** string extraction
(`extractStrings` в†’ `StringCatalog`), stable `StringId` (structural
path, survives text edits), context export, PO/XLIFF round-trip. These
are **file-level** primitives. What they do **not** provide: how multiple
translations of the **same** adventure live together, how a translation
is updated when the source changes, how to validate a translation before
shipping.

| ID | Task | Days | Depends on |
|---|---|---|---|
| T1 | Multi-language packaging: one adventure Г— N languages, linked by `StringId`. Format: either `adventure.json` + `strings/<locale>.json` inside the ZIP (E7), or a parallel `adventure.<locale>.json` вЂ” pick one, document in `docs/localization.md` | 3 | L1вЂ“L4 (Р¤7), E7 (ZIP) |
| T2 | Translation update flow: diff current source against the last translated source, list stale `StringId`s, mark them in the editor (U10 realtime-linter picks them up). "Update translation" button in the editor | 2.5 | T1, Р¤9.2 (linter) |
| T3 | Placeholder validation: `%d`, `{name}`, `${var}` вЂ” check that translations contain the same placeholders as the source, in the same positions; reject translations that drop or duplicate a placeholder; automated test in the exporter/importer | 2 | L4 (PO/XLIFF), T1 |
| T4 | Translator UI (minimal): import `.po`, apply to the current IR, show completeness ("142/150 strings translated"), export back; not a full CAT tool, just a round-trip in-app | 2 | T3, Р¤9 (editor infrastructure) |

**Gate T1вЂ“T4:** an adventure with two translations (ru/en) ships as one
ZIP; the reader picks the language from the user's UI locale; the editor
shows stale strings after a source edit; placeholder mismatches are
blocked at import; a translator can round-trip `.po` inside the app.

**Entry trigger:** after Р¤10 (checklist accepted) **and** after L1вЂ“L4
have shipped; T1 depends on E7 (ZIP) being stable.

#### Chapter/location shells (G1)

**Status:** research only. Not scheduled, not required for Р¤7B or acceptance.

**Goal:** make chapters and places optional **shells** around scenes so an
author can attach rules to a whole group, for example:

- a condition that applies in every scene of a place;
- a condition that applies only in the first chapter;
- shared metadata used by the editor, analyzer and reader;
- a place for future group-level state without duplicating conditions on
  every scene.

This is **not** a replacement for scene conditions and not a gate. A shell
should add scope and context, not hidden gameplay.

### Why it is useful

- Large adventures repeat the same condition in many scenes ("inside the
  city", "chapter 1 only", "while the curse is active").
- The editor needs a natural place to group scenes without forcing every
  adventure into linear chapters.
- Locations can exist without chapters, and chapters can contain several
  locations.
- The analyzer could validate group membership, unreachable groups and
  contradictory scoped rules.

### Why it is not trivial

- Not all adventures have chapters or locations.
- A scene can be reachable from several chapters/locations; membership is
  not always exclusive.
- Chapters can be non-linear, parallel, looped or revisited.
- Locations can be nested (city в†’ district в†’ room).
- A scene can move between a place or chapter during authoring, or a group
  can be renamed.
- Group conditions must have clear precedence against scene conditions,
  choices, invariants and global rules.
- A shell must not become an implicit gate or silently change runtime
  behaviour.
- Group metadata must not be encoded into scene IDs or translation keys;
  IDs must remain stable when grouping changes.

### Design questions

1. Is the shell one generic `Group` with `kind = CHAPTER | LOCATION`, or
   two separate IR types?
2. Can a scene belong to one chapter, many chapters, one location, or
   many locations?
3. Is chapter membership exclusive and ordered, or just a tag?
4. Are locations nested? If yes, is condition inheritance automatic?
5. What does "global condition" mean exactly:
   - condition AND-ed with every scene condition?
   - evaluated only on entry?
   - evaluated on every action?
   - can it produce effects, or only availability/visibility?
6. Precedence: user accessibility > author rules; then what order between
   group, scene, choice and invariant conditions?
7. Do groups have explicit start/end scenes, or only membership?
8. How do cross-group transitions, loops and merge points work?
9. How does a group interact with step gates, chapter restart and death?
10. How are groups represented in the editor: list, tabs, breadcrumbs,
    map? A map is not required.
11. How are group changes handled after localization IDs are frozen?
12. What is the IR/save migration? Groups should be additive and optional.

### Possible shape

Keep identity stable and make grouping contextual:

```text
Group
  id: stable technical ID
  kind: CHAPTER | LOCATION
  title: display only
  sceneIds: references
  conditions: optional scoped conditions
```

Scenes keep their own stable IDs and do not derive translation keys from
the group. Translation context may show:

```text
Chapter: The Forest
Location: Old Mill
Scene: The locked door
```

but the catalog key remains:

```text
scene.<stableSceneId>.text
```

### Possible stages

| ID | Work | Depends on |
|---|---|---|
| G1.0 | Design/ADR: semantics, membership, condition precedence, IR shape | Demand and 7B/Р¤9 stable |
| G1.1 | Optional IR groups + migration; no runtime changes yet | G1.0 |
| G1.2 | Runtime/analyzer support for scoped conditions | G1.1 |
| G1.3 | Editor UI: create groups, assign scenes, edit scoped conditions | G1.2 |
| G1.4 | Docs, examples, test adventure, gate | G1.3 |

**Entry trigger:** after 7B and after the editor has real grouping demand.
If only a few adventures need it, a simpler scene tag may be enough. Do not
make this a prerequisite for localization.

**Explicit non-goals:** no hierarchical IDs, no mandatory chapters for all
quests, no automatic gates, no map-based scene editor, no hidden global
state.

### i18n cleanup вЂ” RU source comments (C1)

**Goal:** translate every remaining Russian **source comment** (`// вЂ¦`
and `/** вЂ¦ */` KDoc) in `:app/src/main/java/` to English, per
[`CONTRIBUTING.md`](../CONTRIBUTING.md)'s "source-code comments are in
English" rule.

**Status (as of 2026-11-15).** User-facing migration is complete across
`:app` **and** `:engine`:

- every user-facing string lives in
  `app/src/main/res/values/strings.xml`;
- `:engine` **code** is clean of RU (data defaults that used to carry
  RU вЂ” `DeathScene.text = "рџ’Ђ Р’С‹ РїРѕРіРёР±Р»Рё."`, `Dto.DeathSceneDto.text`,
  `:app/data/Adventure.author = "РќРµРёР·РІРµСЃС‚РµРЅ"` вЂ” are now empty strings,
  and the reader / library fall back to `R.string.*`; see 3b-6h in
  `progress-log-4.md`);
- KDoc **quotations** of UI strings remain in both `:app` and
  `:engine` (e.g. `:engine/.../parse/StepResult.kt:33` quotes
  `"РЅРµРґРѕСЃС‚СѓРїРЅРѕ"`, `:engine/.../format/JsonToIr.kt:597` quotes
  `В«РџСЂРѕРІРµСЂРёС‚СЊВ»`, `:engine/.../ir/types/TypeChecker.kt:59` quotes the
  Р¤2.2 DoD), and are covered by this item вЂ” they are citations, not
  Russian prose.
- `HardcodedText = 0` in every layout except the debug-only ones
  (`dialog_debug_*`, `item_debug_*`), which are exempt per
  [`i18n-policy.md`](./i18n-policy.md);
- every `Toast` / `AlertDialog` / `setText` for the user in `:app` goes
  through `getString(R.string.вЂ¦)`.

What remains is **developer-facing**: `// ---------- Section ----------`
dividers, a few `//` notes in adapters, and `Р¤`-prefixed KDoc вЂ” see the
table below.

**Data defaults vs user-facing strings.** A `String` constant inside
`:engine` IR or `:app` data classes is user-facing **iff** the UI reads
it directly. The `test_adventure.json` reference sample writes
`author`, `death_scene.text`, `display_name`, etc. explicitly, so the
defaults only fire for legacy files вЂ” but where they do, they land on
screen. 3b-6h converted every such default to an empty `""` and moved
the user-visible fallback into `R.string.*` in `:app`. Remaining RU
constants in code (e.g. `AdventureEditorViewModel` translit map, JSON
`Chapter.title = "Р“Р»Р°РІР° $N"`) are **not** user-facing: the first is a
transliteration table, the second is never rendered (UI regenerates
chapter titles from editor state).

| File | ~blocks | Kind |
|---|---|---|
| `ui/editor/AdventureEditorFragment.kt` | ~14 | `// --- Section ---` dividers + a few notes |
| `ui/editor/AdventureEditorViewModel.kt` | ~10 | `// --- Section ---` dividers + `Р¤2.7` KDoc |
| `ui/editor/EditorSceneAdapter.kt` | ~15 | `// --- Section ---` dividers |
| `ui/editor/VariablesAdapter.kt` | ~4 | KDoc header (Р¤2.7) + 3 notes |
| `ui/editor/EditorHelpers.kt` | 1 | KDoc `/** Renders one tag row вЂ¦ */` |
| `ui/editor/InitialStateAdapter.kt` | 1 | (already fixed to `// Tag rows` in 3b-6c вЂ” one left as example) |
| `utils/StoryStatsService.kt` | 3 | `/** вЂ¦ */` + 3 `//` notes |
| `data/ProgressData.kt`, `data/EditorModels.kt`, `data/Adventure.kt` | ~15 | KDoc referencing `Р¤2.7` / `Р¤1.7.5` |
| `utils/StoryValidator.kt` | ~10 | `Р¤2.6`-prefixed KDoc |
| `:engine/.../parse/StepResult.kt`, `Condition.kt`, `ir/DeathScene.kt`, `ir/Outcome.kt`, `format/JsonToIr.kt`, `ir/types/TypeChecker.kt`, `ir/types/TypeInference.kt` | ~7 | KDoc quotations of UI strings / DoD text (per В§1, translation deferred to the same Р¤7.3 pass) |

**Why deferred.** Two reasons:

1. **Nuance.** Many comments carry a deliberate reference вЂ” `Р¤2.7 DoD`,
   `Р¤1.7.5` decision, direct quotes from `checklist-tracker.md`. A
   batch-by-batch translation risks dropping that reference. One
   translation pass, once, preserves it.
2. **Terminology alignment.** RU в†’ EN for "РјРµС‚РєР°", "СЃС†РµРЅР°", "С€Р°Рі",
   "СЃС‚Р°С‚", `Р¤`-prefix retention, is a **single decision**. Doing it in
   the same change as `values-en/` guarantees source comments and
   resource strings use the same final terms.

**Entry trigger:** Р¤7.3 (localization). Do it as the **first sub-step**
of Р¤7.3 вЂ” before adding `values-en/` вЂ” so that source-comment terminology
and resource-string terminology land together.

**What stays in Russian forever** (by policy, not this item):

- `Logger.log(вЂ¦)` вЂ” diagnostics, not user-facing.
- Debug-panel strings вЂ” `showDebugPanel` and friends.
- `docs/progress/progress-log-1.md`, `progress-log-2.md` вЂ” historical
  records; `documentation-rules.md В§1` explicitly says "do not translate
  this file retroactively".
- `Р¤`-prefix in KDoc and comments вЂ” project terminology, not Russian
  prose (`documentation-rules.md В§1`, "The `Р¤` prefix is project
  terminology, not Russian text").

### Data path cleanup (after Р¤1.7.5)

The same adventure JSON has **two representations** in the codebase
вЂ” `:app/data/Adventure` (Gson POJO, lossy) and `:engine/ir/Adventure`
(kotlinx.serialization, full). IR-only fields (`is_ending`, `gate`,
`gate_repeatable`, `version`, `start_scene`, `variables`) silently
vanish whenever data passes through `:app/data/Adventure`. This is
the class of bug behind Р¤1.7.1a-fix (`AdventureListFragment` в†’
reader) and the `is_ending`-in-preview limitation of Р¤1.7.5 (fixed
by adding the field to the POJO, but `gate` / `gate_repeatable`
still drop on the same path вЂ” **gates in preview still do not
work**).

Three steps, in order. Each is independently shippable; b3 is
blocked on the exporter (Р¤8).

#### b1 вЂ” `AdventureListFragment` reads IR

**Goal:** the library list stops going through
`:app/data/Adventure` for reading. `parseAdventureFromUri` в†’
`JsonToIr.parse` в†’ `:engine/ir/Adventure`. `AdventureAdapter` takes
`List<:engine/ir/Adventure>` (fields `title` / `author` /
`description` are identical to the POJO).

**Why now, why safe:** the list already does not pass
`adventure_json` to the reader (Р¤1.7.1a-fix вЂ” only
`adventure_file_uri`). So the POJO is used solely for the list
display, and its lossy nature has no observable effect on the
list. Migrating removes a latent path, not a live bug.

**Scope:** ~15 lines, `:app/ui/list/`. No new tests вЂ” the existing
`:engine` tests (`RealAdventureTest`, `GoldenIrTest`) already cover
`JsonToIr.parse` on `test_adventure.json`. Smoke: the list still
shows the same title / author / description.

**Depends on:** Р¤1.7.5 (shipped 2026-11-09).

#### b2 вЂ” `:app/data` gets `gate`, `gate_repeatable`, `version`, `start_scene`

**Goal:** the editor write path emits enough fields for the reader
to see gates and `is_ending` in preview. **No IR migration** вЂ” the
`:app/data` POJO is extended to match the adventure JSON exactly
for the fields the reader needs.

**What it does:**
- `:app/data/Scene` += `gate: Int?` (`@SerializedName("gate")`),
  `gateRepeatable: Boolean?`
  (`@SerializedName("gate_repeatable")`).
- `:app/data/Adventure` += `version: Int?`
  (`@SerializedName("version")`), `startScene: String?`
  (`@SerializedName("start_scene")`).
- `EditorScene` += `gateRequiredSteps: Int = 0`,
  `gateRepeatable: Boolean = false` (the editor already has these
  conceptually вЂ” `requiredSteps` was for the legacy chapter-level
  gate; move to per-scene).
- `loadFromUri` reads them; `buildAdventure()` writes them.
- UI: a "рџЋЇ РЁР°РіРѕРІС‹Р№ РіРµР№С‚ РЅР° СЌС‚РѕР№ СЃС†РµРЅРµ" checkbox + a steps input,
  mirroring `cb_chapter_end` / `layout_steps` (which currently write
  to `chapter.required_steps` вЂ” legacy вЂ” and should be **replaced**
  by per-scene `gate`).

**Result:** preview shows the gate indicator for `health_test`
(`gate: 1`), and the editor saves files with `gate` /
`gate_repeatable` / `version` / `start_scene` intact.

**Why not full IR migration now:** `loadFromUri` iterates
`:app/data/Scene` and calls `extractTags(scene, tagDefs)`, which
reads `scene.setFlags` / `removeFlags` / `modifyStats`. IR's
`Scene` has `effects: List<Effect>` instead. Migrating
`loadFromUri` to IR is **~50 lines of logic rewriting**, not a
call-site swap. b2 achieves the observable goal (gates in preview)
without touching that logic. Full migration goes to b3.

**Scope:** ~40 lines, `:app/data/` + `:app/ui/editor/`.
**No unit tests** вЂ” `:app/data` is a transitional model that will
be deleted in b3 (after Р¤8); unit tests for it would be investment
in throwaway code. Smoke covers it: preview of `health_test`
shows "РџСЂРѕР№РґРµРЅРѕ 0 РёР· 1"; editor saves and loads files without
losing `gate` / `gate_repeatable`.

**Depends on:** b1 (independently shippable, but ships right after).

#### b3 вЂ” editor on IR; delete `:app/data/Adventure`

**Goal:** the last consumer of `:app/data/Adventure` вЂ” the editor
write path вЂ” moves to `:engine/ir/Adventure` + `IrToJson` (for
writes) / `JsonToIr.parse` (for reads). `:app/data/Adventure.kt` is
deleted.

**Blocked on:** **Р¤8 (`IrToJson`)**. Without an exporter that
serialises IR back to the adventure JSON format (`"has_sword"`,
not `{"type": "has", "name": "sword"}`),
`buildAdventure()` cannot produce a file that `JsonToIr.parse`
will read back. `Adventure.serializer()` is **not** a substitute вЂ”
it emits the IR shape, not the adventure shape.

**What it does (after Р¤8):**
- `buildAdventure()` returns `:engine/ir/Adventure`; writes via
  `IrToJson.encode(adventure)`.
- `loadFromUri` uses `JsonToIr.parse`; iterates
  `:engine/ir/Chapter` / `:engine/ir/Scene`; `extractTags` reads
  `scene.effects` (`Effect.SetFlag` / `RemoveFlag` / `ModifyStat`).
- `:app/data/Adventure.kt` deleted.

**Pre-written round-trip tests** (in `:engine`, before this
starts):
- `Adventure` (constructed by `test_adventure.json`) в†’
  `IrToJson.encode` в†’ JSON в†’ `JsonToIr.parse` в†’ IR в†’ structurally
  equal to input.
- These tests will fail to compile before `IrToJson` exists вЂ”
  which is exactly the point of "blocked on Р¤8".

**Scope:** ~200 lines, 3вЂ“4 sections. Requires a **full editor
smoke pass** afterwards: create / load / edit / save / preview /
map / statistics. The editor was not smoke-tested during Р¤1.7.1a вЂ”
this is the first time we actively test it.

**What NOT to do (for all three):**
- Do not delete `:app/data/Adventure.kt` before b3.
- Do not merge b1 / b2 / b3 into one PR вЂ” three independently
  testable steps.
- Do not merge with `format/json/` restructure вЂ” different modules,
  different scope.
- Do not write unit tests for `:app/data` in b2 вЂ” it is a
  transitional model, deleted in b3.

#### `format/json/` restructure

**Goal:** move JSON-format files under `format/json/` so the
directory layout self-documents the format boundary. No behaviour
change вЂ” pure `git mv` + package renames.

**What it touches:**
- `format/JsonToIr.kt` в†’ `format/json/JsonToIr.kt`
- `format/dto/` в†’ `format/json/dto/`
- `format/JsonToIrTest.kt`, `RealAdventureTest.kt`, `GoldenIrTest.kt`,
  `GoldenWriter.kt` в†’ `format/json/`
- `format/SchemaFingerprintTest.kt` в†’ `ir/` вЂ” it pins the IR
  schema, not JSON, so it belongs next to the classes it guards.
- `test/resources/golden_ir.json` в†’ `test/resources/json/golden_ir.json`
- `test_adventure.json` is still copied from `:app` вЂ” into
  `test/resources/json/`
- `engine/build.gradle.kts`: `processTestResources { into("json") }`;
  `updateGolden` path and `GoldenWriter.GOLDEN_PATH` updated to match.
- Package declarations in the moved files updated
  (`вЂ¦format` в†’ `вЂ¦format.json`, `вЂ¦format.dto` в†’ `вЂ¦format.json.dto`,
  `SchemaFingerprintTest` в†’ `вЂ¦ir`).

**What it does NOT change:**
- `ConditionParser` stays in `parse/` вЂ” moving it to `ir/` would
  create an `ir в†’ parse` dependency (data depending on parsing
  infrastructure), which inverts the layer direction.
- No `AdventureFormat` / `AdventureImporter` / `FormatDetector`.
  Those are multi-format abstractions (see next entry).
- No `IrToJson`. That arrives with the exporter (Р¤8).

**Depends on:** Р¤1.7.5 (`is_ending` in the editor) вЂ” the same PR
that changes `AdventureEditorViewModel.buildAdventure()` to write
`is_ending` also touches the `:app в†’ :engine` boundary, so doing
`format/json/` in the same window avoids two separate `:app`
round-trips. But they are separate PRs.

**Entry trigger:** immediately after Р¤1.7.5 ships. Small, ~1 hour,
no behaviour change (`./gradlew :engine:test` proves it).

#### Multi-format support (Twine / Ink / ChoiceScript)

**Goal:** let Adventure import adventures written in other
gamebook / interactive-fiction formats вЂ” Twine (Twee, HTML,
Twison), Ink, ChoiceScript, Yarn, Adventuron.

**Not yet.** This is a **post-Р¤10** feature with a concrete trigger:
the first time a real author brings a non-JSON file and asks for
it. Until then, the entire abstraction (`AdventureFormat`,
`AdventureImporter`, `ImportResult`) is designed against **zero**
real formats beyond JSON вЂ” the classic YAGNI violation. When the
first non-JSON format arrives, we will have **two** real cases, and
the right abstraction will be obvious; designing now is guessing.

**When the trigger fires, do this** (design reviewed 2026-11-07):

- **Layout: one format = one folder.** `format/json/`, `format/twine/`,
  `format/ink/`. Shared code stays in `format/` (or `format/common/`).
  Do **not** create `parsers/` + `converters/` + `models/` вЂ” the
  anti-pattern is a horizontal split that loses the format boundary.
- **`AdventureFormat` interface:** `id: String`,
  `detect(content: String): Boolean` (content sniffing only вЂ”
  no hint/extension; those are `AdventureImporter`'s concern),
  `parse(content: String): ImportResult`.
- **`AdventureImporter`:** hint в†’ extension в†’ content sniffing;
  `в‰Ґ2` detects в†’ `AmbiguousFormat` (never pick silently);
  `0` в†’ `NoFormatFound`.
- **`ImportResult`:** `format`, `adventure: Adventure?`,
  `warnings: List<ImportWarning>`, `errors: List<ImportError>`.
  `ImportError` is **not** `ParseError`: add
  `ImportError.Unsupported(feature, location, detail)` вЂ” "parsed
  but IR cannot express" (Twine `<<if>>`, ChoiceScript
  `*gosub_scene`). Wrapping `ParseError.FromParser(errors)` keeps
  parser errors intact.
- **Lossy policy.** Macros в†’ error (not silent loss). Presentation
  (inline HTML/CSS, base64 images) в†’ warning + strip
  (`ImportWarning.PresentationStripped`). Decided inside
  `<Format>ToIr`, never in sub-parsers.
- **Intermediate model** only when (a) the format has >1 sub-format
  (Twee / HTML / Twison) **or** (b) it needs normalisation before IR
  (Ink knot/stitch). Otherwise direct `<Format>ToIr`.
- **`FormatDetector`** is created **only when the second format
  lands** вЂ” with one format there is nothing to detect.
- **`docs/import-formats.md`** is written at the same time as the
  first non-JSON format вЂ” not before (see
  [`documentation-rules.md`](../documentation-rules.md) on
  not documenting what does not yet exist).

**What NOT to do before the trigger:**
- Do not create empty `twine/`, `ink/` folders "for the future" вЂ”
  dead code.
- Do not add `extensions` to IR "so Twine round-trips" вЂ” only if a
  concrete round-trip requirement arrives.
- Do not unify the editor write path (`:app/data/Adventure` в†’
  `:engine/ir/Adventure` + `Adventure.serializer()`) as part of
  multi-format work вЂ” that is Р¤1.7.5's job, done already.
- Do not build `IrToJson` before Р¤8 (export).

**Entry trigger:** a real author brings a non-JSON file. Not
before.

**Depends on:** Р¤10 (checklist accepted) **and** the trigger above.

## Part 3 вЂ” Distribution / community

Not a phase; a set of decisions that open after acceptance (Р¤10).

- **E3 Mobile distribution** вЂ” Play Store and F-Droid. Needs: signed
  release build, privacy policy, store screenshots. Triggers only after
  Р¤10 + a stable `docs/` set (X3.base from Р¤10 already covers this).
- **E4 Steam** вЂ” only if E1.base (single-file HTML) returns to scope.
  Without a JS runtime, there is no Steam build.
- **Community docs** вЂ” see X3.advanced in Part 2. Only when contributors
  ask for a wiki or forum; a pre-alpha project does not need a community
  platform.

No dates. No promises. Every item here is triggered by a concrete
question, not by a calendar.

## How to update this file

- **Add a mechanic to Р¤12вЂ“Р¤18** вЂ” first add the mechanic to
  [`research/gamebook-mechanics.md`](./research/gamebook-mechanics.md),
  then add the status row to
  [`gamebook-mechanics-coverage.md`](./gamebook-mechanics-coverage.md)
  with "Planned: Р¤xx" вЂ” this roadmap already has the phase.
  Only if the mechanic does not fit **any** phase, add a new phase here.
- **Change a phase's content** вЂ” update the phase table; also update
  the "Unlocks" list; also update the corresponding rows in
  [`gamebook-mechanics-coverage.md`](./gamebook-mechanics-coverage.md)
  so the roadmap and coverage map stay in sync.
- **Close a phase's gate** вЂ” add an entry to
  [`progress/progress-log.md`](./progress/progress-log.md); update the
  affected rows in coverage map from "Planned: Р¤xx" to "Supported".
- **Add a Nice-to-have** вЂ” add a row to Part 2 with its trigger;
  if the Nice-to-have implies new code in `:engine`, add a phase.
- **Promote a Nice-to-have into a phase** вЂ” move the row from Part 2
  to the appropriate phase; update coverage map if it unlocks a mechanic.


## See also

- [`../ROADMAP.md`](../ROADMAP.md) вЂ” one-page summary
- [`checklist-tracker.md`](./checklist-tracker.md) вЂ” Р¤0вЂ“Р¤10
- [`gamebook-mechanics-coverage.md`](./gamebook-mechanics-coverage.md) вЂ”
  what works today
- [`research/gamebook-mechanics.md`](./research/gamebook-mechanics.md) вЂ”
  source classification
- [`research/gamebooks-classification.md`](./research/gamebooks-classification.md) вЂ”
  source classification of gamebooks (7 axes)
- [`progress/progress-log.md`](./progress/progress-log.md) вЂ” the log
