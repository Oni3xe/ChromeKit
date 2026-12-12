# HudIcons (edge, opt-in)

A small line-icon set for HUD apps: 29 icons on one 24-unit grid, one 2-unit stroke, square caps, miter joins and
straight lines only, so they read as the same family as the chamfer controls. Original drawings, MIT, no brand marks.

```kotlin
HudIcon(HudIcons.Search, contentDescription = null)                       // 24 dp, cyan
HudIcon(HudIcons.Warning, "Warning", tint = CybrTheme.tokens.colors.red, size = 16.dp)
HudChamferIconButton("Send", DpSize(48.dp, 48.dp), filled = true, onClick = send,
    glyph = HudIcons.glyph(HudIcons.Send, inset = 12.dp))
Image(rememberVectorPainter(HudIcons.Attach), null, colorFilter = ColorFilter.tint(c))   // plain ImageVector
```

- Set: Send, Attach, Search, Clear, Close, Back, Menu, More, Settings, Pin, Unpin, Archive, Unarchive, Delete, Copy,
  Call, Contact, Image, Notification, Check, Warning, Edit, MarkRead, Chat, Plus, ChevronEnd, Save, Retry, Exit.
  `HudIcons.all` lists them in gallery order.
- Each icon is point arrays; the same data builds the `ImageVector` and draws into a `DrawScope` (`drawHudIcon`,
  `HudIcons.glyph`), so deck actions and chamfer icon buttons need no hand-drawn glyphs.
- `HudIcon` is decorative when `contentDescription` is null; inside a button describe the button instead.
- Rules (tested in `HudIconsTest`): 24x24 viewport, stroke 2, square caps, miter joins, points inside the 2..22 safe area.
  The file is in the "hud" list, so check_standard keeps it free of curves and literal-coordinate paths.
- Nothing existing changes; apps opt in per call site.

Preview: `hud-icons-411.png`.
