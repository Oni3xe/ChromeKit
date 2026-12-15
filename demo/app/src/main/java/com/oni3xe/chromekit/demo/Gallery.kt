package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.HudBadge
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudChamferButton
import com.oni3xe.chromekit.HudChamferChip
import com.oni3xe.chromekit.HudChamferIconButton
import com.oni3xe.chromekit.HudCheckBox
import com.oni3xe.chromekit.HudButtonRow
import com.oni3xe.chromekit.HudRowButton
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.HudRule
import com.oni3xe.chromekit.HudTabRow
import com.oni3xe.chromekit.PressPhase
import com.oni3xe.chromekit.hudPressPreview
import com.oni3xe.chromekit.theme.ButtonSize
import com.oni3xe.chromekit.theme.ButtonStyle
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.LocalButtonSize
import com.oni3xe.chromekit.theme.LocalButtonStyle

private data class ShotState(val name: String, val phase: PressPhase, val selected: Boolean, val enabled: Boolean)

private val States = listOf(
    ShotState("LIVE", PressPhase.Normal, selected = false, enabled = true),
    ShotState("PRESSED", PressPhase.Pressed, selected = false, enabled = true),
    ShotState("SELECTED", PressPhase.Normal, selected = true, enabled = true),
    ShotState("DISABLED", PressPhase.Normal, selected = false, enabled = false),
)

/** One style, both sizes, every button state, and a tab bar at each size. */
@Composable
fun StyleBoard(style: ButtonStyle) {
    val t = CybrTheme.tokens
    Column(Modifier.fillMaxWidth().padding(horizontal = t.spacing.l), verticalArrangement = Arrangement.spacedBy(t.spacing.m)) {
        Text(style.name.uppercase(), style = t.type.section, color = t.colors.cyan)
        Text(styleNote(style), style = t.type.caption, color = t.colors.textMuted)
        HudRule()
        ButtonSize.entries.forEach { size ->
            CompositionLocalProvider(LocalButtonStyle provides style, LocalButtonSize provides size) {
                Text(size.name.uppercase(), style = t.type.caption, color = t.colors.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m), verticalAlignment = Alignment.Top) {
                    States.forEach { s ->
                        Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(t.spacing.s)) {
                            Text(s.name, style = t.type.caption, color = t.colors.textMuted)
                            HudButton(
                                "Run",
                                enabled = s.enabled,
                                selected = s.selected,
                                press = hudPressPreview(s.phase),
                            ) {}
                        }
                    }
                }
                Text("TABS", style = t.type.caption, color = t.colors.textMuted)
                HudTabRow(
                    listOf(
                        HudRowTab("Favorites", "Favorites") {},
                        HudRowTab("All", "All", selected = true) {},
                        HudRowTab("Archive", "Archive") {},
                    ),
                    presses = listOf(
                        hudPressPreview(PressPhase.Normal),
                        hudPressPreview(PressPhase.Normal),
                        hudPressPreview(PressPhase.Pressed),
                    ),
                )
                Text("ROW", style = t.type.caption, color = t.colors.textMuted)
                HudButtonRow(
                    listOf(
                        HudRowButton("Day") {},
                        HudRowButton("Week", selected = true) {},
                        HudRowButton("Month") {},
                    ),
                    presses = listOf(
                        hudPressPreview(PressPhase.Normal),
                        hudPressPreview(PressPhase.Normal),
                        hudPressPreview(PressPhase.Pressed),
                    ),
                )
            }
        }
    }
}

private fun styleNote(style: ButtonStyle) = when (style) {
    ButtonStyle.Classic -> "bracket label, square frame"
    ButtonStyle.Terminal -> "> mono label over an underline"
    ButtonStyle.Segmented -> "one shared strip; a lone button stays a single segment"
}

