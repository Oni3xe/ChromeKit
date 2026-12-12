package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oni3xe.chromekit.HudDeckAction
import com.oni3xe.chromekit.HudDeckBarState
import com.oni3xe.chromekit.HudPaneScaffold
import com.oni3xe.chromekit.HudStripItem
import com.oni3xe.chromekit.LocalHudPane
import com.oni3xe.chromekit.theme.CybrTheme

internal val DemoPanes = listOf(
    HudStripItem("Inbox", "01"),
    HudStripItem("Tasks", "02"),
    HudStripItem("Focus", "03"),
    HudStripItem("Log", "04"),
)

/** A bar rectangle for the demo action glyph (the kit draws no glyphs of its own). */
private fun DrawScope.bars(color: Color) {
    val w = size.width / 8
    drawRect(color, topLeft = Offset(size.width / 2 - w * 1.8f, size.height / 2 - w * 1.5f), size = Size(w, w * 3))
    drawRect(color, topLeft = Offset(size.width / 2 + w * 0.8f, size.height / 2 - w * 1.5f), size = Size(w, w * 3))
}

/**
 * HudPaneScaffold: four panes, a persistent deck bar that hands over to a footer hint on the third pane (FOCUS).
 * [swipeEnabled] and [start] exist for the tests.
 */
@Composable
fun CommandStripBoard(modifier: Modifier = Modifier, swipeEnabled: Boolean = true, start: Int = 0, onDeckOpen: (() -> Unit)? = null) {
    val t = CybrTheme.tokens
    var selected by remember { mutableIntStateOf(start) }
    val bar = HudDeckBarState(
        title = "Weekly review",
        subtitle = "In progress",
        eyebrow = "SESSION 03",
        progress = 0.4f,
        hint = "^ OPEN",
        leading = { Box(Modifier.fillMaxSize().padding(10.dp)) { Text("//", style = t.type.title, color = t.colors.cyan) } },
        actions = listOf(HudDeckAction("Pause", {}, filled = true, glyph = { bars(it) })),
        contentDescription = "Deck bar",
    )
    HudPaneScaffold(
        items = DemoPanes,
        selected = selected,
        onSelect = { selected = it },
        modifier = modifier,
        deckBar = bar,
        deckHiddenOnPage = 2,
        onDeckOpen = { onDeckOpen?.invoke() ?: run { selected = 2 } },
        swipeEnabled = swipeEnabled,
        footer = { Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) { Text("< TASKS    LOG >", style = t.type.data.copy(fontSize = 9.5.sp), color = t.colors.textMuted) } },
    ) { page ->
        Box(Modifier.fillMaxSize().testTag("pane-" + page), contentAlignment = Alignment.Center) {
            Text(DemoPanes[page].label.uppercase() + if (LocalHudPane.current) "" else " (no scaffold)", style = t.type.section, color = t.colors.cyan)
        }
    }
}
