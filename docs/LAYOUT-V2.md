# Oni layout standard v2 (ChromeKit 1.5.0)

Status: draft for Oni3xe's review. Source: Oni3xe's rules of 2026-12-01. Implemented in ChromeKit
branch `feat/layout-v2` (PR opened, not merged; previews in `docs/layout-v2/`). Supersedes the
"navigation standard" of 1.4.0 (`HudBottomBar`), which is kept but deprecated. Tokens are unchanged
(`chromekit.version` stays 1.2.0). The same text ships in the kit as `docs/LAYOUT-V2.md`.

All dp values are from `Tokens.Layout` / `Tokens.Space` unless a formula is given. A rule is testable
when it names a function or a constant; those are listed in each section.

## 0. The three button kinds (and nothing else)

| Kind | Where | Style | Component | Follows launcher style? |
|---|---|---|---|---|
| **Tab** | top of the screen, in the header | fixed: Classic chamfered tab, Regular size | `HudNavTabs` (settings tab + page tabs) | no |
| **Action button** | bottom of the screen, one dock | fixed: chamfered panel card with a colour bar (the OniFit card) | `HudDock` (`HudDockAction`, `HudBackGuard`) | no |
| **In-window button** | inside a window: dialogs, editing menus, form bodies, SMS message bar, calculator keys, special exceptions | the launcher's chosen style (Classic / Terminal / Segmented), size from launcher | `HudWindowButton`, `HudWindowButtonRow` (= `HudButton`, `HudButtonRow`) | **yes**; Segmented when the launcher is absent |

Consequences:
- Navigation is never an in-window button and never a tab-styled button. Anything that navigates,
  creates, saves, goes back or opens More is an action button in the dock.
- The launcher's style picker changes in-window buttons only. Tabs and the dock look the same on every phone.
- Lists are not buttons. Rows are tappable but quiet (no press glitch), see section 6.
- Nothing in the page body copies the dock: no second "Back", "Save" or "Create" inside page content.
  (A "Save" inside an editing menu / dialog is an in-window button.)

## 1. Screen skeleton

```
+--------------------------------------------------+
| // APP TITLE                          STATUS     |  HudHeader / HudGlitchHeader
| [ SET ] [ TAB ] [ TAB ] [ TAB ]                  |  tabs: HudNavTabs (omitted if the app has no tabs)
+--------------------------------------------------+
|                                                  |
|   page: HudForm / HudList / app content          |  scrolls; never under the dock
|                                                  |
+--------------------------------------------------+
| [ SETTINGS ]    [ CREATE ]    [ MORE ]  [ BACK ] |  HudDock (1..5 buttons)
+--------------------------------------------------+
```
Order top to bottom is fixed: header, tabs, content, dock. The dock sits above the navigation-bar
inset and above the keyboard (the content shrinks, the dock does not scroll).

## 2. Tabs and the Settings tab

Component: `HudNavTabs(tabs, settingsSelected, onSettings, ...)` in the header slot.

Rules:
1. The **leftmost tab is always Settings** (label `SET`, full name `Settings`, accessibility
   `Settings`). Page tabs follow in the order the app gives them.
2. **Theme lives inside Settings**: the Settings page starts with the THEME section (`ChromekitSettingsContent`: launcher sync row, theme picker, glass, shadow), then the app's own sections.
   Apps no longer show a separate Customization screen or a "Customization" menu entry.
3. Tab chrome is fixed (Classic, Regular): 36dp visual, 48dp touch, 6dp chamfer top-start / bottom-end.
   `LocalButtonStyle` / `LocalButtonSize` do not affect it.
4. Space. `A` = header width minus 2 x `ACTION_GUTTER_DP` (12); `N` = Settings + page tabs.
   `hudNavTabLayout(pageTabs, A)` picks the first mode that fits:
   - **Full**: `N*80 + (N-1)*8 <= A` -> equal-width tabs, each at least `TAB_WIDTH_DP` (80), gap `TAB_GAP_DP` (8), label padding 20.
   - **Compact**: `N*56 + (N-1)*4 <= A` -> equal-width tabs, each at least 56, gap 4, label padding 8.
   - **Hamburger**: `48 + 4 + n*48 + (n-1)*4 <= A` (`n` = page tabs) -> Settings becomes a 48dp icon tab (three 2dp bars, same chamfered
     chrome, still named Settings); page tabs share the rest, each at least 48 (the touch target), gap 4, padding 4.
   - No fit: `IllegalArgumentException`. `hudNavTabMax(A)` is the most page tabs that fit: 5 at 360dp, 4 at 320dp, 6 at 411dp.
   Examples at 360dp: Settings + 2 pages = Full; Settings + 4 pages (OniTime) = Compact; at 280dp the same tabs = Hamburger.
