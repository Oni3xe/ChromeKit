package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.oni3xe.chromekit.HudRule
import com.oni3xe.chromekit.HudSlider
import com.oni3xe.chromekit.PressPhase
import com.oni3xe.chromekit.hudPressPreview
import com.oni3xe.chromekit.theme.CybrTheme

/** HudSlider: free range, stepped, dragging look, disabled. */
@Composable
fun SliderBoard() {
    val t = CybrTheme.tokens
    var free by remember { mutableFloatStateOf(0.35f) }
    var stepped by remember { mutableFloatStateOf(6f) }
    Column(Modifier.fillMaxWidth().padding(horizontal = t.spacing.l), verticalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        Text("SLIDER", style = t.type.section, color = t.colors.cyan)
        Text("opt-in; square thumb on a thin rail", style = t.type.caption, color = t.colors.textMuted)
        HudRule()
        Text("LIVE", style = t.type.caption, color = t.colors.textMuted)
        HudSlider(free, { free = it }, contentDescription = "Level")
        Text("STEPS = 4 (0..10)", style = t.type.caption, color = t.colors.textMuted)
        HudSlider(stepped, { stepped = it }, valueRange = 0f..10f, steps = 4, contentDescription = "Stepped")
        Text("DRAGGING", style = t.type.caption, color = t.colors.textMuted)
        HudSlider(0.6f, {}, press = hudPressPreview(PressPhase.Pressed), contentDescription = "Dragging")
        Text("DISABLED", style = t.type.caption, color = t.colors.textMuted)
        HudSlider(0.6f, {}, enabled = false, contentDescription = "Disabled")
    }
}
