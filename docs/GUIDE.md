# ChromeKit developer guide

The full reference: how an app wires ChromeKit in, every option, the theme system and launcher
sync. New here? Start with the [README](../README.md).

The shared UI kit for Oni3xe's Android apps. It carries the UI standard (v1.1 tokens and checks, from the design vault) and Layout standard v2
([LAYOUT-V2.md](LAYOUT-V2.md)): tokens, generator, standard checker, fonts, the Compose HUD components and a reusable CI check. Apps consume it as a
**git submodule pinned to a tag**.

| Path | What |
|---|---|
| `tokens/tokens.json` | 1.2.0 tokens: the design vault's tokens file (named `tokens.v1.json` there) with the version bumped for the theme system (no vault doc yet). Its `layout` block describes the 1.1 layout; Layout standard v2 supersedes the tabs, action bar, list row and menu panel prose there (see LAYOUT-V2.md section 13). The numeric tokens are unchanged and still used |
| `tokens/themes.json` | the 11 theme palettes and the glass variant (kit-owned; overrides on top of `tokens.json`) |
| `tools/gen_tokens.py` | generates an app's `Tokens.kt` (and optional `chromekit_tokens.xml`); the kit's `theme/Themes.kt` |
| `tools/render_palette_preview.py` | renders regular and glass preview PNGs and a Markdown table of the palettes (Pillow, no build) |
| `tools/check_standard.py` | UI standard checker, `compose` and `views` profiles |
| `fonts/` | Rajdhani and JetBrains Mono, hinting removed, SIL OFL 1.1 (see `fonts/README.md`) |
| `demo/` | button-style gallery (Classic / Terminal / Segmented, both sizes) and screenshot tests. Not consumed by apps. `cd demo && ./gradlew :app:testDebugUnitTest` |
| `android/` | the `:chromekit` Android library (Compose): `Hud.kt`, `HudButtons.kt`, `HudBottom.kt`, `HudForm.kt`, `theme/CybrTheme.kt`, generated `Tokens.kt`, fonts |
| `docs/buttons/` | screenshots of the three button styles |
| `.github/workflows/chromekit-check.yml` | reusable workflow (`on: workflow_call`) running both tools |
| `chromekit.json`, `chromekit.version` | the kit's own config, so it checks itself like an app |

Code is MIT (`LICENSE`); the fonts stay under the OFL. Rules for contributors: `AGENTS.md`.

## How an app consumes ChromeKit

### 1. Add the submodule, pinned to a tag

```sh
git submodule add https://github.com/Oni3xe/ChromeKit.git chromekit
git -C chromekit checkout v1.5.2        # always a release tag
git add .gitmodules chromekit
```

Clones then need `git clone --recurse-submodules` or `git submodule update --init`. To move to a
new kit release: `git -C chromekit fetch --tags && git -C chromekit checkout v1.5.2` (or the newest tag), regenerate
(step 3), commit the new pin. Never edit files inside `chromekit/` from an app repo.

### 2. Pin the tokens version and describe the app in `chromekit.json`

`chromekit.version` (repo root) holds the tokens version the app is on, e.g. `1.2.0` (ChromeKit v1.5.2 still ships tokens 1.2.0); the generator
refuses tokens of another version. A deprecated fallback still reads `cybrcore.version` if the new
file is missing. `chromekit.json` (repo root) configures both tools:

```json
{
  "tokens": {
    "kotlin": "app/src/main/java/com/oni3xe/example/chromekit/Tokens.kt",
    "package": "com.oni3xe.example.chromekit",
    "colorType": "long"
  },
  "check": {
    "profile": "compose",
    "sources": ["app/src/main"],
    "generated": ["app/src/main/java/com/oni3xe/example/chromekit/Tokens.kt"],
    "hud": [],
    "materialRules": true,
    "exceptions": []
  }
}
```

An existing app can keep its current Kotlin package (many still use a `cybrcore` package) so
`Tokens` imports do not change; only a new app needs the `chromekit` package in this example.

- `tokens.colorType`: `"long"` (ARGB `Long`, Compose apps) or `"int"` (ARGB `Int`, Views apps).
- `tokens.hex: true` adds `Tokens.Hex` (`"#RRGGBB"` strings); `tokens.xml: "<path>"` also writes
  `cybr_*` colour and dimen resources.
