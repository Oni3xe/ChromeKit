# Changelog

## Unreleased

- Fix: `HudWindow` with glass off paints an opaque theme-`bg` panel inside the frame (new `Modifier.chromekitSolidSurface`,
  `chromekitSolidSurfaceColor`). It drew nothing there, so the wallpaper showed straight through the panel and ignored
  the wallpaper settings. Glass on is unchanged (translucent `chromekitGlassTint` over the blurred wallpaper).
- Theme sync: `LAUNCHER_CERT_SHA256` is now the real OniLauncher release certificate
  (`bc51dd8ea779083cd3daff1d0d37fecbeb469c31b04167f982e86e591f96c2fc`). It was the unusable placeholder, so release
  builds never trusted any launcher. Apps pinned to this version trust a launcher signed with the release key; the
  box-debug-key trust is unchanged and still only applies when an app passes `allowDebug = true`.
  `LAUNCHER_CERT_SHA256_PLACEHOLDER` stays as a known-bad pin for tests.

## v1.5.3 (tokens 1.2.0, 2026-12-06)

Patch for the `HudTextField` block caret. Tokens are unchanged (`chromekit.version` stays `1.2.0`); bump the submodule
pin only. Public APIs stay compatible: no new parameters or behaviour changes except the caret position.

- Fix: `HudTextField`'s block caret is drawn where the text really is. It was painted in unscrolled text
  coordinates on the field's viewport, so once the text scrolled the block landed over the last letters of a
  long single-line value (clamped to the right edge) and, in a multi-line field past `maxLines`, below the frame
  after Enter. Multi-line fields now lay the text out at full height inside a scroller owned by the field
  (capped at `maxLines` lines, caret kept in view), and the block is drawn inside that scroller, so it scrolls
  with the text and is clipped to the field. Single-line fields mirror Compose's own horizontal scroll to place
  the block (`CaretScroll`). The block starts at the caret, never over the glyph before it. The stale-layout
  guard stays: the caret is only read through `cursorRectForLayout`, which also swallows a late
  out-of-range offset. No API change; field sizes, growth and `maxLines` are unchanged. Preview:
  `docs/layout-v2/text-field-caret.png`.

## v1.5.2 (tokens 1.2.0, 2026-12-01)

Patch for the Layout standard v2 rollout. Tokens are unchanged (`chromekit.version` stays `1.2.0`); bump the submodule
pin only. Public APIs stay compatible: only default arguments and one new modifier were added. No token or
behaviour changes to existing call sites.

- Fix: `HudDatePickerPanel` called `Locale.getDefault()` inside a composable, which trips Android Lint
  `NonObservableLocale` in `:chromekit` and fails root `lint` for every app pinned to v1.5.1. The locale is
  now `LocalConfiguration.current.locales[0]`, read in composable scope, so the picker tracks configuration
  changes. A kit-wide search found no other `Locale.getDefault()` (or similar) uses in composables.
  The top-level 12-hour formatter still uses the constant `Locale.US`.
- `HudMoreMenu` / `HudMoreMenuContent`: the popup uses a raised `surface1` fill and a 2dp theme-accent (`red`)
  border (`Tokens.Shape.FOCUS_RING_DP`), so it never reads as bare words over the content behind it.
- `HudWindowButton(..., fillCell: Boolean = false)` and `HudWindowButtonRow(..., fillCell: Boolean = false)`:
  when `fillCell` is true the chrome fills the cell it is given (a `Modifier.weight` in a row or column, or a
  fixed-size parent; a row shares its width equally). Keypads no longer need a `minWidth` hack. The same flag
  is on `HudButton` / `HudButtonRow`. Defaults keep the old wrap-content look.
- `Modifier.hudScrollbar(state: LazyListState)`: the thin themed list thumb, reusable on any lazy list that
  owns the state. `HudList(..., scrollbar = true)` uses it internally.
