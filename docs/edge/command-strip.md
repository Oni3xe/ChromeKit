# Command strip, deck bar and pane scaffold (opt-in)

Top-level navigation for an app with a few flat panes. Nothing here changes an existing kit component; use any piece alone.

![strip, pane and deck bar at 411dp](command-strip-411.png)

## Pieces

| Piece | What it is |
|---|---|
| `HudCommandStrip(items, selected, onSelect)` | Thin numbered strip of cut segments; the selected one is cyan, wider and underlined. 2 to 6 short items; labels never truncate. |
| `HudDeckBar(state, onOpen)` | Framed bar under the panes: leading slot, eyebrow / title / subtitle, actions, dashed progress. Tap or swipe up opens. |
| `HudPaneScaffold(items, selected, onSelect, ...)` | Strip + swipeable pager + one persistent deck bar, with a footer that takes the deck bar's place on one page. |
| `HudPaneNav<R, P>` | Pure route rules (select / back) for the app's own back stack. |
| `HudDeckTransition` | Pure maths of the deck-to-footer handover. |

## Usage

```kotlin
val items = listOf(HudStripItem("Inbox", "01"), HudStripItem("Tasks", "02"), HudStripItem("Focus", "03"))

HudPaneScaffold(
    items = items,
    selected = route.pane,            // the app owns the selection (so it survives rotation)
    onSelect = { onPane(it) },
    deckBar = HudDeckBarState(title = "Weekly review", progress = 0.4f, actions = listOf(...)),
    deckHiddenOnPage = 2,             // the deck bar slides out here; `footer` slides in
    onDeckOpen = { onPane(2) },
    swipeEnabled = true,              // false for panes with sideways gestures (maps)
    footer = { MyHint() },
) { page -> MyPane(page) }
```

## Guidelines

- **The deck bar is for top-level panes only**, not detail pages (a detail page has its own header and Back). The component still draws wherever you put it.
- **Settings is a sub-tab of a pane, not a strip segment.** The strip has no built-in items; the app supplies its own.
- Page content runs with `LocalHudPane = true`; a container that normally draws its own header or dock can drop it there.
- One deck bar and one footer live outside the pager. Their height, offset and alpha follow the pager position at layout time, so a swipe does not recompose and the bottom slot is never empty.
- Back: keep your own stack and use `HudPaneNav` (`select`: replace the stack from a pane, push from a detail page; `back`: pop, then home pane, then confirm exit).
- Reduce motion: a `selected` change jumps instead of animating.
- The chamfer controls (PR "chamfer buttons") are meant to replace `Segmented` eventually; both stay for now and both are opt-in.

## Tokens

`layout.strip` (heights, cut, gap, selected weight, underline, label and number sizes) and `layout.deckBar` (height, insets, cut, progress, action height, eyebrow and hint sizes), generated as `Tokens.Strip` and `Tokens.DeckBar`.

## Dependencies

`androidx.compose.foundation` (pager), declared explicitly in `android/build.gradle.kts`.
