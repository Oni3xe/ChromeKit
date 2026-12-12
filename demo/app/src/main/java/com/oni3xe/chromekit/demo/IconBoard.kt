package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.HudChamferIconButton
import com.oni3xe.chromekit.HudIcon
import com.oni3xe.chromekit.HudIcons
import com.oni3xe.chromekit.HudRule
import com.oni3xe.chromekit.theme.CybrTheme

/** HudIcons: the whole set on its grid, three sizes, the tints, and icons inside chamfer icon buttons. */
@Composable
fun IconBoard() {
    val t = CybrTheme.tokens
    Column(Modifier.fillMaxWidth().padding(horizontal = t.spacing.l), verticalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        Text("ICONS", style = t.type.section, color = t.colors.cyan)
        Text("opt-in; 24 grid, 2 stroke, square caps, straight lines", style = t.type.caption, color = t.colors.textMuted)
        HudRule()
        HudIcons.all.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
                row.forEach { icon ->
                    Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        HudIcon(icon, contentDescription = null)
                        Text(icon.name.removePrefix("HudIcons.").uppercase(), style = t.type.caption, color = t.colors.textMuted, maxLines = 1)
                    }
                }
            }
        }
        Text("SIZES 16 / 24 / 32 + TINTS", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.m), verticalAlignment = Alignment.CenterVertically) {
            HudIcon(HudIcons.Search, null, size = 16.dp)
            HudIcon(HudIcons.Search, null)
            HudIcon(HudIcons.Search, null, size = 32.dp)
            HudIcon(HudIcons.Warning, null, tint = t.colors.red)
            HudIcon(HudIcons.Check, null, tint = t.colors.green)
            HudIcon(HudIcons.Delete, null, tint = t.colors.disabled)
        }
        Text("IN CHAMFER ICON BUTTONS", style = t.type.caption, color = t.colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
            val s = DpSize(48.dp, 48.dp)
            HudChamferIconButton("Attach", s, onClick = {}, glyph = HudIcons.glyph(HudIcons.Attach, inset = 12.dp))
            HudChamferIconButton("Send", s, filled = true, onClick = {}, glyph = HudIcons.glyph(HudIcons.Send, inset = 12.dp))
            HudChamferIconButton("Send disabled", s, enabled = false, onClick = {}, glyph = HudIcons.glyph(HudIcons.Send, inset = 12.dp))
            HudChamferIconButton("Menu", s, selected = true, onClick = {}, glyph = HudIcons.glyph(HudIcons.Menu, inset = 12.dp))
        }
    }
}
