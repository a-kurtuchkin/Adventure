# Reader accessibility

Status: **stable** (Ф6.13, 2026-11-29).

This document describes reader accessibility, settings priorities, known
limitations and the re-audit procedure. Related documents:
`theming.md`, `ui-screens.md`, `checklist-tracker.md`.

## 1. Scope

In scope:

- the reader: HUD, scene text, gate, choices, death/end actions;
- reader overlays: health, inventory, journal, menu, slots, warnings;
- the global application menu;
- keyboard/D-pad/controller and TalkBack;
- high contrast, reduced motion, fonts, Unicode and RTL.

Out of scope:

- full string localization and translation;
- TalkBack audit of the editor and all utility screens;
- automated screenshot tests;
- focus wrap-around in long lists (Nice).

## 2. Priorities

Application order (from U13):

1. User accessibility: high contrast, reduced motion, minimum font size,
   focus and semantics.
2. The selected reader mode: Author / Adaptive / Override.
3. The author theme.
4. The built-in fallback.

An author theme cannot disable accessibility, change focus order, hide
labels or disable reduced motion.

## 3. Implemented behavior

### 3.1 Semantics

- HUD: "Health: N", "Inventory: N", "Journal: N", "Menu"; emoji and
  child text are not duplicated in TalkBack.
- Scene text: `Polite` live region; new text is announced once.
- Gate: progress uses `liveRegion = Polite`; gate text is centered and
  uses the theme warning color.
- Choices: a visible disabled choice is read together with its
  blocking reason.
- Menu and global kebab: items have text labels; the current section is
  disabled and announced as unavailable.

### 3.2 Focus

- Opening the reader does not automatically focus a choice.
- After a normal choice, the new scene focuses the first enabled choice.
- After a same-scene action, focus returns to the activated choice if it
  is still enabled; otherwise it goes to the first enabled choice.
- Disabled choices are skipped by D-pad/controller navigation.
- Gate ticks do not move focus.
- Focus targets have an explicit 2dp ring (choices, HUD, menu, dialogs).
- In the create-slot dialog, D-pad down from the name field moves to
  "Cancel"; Back/B closes the dialog.
- Returning from Slots goes to the reader menu. Auto-focus on "Save" is
  not confirmed: the next stick movement focuses the menu (K4 partial).

### 3.3 Adaptivity

`ReaderLayoutSpec` selects padding based on the window size:

| Configuration | Horizontal | Vertical |
|---|---:|---:|
| Phone, portrait | 16dp | 16dp |
| Phone, landscape | 24dp | 8dp |
| Tablet | 24dp | 20dp |

- Tablet is detected when `min(width, height) >= 600dp`.
- Scene text is limited to `640dp` and centered.
- There is a `48dp` gap above the text and before the gate/actions.
- Phone portrait/landscape and tablet portrait/landscape were checked.

### 3.4 Typography, Unicode, RTL

- Font scopes are independent: reader / UI / editor. Defaults and size
  limits are defined in `FontSettings`.
- An author theme can change the font only in the reader/preview.
- If font loading fails, the fallback is the system `Typeface.DEFAULT`;
  an invalid author-theme value falls back to `FontManager`.
- `android:supportsRtl="true"`; the RTL smoke test passed, while UI
  strings remain Russian.
- `Logger` uses `Locale.ROOT`; date/number formatting for the user may
  use the user locale deliberately.
- The instrumented test covers Latin, Cyrillic, punctuation, `₽`,
  Arabic, Hebrew, emoji and CJK for bundled fonts, and verifies fallback
  for an unknown font. This checks coverage, not a per-glyph
  `FontFamily` order guarantee.

### 3.5 Accessibility settings

`AccessibilitySettingsManager` stores settings in `accessibility_prefs`:

- **High contrast** — strict monochrome. After the theme is selected,
  every `ColorScheme` role and every extended status color becomes black
  or white; author colors are overridden. Disabled states may use
  opacity (a WCAG exception); theme-editor color swatches are content.
- **Reduce motion** — disables `NavHost` enter/exit/pop transitions.
  Reader scene changes are already animation-free; future animations
  must read `LocalReduceMotion`.

Both settings persist across launches and apply to app chrome and the
reader.

### 3.6 Themes and accessibility

- An author theme cannot disable high contrast, reduced motion, focus,
  semantics or the minimum font size.
- High contrast is applied last and overrides author colors.
- Theme text is checked against WCAG AA (`4.5:1`): an `AA`/`!` badge in
  Settings and the theme editor, with light/dark details. When high
  contrast is enabled, the dialog notes that monochrome overrides the
  theme.
- Contrast is checked for text pairs, not control borders; UI 3:1
  remains an advanced task.

## 4. Running the audit

### 4.1 Preparation

- Debug APK on a physical device.
- Phone: ADB D-pad simulation (`input keyevent` + `uiautomator dump`).
- Tablet: Xbox controller; D-pad/left stick navigates, A activates,
  B goes back.