- `tokens.exceptions`: an app's named colour exceptions from `tokens.json`, e.g. OniMaps's
  `{"from": "cybr-map", "prefix": "map.", "object": "MapException", "doc": "..."}`.
- `check.hud`: app files that hold HUD components of their own (allowed `indication = null`, never
  `TextOverflow.Ellipsis`). `check.materialRules` also bans rounded Material widgets.
- `check.exceptions`: `[path_regex, line_regex, reason]` triples for named exceptions.
- Views profile keys: `hudDirs` (directories whose `Hud*.kt` never set `ellipsize`) and
  `tokensOnlyLayouts` (layouts that must not use palette sentinel colours).

The full option lists are in the docstrings of `tools/gen_tokens.py` and `tools/check_standard.py`.
Working examples: OniClock, OniMaps (Compose) and OniLauncher (Views).

### 3. Generate Tokens.kt

From the app's repo root:

```sh
python3 chromekit/tools/gen_tokens.py          # writes the files named in chromekit.json
python3 chromekit/tools/gen_tokens.py --check  # what CI runs: fail if they are out of date
python3 chromekit/tools/check_standard.py      # UI standard rules
```

The generated `Tokens.kt` stays in the app, in the app's own package, so app code (palettes, map
styles, tests) keeps using it without Compose. Commit it; never edit it by hand.

### 4. Compose apps: include the `:chromekit` module

`settings.gradle.kts`:

```kotlin
include(":chromekit")
project(":chromekit").projectDir = file("chromekit/android")
```

Root `build.gradle.kts` (same AGP version as the application plugin; the module also needs the
Compose compiler plugin, `org.jetbrains.kotlin.plugin.compose`, which Compose apps already declare):

```kotlin
plugins {
    id("com.android.application") version "9.5.0" apply false
    id("com.android.library") version "9.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
```

`app/build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":chromekit"))
}
```

