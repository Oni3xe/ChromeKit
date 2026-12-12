# HudSlider (edge, opt-in)

A generic linear slider: a square cyan thumb on a thin rail (red.deep, red where filled), square everywhere,
glow drawn as strokes. It is not a waveform or a seek bar; an app that wants one draws it itself.

```kotlin
var level by remember { mutableFloatStateOf(0.3f) }
HudSlider(level, { level = it }, contentDescription = "Level")
HudSlider(db, { db = it }, valueRange = -15f..15f, steps = 29, onValueChangeFinished = { save(db) })
```

- `valueRange` and `steps` (stops strictly between the ends, Material's convention): the value snaps to the nearest stop.
- Tap jumps to the position, drag slides after the touch slop (a slider in a vertical scroller still scrolls). `onValueChange`
  fires on each change, `onValueChangeFinished` once when the gesture ends.
- `enabled = false`: dashed rail and thumb in the disabled colour, no touch, disabled semantics.
- RTL: the minimum is on the right.
- Accessibility: progress range info, a set-progress action (snaps to a stop), arrow keys (one stop, or 5% of the range) and
  page keys when focused, a focus ring on the thumb.
- `press` can pin the dragging look for previews (`hudPressPreview(PressPhase.Pressed)`); a gesture sets it to Pressed.
- Maths is pure and tested: `HudSliderMath`.

Sizes: `Tokens.Slider.TRACK_DP` (4), `THUMB_DP` (12), `TOUCH_HEIGHT_DP` (48). They are tokens because every app that
draws a slider must agree on the rail and thumb; the touch band equals the button touch height.

Preview: `hud-slider-411.png`.
