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
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudRule
import com.oni3xe.chromekit.HudSegmentedButtons
import com.oni3xe.chromekit.HudTab
import com.oni3xe.chromekit.PressPhase
import com.oni3xe.chromekit.Tokens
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
                Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Layout.TAB_GAP_DP.dp), verticalAlignment = Alignment.CenterVertically) {
                    HudTab("Favorites", "Favorites", selected = false) {}
                    HudTab("All", "All", selected = true) {}
                    HudTab("Archive", "Archive", selected = false, press = hudPressPreview(PressPhase.Pressed)) {}
                }
                if (style == ButtonStyle.Segmented) {
                    HudSegmentedButtons(listOf("Favorites", "All", "Archive"), selectedIndex = 1, onSelect = {})
                }
            }
        }
    }
}

private fun styleNote(style: ButtonStyle) = when (style) {
    ButtonStyle.Classic -> "bracket label, square frame"
    ButtonStyle.Terminal -> "> mono label over an underline"
    ButtonStyle.Segmented -> "one chamfered strip, and a single segment"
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
    }
}
