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
git -C chromekit checkout v1.4.0        # always pin a release tag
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
| `HudBottomBar`, `HudBottomCommand` | Bottom navigation: two command cards, three at most. Tabs stay on top. | `HudBottom.kt` |
| `HudForm`, `HudFormRow` | Form grid: one fixed label column, so every field starts at the same x. | `HudForm.kt` |
| `hudPress` | The shared press feel: 140 ms latch, haptic tap, glow. | `Hud.kt` |
| `HudWindow`, `hudScreenFrame`, `hudPanel` | The chamfered screen frame and panels. | `Hud.kt` |
| `HudHeader`, `HudHeaderDivider` | Title + status row, and the 1dp line under it. | `Hud.kt`, `HudHeaderDivider.kt` |
| `HudGlitchHeader`, `HudGlitchText` | Header with scanlines and a short glitch burst (sliced bands, RGB split) when a kit button is pressed or the title is tapped. | `HudHeaderDivider.kt` |
| `HudGlitch`, `LocalHudGlitch` | The glitch's state. Kit buttons pulse it; plain `hudPress` rows don't. Your own buttons opt in with `hudPress(press, pulseGlitch = true)`. | `HudHeaderDivider.kt` |
| `LocalReduceMotion` | Reduced motion (or system animations off) keeps only the static scanlines. | `Hud.kt` |
| `tokens/`, `tools/gen_tokens.py` | The design values and the generator that writes each app's `Tokens.kt`. | repo root |

All Kotlin lives under `android/src/main/java/com/oni3xe/chromekit/`.

## Navigation and forms

Every Oni app uses the same navigation and the same form grid.

1. Navigation buttons sit at the **bottom** of the screen. Only tabs sit at the top. A button that belongs to the page content stays where that content puts it (`HudButton` is unchanged).
2. The bottom bar is **two commands, three at most**. Each command is the OniFit card: a chamfered panel, a colour bar on the start edge, `[ LABEL ]` in header type, and a smaller subtitle under it (`WORKOUT`).
3. In a form, **every field starts at the same x**. Labels sit in one fixed-width column, so `TITLE` and `LOCATION` don't push their fields apart. A second label and field on the same row (`START` date beside `TIME`) uses a second fixed column, so that pair lines up on every row.

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.oni3xe.chromekit.HudBottomAction
import com.oni3xe.chromekit.HudBottomBar
import com.oni3xe.chromekit.HudGlitchHeader
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.HudTabRow
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.CybrTheme

@Composable
fun WorkoutScreen(onCreate: () -> Unit, onStart: () -> Unit) {
    ChromekitTheme {
        val colors = CybrTheme.tokens.colors
        Column(Modifier.fillMaxSize()) {
            HudGlitchHeader(title = "// ONIFIT", status = "READY") {
                HudTabRow(listOf(
                    HudRowTab("Train", "Train", selected = true) {},
                    HudRowTab("Log", "Log") {},
                ))
            }
            Spacer(Modifier.weight(1f))                 // page content sits above the bar
            HudBottomBar(listOf(
                HudBottomAction("Create", colors.green, onCreate, subtitle = "Workout"),
                HudBottomAction("Start", colors.cyan, onStart, subtitle = "Workout"),
            ))
        }
    }
}
```

`HudBottomBar` throws if the list isn't 2 or 3. One command on its own is `HudBottomCommand`. A form's SAVE / CANCEL row is the same bar with `compact = true`. The form grid is `HudForm` / `HudFormRow` (see [docs/GUIDE.md](docs/GUIDE.md)). Pressing a command pulses the header glitch, same as `HudButton`.

This screen is compiled in the demo app ([`NavStandardExample.kt`](demo/app/src/main/java/com/oni3xe/chromekit/demo/NavStandardExample.kt)).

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
