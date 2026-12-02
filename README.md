# ChromeKit

ChromeKit is the shared design kit behind the **Oni** suite of Android apps (OniLauncher, OniMaps,
OniClock, OniSMS, OniNotes and friends). It gives every app the same dark, cyberpunk HUD look,
inspired by [Cybrcore](https://github.com/cybrcore), the Hyprland dotfiles, so the apps feel like one
system instead of a pile of separate projects.

![Segmented button style](docs/buttons/segmented.png)

It is a small Jetpack Compose library plus a few build tools:

- **Design tokens**: one JSON file of colours, type, spacing and shapes, turned into Kotlin.
- **Themes**: 11 dark colour themes, optional glass blur, and sync with OniLauncher.
- **Components**: HUD buttons, tabs, headers, panels, text fields, progress bars.
- **Fonts**: Rajdhani and JetBrains Mono.
- **A checker**: CI fails if an app drifts from the UI standard (rounded Material widgets, raw colours, ...).

> ChromeKit is a spare-time project I use to learn programming and GitHub project management. A lot
> of the code and housekeeping is done together with AI coding agents, and I review and merge it.
> Issues and ideas are welcome.

## What's a "UI kit"?

Every Oni app needs the same buttons, colours and fonts. Instead of copying them into each app (and
watching the copies drift apart), they live here once. Each app pulls ChromeKit in, pinned to a
release tag, and calls `HudButton(...)` instead of drawing its own. Change something here, cut a new
tag, bump the pin in an app, and that app picks up the change.

## Add it to an app

ChromeKit is not published to Maven or JitPack. Apps include it as a **git submodule** and build it
as a Gradle module:

```sh
git submodule add https://github.com/Oni3xe/ChromeKit.git chromekit
git -C chromekit checkout v1.5.2        # always pin a release tag
```

`settings.gradle.kts`:

```kotlin
include(":chromekit")
project(":chromekit").projectDir = file("chromekit/android")
```

`app/build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":chromekit"))
}
```

Requirements: compileSdk 37, minSdk 26+, Java 21, the Compose compiler plugin. The full setup
(token generator, `chromekit.json`, the standard checker, CI, Views apps) is in
[docs/GUIDE.md](docs/GUIDE.md).

## A first screen

```kotlin
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudGlitchHeader
import com.oni3xe.chromekit.theme.ChromekitTheme

@Composable
fun NotesScreen(onSave: () -> Unit) {
    ChromekitTheme {                               // theme the user picked (or the launcher's)
        HudGlitchHeader(title = "// NOTES", status = "READY") {
            HudButton("Save", onClick = onSave)    // pressing it fires the header glitch
        }
    }
}
```

This exact code is compiled in the demo app ([`ReadmeExample.kt`](demo/app/src/main/java/com/oni3xe/chromekit/demo/ReadmeExample.kt)),
so it stays in sync with the API.

## A quick tour

| Piece | What it does | Where |
|---|---|---|
| `ChromekitTheme { }` | Applies the user's theme, glass and button style, and follows OniLauncher when the user shares its theme. | `theme/ChromekitThemeState.kt` |
| `CybrTheme { }`, `CybrTheme.tokens` | The plain theme (no saved settings). `CybrTheme.tokens.colors.red`, `.type`, `.spacing` are the design values. | `theme/CybrTheme.kt` |
| `HudButton`, `HudTab`, `HudButtonRow`, `HudTabRow` | Buttons and tabs in three styles (Classic `[ RUN ]`, Terminal `> RUN`, Segmented) and two sizes, picked by the theme. | `Hud.kt`, `HudButtons.kt` |
| `HudNavTabs` | Top tabs, fixed look; Settings is always the far-right tab (full `SETTINGS` label when it fits, a square 3-bar icon when it does not). Exposes Role.Tab and selected state. | `HudNavTabs.kt` |
| `HudMainDock`, `HudEditDock`, `HudDock` | The bottom dock, at most 3 buttons in fixed slots (far right is Back or More). `HudMainDock(..., moreItems = ...)` opens the `HudMoreMenu` list above More (raised `surface1` fill, 2dp accent border). | `HudDock.kt`, `HudMoreMenu.kt` |
| `HudList`, `HudListRow`, `HudSeparator`, `Modifier.hudScrollbar` | Scrolling lists with full-width thin separators, no boxes. Optional `state` and `scrollbar`; `Modifier.hudScrollbar(state)` is the same thumb for any lazy list. Rows take `leading` and `dimmed`. | `HudList.kt` |
| `HudDatePicker`, `HudTimePicker`, `HudDatePickerButton`, `HudTimePickerButton` | Kit-styled date and time dialogs opened by in-window buttons. | `HudPickers.kt` |
| `HudWindowButton`, `HudWindowButtonRow` | In-window buttons in the launcher's style (Segmented by default). `fillCell = true` fills a weighted or fixed-size cell (keypads). | `HudWindowButton.kt` |
| `HudBottomBar`, `HudBottomCommand` | The 1.4.0 bottom bar. `HudBottomBar` and `HudBottomActions` are deprecated, replaced by `HudDock`; `HudBottomCommand` is the card the dock reuses. | `HudBottom.kt` |
| `HudForm`, `HudFormRow` | Form grid: one fixed label column, so every field starts at the same x. | `HudForm.kt` |
| `hudPress` | The shared press feel: 140 ms latch, haptic tap, glow. | `Hud.kt` |
| `HudWindow`, `hudScreenFrame`, `hudPanel` | The chamfered screen frame and panels. | `Hud.kt` |
| `HudHeader`, `HudHeaderDivider` | Title + status row, and the 1dp line under it. | `Hud.kt`, `HudHeaderDivider.kt` |
| `HudGlitchHeader`, `HudGlitchText` | Header with scanlines and a short glitch burst (sliced bands, RGB split) when a kit button is pressed or the title is tapped. | `HudHeaderDivider.kt` |
| `HudGlitch`, `LocalHudGlitch` | The glitch's state. Kit buttons pulse it; plain `hudPress` rows don't. Your own buttons opt in with `hudPress(press, pulseGlitch = true)`. | `HudHeaderDivider.kt` |
| `LocalReduceMotion` | Reduced motion (or system animations off) keeps only the static scanlines. | `Hud.kt` |
| `tokens/`, `tools/gen_tokens.py` | The design values and the generator that writes each app's `Tokens.kt`. | repo root |

All Kotlin lives under `android/src/main/java/com/oni3xe/chromekit/`.

## Layout standard v2

Every Oni app (OniLauncher is exempt) has exactly three kinds of button. The full rules, sizes and decisions are in [docs/LAYOUT-V2.md](docs/LAYOUT-V2.md); previews are in [`docs/layout-v2/`](docs/layout-v2/).

| Kind | Where | Look | Component |
|---|---|---|---|
| Tab | top | fixed Classic chamfered tab; **Settings** is always the far-right tab: a full `SETTINGS` tab with four tabs or fewer, a small square 3-bar icon with more | `HudNavTabs` |
| Action button | bottom | one fixed card (OniFit's), at most 3 per screen; only the size changes, and it scales vertically so it is never a box. Fixed slots, apps cannot reorder: far right is always Back (edit/detail) or More (main); 2 buttons = primary left; 3 = secondary left, primary center. Back asks first if something was edited and replaces Cancel | `HudMainDock`, `HudEditDock`, `HudDock`, `HudBackGuard` |
| In-window button | inside windows: dialogs, editing menus, the SMS message bar, calculator keys | the launcher's button style, **Segmented** when the launcher is absent | `HudWindowButton`, `HudWindowButtonRow` |

Theme lives inside the Settings page (`ChromekitSettingsContent`). Apps without tabs put a Settings button at the lower left of the dock (`HudMainDock(..., secondary = hudSettingsAction { ... })`). Listed items are never boxes: `HudList` / `HudListRow` draw rows with a full-width thin separator under each. In a form, every field starts at the same x (`HudForm` / `HudFormRow`, see [docs/GUIDE.md](docs/GUIDE.md)).

```kotlin
@Composable
fun LayoutV2Screen(events: List<String>, onCreate: () -> Unit, onMore: () -> Unit) {
    ChromekitTheme {
        val t = CybrTheme.tokens
        var tab by remember { mutableStateOf("Today") }
        var settings by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxSize()) {
            HudHeader(title = { Text("// ONITIME", style = t.type.header, color = t.colors.red) }, status = {})
            HudNavTabs(
                tabs = listOf("Today", "Week").map { n -> HudRowTab(n, n, selected = !settings && tab == n) { tab = n; settings = false } },
                settingsSelected = settings,
                onSettings = { settings = true },
                modifier = Modifier.padding(horizontal = t.spacing.gutter),
            )
            if (settings) ChromekitSettingsContent(modifier = Modifier.weight(1f))
            else HudList(events, Modifier.weight(1f)) { HudListRow(it, subtitle = "09:00") }
            HudMainDock(HudDockAction("Create", t.colors.green, onCreate), onMore = onMore)   // [ CREATE ] [ MORE ]
        }
    }
}
```

The dock takes slots, not a list: `HudMainDock` is `[ CREATE ] [ MORE ]` (or with a `secondary`, `[ SEARCH ] [ CREATE ] [ MORE ]`) and `HudEditDock` is `[ DELETE ] [ SAVE ] [ BACK ]` / `[ SAVE ] [ BACK ]`; at most 3 buttons, far right always Back or More, order not changeable. Back asks first when the page has unsaved edits (`rememberHudBackGuard(dirty, onBack)`) and replaces Cancel. This screen is compiled in the demo app ([`LayoutV2Example.kt`](demo/app/src/main/java/com/oni3xe/chromekit/demo/LayoutV2Example.kt)).

### Moving from the 1.4.0 navigation standard

`HudBottomBar` / `HudBottomActions` (2 or 3 tall cards with a subtitle) are deprecated but unchanged; replace them with `HudDock`. `ChromekitCustomizationScreen` is deprecated; show `ChromekitSettingsContent` behind the Settings tab instead. `HudTabRow` / `HudTab` still follow the launcher style (OniLauncher keeps them); other apps move to `HudNavTabs`.

## Run the tests

The library is built through the small demo app in `demo/`:

```sh
cd demo
./gradlew :chromekit:testDebugUnitTest :app:testDebugUnitTest
python3 ../tools/gen_tokens.py --config ../chromekit.json --root .. --check
python3 ../tools/check_standard.py --config ../chromekit.json --root ..
```

You need JDK 21 and the Android SDK (`sdk.dir` in `demo/local.properties`). CI runs the token and
standard checks on every pull request.

## Contributing

Work on a branch and open a pull request. ChromeKit is pinned by every Oni app, so a change must not
alter how an existing app looks or behaves unless that's the point of the change. The full rules
are in [AGENTS.md](AGENTS.md); release notes are in [CHANGELOG.md](CHANGELOG.md).

## License

Code: [MIT](LICENSE). Fonts: SIL Open Font License 1.1 (see [fonts/README.md](fonts/README.md)).