The module is built only inside an app: it declares no repositories or plugin versions of its own
and takes them (and `gradle.properties`) from the app's root project. It needs compileSdk 37,
minSdk 26 or lower in the app, Java 21 and the Compose BOM it declares (`2026.09.00`; Gradle picks
the higher BOM if the app's is newer).

Then use the kit's packages instead of local copies:

```kotlin
import com.oni3xe.chromekit.HudButton          // HudPress, hudPress, HudActionBar, HudMenuHost, ...
import com.oni3xe.chromekit.theme.CybrTheme    // CybrTheme { ... } and CybrTheme.tokens
```

What the module provides:

- `Hud.kt` (`com.oni3xe.chromekit`):
  - the press modifier (`hudPress`, `HudPress`, `PressPhase`): 140 ms latch, step-off, `KEYBOARD_TAP` haptic, glow drawn as strokes;
  - `HudButton`, `HudTab`, `HudActionBar` with the `[ ... ]` menu (`HudMenuHost`, `HudMenuState`);
  - `HudButtonRow`, `HudTabRow` and `HudSegmentedButtons`: Segmented merges a row into one strip; Classic and Terminal stay separate controls (`HudButtons.kt`);
  - `HudHeaderDivider` (1dp frame line) and `HudGlitchHeader` / `HudGlitchText` (scanlines and a press-triggered band glitch);
  - `HudHeader`, `hudScreenFrame`, `HudWindow`, `hudPanel`, `HudRule`, `HudTextField` (block cursor; `minLines`/`maxLines` for a multi-line field), `HudList` / `Modifier.hudScrollbar`, `HudDatePicker` / `HudTimePicker` (dialogs) with `HudDatePickerButton` / `HudTimePickerButton`, `HudProgress`, `HudEmptyState`;
  - `ChamferShape`, `LocalReduceMotion` and `systemReduceMotion`.
- `theme/CybrTheme.kt` (`com.oni3xe.chromekit.theme`): `CybrTheme`, `CybrTokens` and its colours, type, spacing and shapes, `ChromekitTokens` (deprecated alias: `CybrcoreTokens`), `Rajdhani`, `JetBrainsMono`, `LocalButtonStyle`, `LocalButtonSize`.
- `ButtonStyle` and `ButtonSize` live in the views source set (`android/src/views/java`) so a Views launcher can name them without Compose. Ids: `classic`, `terminal`, `segmented`, `regular`, `compact`. `fromId` returns Classic or Regular for anything else.
- `Tokens.kt` (`com.oni3xe.chromekit`): the kit's own generated tokens; apps keep theirs.
- Themes (`com.oni3xe.chromekit.theme`, see "Themes" below): `ChromekitThemes`, `ChromekitTheme`,
  `ChromekitThemeState`, `ChromekitCustomizationScreen`, `ChromekitThemePicker`, `ChromekitSection`,
  `ChromekitToggleRow`, and the launcher sync client (`LauncherThemeContract`, `LauncherThemeClient`).
- Fonts: `R.font.rajdhani_{regular,medium,semibold,bold}` and `R.font.jetbrains_mono_{regular,bold}`, merged into the app. Delete the app's own copies.

**App-specific bits stay in the app**, for example:
- palettes that add colours (OniMaps's map style);
- screens and app-only widgets (OniMaps's `ui/Hud.kt`);
- anything whose look differs from the kit until Oni3xe greenlights the change. For example, OniClock keeps its thin-cursor `HudTextField` in `cybrcore/HudTextField.kt`.

### 5. Views apps (OniLauncher): tokens, tools and fonts only

A Views app does not include the Compose module. It uses:

- the generator with `"colorType": "int"`, plus `"hex"` and `"xml"` if it needs them. Its Views
  components (`HudPress`, `HudButton`, `HudActionBar`, ...) stay in the app;
- the checker with `"profile": "views"`;
- the fonts, as extra resource directories in `app/build.gradle`:

```groovy
android {
    sourceSets {
        main {
            res.srcDir rootProject.file('chromekit/fonts/res-core')            // Rajdhani R/M/SB/B, JetBrains Mono Regular
            res.srcDir rootProject.file('chromekit/fonts/res-rajdhani-light')  // only if the app uses Rajdhani Light
            // res.srcDir rootProject.file('chromekit/fonts/res-mono-bold')    // JetBrains Mono Bold, if used
        }
    }
}
```

The files keep their names, so `R.font.*`, `@font/*` and `getFont(...)` calls do not change. If the
app ships the OFL texts in its APK (OniLauncher's `assets/fonts/*/`), keep those.

### 6. CI: call the reusable workflow and check out submodules

```yaml
jobs:
  chromekit:
    uses: Oni3xe/ChromeKit/.github/workflows/chromekit-check.yml@<full commit SHA of the tag> # pin to the tag SHA
    permissions:
      contents: read
    # with:
    #   kit-path: chromekit        # default
    #   config: chromekit.json     # default

  build:
    steps:
      - uses: actions/checkout@<SHA> # vX
        with:
          submodules: true          # the build needs chromekit/ (module and fonts)
```

Pin the reusable workflow by the tag's commit SHA with the tag as the comment. The SHA must be the
same commit as the submodule pin.

**CI access.** ChromeKit is a public repo, so an app's default `GITHUB_TOKEN` can check out the
submodule and call the reusable workflow; no deploy key or extra secret is needed. F-Droid builds
(OniLauncher) also need `submodules: yes` in their metadata.

### Wiring a new app (kiroshi-droid, OniTime)

1. Add the submodule at the tag (step 1) and create `chromekit.version` and `chromekit.json` (step 2).
   For the Kotlin package, use the app's existing package if it has one, so imports of
   `Tokens` don't change.
2. Run the generator and diff the result against the app's current tokens. The values must be
   identical; only the two header comment lines may differ.
3. Compose: include the module (step 4) and point `Hud*` and `CybrTheme` imports at
   `com.oni3xe.chromekit`. Delete the app's copies only where they are identical to the kit,
   apart from comments, package and imports. Keep anything that differs in the app and list it in
   the PR as drift. Views: wire tokens, checker and fonts as in step 5.
4. Delete the duplicated fonts and check that the same `R.font` names still resolve. Compare the
   files' sha256 with `fonts/SHA256SUMS`.
5. CI (step 6): call the reusable workflow, check out submodules, and drop the old inline checks.
6. Prove there's no change in the PR body:
   - token value diff;
   - generated `Tokens.kt` diff;
   - removed component code vs the kit;
   - font hashes.

## Layout standard v2 and forms

The rules, sizes and open questions are in [LAYOUT-V2.md](LAYOUT-V2.md). In short, for every Oni app (OniLauncher is exempt):

1. Three kinds of button. **Tabs** (top, `HudNavTabs`, fixed look, Settings is always the last tab at the far right: a full `SETTINGS` tab with four tabs or fewer, a square 3-bar icon tab with more). **Action buttons** (bottom, `HudDock`, fixed card, at most **3**, only the size scales). **In-window buttons** (`HudWindowButton`, the launcher's style, Segmented when none: never a plain box; `fillCell` fills a keypad cell).
2. The dock card is the OniFit command: a chamfered panel (`hudPanel`), a theme-colour bar on the start edge, `[ LABEL ]`, the `hudPress(..., pulseGlitch = true)` path. Back is lower right and asks first when the page was edited (`rememberHudBackGuard`). **Cancel is retired**: `HudDock` rejects an action labelled Cancel; Back replaces it. **The slots are fixed and apps cannot reorder them**: the far right is always Back (edit and detail screens, `HudDockEnd.Back`) or More (main screens, `HudDockEnd.More`); with two buttons the primary is left, with three the secondary is left and the primary is the center. Use `HudEditDock` (`[ DELETE ] [ SAVE ] [ BACK ]`, or `[ SAVE ] [ BACK ]`) on every create/edit form and `HudMainDock` (`[ CREATE ] [ MORE ]`, `[ SEARCH ] [ CREATE ] [ MORE ]`) on main screens. A tab-less app's Settings button is the secondary (`hudSettingsAction`) and counts toward the 3.
3. Every field in a form starts at the same x. Labels sit in a fixed column, so a short label (`END`) and a long one (`LOCATION`) don't push the fields apart. A second label and field on one row (`START` date beside `TIME`) uses a second fixed column, and that pair lines up on every row.

```kotlin
val back = rememberHudBackGuard(dirty = draft != saved, onBack = onLeave)
HudEditDock(onSave = onSave, back = back, onDelete = onDelete)        // [ DELETE ] [ SAVE ] [ BACK ]
HudMainDock(HudDockAction("Create", colors.green, onCreate), onMore = onMore,
    secondary = HudDockAction("Search", colors.cyan, onSearch))      // [ SEARCH ] [ CREATE ] [ MORE ]
```

`HudDock` takes `end`, `primary` and `secondary` slots rather than a list, so there is no fourth button and no way to reorder them. A secondary without a primary, and a primary or secondary named Back, More or Cancel, throw `IllegalArgumentException`. The older `HudBottomBar` (2 or 3 tall cards with a subtitle, `compact = true` for the form row) is deprecated but unchanged.

`HudForm` publishes one pair of widths (`LocalHudFormMetrics`). The defaults are the 104dp action slot and the 72dp menu slot (`HudFormDefaults`). Override either for that form. `HudFormRow` puts the field after the first column. Pass `label2` and `field2` together for the second pair. Give `HudTextField` no label of its own, or the column and the field each draw one.

```kotlin
HudForm {
    HudFormRow("Title") { HudTextField(title, { title = it }, placeholder = "name") }
    HudFormRow("Location") { HudTextField(place, { place = it }) }
    HudFormRow("Start", label2 = "Time", field2 = { HudTextField(startTime, { startTime = it }) }) {
        HudTextField(startDate, { startDate = it })
    }
    HudFormRow("End", label2 = "Time", field2 = { HudTextField(endTime, { endTime = it }) }) {
        HudTextField(endDate, { endDate = it })
    }
}
```

Rows outside a `HudForm` still share `HudFormDefaults`, so they line up too. A longer label than the column is clipped; pass a wider `labelWidth` instead of letting it shove the field.

## Themes

Eleven dark-only themes, all with the Red UI's balance. Each has a stable id and a code name shown
in the picker as `CODENAME · Color`:

| id | name | | id | name |
|---|---|---|---|---|
| `red` | KATANA · Red (default; `tokens.json` with only `bg` overridden to `#080303`) | | `amber` | SODIUM · Amber |
| `purple` | PHANTOM · Purple | | `monochrome` | GHOST · Monochrome |
| `orange` | EMBER · Orange | | `mocha` | NOMAD · Mocha (low contrast) |
| `blue` | ICEBREAKER · Blue | | `noir` | CHOPPER · Noir (muted deep red, teal-grey) |
| `pink` | SAKURA · Pink | | | |
| `green` | MATRIX · Green | | | |
| `cyan` | NEON · Cyan | | | |

They live in `tokens/themes.json`, one entry per theme overriding `tokens.json` colour keys:
`red.*` is the primary accent (commands, frames, titles, clock), `cyan.*` the secondary accent
(selected, readouts, labels), plus surfaces and, for NOMAD and CHOPPER, background and text.
`error` (`!!` lines; KATANA's magenta `#FF2BD6`) is themed per theme. `warning` (KATANA's red),
`green` (ok) and `gold` are listed under `"fixed"` and the generator refuses a theme that overrides
them. Type, spacing and shapes never change: sharp corners.

**Never white, with one exception:** the `error` colour may be `#FFFFFF` (GHOST uses it). It is the
only token a theme may set to white; `gen_tokens.py` refuses white anywhere else, and
`check_standard.py` lets a white value through only on a line naming the error token
(`error` / `ERROR` / `cybr_error`).

**Glass variant**, off by default, layered on any theme (not a copy of each theme). `themes.json`
`"glass"` holds the defaults, and a theme may override any of them under its own `"glass"`:

| key | default | meaning |
|---|---|---|
| `enabled` | `false` | default for the user's glass toggle |
| `surfaceAlpha` | `0.55` | opacity of `surface.1`, `surface.2` and `scrim` (frosted panels) |
| `borderAlpha` | `0.22` | a light hairline (the theme's `text` colour at this alpha) for an app's own use; panel frames keep their colour in glass mode |
| `blurRadiusDp` | `12` | background blur, API 31+ (`Modifier.blur`/RenderEffect); none below, panels stay translucent |
| `glowAlpha` | `0.30` | soft primary-accent glow on key elements, not panels (CHOPPER: `0.45`) |
| `glowRadiusDp` | `10` | glow reach, drawn as strokes, never `shadow()` |

**Cut shape (every theme):** every cut corner comes in a pair: straight 45° cuts on two opposite
corners, top-start and bottom-end, mirrored in RTL (top-right and bottom-left); the other corners
are square. ChromeKit has no single-corner cut. Two sizes, unchanged:

| size | where | shape |
|---|---|---|
| 6dp (`tokens.json` `shape.chamfer.sizeDp`) | tabs, menus, dialogs, toasts, the screen frame (`hudScreenFrame()`) | `CybrTheme.tokens.shapes.chamfer`, `ChamferShape` |
| 10dp (`themes.json` `panel.chamferDp`, `tokens.json` `shape.panelCut`) | panels (`hudPanel()`) | `CybrTheme.tokens.shapes.panel`, `OpposingChamferShape` |

Both are built from one outline, `opposingChamferOutline()` (pure math, also used for the Shadow
band and glass glow, inflated so the cut stays parallel). `hudScreenFrame()` clips content to
`ChamferShape`. `HudWindow` draws the wallpaper edge to edge behind transparent system bars,
with the chamfered frame inset over it and the glass tint clipped inside the cut (no solid
bezel, no painted corner triangles). `chamferCornerTriangles()` is the geometry of the two cut
corners, which sit outside the outline. Views apps build the same outline from their own corners
array.
`check_standard.py` fails on curves (`cubicTo`, `arcTo`, `addRoundRect`, ...) in the shared HUD
files, and on hand-built paths (`moveTo` / `lineTo` with literal coordinates) in the shared HUD files
and an app's `check.outlines` files, so every cut stays straight and paired.
`tokens.json` still describes the 6dp chamfer as `top-start` (`shape.chamfer.corner`, `tab.chamfer`,
`menuPanel.chamfer`); the kit applies it to both corners, and the wording follows with the next
design-vault tokens version (token values are unchanged).

**Shadow**, off by default and independent of glass: a soft neon glow in the theme's primary
colour, starting at `alpha` right at each panel's border and fading smoothly outward (`hudPanel()` /
`shadowGlow()`). It is drawn as bands of at most 1px whose alpha eases continuously
(`shadowBands()`: a quadratic fade from `alpha` to 0 at `radiusDp`; an optional edge band of
`edgeAlpha` over `edgeWidthDp` eases into it, off in every theme), so there are no visible steps.
With Shadow on, panels get a 1dp primary frame. **Shadow off draws nothing at all**, glass or not
(`panelShadowBands()` is empty; tested). The screen frame (`hudScreenFrame()`) glows inward from its frame line instead (`screenFrameShadowBands()`), also only with Shadow on. `themes.json` `"shadow"`: `enabled` `false`, `alpha`
`0.45`, `radiusDp` `10`, `edgeAlpha` `0`, `edgeWidthDp` `0` (per-theme overrides allowed); the glow
follows the panel cut outline; `CybrTheme.tokens.shadow` is non-null when on.

With glass on, `CybrTheme.tokens.glass` is non-null and the surfaces are translucent; `hudPanel()`
keeps its frame colour (`red.dim`, primary with Shadow) and draws no glow, and the app blurs its
own edge-to-edge background layer with `Modifier.chromekitGlassBackground(tokens)`. The theme-`bg`
tint (alpha 0.65 when blurred, 0.70 on the pre-31 fallback) is `Modifier.chromekitGlassTint(tokens)`,
drawn *inside* `hudScreenFrame()` (`HudWindow` does this).
With glass off `HudWindow` fills the same area with an opaque theme-`bg` (`Modifier.chromekitSolidSurface(tokens)`), so the panel sits solid on top of the wallpaper.
`Modifier.chromekitGlassGlow(tokens)` adds the glass glow to a key element (clock, active button).
No new dependency.

Edit a palette: change `tokens/themes.json`, run `python3 tools/gen_tokens.py` (writes
`android/.../theme/Themes.kt`), then
`python3 tools/render_palette_preview.py --out DIR --tag SHA` to write `regular-SHA.png`,
`glass-SHA.png` (over a painted fog), `regular-shadow-SHA.png`, `glass-shadow-SHA.png` and
`themes-SHA.md` for review. The kit's CI fails if
`Themes.kt` is out of date.

In an app (Compose):

```kotlin
setContent {
    ChromekitTheme {            // instead of CybrTheme { ... }: runtime switching + launcher sync
        // From the app's settings or menu:
        ChromekitCustomizationScreen(onBack = { /* close */ }) {
            // Extension point: the app's own options, e.g.
            // ChromekitSection("Alarm") { ChromekitToggleRow("Gradual volume", on) { ... } }
        }
    }
}
```

The Customization screen also has "Glass panels" and "Shadow" toggles (both off by default).
`ChromekitTheme` reads the persisted choice (`SharedPreferences` file `chromekit_theme`) and
recomposes immediately when it changes. `CybrTheme` keeps working unchanged (Red, and Segmented / Regular buttons unless you pass a style; Segmented since v1.5.0, it was Classic).

### Button style and size

`ButtonStyle` is `Classic` (today's `[ LABEL ]` button and chamfered tab), `Terminal` (`> LABEL`
in JetBrains Mono over a 1dp underline) or `Segmented` (one chamfered strip). `ButtonSize` is
`Regular` (today's 40dp button, 36dp tab) or `Compact` (28dp chrome). With v1.5.0 (layout standard v2, in-window buttons) the unstored default is Segmented and Regular;
Classic + Regular is still today's bracket label with the same heights, padding and type. Tabs and the
bottom dock do not follow the style (`HudNavTabs`, `HudDock`). `CybrTheme` and `ChromekitTheme` provide `LocalButtonStyle` and
`LocalButtonSize`. `HudButton`, `HudTab` and the action bar read them. A row of buttons is
`HudButtonRow`; a tab bar is `HudTabRow`. Under Classic and Terminal those rows stay separate
controls with the usual gap. Under Segmented they merge into one strip (the same drawing as
`HudSegmentedButtons`): one shared outline, a 1dp divider between segments, square inner corners,
and the 45° cuts only on the outer ends (top-start of the first segment, bottom-end of the last).
The selected segment is filled with the secondary tint, a pressed segment is filled with the
accent, and a disabled strip is dashed. A `HudButton` that is not inside `HudButtonRow` stays a
single segment, with both cuts.

### Header divider and glitch

`HudHeaderDivider` is the header's bottom border: a straight 1dp line, full width, in
`hudFrameColor` (the `hudPanel` / `hudScreenFrame` stroke). It does not animate and it has no
band under it.

`HudGlitchHeader(title, status) { content }` draws that line under the title row. Two layers sit
above it and nowhere else. The idle layer is always on: static scanlines (1px every 3dp, 22%
alpha, background token) plus a 1.5dp secondary scan line at 55% alpha that sweeps the header
every 9–24s. That line does not shift or split the text. The full burst (band slicing of the
title, the header background and the divider, a secondary ghost at `-dx * 1.6` with alpha 0.7,
and a text-coloured flash per band) runs only after a kit button press or a tap on the app name.
Kit buttons, tabs and segments pulse it; the plain `hudPress` used by rows, list items and scrims
does not. An app's own button chrome opts in with `Modifier.hudPress(press, pulseGlitch = true) { }`.
`HudHeader` makes the title a button with no ripple (`role` Button, `onClickLabel` "App name")
and calls `LocalHudGlitch.current?.pulse()` plus any `onTitleClick` the app already passed.
`rememberHudGlitch()` runs OniMaps's four 40ms steps for that pulse only. The effect is clipped
to the header bounds, so nothing below the line is drawn on. Reduced motion (system animator
scale 0, or `LocalReduceMotion`) keeps the static scanlines and skips the moving line and the burst.

`HudGlitchText` and `Modifier.hudGlitchBands` apply the same slice and secondary split to any
text. `flash` defaults to true. Pass `flash = false` to keep the slice and the split and skip the
background-band flash (the launcher Home clock). The clock calls `hudGlitch.pulse()` from the MUSIC button.

```kotlin
HudGlitchHeader("// SETTINGS", "READY") {
    // kit buttons in here pulse the header glitch
}
HudGlitchText(clock, style, color, flash = false) // bands on, no background flash
```

```kotlin
HudTabRow(listOf(
    HudRowTab("Favorites", "Favorites") { },
    HudRowTab("All", "All", selected = true) { },
    HudRowTab("Archive", "Archive") { },
))
HudButtonRow(listOf(
    HudRowButton("Day") { },
    HudRowButton("Week", selected = true) { },
    HudRowButton("Month") { },
))
```

Tab slots use `tabLayoutHeight`: at least the 48dp touch target, taller only when
`tabVisualHeight` exceeds it. Classic + Regular stays 36dp chrome in a 48dp slot. Compact chrome
is 28dp. Terminal and Segmented at Regular grow to the 40dp button chrome. The chrome is a
minimum, so a long label can grow it; Classic + Regular keeps the exact 36dp height.

An app can set a different unstored default without changing the kit default (for example Classic
for an app that wants the old look). OniLauncher passes Segmented explicitly, which is also the kit default:

```kotlin
ChromekitTheme(defaultButtonStyle = ButtonStyle.Segmented) { /* launcher UI */ }
// or, outside composition:
ChromekitThemeState.get(context, allowDebug = BuildConfig.DEBUG, defaultButtonStyle = ButtonStyle.Segmented)
```

A stored id wins. A later `get` that passes anything but the kit default (Segmented) replaces the
unstored default, and an unknown stored id falls back to Classic or Regular, not to the app default.
`useButtonStyle` / `useButtonSize` persist the choice and, while following the launcher, copy the
launcher's look and break away, the same as `useGlass`.

### Launcher theme sync

- OniLauncher's checkbox "Apply this theme to all cybr apps" shares **theme + glass + Shadow +
  wallpaper + button style and size** through a read-only provider (`LauncherThemeContract`): authority
  `com.oni3xe.cybrlauncher.chromekit.theme`, `content://…/theme` returns one row with
  `theme_id` (String), `shared`, `glass`, `shadow` (Int 1/0), `wallpaper` (String or null,
  `content://com.oni3xe.cybrlauncher.chromekit.theme/wallpaper/<id>`, id 1-64 of `A-Za-z0-9_-`,
  served by the same provider's read-only `openFile`) and `background` (String, `BackgroundMode`:
  `none` = pure black, `theme` = the theme's `bg` tint, `default` = the theme's bundled wallpaper,
  `import` = the user's own wallpaper via `wallpaper`; missing or unknown = `default`; a `default`
  row that names a `wallpaper` (the launcher's bundled theme wallpaper) parses to `IMPORT` on the
  app side, so apps draw it like an imported photo) and
  `blur_style` (String, `plain` / `glass`; missing or unknown = `glass`) and
  `button_style` (String, `classic` / `terminal` / `segmented`; missing or unknown = `classic`) and
  `button_size` (String, `regular` / `compact`; missing or unknown = `regular`). The two button
  columns are last. No insert/update/delete, no write mode. Both ends share one definition,
  `views/ThemeSyncWire` (the launcher builds its rows with `ThemeSyncWire.row`).
  `ButtonStyle` and `ButtonSize` are in that same views tree, so the launcher does not need Compose
  to name them.
- Other apps read it on start and on change (ContentObserver). They trust it only if the
  provider's package is `com.oni3xe.cybrlauncher` **and** its single current signing certificate's
  SHA-256 equals `LAUNCHER_CERT_SHA256` (`theme/LauncherThemeSync.kt`). Rows are validated fail
  closed: `shared` must be exactly 1 and the theme id known, or nothing is used; `glass`/`shadow`
  are on only for exactly 1; a wallpaper that isn't exactly the launcher provider's
  `wallpaper/<id>` path is dropped; `background` must match a mode exactly or is `default`;
  `button_style` and `button_size` must match an id exactly or are `classic` and `regular` (the row
  is still used). `ChromekitThemeState.openSharedWallpaper()` re-checks the URI
  and trust before opening it. Otherwise, or with sync off, apps use their local choices. The
  picker shows "Following launcher" with a "Use local" break-away; changing a theme, glass, Shadow,
  button style or button size while following also breaks away, keeping the rest of the launcher's look.
- What the launcher publishes. Build the cursor from `ThemeSyncWire.row`, and pass the choice:

  ```kotlin
  ThemeSyncWire.row(
      themeId, glass, shadow, wallpaperId, background, blurStyle,
      buttonStyle = ButtonStyle.Segmented,   // or state.buttonStyle
      buttonSize = ButtonSize.Regular,        // or state.buttonSize
  )
  ```

  Leaving the two arguments off publishes `classic` and `regular`. An app that already wraps its
  UI in `ChromekitTheme` picks the new columns up with a pin bump and no other code. An app that
  calls `CybrTheme` directly stays on Segmented and Regular (the kit default) until it passes a style or switches to
  `ChromekitTheme`. No new permission, no new component, no new `<queries>` entry.
- `LAUNCHER_CERT_SHA256` is the OniLauncher release certificate
  (`bc51dd8ea779083cd3daff1d0d37fecbeb469c31b04167f982e86e591f96c2fc`, alias `onilauncher`). Release builds
  trust a launcher signed with that key and nothing else; a missing or malformed pin fails closed (no provider
  is even queried).
- Debug builds: pass `allowDebug = BuildConfig.DEBUG` once, before anything else reads the theme
  (`ChromekitTheme(state = rememberChromekitThemeState(allowDebug = BuildConfig.DEBUG)) { … }`, or
  `ChromekitThemeState.get(context, BuildConfig.DEBUG)` in a Service/IME), and enable
  `android { buildFeatures { buildConfig = true } }`. Then a launcher signed with the box debug key
  (`LAUNCHER_DEBUG_CERT_SHA256`, `cae5089a…8772`) is trusted too; release builds never trust it.
  The state is one per process and only upgrades to debug trust, never down.
- Blur style: with glass on, `BlurStyle.GLASS` (default) adds bloom, a saturation/tone boost, fine
  grain and a light band on panel edges; `PLAIN` is the blur alone. Wrap the background layer in
  `Modifier.chromekitGlassBackground(CybrTheme.tokens)`; `hudPanel()` draws the band. Views apps:
  add `chromekit/android/src/views/java` as a source dir and use `GlassBlur`.
- Release signing stays per app. The kit's manifest adds only a `<queries>` entry for the
  launcher's package (Android 11+ package visibility). No permissions, no INTERNET, no telemetry.

## The kit's own CI

`.github/workflows/ci.yml` runs the same reusable workflow on the kit itself (`kit-path: "."`). It
also checks the font bytes against `fonts/SHA256SUMS`. There is no Gradle build of the module on its
own; it is compiled by each consuming app's CI.
