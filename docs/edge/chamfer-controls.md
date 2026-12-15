# Chamfer controls (edge, opt-in)

Free-standing controls on the kit's own cut outline (45° cuts on the top-start and bottom-end corners,
mirrored in RTL) with the shared press latch (140ms, phosphor step-off, KEYBOARD_TAP haptic, no VIBRATE
permission). They are an opt-in family: they do not read `LocalButtonStyle` / `LocalButtonSize`, and
`HudButton`, `HudWindowButton` and the Segmented style are unchanged.

> The chamfer controls are meant to replace the Segmented style eventually. For now both stay, both opt-in.

| Component | Use |
|---|---|
| `HudChamferButton` | Text command. `filled` primary, `bracket` secondary `[ LABEL ]`, `accent`, `selected`, `fillCell` (fill a weighted cell so a toolbar row lines up edge to edge). |
| `HudChamferIconButton` | Icon command; `glyph` draws into the box in the state colour; optional caption and spoken state. Touch target never below 48dp. |
| `HudChamferChip` | Short filter chip, cyan when `selected`; `fillCell` for fitted rows (chips never scroll sideways). |
| `HudCheckBox` | Square checkbox with a label; the row toggles; `toggleableState` semantics. |
| `HudBadge` | Framed status tag. |
| `Modifier.hudChamferFrame` | The fill + 1dp frame + glow + focus ring on the cut outline, for custom chrome; `hudChamferLook` gives the state colours. |

Sizes: the cut is `Tokens.ChamferControl.CUT_DP` (7dp; chips `CHIP_CUT_DP` 6dp, height `CHIP_HEIGHT_DP` 32dp, checkbox
`CHECK_SIDE_DP` 20dp). Button height, touch height and padding are the existing button tokens. Why tokens: these
values were constants in the first app that used the family; two apps would otherwise drift.

```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    HudChamferButton("Play", Modifier.weight(1.4f), filled = true, fillCell = true) { play() }
    HudChamferButton("Shuffle", Modifier.weight(1f), fillCell = true) { shuffle() }
}
```

Preview: `chamfer-controls-411.png` (every state, toolbar, icon, chips, checkbox, badges).