@Composable
fun Gallery(modifier: Modifier = Modifier) {
    val t = CybrTheme.tokens
    Column(
        modifier.fillMaxWidth().background(t.colors.bg).padding(vertical = t.spacing.l),
        verticalArrangement = Arrangement.spacedBy(t.spacing.xl),
    ) {
        Text("// BUTTONS", style = t.type.header, color = t.colors.red, modifier = Modifier.padding(horizontal = t.spacing.l))
        ButtonStyle.entries.forEach { StyleBoard(it) }
        ChamferBoard()
        IconBoard()
    }
}

/** A plain plus, so the icon button needs no app glyph. */
private fun DrawScope.plus(c: Color) {
    val s = size.minDimension * 0.18f
    val m = Offset(size.width / 2, size.height / 2)
    drawLine(c, Offset(m.x - s, m.y), Offset(m.x + s, m.y), 2.dp.toPx())
    drawLine(c, Offset(m.x, m.y - s), Offset(m.x, m.y + s), 2.dp.toPx())
}

/** The opt-in chamfer controls: every state, a fill-cell toolbar, chips, checkboxes and badges. */
@Composable
fun ChamferBoard() {
    val t = CybrTheme.tokens
    Column(Modifier.fillMaxWidth().padding(horizontal = t.spacing.l), verticalArrangement = Arrangement.spacedBy(t.spacing.m)) {
        Text("CHAMFER", style = t.type.section, color = t.colors.cyan)
        Text("opt-in controls on the kit cut outline; HudButton is untouched", style = t.type.caption, color = t.colors.textMuted)
        HudRule()
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m), verticalAlignment = Alignment.Top) {
            States.forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(t.spacing.s)) {
                    Text(s.name, style = t.type.caption, color = t.colors.textMuted)
                    HudChamferButton("Run", enabled = s.enabled, selected = s.selected, press = hudPressPreview(s.phase)) {}
                }
            }
        }
        Text("PRIMARY / ACCENT", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m)) {
            HudChamferButton("Run", filled = true) {}
            HudChamferButton("Open", accent = t.colors.cyan) {}
            HudChamferButton("Run", filled = true, enabled = false) {}
        }
        Text("TOOLBAR (fillCell)", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m)) {
            HudChamferButton("Run", Modifier.weight(1.4f), filled = true, fillCell = true) {}
            HudChamferButton("Skip", Modifier.weight(1f), fillCell = true) {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m)) {
            HudChamferButton("Add", Modifier.weight(1f), bracket = false, fillCell = true) {}
            HudChamferButton("Edit", Modifier.weight(1f), bracket = false, selected = true, fillCell = true) {}
            HudChamferButton("Export", Modifier.weight(1f), bracket = false, accent = t.colors.cyan, fillCell = true) {}
        }
        Text("ICON", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m)) {
            HudChamferIconButton("Add", DpSize(48.dp, 48.dp), caption = "ADD", onClick = {}) { plus(it) }
            HudChamferIconButton("Add", DpSize(48.dp, 48.dp), selected = true, caption = "ON", state = "On", press = hudPressPreview(PressPhase.Normal), onClick = {}) { plus(it) }
            HudChamferIconButton("Add", DpSize(64.dp, 48.dp), filled = true, onClick = {}) { plus(it) }
            HudChamferIconButton("Add", DpSize(48.dp, 48.dp), enabled = false, onClick = {}) { plus(it) }
        }
        Text("CHIPS", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m)) {
            HudChamferChip("All", selected = true) {}
            HudChamferChip("Recent", selected = false) {}
            HudChamferChip("Pinned", selected = false, enabled = false) {}
        }
        Text("CHECKBOX / BADGE", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.xl), verticalAlignment = Alignment.CenterVertically) {
            HudCheckBox("On", checked = true, onToggle = {})
            HudCheckBox("Off", checked = false, onToggle = {})
            HudCheckBox("Locked", checked = true, onToggle = {}, enabled = false)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m)) {
            HudBadge("NEW", t.colors.cyan)
            HudBadge("LIVE", t.colors.green)
            HudBadge("BETA", t.colors.gold)
        }
    }
}