5. Tabs never scroll sideways and never wrap (existing standard). Labels are the short form
   (`TML`, `DAY`, `MON`, `TASKS`) with the full name as the accessibility name.
6. Exactly one of {page tab, Settings tab} is selected at a time.

Apps with **no tabs** (OniDocs, OniNotes, OniDex, OniCalc; OniKeyboard is special, see section 9) put a
**Settings button at the lower left of the dock**: `HudDock(onSettings = ...)`, face `[ SET ]`, accessibility
name `Settings`, cyan accent. It opens the same Settings page. An app uses
exactly one of: Settings tab, or dock Settings button. Never both.

## 3. The dock (action buttons)

Component: `HudDock(actions, settings, back, ...)`. Replaces `HudBottomBar` / `HudBottomActions` (deprecated, behaviour unchanged).

Content and order, left to right: `settings` (only for tab-less apps), then `actions` in the app's
order, then `back` (always last = lower right).

Count: 1 to 5 buttons in total (`HUD_DOCK_MIN`=1, `HUD_DOCK_MAX`=5). Default is 2, normally 3 at most;
4 and 5 exist only so more can fit by scaling (rule from Oni3xe: "the only thing that can change is the size").
Anything else throws (`requireHudDockCount`).

Look: one style for everyone: chamfered panel (`hudPanel`), 4dp colour bar on the start edge, `[ LABEL ]`
in header type, press latch + haptic + glow + header glitch (same `hudPress(pulseGlitch = true)`).
No subtitle in the dock (a subtitle made the old 76dp card boxy).

Size, `hudDockMetrics(count, W)`, `W` = screen width:
- `gutter` = 12 (`ACTION_GUTTER_DP`), `gap` = 8 (`ACTION_GAP_DP`), equal widths:
  `buttonWidth = (W - 2*12 - (count-1)*8) / count`.
- **Vertical scaling:** `height = clamp(0.30 * buttonWidth, 40dp, 52dp)`. The card is a wide strip, never a box:
  aspect ratio at least 2.1:1 above 40dp, and it gets shorter as it gets narrower.
- The touch target stays at least 48dp tall (a 40dp card sits in a 48dp slot, same as `HudButton`).
- Label tier by `buttonWidth` (`HudDockLabel`): `>= 104` (`ACTION_SLOT_DP`) **Full**: header type `[ LABEL ]`, padding 12;
  `72..103` (`MENU_SLOT_DP`) **Short**: label type, bare `LABEL`, padding 8; `< 72` **Tight**: label type, the action's
  `shortLabel` (or its label), bare, padding 4. Labels are centred, never truncated or wrapped. A label that does not fit
  its tier is an app bug: with 4 buttons keep labels at most 6 letters; with 5 give every action a `shortLabel` of at most 4.
- Vertical padding 8 above and 8 + navigation-bar inset below.
- At 360dp wide: 2 buttons 164 x 49dp (Full); 3 buttons 107 x 40dp (Full); 4 buttons 78 x 40dp (Short); 5 buttons 61 x 40dp (Tight). The old 1.4.0 card was 76dp tall.

Accent colours (theme colours, never hex): Create / Save / Start = `green` (OK role); More / Settings / Today / neutral =
`cyan`; Back = `red` (command role); Delete / destructive = `error` (magenta). Disabled uses the disabled token.

Standard labels: `Create`, `Save`, `More`, `Back`, `Set` (Settings), `Delete`, `Today`. Apps use these words for these jobs.
Page-specific words are allowed for other jobs (`Start`, `Play`, `Search`).

## 4. Back and the confirmation

- Back is the **lower-right** dock button, always the last one, accent `red`.
- `HudBackGuard` (`rememberHudBackGuard(dirty, onBack)`):
  - not edited: Back calls `onBack` at once;
  - edited (`dirty == true`): Back opens the confirmation instead;
  - the system back gesture / button goes through the same guard (`BackHandler`), so there is one rule.
- The confirmation is a window (`HudBackConfirmDialog`, body `HudBackConfirmPanel`): title `DISCARD CHANGES?`, line
  `Your edits will be lost.`, two in-window buttons `[ KEEP EDITING ]` (dismiss, first) and `[ DISCARD ]` (calls `onBack`).
  `HudDock` hosts it when `back` is given. The system back inside the dialog = Keep editing.