- `HudTimePicker` / `HudTimePickerPanel`: step labels sit above their buttons, rows use `fillCell`, and
  spacing is `S16`, so the panel is not cramped at 360dp or 411dp. Previews: `docs/layout-v2/time-picker.png`,
  `time-picker-360.png`, `time-picker-411.png`. Also `more-menu.png` and `window-buttons-fill-cell.png`.
- `HudListRow`: `onLongClick` (optional long-press, same quiet press as a click; `onClick` stays last),
  `subtitleEllipsis: Boolean = false` (single-line subtitle with `TextOverflow.Ellipsis`; default still clips),
  `compact: Boolean = false` (min height [HUD_LIST_ROW_COMPACT_HEIGHT_DP] 36dp, default stays 64dp), and
  `trailing` is a `RowScope` so a row can hold several trailing slots (source-compatible for existing lambdas).
- `HudFormRow(..., labelTop: Boolean = false)`: top-aligns the label with a multiline field; the default stays
  vertically centred. `field` stays last. Preview: `docs/layout-v2/form-row-label-top.png`,
  `list-row-compact-ellipsis-trailing.png`.

## v1.5.1 (tokens 1.2.0, 2026-12-01)

Patch for the Layout standard v2 rollout. Tokens are unchanged (`chromekit.version` stays `1.2.0`); bump the submodule
pin only. Every public function keeps its signature. New API is additive (default arguments, new functions and one new
`HudDockEnd` kind).

- Fix: the tab row clipped `SETTINGS` ("SETTIN") with three page tabs on a 344-424dp header. `HudNavTabs` now measures the
  widest page label and the SETTINGS label and `hudNavTabLayout(pageTabs, availableDp, widestPageLabelDp = 0f, settingsLabelDp = 0f)`
  chooses the labelled tab only when it fits (Full, then Compact with 4dp padding); otherwise Settings is the square 3-bar tab.
  Without measurements the result is exactly 1.5.0's (`@JvmOverloads`).
- Fix: a dock label could clip (`[ CREATE ]` lost its right bracket at 360dp with three buttons). The dock measures each label
  (`hudDockFace`, `hudDockFaces`) and steps down: `[ LABEL ]`, bare `LABEL`, the `shortLabel`, then scaled text (not below 50%).
  The cards of a dock share one tier. At 360dp three buttons are bare (`SET` `CREATE` `MORE`); two keep their brackets.
- New: the More menu. `HudMainDock(primary, moreItems: List<HudMoreItem>, modifier, secondary, windowInsets)` (or
  `HudDock(HudDockEnd.MoreMenu(items), ...)`) opens `HudMoreMenu(items, onDismiss)`, an anchored popup list above the dock in the
  separator-list style. `HudMoreMenuContent` is the same list without the popup; `hudMoreMenuOffset` places it. `HudMainDock(primary, onMore = ...)`
  still opens an app page.
- Accessibility: every `HudNavTabs` tab (the icon Settings tab too) has `Role.Tab` and `selected` semantics; the row is a `selectableGroup`.
- `ChromekitThemePicker` rows are separator-list rows (full-width thin line, no card, border or gap); new `bleed` parameter (default 0dp)
  lets the Settings page run them edge to edge.
- New (kit gaps from the app rollout, all additive with default arguments):
  - `HudList(..., state: LazyListState = rememberLazyListState(), scrollbar: Boolean = false, row)`: hoist the scroll state; `scrollbar = true`
    draws a thin (3dp) `redDim` thumb at the end edge, only when the list does not fit (`hudListScrollbarThumb` is the pure maths).
  - `HudListRow(title, modifier, subtitle, selected, enabled, leading, dimmed, press, trailing, onClick)`: `leading` (avatar, icon) sits inside the row, so
    the press fill covers it and a tap on it presses the row; selecting a row with `leading` no longer shifts it. `dimmed = true` mutes the row
    (55% alpha, muted title, `stateDescription "Dimmed"`) but it stays tappable, unlike `enabled = false`. `onClick` is still the last parameter.
  - `HudTextField(..., minLines = 1, maxLines = 1)`: a multi-line field that grows from `minLines` to `maxLines`; the defaults are the old single line.
  - `HudPickers.kt`: `HudDatePicker(initial, onPick, onDismiss, modifier, min, max, firstDayOfWeek)` and `HudTimePicker(initial, onPick, onDismiss, modifier, is24Hour)`
    dialogs (panels `HudDatePickerPanel` / `HudTimePickerPanel` for previews), opened by the in-window buttons `HudDatePickerButton(date, onPick, ...)` and
    `HudTimePickerButton(time, onPick, ...)`. Built from theme tokens and `HudWindowButton`s (so they follow the launcher button style, Segmented fallback); buttons are
    `BACK` and `SET` (no Cancel); no Material picker. Pure helpers: `hudMonthGrid`, `hudWeekdays`, `hudDateAllowed`, `hudStepTime`, `hudHour12`.
