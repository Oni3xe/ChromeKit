# Oni layout standard v2 (ChromeKit 1.5.0, patched in 1.5.1 and 1.5.2)

Status: in force. Decisions of Oni3xe applied (2026-12-01), see section 12. Implemented in ChromeKit
v1.5.0 (PR #13, merged) and patched in v1.5.1 and v1.5.2 (previews in `docs/layout-v2/`). Supersedes the
"navigation standard" of 1.4.0 (`HudBottomBar`), which is kept but deprecated. Tokens are unchanged
(`chromekit.version` stays 1.2.0). The same text ships in the kit as `docs/LAYOUT-V2.md`.

All dp values are from `Tokens.Layout` / `Tokens.Space` unless a formula is given. A rule is testable
when it names a function or a constant; those are listed in each section.

## 0. The three button kinds (and nothing else)

| Kind | Where | Style | Component | Follows launcher style? |
|---|---|---|---|---|
| **Tab** | top of the screen, in the header | fixed: Classic chamfered tab, Regular size | `HudNavTabs` (settings tab + page tabs) | no |
| **Action button** | bottom of the screen, one dock | fixed: chamfered panel card with a colour bar (the OniFit card) | `HudDock`, `HudMainDock`, `HudEditDock` (`HudDockEnd`, `HudBackGuard`) | no |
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
| [ TAB ] [ TAB ] [ TAB ]          [ SETTINGS ]    |  tabs: HudNavTabs, Settings is always the far right
+--------------------------------------------------+
|                                                  |
|   page: HudForm / HudList / app content          |  scrolls; never under the dock
|                                                  |
+--------------------------------------------------+
| [ SECONDARY ]    [ PRIMARY ]            [ MORE ] |  HudDock: at most 3 buttons, far right = Back or More
+--------------------------------------------------+
```
Order top to bottom is fixed: header, tabs, content, dock. The dock sits above the navigation-bar
inset and above the keyboard (the content shrinks, the dock does not scroll).

## 2. Tabs and the Settings tab

Component: `HudNavTabs(tabs, settingsSelected, onSettings, ...)` in the header slot.

Rules:
1. The **Settings tab is always the far-right tab** (accessibility name `Settings`). Page tabs come first, in the order the app gives them.
2. **Theme lives inside Settings**: the Settings page starts with the THEME section (`ChromekitSettingsContent`: launcher sync row, theme picker, glass, shadow), then the app's own sections.
   Apps no longer show a separate Customization screen or a "Customization" menu entry.
3. Tab chrome is fixed (Classic, Regular): 36dp visual, 48dp touch, 6dp chamfer top-start / bottom-end.
   `LocalButtonStyle` / `LocalButtonSize` do not affect it.
4. **Settings face by total tab count `N` (page tabs + Settings)**:
   - `N <= 4` (`HUD_NAV_LABELLED_MAX`): a full tab labelled `SETTINGS`;
   - `N > 4`: a small square tab (48dp, `HUD_NAV_HAMBURGER_DP`) with a 3-bar menu icon, still named Settings for accessibility.
5. Space, **measured not counted** (1.5.1). `A` = header width minus 2 x `ACTION_GUTTER_DP` (12). `HudNavTabs` measures the widest page
   label and the `SETTINGS` label in the tab label style and calls `hudNavTabLayout(pageTabs, A, widestPageLabelDp, settingsLabelDp)`.
   Tabs share the row evenly, so a labelled mode is used only when one equal share holds the widest label plus its padding (+1dp slack):
   - **Full** (N <= 4): share >= max(80, label + 2*20) at gap 8.
   - **Compact** (N <= 4, Full does not fit): share >= max(80, label + 2*4) at gap 4. Settings stays a full `SETTINGS` tab.
   - **Hamburger** (N > 4, or N <= 4 and neither labelled mode holds `SETTINGS`): Settings is the 48dp icon tab; page tabs share the rest,
     in the roomiest of 80 / 56 / 48 (with padding 20 / 8 / 4) that holds the widest page label, else the tightest that fits by width.
   - A label is never clipped: if `SETTINGS` does not fit, Settings is the square icon. No fit at all: `IllegalArgumentException`; `hudNavTabMax(A)` is the most page tabs that fit.
   Without measurements (both widths 0, the default) the 80dp minimum alone decides, as in 1.5.0.
   Example, OniClock (3 page tabs `ALL ON OFF` + Settings): full `SETTINGS` at 360, 392 and 411dp, the square icon at 344dp and 320dp. 4 pages + Settings (OniTime) = icon.
6. Tabs never scroll sideways and never wrap. Labels are the short form (`TML`, `DAY`, `MON`, `TASKS`) with the full name as the accessibility name.
7. Exactly one of {page tab, Settings tab} is selected at a time.
8. **Accessibility** (1.5.1): every tab, the icon Settings tab included, has `Role.Tab`, the `selected` semantics (true for the open tab), its full name as
   content description, and the row is a `selectableGroup`.

Apps with **no tabs** (OniDocs, OniNotes, OniDex, OniCalc; OniKeyboard is special, see section 9) put a
**Settings button at the lower left of the dock**: the `secondary` slot of the main dock, `hudSettingsAction { ... }`, face `[ SET ]`,
accessibility name `Settings`, cyan. It opens the same Settings page and **counts toward the 3-button cap**
(so a tab-less main screen is `[ SETTINGS ] [ PRIMARY ] [ MORE ]`, and has no other secondary action).
An app uses exactly one of: Settings tab, or dock Settings button. Never both.

## 3. The dock (action buttons): fixed slots

Components: `HudDock(end, primary, secondary)`, and the two ready-made docks `HudMainDock` (main screens) and `HudEditDock`
(create/edit screens). Replace `HudBottomBar` / `HudBottomActions` (deprecated, behaviour unchanged).

**The slots are fixed; an app cannot reorder them.** The API takes slots, not an ordered list; `hudDockSlots(hasPrimary, hasSecondary)`
builds the order:

| Buttons | Left | Center | Right (far-right slot) | Example |
|---|---|---|---|---|
| 1 | | | **End** | `[ BACK ]` (detail screen with nothing else) |
| 2 | **Primary** | | **End** | `[ SAVE ] [ BACK ]`, `[ CREATE ] [ MORE ]` |
| 3 | Secondary | **Primary** | **End** | `[ DELETE ] [ SAVE ] [ BACK ]`, `[ SEARCH ] [ CREATE ] [ MORE ]`, `[ SETTINGS ] [ CREATE ] [ MORE ]` |

- The **far-right slot is always Back or More**: `HudDockEnd.Back(guard)` on edit and detail screens, `HudDockEnd.More(onClick)` on main screens.
  Nothing else can occupy it, and Back or More cannot appear anywhere else (`requireNotReserved` rejects a primary/secondary
  labelled Back or More).
- **Primary** is the page's main action (Save, Create, Start). With two buttons it is on the left; with three it is the center.
- **Secondary** (optional, needs a primary) is the left of three: Delete on an edit screen, Search or Settings on a main screen.
- Edit screens use `HudEditDock(onSave, back, onDelete?)`: `[ DELETE ] [ SAVE ] [ BACK ]`, or `[ SAVE ] [ BACK ]` without a delete. Main screens use
  `HudMainDock(primary, onMore, secondary?)`. Both build on `HudDock`.

**More** has two forms (1.5.1). `HudMainDock(primary, onMore = { ... })` opens an app page. `HudMainDock(primary, moreItems = listOf(HudMoreItem(...)), secondary?)`
(`HudDockEnd.MoreMenu`) opens the kit's **More menu**: `HudMoreMenu`, an anchored popup list above the dock, right-aligned over the More button, in the
separator-list style (a full-width thin line between rows, no cards; rows at least 48dp, caps label; 160..280dp wide; scrolls past 360dp). The popup itself (1.5.2) has a raised `surface1` fill and a 2dp theme-accent (`red`) border, so it never reads as bare words over the content behind it. A tap on an
item closes the menu and then runs it; a tap outside or the system back closes it; a disabled item ignores taps. `HudMoreMenuContent` is the same list
without the popup (previews). Menu items are actions: navigation to a page of the app is still a More page or a tab.

Count: 1 to 3 buttons in total (`HUD_DOCK_MIN`=1, `HUD_DOCK_MAX`=3; the normal count is 2). Only the size scales to fit. A fourth button does not exist: the
API has no slot for it (`requireHudDockCount` guards the count).

Look: one style for everyone: chamfered panel (`hudPanel`), 4dp colour bar on the start edge, `[ LABEL ]`
in header type, press latch + haptic + glow + header glitch (same `hudPress(pulseGlitch = true)`).
No subtitle in the dock (a subtitle made the old 76dp card boxy).

Size, `hudDockMetrics(count, W)`, `W` = screen width:
- `gutter` = 12 (`ACTION_GUTTER_DP`), `gap` = 8 (`ACTION_GAP_DP`), equal widths:
  `buttonWidth = (W - 2*12 - (count-1)*8) / count`.
- **Vertical scaling:** `height = clamp(0.30 * buttonWidth, 40dp, 52dp)`. The card is a wide strip, never a box.
- The touch target stays at least 48dp tall (a 40dp card sits in a 48dp slot, same as `HudButton`).
- Label tier by `buttonWidth` (`HudDockLabel`): `>= 104` **Full**: header type `[ LABEL ]`, padding 12;
  `72..103` **Short**: label type, bare `LABEL`, padding 8; `< 72` **Tight**: the action's `shortLabel` (or its label), bare, padding 4.
  Labels are centred, never truncated or wrapped.
- **A label always fits** (1.5.1). The tier above is where each card starts; the dock then **measures** the label (`hudDockFace`, `hudDockFaces`)
  and steps down while it does not fit between the colour bar and the padding: `[ LABEL ]` -> bare `LABEL` -> the `shortLabel` bare -> that text
  scaled down (never below 50%, and 5% under the exact ratio). The cards of one dock share one look: they all take the lowest tier any card
  needs, and the smallest scale. At 360dp three buttons (107dp cards) are therefore bare, `SET` `CREATE` `MORE`; two buttons keep `[ CREATE ]` `[ MORE ]`.
- Vertical padding 8 above and 8 + navigation-bar inset below.
- At 360dp wide: 2 buttons 164 x 49dp, bracketed; 3 buttons 107 x 40dp, bare labels (measured). On a 320dp phone 3 buttons are bare too. The old 1.4.0 card was 76dp tall.

Accent colours (theme colours, never hex): Create / Save / Start = `green`; More / Settings / Search = `cyan`;
Back = `red`; Delete / destructive = `error` (magenta). Disabled uses the disabled token.

Standard labels: `Create`, `Save`, `More`, `Back`, `Set` (Settings), `Delete`, `Search`. Apps use these words for these jobs.
Page-specific words are allowed for a primary or secondary action (`Start`, `Play`, `Connect`).
**Cancel is retired** (`requireNoCancel` rejects it).

## 4. Back and the confirmation

- Back replaces Cancel everywhere. It is the far-right dock button (`HudDockEnd.Back`), accent `red`.
- `HudBackGuard` (`rememberHudBackGuard(dirty, onBack)`):
  - not edited: Back calls `onBack` at once;
  - edited (`dirty == true`): Back opens the confirmation instead;
  - the system back gesture / button goes through the same guard (`BackHandler`), so there is one rule.
- The confirmation is a window (`HudBackConfirmDialog`, body `HudBackConfirmPanel`): title `DISCARD CHANGES?`, line
  `Your edits will be lost.`, two in-window buttons `[ KEEP EDITING ]` (dismiss, first) and `[ DISCARD ]` (calls `onBack`).
  `HudDock` hosts it when its end is `HudDockEnd.Back`. The system back inside the dialog = Keep editing.
- "Edited" means: the app's draft differs from what it loaded or last saved. Apps pass `dirty` from their view
  model. Unsaved text in a search box is not an edit.
- A successful Save does not navigate away by itself; it clears `dirty`. Back then leaves without asking.
- **Back on a root screen** is not shown: main screens have More in the far-right slot, and the system back leaves the app.
  A detail screen reached from a main screen has Back (it returns to the screen below, or leaves the app if it is the root).

## 5. In-window buttons

- `HudWindowButton` / `HudWindowButtonRow` take their style and size from the theme (`LocalButtonStyle`,
  `LocalButtonSize`), which come from the launcher when the app follows it and a trusted launcher shares a style.
- **Fallback is Segmented** (`ButtonStyle.WINDOW_FALLBACK`): when the launcher is absent, not trusted, or the app does not follow it,
  and the user never chose a local style. Applies to `ThemeSettings`, `resolveTheme`, `ChromekitThemeState.get` and `ChromekitTheme` defaults.
  A stored local choice still wins. A launcher that is present but publishes no style also gets Segmented (`ButtonStyle.fromLauncher`). A published Classic still wins; a published id the kit does not know stays Classic (fail closed).
- `HudWindowButton(..., fillCell: Boolean = false)` and `HudWindowButtonRow(..., fillCell: Boolean = false)` (1.5.2): when `fillCell` is true the chrome fills the cell it is given (pass `Modifier.weight` in a keypad row or column, or a fixed-size parent; a row with `fillCell` shares its width equally). The default is off, so existing buttons stay wrap-content. Keypads should use this instead of a `minWidth` hack.
- **No in-window button is a plain box.** Date/time pickers (`[ PICK DATE ]`, `[ PICK TIME ]`), form helpers and dialogs use `HudWindowButton` / `HudWindowButtonRow`; `HudButton` itself draws the clipped Segmented style by default.
- Date and time pickers (1.5.1): `HudDatePickerButton` / `HudTimePickerButton` are in-window buttons showing the picked value (`2026-12-01`, `09:30`), and open
  `HudDatePicker` / `HudTimePicker`, kit dialogs (panel, theme tokens, month grid or steppers). Buttons are `BACK` and `SET`; there is no Cancel (Back is the
  retreat). Disabled days (outside `min`..`max`) are dim and ignore taps. See `docs/layout-v2/date-picker.png`, `time-picker.png`.
  The time picker (1.5.2) is not cramped at 360dp or 411dp: step labels sit above their buttons, the stepper rows fill the width (`fillCell`), and vertical spacing is `S16`. Previews: `time-picker-360.png`, `time-picker-411.png`.
- Where they are used: the buttons by the SMS message bar (send, attach), buttons inside editing menus and dialogs
  (including the Back confirmation), calculator keys, picker rows (date, time, colour), and named exceptions below.
- Exceptions list (changes need Oni3xe's OK): calculator keypad, SMS composer, Back confirmation, import preview commit/cancel,
  map layer toggles. Everything not on this list that navigates is a dock action.

## 6. Lists

The Settings page theme picker (`ChromekitThemePicker`) is a list in this sense (1.5.1): one row per theme with its swatches, a full-width separator under
each row, the active theme's row selected (cyan fill, 4dp cyan bar), no card, border or gap. On the Settings page the rows run edge to edge (`bleed` = the page gutter).

- Component: `HudList` / `HudListRow` / `HudSeparator`. A list is a scrolling `LazyColumn` of rows, no boxes: no panel,
  no border, no chamfer, no card fill, no spacing between rows.
- Separator: `HudSeparator` = 1dp `redDeep` line (`HudRule`), **full width, edge to edge** (no inset, ignores page gutters),
  drawn below every row including the last. No line above the first row.
- Row: at least `LIST_ROW_MIN_HEIGHT_DP` (64); `compact = true` uses `HUD_LIST_ROW_COMPACT_HEIGHT_DP` (36). Horizontal padding `Space.GUTTER` (12); title (body), optional subtitle (data, muted,
  at most one line), optional trailing content (checkbox, time, chevron). `trailing` is a `RowScope`, so several trailing slots sit in one row. Tap or long-press (`onClick`, `onLongClick`) highlights the row (press fill, no glow, no glitch);
  selected row uses the `cyanDeep` fill and a cyan 4dp start bar. `onClick` stays the last parameter.
- Subtitles (message previews) are one line (`maxLines = 1`, `softWrap = false`). The default still clips without an ellipsis; `subtitleEllipsis = true` draws `TextOverflow.Ellipsis` (allowed in `HudList.kt` only; buttons and tabs still never truncate).
- 1.5.1 list options: `HudList(state = ..., scrollbar = true)` (hoisted `LazyListState`; thin themed scrollbar, hidden when everything fits).
  1.5.2 exposes that thumb as `Modifier.hudScrollbar(state: LazyListState)`; `HudList` uses it internally, and an app can put it on any `LazyColumn` that owns the same state.
  `HudListRow(leading = { avatar })` keeps the avatar inside the row and inside the press fill. `dimmed = true` is a muted row that still takes taps
  (archived, read-only); `enabled = false` is the one that ignores them. 1.5.2 also adds `onLongClick`, `subtitleEllipsis`, `compact`, and a `RowScope` `trailing`.
- Grids of boxes (cards, tiles) are not lists and are not allowed for list data. Settings sections use `HudRule` headings, not boxes.

## 7. Forms

- `HudForm` / `HudFormRow` from 1.4.0 stay: every label sits in a fixed column and **every field starts at the same x**
  (default column 104dp = `ACTION_SLOT_DP`; second pair column 72dp = `MENU_SLOT_DP`).
- A form scrolls above the dock. The form's dock is `HudEditDock`: `[ DELETE ] [ SAVE ] [ BACK ]` or `[ SAVE ] [ BACK ]`, with no Cancel. Per-field helpers are in-window buttons.

Multi-line fields (1.5.1): `HudTextField(minLines, maxLines)` grows between the two. The form label is vertically centred by default (so existing single-line rows do not move);
`HudFormRow(..., labelTop = true)` (1.5.2) top-aligns the label with a multiline field. Previews: `docs/layout-v2/text-field-multiline.png`, `form-row-label-top.png`.

## 8. Color, type, motion

No new tokens. Dock and tabs use the same press model as before. Reduce-motion is honoured by the existing press/glitch code.
No raw hex, no white (except the error token). Buttons and tabs never use `TextOverflow.Ellipsis` (CI `check_standard`); the one exception is the opt-in `HudListRow(subtitleEllipsis = true)` subtitle.

## 9. Exceptions

- **OniLauncher**: exempt. Its lower buttons stay the customizable type; the app is not redesigned. The old components
  (`HudTab`, `HudTabRow`, `HudButton`, `HudActionBar`, `HudBottomBar`) are unchanged in this release, so it keeps working
  and looking the same on the new kit unless it adopts `HudNavTabs` / `HudDock`. It already passes Segmented as its own default.
- **OniKeyboard**: only its settings screen follows the rules (a tab-less app: Settings content is the page; Back at lower right; no Settings button
  needed because it is already the Settings screen).
- Apps without a UI of their own (services) are out of scope.

## 10. Per-app notes (rollout, not part of the kit PR)

Tabs always end with Settings at the far right. Docks follow the fixed slots of section 3.

| App | Tabs | Docks | Notes |
|---|---|---|---|
| OniTime (OpSync) | `TML DAY MON TASKS` + Settings (5 tabs: icon) | main `[ SEARCH ] [ CREATE ] [ MORE ]`; editors `[ DELETE ] [ SAVE ] [ BACK ]` (`[ SAVE ] [ BACK ]` for a new item) | `TODAY` is removed. **Search** lets you type and lists the matching events with a countdown to each. MORE > Customization is gone (moved into Settings); `More` keeps import/export/sync. Countdown tab is replaced by TASKS (offline to-do list). |
| OniFit | tabs of `MainScreen` + Settings | main `[ START ] [ CREATE ] [ MORE ]` | Already the reference. |
| OniSMS | `FAV ALL ARC` + Settings | main `[ CREATE ] [ MORE ]`; thread `[ BACK ]` | Inbox rows become a separator list, preview one line. Send/attach beside the composer = in-window. |
| OniShell | `HomeScreen` tabs + Settings | main `[ CONNECT ] [ MORE ]`; session `[ BACK ]` | Password never saved; SSH form uses HudForm with `HudEditDock`. |
| OniNotes | none | main `[ SETTINGS ] [ CREATE ] [ MORE ]`; editor `[ DELETE ] [ SAVE ] [ BACK ]` | List of notes = separator list. |
| OniDocs | none | main `[ SETTINGS ] [ CREATE ] [ MORE ]` | Named in the rules as the tab-less example. |
| OniDex (contacts) | none | main `[ SETTINGS ] [ CREATE ] [ MORE ]`; editor `[ DELETE ] [ SAVE ] [ BACK ]` | Contact list = separator list. |
| OniCalc | none | main `[ SETTINGS ] [ MORE ]` | OniCalc has no page action, so Settings (`hudSettingsAction`) is its **primary** (left of two), because a secondary needs a primary. Keys are in-window buttons. |
| OniClock | filter tabs + Settings | main `[ CREATE ] [ MORE ]` | Alarm rows = separator list. |
| OniMaps | travel-mode tabs + Settings | main `[ SEARCH ] [ MORE ]` (Search is the primary) | Map toggles = in-window. |
| OniTube | `SRC SAVED SUBS` + Settings | main `[ SEARCH ] [ MORE ]` (Search is the primary) | Result rows = separator list. |
| OniPlayer (NerveDance) | `Tab.entries` + Settings | main `[ PLAY ] [ MORE ]` | Track rows = separator list. |
| OniKeyboard | none | settings screen only: `[ BACK ]` | See section 9. |
| OniLauncher | n/a | unchanged | Exempt. |

## 11. What the kit tests prove

JVM tests (`android/src/test`): `HudDockTest` (count 1..3; widths fill the screen; height 40..52; strip ratio; label tiers; **slots**: End is always last, 2 buttons = primary then end, 3 = secondary, primary, end, a secondary needs a primary; Back, More and Cancel are rejected as actions; edit-dock label order),
`HudNavTabsTest` (Full/Compact/Hamburger at 280/320/360/411/600dp, Settings last, icon above 4 tabs, max tabs, tab source never reads `LocalButtonStyle`),
`HudBackGuardTest` (clean leaves, dirty asks, confirm once, dismiss stays, no stacking),
`WindowButtonDefaultTest` (fallback Segmented, stored choice wins, launcher-absent and no-style-published resolve to Segmented),
`LayoutV2SourceTest` (the dock takes slots and never a list; `HudEditDock` and `HudMainDock` put Save/Create in the primary slot and Back/More at the end; list/window-button source rules; old bottom bar deprecated not removed), `NavStandardTest` (updated).

Robolectric tests (`demo/app/src/test`, `LayoutV2Test`): rendered dock cards equal the metrics for 2 and 3 buttons; main dock is `[ CREATE ] [ MORE ]` and
`[ SEARCH ] [ CREATE ] [ MORE ]` with More flush to the right gutter; edit dock is `[ DELETE ] [ SAVE ] [ BACK ]` / `[ SAVE ] [ BACK ]` with Back flush right;
tab-less app has Settings flush left and More flush right; Back/More/Cancel as actions throw; clean Back leaves, dirty Back shows the confirmation and Keep/Discard behave;
Settings tab is the far-right tab under Classic, Terminal and Segmented launcher styles; hamburger tab is 48dp; separators are full width and rows
have no gap; (1.5.1, `LayoutV151Test`) 3 page tabs + SETTINGS and 3-button docks never clip a label at 280..411dp (the text's own width is compared with the room its box gave it), the More menu opens above the dock and its items run, tabs expose Role.Tab and selected, theme rows run edge to edge. They also write the previews in `docs/layout-v2/`. (1.5.2, `LayoutV152Test`) the More menu fill is a raised surface against the page, `fillCell` keypad keys share a row, `Modifier.hudScrollbar` draws on a plain `LazyColumn`, the time picker does not clip at 360 or 411dp, list rows support long-press / compact / subtitle ellipsis / trailing slots, and `HudFormRow(labelTop = true)` top-aligns a multiline field (previews `time-picker-360.png`, `time-picker-411.png`, `window-buttons-fill-cell.png`, `list-row-compact-ellipsis-trailing.png`, `form-row-label-top.png`).

## 12. Decisions and ambiguities

Resolved by Oni3xe (2026-12-01):
1. **Settings tab**: far right of the tab row (not left). More than 4 tabs total: small square 3-bar icon tab; 4 or fewer: full `SETTINGS` tab.
2. **Dock count**: at most 3 bottom action buttons per screen; only their size scales.
3. **Cancel vs Back**: Back replaces Cancel everywhere and confirms unsaved edits. Cancel is retired (the dock rejects it).
4. **In-window buttons** (`[ PICK DATE ]`, `[ PICK TIME ]`...) render the segmented clipped style by default, or the launcher's chosen style. No plain boxes.
5. **Default style**: Segmented.
6. **Dock order** (fixed slots): far right is always Back (edit/detail) or More (main). Two buttons: primary left. Three buttons: primary center, secondary left. Apps cannot reorder.

Defaults applied (minor, flag if wrong):
7. **Back on a root screen** leaves the app (system back). Main screens show More at the far right instead of Back.
8. **Tab-less app's Settings button** (lower left, the secondary slot) counts toward the 3-button cap.
9. **A launcher with no published style** falls back to Segmented. A published Classic still wins.
10. **OniLauncher** stays out of this round (exempt); only its old components remain, unchanged.
11. **Tab-heavy apps**: up to `hudNavTabMax` page tabs fit (5 at 360dp); the spec recommends at most 4 page tabs.
12. **Theme inside Settings for apps that follow the launcher**: the launcher sync row stays at the top of THEME.
13. **Exceptions list** in section 5 is the working list of "special exceptions"; extend only with Oni3xe's OK.
14. **A secondary action needs a primary** (a dock with only a secondary is rejected). A tab-less app with no primary action passes Settings as its primary.
15. **Settings label fit** (1.5.1): measured, see section 2 rule 5. `SETTINGS` is kept at 360, 392 and 411dp for three page tabs and becomes the icon at 344dp and below.

## 13. Relationship to `tokens/tokens.json` (the 1.1 `layout` block)

`tokens.json` keeps the design vault's 1.1 `layout` block as shipped, because its sha256 is written into every app's generated `Tokens.kt` header (editing
a byte forces every app to regenerate). The numbers in it are still used. Its prose is superseded by this spec:

| `layout` key | 1.1 prose | Now |
|---|---|---|
| `tabs.position`, `capacity`, `overflow`, `shortLabels` | start-aligned, capacity `floor((W-24+8)/88)`, last tab becomes `[ ... ]` | tabs fill the row evenly; Settings is the far-right tab; no overflow tab; fit is measured (section 2) |
| `actionBar` | bottom, start-aligned, `[ ... ]` overflow, 4-5 actions on wide screens | the dock: at most 3 buttons in fixed slots, far right Back or More, the More menu replaces `[ ... ]` (section 3) |
| `listRow.divider` | `red.deep 1dp, inset to the gutters` | full width, edge to edge (section 6) |
| `menuPanel` | anchored panel with chamfer and frame | `HudMoreMenu`: separator list in a popup, raised `surface1` fill and 2dp `red` border (section 3) |
| `button` | `[ LABEL ]` | in-window buttons follow the launcher style, Segmented by default (section 5) |

A tokens version bump from the design vault is the moment to rewrite that prose.