- "Edited" means: the app's draft differs from what it loaded or last saved. Apps pass `dirty` from their view
  model. Unsaved text in a search box is not an edit.
- A successful Save does not navigate away by itself; it clears `dirty`. Back then leaves without asking.
- Cancel is removed: Back with confirm replaces it. (Open question 3.)

## 5. In-window buttons

- `HudWindowButton` / `HudWindowButtonRow` take their style and size from the theme (`LocalButtonStyle`,
  `LocalButtonSize`), which come from the launcher when the app follows it and a trusted launcher shares a style.
- **Fallback is Segmented** (`ButtonStyle.WINDOW_FALLBACK`): when the launcher is absent, not trusted, or the app does not follow it,
  and the user never chose a local style. Applies to `ThemeSettings`, `resolveTheme`, `ChromekitThemeState.get` and `ChromekitTheme` defaults.
  A stored local choice still wins. A launcher that does not publish a style (old launcher) keeps the existing fail-closed result (Classic).
- Where they are used: the buttons by the SMS message bar (send, attach), buttons inside editing menus and dialogs
  (including the Back confirmation), calculator keys, picker rows (date, time, colour), and named exceptions below.
- Exceptions list (changes need Oni3xe's OK): calculator keypad, SMS composer, Back confirmation, import preview commit/cancel,
  map layer toggles. Everything not on this list that navigates is a dock action.

## 6. Lists

- Component: `HudList` / `HudListRow` / `HudSeparator`. A list is a scrolling `LazyColumn` of rows, no boxes: no panel,
  no border, no chamfer, no card fill, no spacing between rows.
- Separator: `HudSeparator` = 1dp `redDeep` line (`HudRule`), **full width, edge to edge** (no inset, ignores page gutters),
  drawn below every row including the last. No line above the first row.
- Row: at least `LIST_ROW_MIN_HEIGHT_DP` (64); horizontal padding `Space.GUTTER` (12); title (body), optional subtitle (data, muted,
  at most one line), optional trailing content (checkbox, time, chevron). Tap highlights the row (press fill, no glow, no glitch);
  selected row uses the `cyanDeep` fill and a cyan 4dp start bar.
- Subtitles (message previews) are one line (`maxLines = 1`, `softWrap = false`). The kit never draws an ellipsis (check_standard); an app that wants one trims the string itself.
- Grids of boxes (cards, tiles) are not lists and are not allowed for list data. Settings sections use `HudRule` headings, not boxes.

## 7. Forms

- `HudForm` / `HudFormRow` from 1.4.0 stay: every label sits in a fixed column and **every field starts at the same x**
  (default column 104dp = `ACTION_SLOT_DP`; second pair column 72dp = `MENU_SLOT_DP`).
- A form scrolls above the dock. The dock holds Save (green) and Back (red). Per-field helpers are in-window buttons.

## 8. Color, type, motion

No new tokens. Dock and tabs use the same press model as before. Reduce-motion is honoured by the existing press/glitch code.
No raw hex, no white (except the error token), no `TextOverflow.Ellipsis` in shared HUD files (CI `check_standard`).

## 9. Exceptions

- **OniLauncher**: exempt. Its lower buttons stay the customizable type; the app is not redesigned. The old components
  (`HudTab`, `HudTabRow`, `HudButton`, `HudActionBar`, `HudBottomBar`) are unchanged in this release, so it keeps working
  and looking the same on the new kit unless it adopts `HudNavTabs` / `HudDock`. It already passes Segmented as its own default.
- **OniKeyboard**: only its settings screen follows the rules (a tab-less app: Settings content is the page; Back at lower right; no Settings button
  needed because it is already the Settings screen).
- Apps without a UI of their own (services) are out of scope.

## 10. Per-app notes (rollout, not part of the kit PR)

| App | Tabs now | Target | Notes |
|---|---|---|---|
| OniTime (OpSync) | TML DAY MON TASKS | tabs `SET TML DAY MON TASKS` (Compact at 360dp); dock `Create` `Today` `More`; editors: `Save` `Delete` `Back` | Remove MORE > Customization (moved into Settings). `More` keeps search/import/export/sync. |
| OniFit | tabs in MainScreen (`Tab.entries`) | `SET` first; dock `Create` `Start` | Already the reference; move Settings in as tab. |
| OniSMS | Favorites / All / Archive | `SET` first (Compact: labels `FAV` `ALL` `ARC`); dock `Create` `More`, Back in thread | Inbox rows become a separator list, preview one line. Send/attach beside the composer = in-window. |
| OniShell | tabs in HomeScreen (`Tab.entries`) | `SET` first; dock `Connect` (green) + Back | Password never saved; SSH form uses HudForm. |
| OniNotes | no tabs | dock `Settings` (lower left) `Create` `Back` in editor | List of notes = separator list. |
| OniDocs | no tabs | dock `Settings` (lower left), `Create`, `More` | Named in the rules as the tab-less example. |
| OniDex (contacts) | no tabs | dock `Settings` `Create` | Contact list = separator list. |
| OniCalc | no tabs | dock `Settings` `More`; keys are in-window buttons | Keypad is an exception (section 5). |
| OniClock | filter tabs (All / On / ...) | `SET` first; dock `Create` `More` | Alarm rows = separator list. |
| OniMaps | travel-mode tabs | `SET` first; dock `Search` `More` | Mode tabs stay tabs if at most 4 (else more in More). Map toggles = in-window. |
| OniTube | Src / Saved / Subs | `SET` first; dock `Search` `More` | Result rows = separator list. |
| OniPlayer (NerveDance) | Tab.entries | `SET` first; dock `Play` `More` | Track rows = separator list. |
| OniKeyboard | none | settings screen only: Back lower right | See section 9. |
| OniLauncher | n/a | unchanged | Exempt. |

## 11. What the kit tests prove

JVM tests (`android/src/test`): `HudDockTest` (count 1..5; widths fill the screen; height 40..52, never taller with more buttons,
strip ratio; label tiers at the slot tokens), `HudNavTabsTest` (Full/Compact/Hamburger at 280/320/360/411/600dp, max tabs, tab
source never reads `LocalButtonStyle`), `HudBackGuardTest` (clean leaves, dirty asks, confirm once, dismiss stays, no stacking),
`WindowButtonDefaultTest` (fallback Segmented, stored choice wins, launcher-absent resolve, wire ids still fail closed),
`LayoutV2SourceTest` (dock/list/window-button source rules, old bottom bar deprecated not removed), `NavStandardTest` (updated).

Robolectric tests (`demo/app/src/test`, `LayoutV2Test`): rendered dock cards equal the metrics for 2..5 buttons; Settings left and Back
right; clean Back leaves, dirty Back shows the confirmation and Keep/Discard behave; Settings tab is leftmost and 48dp touch under
Classic, Terminal and Segmented launcher styles; hamburger tab is 48dp with no `SET` label; separators are full width and rows
have no gap. They also write the previews in `docs/layout-v2/`.

## 12. Open ambiguities (need Oni3xe)

1. **Settings tab label.** `SET` or `SETTINGS`? Spec uses `SET` (the Compact tab is 56dp). The icon-only hamburger appears only when Compact does not fit.
2. **Dock count.** The 1.4.0 rule said 2, 3 at most. This spec allows 1..5 with scaling because "only the size may change so more fit". Confirm 5 is the cap, or lower it to 4.
3. **Cancel vs Back.** The rules list Back with confirm and no Cancel. Spec removes Cancel from editors (Back + confirm replaces it) and uses `Delete` only when editing an existing item. OK?
4. **Settings in tab-less apps** sits in the dock at far left and counts toward the 5. Alternative: a fixed small square button (icon) outside the count. Chosen: counted, simplest, same style.
5. **Style fallback for old launchers.** A launcher that does not publish `button_style` stays Classic (fail-closed). Segmented applies only when no launcher style exists at all. Should an old launcher also give Segmented?
6. **OniLauncher repin.** Old components are unchanged and the launcher passes Segmented as its default already, so repinning it changes nothing visible. Confirm the launcher stays out of this round entirely.
7. **Tab-heavy apps.** OniClock/OniMaps/OniTube have 3 tabs plus Settings (fine); OniTime has 4 plus Settings = 5 tabs (Compact at 360dp, hamburger at 280dp). The kit accepts up to 5 page tabs at 360dp; the spec recommends 4.
8. **Back on the root screen.** Back at the lower right on a top-level page leaves the app (same as the system back). Confirm, or hide Back on root screens.
9. **Theme inside Settings for apps that follow the launcher.** The launcher sync row stays at the top of THEME; no change proposed.
10. **Exceptions list** in section 5 is my reading of "special exceptions"; Oni3xe to confirm or extend.