- TalkBack: a separate pass; if unavailable, mark `NOT RUN`, not
  `PASS`.
- Normal theme, high contrast and reduced motion off; default font and
  scale.
- Scenarios: `Test Adventure` (gate, disabled choices), a scene with
  normal choices, and a same-scene action.

### 4.2 Keyboard / controller

| ID | Check | Expected |
|---|---|---|
| K1 | Open the reader, do not touch the screen, press D-pad/stick. | Focus is on a visible control; no choice is focused automatically. |
| K2 | Traverse the HUD: menu, health, inventory, journal, global menu. | All elements are reachable; order is predictable; focus does not leave the screen. |
| K3 | Open the reader menu (A). | The menu and all items are reachable; opening a slot does not trap focus. |
| K4 | Open "Slots" and return with B. | Returns to the menu; focus is visible. |
| K5 | Close the reader menu with B. | Returns to the reader; focus is on a visible control. |
| K6 | Activate the first enabled choice with A. | After the transition, focus is on the first enabled choice; the ring is visible. |
| K7 | Perform a same-scene action. | Focus is on the activated choice if enabled; otherwise on the first enabled choice. |
| K8 | Traverse disabled choices on the gate. | Disabled choices are skipped; there is no trap. |
| K9 | After the gate completes, move to the choices. | Focus does not jump by itself; available choices are reached manually. |
| K10 | Open/close a HUD overlay. | Buttons are reachable; B closes the overlay and restores focus. |
| K11 | Open the global menu `⋮`. | The current section is disabled; other sections are reachable; B closes. |
| K12 | Traverse the screen forward and backward with D-pad/stick. | No looping, hidden or unreachable controls. |

### 4.3 TalkBack

| ID | Check | Expected |
|---|---|---|
| T1 | HUD. | "Health: N", "Inventory: N", "Journal: N", "Menu"; no duplicates. |
| T2 | Global menu. | Clear names; the current section is disabled. |
| T3 | Scene text. | Read once, without a false button role. |
| T4 | Enabled choice. | Text + button role; double-tap activates. |
| T5 | Disabled choice. | Text, "unavailable" and the reason; it is not skipped. |
| T6 | Gate choices. | The gate reason and disabled state are announced. |
| T7 | After a choice. | New text is announced once; focus is on the first enabled choice without competing announcements. |
| T8 | Gate progress. | One announcement per change, without repeats. |
| T9 | Reader menu. | All items; restart opens a dialog. |
| T10 | Restart dialog. | Focus is in the dialog; both buttons are announced; cancel works. |
| T11 | HUD overlays. | Title, content, close and scrolling are reachable. |
| T12 | Slots. | The list and actions are reachable; destructive actions are labeled. |
| T13 | Warnings. | Text and close are reachable; focus is not lost. |
| T14 | Return from menu/overlay. | TalkBack returns to the reader, not to a hidden layer. |

## 5. Audit results

### A1 — ADB, phone

- Date: 2026-11-29.
- Device: RMX3830, debug APK.
- Method: `adb shell input keyevent` + `uiautomator dump`.
- Historical FAILs: K4, K5, K10; K12 partial; K7/K9 N/A.
- After fixes: K3 fixed and verified; K5/K10 passed on the tablet.

### A2 — Xbox controller, tablet

- Date: 2026-11-29.
- FAIL after fixes: none.
- PARTIAL: K1 (initial focus was checked on the main menu), K4
  (auto-focus after Slots is not confirmed; the next stick movement
  focuses the menu).
- NOT RUN: K9 (gate).
- Result: PASS with limitations; K3/K6/K7 fixed.

### B — TalkBack

- Date: 2026-11-29.
- Device/version: not recorded.
- Result: PASS based on user confirmation.
- The per-check T1–T14 table was not filled; this is a user-level
  result, not an independent check of every item.

### Overall

**PASS with limitations.** Keyboard/controller and TalkBack were
checked. K4 remains partial, K9 is N/A; wrap-around is deferred to Nice.

## 6. Known limitations

- K4: after returning from Slots the menu opens, but auto-focus is not
  confirmed; focus appears on the next input.
- K9: the gate scenario was not checked in the audit; gate semantics
  and the live region were checked separately in U2.
- TalkBack: no per-check T1–T14 results.
- Focus wrap-around for long lists is not implemented.
- UI border contrast 3:1 is outside the basic U4 check.

## 7. Regression

Before a reader release:

1. `:app:testDebugUnitTest`.
2. `:app:lintDebug` — ContentDescription = 0 for the reader.
3. `connectedDebugAndroidTest` for Unicode/slots.
4. Manual smoke: phone portrait/landscape, tablet, high contrast,
   reduced motion, controller D-pad, TalkBack.
5. Repeat K4 and K9 if a scenario/time becomes available.