- Docs: `docs/LAYOUT-V2.md` status and 1.5.1 rules, README quick tour (no deprecated `HudBottomBar` as the headline), GUIDE and
  AGENTS stale references (UI-Standard v1.1 / `tokens.v1.json`, KATANA `bg`, Classic default), the old `cybr-chromekit` name in the
  workflow comments, and the `(next minor)` wording of v1.3.0. `tokens/tokens.json` is deliberately untouched (its sha256 is in every
  app's generated `Tokens.kt`); LAYOUT-V2.md section 13 lists the superseded `layout` prose.
- Tags: `v1.4.0` now exists on the merge commit of #12 (`26858d6`); it was missing.
- Tests: `LayoutV151Test` (Robolectric, tab and dock text never wider than its box at 280..411dp, More menu opens above the dock and runs items,
  Role.Tab and selected, theme rows edge to edge), `HudNavTabsTest`, `HudDockTest`, `HudPickersTest`, `LayoutV2SourceTest`; the picker, list, dimmed-row, scrollbar and multi-line cases are in `LayoutV151Test`.

## v1.5.0 (tokens 1.2.0, tag `v1.5.0`, 2026-12-01)

Layout standard v2: three kinds of button, one Settings tab, one dock, separator lists. Tokens are
unchanged, so apps keep `chromekit.version` at `1.2.0`; bump the submodule pin only. Full rules,
sizes and open questions: [docs/LAYOUT-V2.md](docs/LAYOUT-V2.md). Previews: `docs/layout-v2/`.
Every existing public function keeps its signature; two are deprecated (warning only).

- Tabs (top). `HudNavTabs` puts the page tabs first and the Settings tab last, at the far right. The look is
  fixed (Classic, Regular) and ignores the launcher's button style. With four tabs or fewer (Settings included)
  Settings is a full `SETTINGS` tab; with more it is a small square 3-bar icon tab. `hudNavTabLayout` picks
  Full, Compact or Hamburger (the icon); `hudNavTabMax` is the tab limit. `HudTab`, `HudTabRow` and
  `HudButtonRow` are unchanged.
- Action buttons (bottom), in fixed slots. `HudDock(end, primary, secondary)` holds at most 3 buttons. The
  far-right slot is always `HudDockEnd.Back` (edit and detail screens, replaces Cancel) or `HudDockEnd.More`
  (main screens); with two buttons the primary action is on the left, with three the secondary is left and the
  primary is the center. The order is built by `hudDockSlots`, so apps cannot reorder it, and a primary or
  secondary named Back, More or Cancel is rejected. `HudEditDock(onSave, back, onDelete?)` is
  `[ DELETE ] [ SAVE ] [ BACK ]` or `[ SAVE ] [ BACK ]`; `HudMainDock(primary, onMore, secondary?)` is
  `[ CREATE ] [ MORE ]` or `[ SEARCH ] [ CREATE ] [ MORE ]`. A tab-less app's lower-left Settings button is the
  secondary (`hudSettingsAction`) and counts toward the 3. Same card as `HudBottomCommand`, no subtitle. The size
  changes with the count and scales vertically: `hudDockMetrics` gives each card 30% of its width as height,
  clamped to 40..52dp (the touch target stays 48dp), with three label tiers (`HudDockLabel`).
  `HudBottomBar` and `HudBottomActions` are deprecated (behaviour unchanged); `HudBottomCommand` is
  unchanged. The shared card is `HudCommandCard`.
- Back with confirmation. `HudBackGuard` / `rememberHudBackGuard(dirty, onBack)`: Back leaves at once when
  nothing was edited and otherwise asks. The system back goes through the same guard. `HudBackConfirmDialog`
  and `HudBackConfirmPanel` are the window (`[ KEEP EDITING ]`, `[ DISCARD ]`); `HudDock` hosts it when its end is Back.
- In-window buttons. `HudWindowButton` and `HudWindowButtonRow` are `HudButton` / `HudButtonRow` under the
  name of the third kind: they follow the launcher's style and size. **Behaviour change:** the style an app
  gets when no launcher style applies and the user never chose one is now Segmented
  (`ButtonStyle.WINDOW_FALLBACK`), not Classic. `ThemeSettings`, `ResolvedTheme`, `resolveTheme`,
  `ChromekitThemeState.get` and `rememberChromekitThemeState` default to it. A stored choice and a launcher
  style still win; unknown wire ids are still Classic.
- Lists. `HudList`, `HudListRow` and `HudSeparator`: no boxes, a full-width 1dp separator under every row.
- Settings page. `ChromekitSettingsContent` is the body of the old Customization screen without its header and
  Back button (theme first, then the app's sections). `ChromekitCustomizationScreen` is deprecated (behaviour
  unchanged).
- CI. The new `Hud*` files are in the `hud` list of `chromekit.json`, so they get the strict HUD checks.

## v1.4.0 (tokens 1.2.0, tag `v1.4.0`, 2026-12-01)

Navigation and form standard. Tokens are unchanged, so apps keep `chromekit.version` at `1.2.0`;
bump the submodule pin only. No existing public API changed: nothing in `Hud.kt` or `HudButtons.kt`
was renamed or given a new signature or default.

- Bottom navigation. `HudBottomCommand` is one card: chamfered panel, a theme-colour bar on the
  start edge, `[ LABEL ]` in header type, optional subtitle in data type. `HudBottomBar` and
  `HudBottomActions` lay out 2 commands, or 3 at most, at equal width, with the action gutter and
  16dp above the navigation-bar inset. Any other count throws (`requireHudBottomCount`).
  `compact = true` is the short SAVE / CANCEL row, same card. The card uses
  `hudPress(..., pulseGlitch = true)`, so the latch, haptic, press glow and header glitch match
  `HudButton`. Place the bar at the bottom of the screen. Tabs stay at the top (`HudTabRow`).
  Buttons inside page content stay `HudButton`. `HudActionBar` is unchanged.
- Forms. `HudForm`, `HudFormRow` and `HudFormLabelColumn` put every label in a fixed column so
  every field starts at the same x. The first column defaults to the 104dp action slot; a second
  label and field on the same row (START date beside TIME) use the 72dp menu slot. Both widths are
  overridable per form. Pass `HudTextField` with no label of its own.

## v1.3.0 (tokens 1.2.0, tag `v1.3.0`, 2026-11-30)

Button styles, the header divider and glitch, and the ChromeKit rename. Tokens are unchanged, so
apps keep `chromekit.version` at `1.2.0`; bump the submodule pin only.

- Only real buttons pulse the header glitch. `HudButton`, `HudTab`, the Terminal and Segmented
  controls and the segments of `HudButtonRow` / `HudTabRow` / `HudSegmentedButtons` pulse
  `LocalHudGlitch`, and so does the header-title tap. The plain `Modifier.hudPress(press, enabled,
  role, onClick)` no longer pulses, so rows, list items, scrims, `[ ... ]` menu rows and the
  Customization toggle and theme rows stay quiet. An app's own button chrome opts in with the new
  overload `hudPress(press, enabled, role, pulseGlitch = true, onClick)`. Existing calls compile
  unchanged; press latch, haptic and semantics are identical.
- The repo is now `Oni3xe/ChromeKit` (was `cybr-chromekit`; GitHub redirects the old URL, so existing
  submodule pins keep working). New short README; the full reference moved to `docs/GUIDE.md`.
  The demo compiles the README example (`ReadmeExample.kt`). No code, token or behaviour change.
- Button style and size (1.3.0). `ButtonStyle` (`classic` / `terminal` / `segmented`) and
  `ButtonSize` (`regular` / `compact`) are part of the theme. Kit defaults are Classic and Regular,
  and that combination draws today's controls: `HudButton` stays `[ LABEL ]` at 40dp in a 48dp
  target, `HudTab` stays 36dp in a 48dp target. `CybrTheme` / `ChromekitTheme` provide
  `LocalButtonStyle` and `LocalButtonSize`. Terminal is a `> LABEL` mono line over a 1dp underline
  (accent when live, accent fill and dark text when pressed, secondary fill and underline when
  selected, muted dashed underline when disabled). Segmented rows merge: `HudButtonRow` and
  `HudTabRow` (and `HudSegmentedButtons`, which shares that drawing) are one strip with one
  outline, 1dp dividers, square inner corners, and 45° cuts only on the outer ends. A `HudButton`
  outside a row stays a single segment. Classic and Terminal rows stay separate controls.
  Compact shortens the chrome to 28dp; Terminal and
  Segmented tabs grow to the 40dp button chrome. The slot stays at least the 48dp touch target and
  grows only when the chrome is taller. An app overrides its unstored default without changing the
  kit default, for example `ChromekitTheme(defaultButtonStyle = ButtonStyle.Segmented)` (the
  launcher). A stored id wins; an unknown id is Classic or Regular.
- Launcher sync gains `button_style` and `button_size` on `ThemeSyncWire.row` (appended, so older
  clients ignore them and older launchers omit them). Missing or unknown values are Classic and
  Regular. No new permission and no new component. While an app follows the launcher,
  `ChromekitTheme` applies the launcher's style and size to kit buttons and tabs, so those apps
  only need a pin bump. `ThemeSettings.buttonStyle` / `buttonSize` and `useButtonStyle` /
  `useButtonSize` hold the local choice and break away from the launcher the same way glass does.
- `demo/`: a small gallery of the three styles at both sizes (buttons, states, tab bars) and
  Roborazzi shots under `docs/buttons/`. Apps do not include it.
- `HudHeaderDivider` is only the header's bottom border: a straight 1dp line in `hudFrameColor`.
  `HudGlitchHeader` keeps two layers above that line. Idle is always on: static scanlines plus a
  1.5dp secondary scan line (alpha 0.55) that sweeps the header every 9–24s and does not shift or
  split. The full burst runs only after `HudGlitch.pulse()`, from a kit button or a tap on the
  app name (`HudHeader` title, no ripple, button role): four 40ms steps, horizontal bands shifting
  ±4dp then ±2.5dp, a secondary ghost at `-dx * 1.6` (alpha 0.7) on the text and the line, clipped
  to the header. `HudGlitchText` / `Modifier.hudGlitchBands` reuse the same burst for other text.
  `flash` defaults to true; `flash = false` skips the background-band flash (the launcher Home
  clock) and keeps the slice and the secondary split. Reduced motion keeps the static scanlines and skips the moving line and
  the burst. No new permission.

- `HudWindow` is MaxDoc-style edge-to-edge: the backdrop fills the whole window (behind
  transparent status and navigation bars); the chamfered `hudScreenFrame` sits inset over it.
  The previous opaque `Tokens.Color.BG` bezel showed as a solid-black band above the frame
  (OpSync device shot). `hudScreenFrame()` still clips to `ChamferShape` and does not paint
  the cut-corner triangles (the earlier ear).
- Glass tint lives *inside* the frame only (`chromekitGlassTint`, applied by `HudWindow` when
  glass is on): theme `bg` at alpha `0.65` when blurred, `0.70` on the pre-31 fallback
  (`GlassBackdropTint`). `chromekitGlassBackground` is blur/grain only, for the edge-to-edge
  wallpaper layer. Previously there was no tint (alpha 0).
- Theme sync: a `default` background row with a valid `wallpaper` URI (the launcher's bundled theme
  wallpaper, served through the same validated, trust-checked URI) parses to `BackgroundMode.IMPORT`
  (`LauncherThemeContract.effectiveBackground`), so apps that draw the shared image for IMPORT now
  show it instead of a flat colour (cybr-launcher #33). Wire, pinning and validation unchanged.
- Glitch overlay (`views/Glitch.kt`, cybr-launcher only, not synced): `GlitchOverlayView`,
  `GlitchType` (scanlines / rgb / tear / blocks), `GlitchSpec` (strength 1-3, frequency 1-3, tinted), `GlitchMath`, `GlitchInk`. Tinted draws every
  mark in the main colour only at 1.8x alpha (max 0.45). First
  burst 1-2s after it starts running (turned on, back on screen), then 160-420ms bursts at ~20fps
  every 3-12s at frequency 1 (at most 15% of the time drawing); frequency 2 / 3 shorten the gaps to
  0.6x / 0.35x, never under 1.5s (at most 25% / 30% drawing); idle with no frames in between; stops while
  detached, hidden or its window isn't visible. Off with reduced motion = system animator duration
  scale 0 (developer option or "remove animations"). Alpha 0.14 / 0.20 / 0.28. `burstNow()` for a
  settings preview. Tested.
- Theme sync, debug trust: `LAUNCHER_DEBUG_CERT_SHA256` (the box debug key, public) and an
  `allowDebug` parameter on `LauncherThemeClient`, `LauncherTrust.isTrusted`/`acceptedPins`,
  `ChromekitThemeState.get(context, allowDebug)` and `rememberChromekitThemeState(allowDebug)`. Apps
  pass `BuildConfig.DEBUG`; the debug pin is accepted only then. The release pin is still the
  placeholder, so release builds stay fail-closed (no IPC). Package and single-signer checks apply
  to both pins.
- One wire format for both ends: `views/ThemeSyncWire` (authority, path, columns, wallpaper URIs,
  `row()`); `LauncherThemeContract` aliases it and the launcher's provider builds its rows with it.
  New column `blur_style` (`plain` / `glass`; missing or unknown = glass). `ResolvedTheme` and
  `ChromekitThemeState` now expose `background` and `blurStyle`.
- Blur style: `BlurStyle.PLAIN` (blur only) and `BlurStyle.GLASS` (default): blur + saturation/tone
  boost + soft bloom on bright areas + fine grain, and a subtle light band inside `hudPanel()`
  frames. API 33+: one AGSL `RuntimeShader` chained after the blur; API 31-32: colour matrix + grain
  overlay; below 31: grain overlay only (no blur, as before). Numbers in `themes.json` `blurStyle`
  (`BLUR_GLASS_*`). Framework-only code lives in `android/src/views/java` (`GlassBlur`,
  `GlassBlurMath`, `BlurStyle`, `ThemeSyncWire`) so Views apps compile the same code
  (`sourceSets.main.java.srcDir("chromekit/android/src/views/java")`).
  `CybrTokens.glassBlur`, `theme.tokens(glass, shadow, blurStyle)`, `ThemeSettings.blurStyle`,
  `ChromekitThemeState.useBlurStyle()`.

- `hudScreenFrame()` draws the Shadow too, gated by `CybrTheme.tokens.shadow`: the same smooth fade
  as panels, but inward from the frame line (a full-screen frame has no room outside), and the frame
  turns primary. Shadow off draws no glow. Geometry: `screenFrameShadowBands()` (tested).
- Shadow, round 3 (Oni3xe): no separate bright edge band; the fade starts brighter right at the
  border and tapers off a little wider. `themes.json` shadow: `alpha` 0.3 → 0.45, `radiusDp`
  8 → 10, `edgeAlpha` 0.9 → 0, `edgeWidthDp` 1 → 0. Still bands of at most 1px, no steps.
- Backgrounds: every theme's `bg` is a very dark tint of its main colour (3% of `red` per channel,
  checked by `gen_tokens.py`; KATANA now overrides only `bg`): KATANA `#080303`, PHANTOM `#050408`,
  EMBER `#080402`, ICEBREAKER `#020508`, SAKURA `#080306`, MATRIX `#030704`, NEON `#020607`,
  SODIUM `#080602`, GHOST `#060606`, NOMAD `#060504`. Surfaces unchanged and stay above it.
- CHOPPER (noir) is the exception, inverted (`invertedSurfaces`): `bg` is its former panel slate
  `#0E141A`; `surface.1` `#0E141A` → `#07090C`, `surface.2` `#151E25` → `#0A0E13` (darker panels
  and list items).
- Launcher sync: new `background` column (`none` / `theme` / `default` / `import`,
  `BackgroundMode`) on `SharedTheme`; missing or unknown values fail closed to `default`.

- Shadow (Oni3xe's device test): smooth, narrower and subtler. `shadowGlow()` / `hudPanel()` draw
  bands of at most 1px with a continuous alpha (`shadowBands()`: edge alpha easing into the outer
  alpha, then a quadratic fade), instead of 6 visible steps: a thin, bright edge with a narrow
  fade. `themes.json` shadow: `alpha` 0.45 → 0.3, `radiusDp` 14 → 8, `edgeAlpha` 0.9 (unchanged),
  `edgeWidthDp` 2 → 1.
- Fix: Shadow off drew a faint glow in glass mode (the glass glow on panels). Panels now draw no
  glow at all unless Shadow is on (`panelShadowBands()`, tested for every theme with glass on and
  off). The glass glow stays for key elements (`chromekitGlassGlow`).
- Glass no longer turns the panel frame grey: `hudPanel()` keeps `red.dim` (primary with Shadow)
  in glass mode; `borderAlpha` is left for apps' own hairlines.

- Double cut everywhere (Oni3xe): every element that had the single 6dp top-start chamfer (tabs,
  menus, dialogs, toasts, the screen frame) gets the opposite bottom-end cut too, mirrored in RTL.
  Sizes are unchanged: 6dp items stay 6dp, 10dp panels stay 10dp. `ChamferShape` (and so
  `CybrShapes.chamfer`) and `hudScreenFrame()` now use the shared `opposingChamferOutline()`; new
  `chamferCornerTriangles()` for drawn frames. No single-corner cut code is left in the kit.
- `check_standard.py`: fails on hand-built paths (`moveTo` / `lineTo` with literal coordinates) in
  the shared HUD files and in an app's optional `check.outlines` files (both profiles), so cut
  outlines always come from the shared double-cut outline.
- `render_palette_preview.py` draws tabs with the double cut. `themes.json` `panel.$comment`
  updated (no palette change). `tokens.json` is untouched: its descriptive `top-start` wording for
  the 6dp chamfer waits for the next design-vault tokens version.
- Tests: the 6dp chamfer is the double cut in every theme; corner triangles; inset outlines.

## v1.2 (tokens 1.2.0, tag `v1.2`, 2026-11-24)

- Tokens version 1.2.0 (`tokens.json`, `chromekit.version`, deprecated `cybrcore.version`); token
  values unchanged. No design-vault doc yet. Apps regenerate their `Tokens.kt` when they bump.
- Theme system (Oni3xe/ChromeKit#4): 11 dark-only themes in `tokens/themes.json` with stable
  ids and code names: KATANA · Red (default, identical to the tokens), PHANTOM · Purple,
  EMBER · Orange, ICEBREAKER · Blue, SAKURA · Pink, MATRIX · Green, NEON · Cyan, SODIUM · Amber,
  GHOST · Monochrome (faint cool secondary), NOMAD · Mocha (low contrast), CHOPPER · Noir (deep red
  and teal-grey). Palettes approved by Oni3xe (#5).
- `error` is themed per theme (KATANA keeps `#FF2BD6`) and is the one token allowed to be white
  (`#FFFFFF`, GHOST): `gen_tokens.py` and `check_standard.py` allow white for the error token only.
  `warning`, `green` and `gold` are fixed; the generator refuses overrides.
- Glass variant, off by default, layered on any theme: `"glass"` tokens in `themes.json`
  (surface alpha, border alpha, blur radius, glow), generated into `GlassStyle`; translucent
  surfaces, light hairline and glow in `hudPanel()`; background blur on API 31+ via
  `Modifier.blur` (no new dependency), translucent only below. Toggle on the Customization screen.
- Shadow, off by default and independent of glass: a primary-colour neon glow, brightest in a band
  at the panel border and fading outward (`"shadow"` tokens: alpha, radiusDp, edgeAlpha,
  edgeWidthDp; generated into `ShadowStyle`, `CybrTokens.shadow`). With glass on, Shadow also gives
  panels a 1dp primary frame. Band, glow and frame follow the panel cut outline.
- Panel shape in every theme (Shadow on or off): straight 45° cuts of 10dp on the top-start and
  bottom-end corners, mirrored in RTL (`OpposingChamferShape`, `CybrShapes.panel` / `panelCut`,
  `themes.json` `panel.chamferDp`, `tokens.json` `shape.panelCut`). Replaces the panels' single
  top-start cut; tabs, menus and the screen frame keep the 6dp top-start chamfer.
  `check_standard.py` fails on curves in the shared HUD files. Toggle on the Customization screen.
- `gen_tokens.py` generates the kit's `theme/Themes.kt` from `themes.json` when `tokens.themes` is
  set (only the kit's own `chromekit.json`); apps' generated files only change by the version.
- Runtime theme switching (`ChromekitTheme`, `ChromekitThemeState`, persisted in
  `SharedPreferences`), the theme picker and a shared `ChromekitCustomizationScreen` with an
  app-options slot (`ChromekitSection`, `ChromekitToggleRow`).
- Launcher sync client: reads cybr-launcher's read-only theme provider (theme, glass, Shadow and a
  validated wallpaper URI served by the same provider), trusted only for package
  `com.oni3xe.cybrlauncher` with a pinned signing-cert SHA-256; malformed rows fail closed. The pin is a placeholder for now,
  so sync fails closed (local theme). Manifest adds a `<queries>` entry only; no permissions.
- `CybrColors.warning`, `CybrTokens.glass` and `CybrTokens.shadow` (all defaulted, so existing code
  is unchanged).
- `tools/render_palette_preview.py`: regular and glass preview PNGs (2x) and a Markdown table.

## v1.1

- Internal identifiers now use the chromekit name: reusable workflow
  `.github/workflows/chromekit-check.yml` (job id `chromekit` in the kit's `ci.yml`),
  `chromekit.version`, checker/generator messages, and `ChromekitTokens` (a deprecated
  `CybrcoreTokens` alias remains). `.github/workflows/cybrcore-check.yml` and
  `cybrcore.version` stay as deprecated aliases so older caller paths and pin files keep
  working. `tokens/tokens.json` `"name"` is now `chromekit` and the pin path text points at
  `chromekit.version`; token values and `referenceScreen` are unchanged.

## v1.0

- cybrcore 1.1.0 tokens (`tokens/tokens.json`), unchanged from the design vault.
- `tools/gen_tokens.py`: one generator for every app, configured by the app's `chromekit.json`
  (package, Long or Int colours, optional `Tokens.Hex`, optional `cybrcore_tokens.xml`, optional
  named exceptions).
- `tools/check_standard.py`: the UI standard checker with `compose` and `views` profiles.
- `android/`: the `:chromekit` Compose library: `Hud.kt` (press latch, buttons, tabs, action bar
  and menu, header, panels, rules, text field, progress, empty state), `theme/CybrTheme.kt` and the
  generated `Tokens.kt`.
- `fonts/`: Rajdhani and JetBrains Mono with TrueType hinting removed (OFL 1.1).
- `.github/workflows/cybrcore-check.yml`: reusable check workflow.
- `HudTextField`: the block cursor skips a stale text layout instead of calling `getCursorRect`
  with an offset that layout doesn't contain, which crashed on typing (same fix as opsync #19).
