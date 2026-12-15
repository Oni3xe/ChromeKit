package com.oni3xe.chromekit

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Deck bar (opt-in): a framed bar docked under the panes with a leading slot, up to a few text lines, a few
 * actions and a dashed progress line. Generic: it has no idea what it shows (a track, a download, a call).
 * Guideline: use it on TOP-LEVEL panes only, not on detail pages (it stays out of the way of a page's own
 * header and Back). The component still draws wherever the app puts it.
 */

/** One icon action on the deck bar. [glyph] draws into the action's box in the colour it is given. */
class HudDeckAction(
    val contentDescription: String,
    val onClick: () -> Unit,
    val filled: Boolean = false,
    val width: Dp = 44.dp,
    val glyph: DrawScope.(Color) -> Unit,
)

/**
 * What the deck bar shows. [leading] is any composable (a cover, an avatar, an icon); it gets a square slot as
 * tall as the bar, flush left. [progress] 0..1 draws the dashed line under the text; [hint] is a tiny label at the
 * top end ("^ OPEN"). [contentDescription] names the bar for accessibility.
 */
class HudDeckBarState(
    val title: String,
    val subtitle: String? = null,
    val eyebrow: String? = null,
    val progress: Float? = null,
    val hint: String? = null,
    val leading: (@Composable () -> Unit)? = null,
    val actions: List<HudDeckAction> = emptyList(),
    val contentDescription: String = "Deck bar",
)

/**
 * The deck bar. [HudDeckBarState.leading] sits flush left (clipped to the cut), then eyebrow / title / subtitle,
 * then the actions, with the dashed progress inset from both ends. Tap calls [onOpen]; a swipe up calls
 * [onSwipeUp] (default [onOpen]). Sizes are [Tokens.DeckBar]; the bar is [Tokens.DeckBar.HEIGHT_DP] tall inside
 * its inset; labels are never wrapped, only the title and subtitle ellipsize.
 */
@Composable
fun HudDeckBar(state: HudDeckBarState, onOpen: () -> Unit, modifier: Modifier = Modifier, onSwipeUp: (() -> Unit)? = null) {
    val t = CybrTheme.tokens
    val press = rememberHudPress()
    val density = LocalDensity.current
    var dragged by remember { mutableFloatStateOf(0f) }
    val swipe = rememberDraggableState { dy -> dragged += dy }
    val up by rememberUpdatedState(onSwipeUp ?: onOpen)
    val cut = Tokens.DeckBar.CUT_DP.dp
    val inner = Tokens.DeckBar.HEIGHT_DP.dp - Tokens.Shape.BORDER_DP.dp * 2
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Tokens.DeckBar.INSET_H_DP.dp, vertical = Tokens.DeckBar.INSET_V_DP.dp)
            .height(Tokens.DeckBar.HEIGHT_DP.dp)
            .hudEdgeFrame(cut, t.colors.redDim, t.colors.scrim.copy(alpha = 0.85f), focusRing = if (press.focused) t.colors.cyanBright else null)
            .padding(Tokens.Shape.BORDER_DP.dp)
            .clip(OpposingChamferShape(cut - Tokens.Shape.BORDER_DP.dp))
            .draggable(
                swipe,
                Orientation.Vertical,
                onDragStarted = { dragged = 0f },
                onDragStopped = { v -> if (dragged < -with(density) { Tokens.Space.S24.dp.toPx() } || v < -800f) up() },
            )
            .hudPress(press, true, Role.Button, pulseGlitch = true) { onOpen() }
            .semantics { contentDescription = state.contentDescription },
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(inner)) { state.leading?.invoke() }
            Column(
                Modifier.weight(1f).padding(start = t.spacing.l, end = t.spacing.s, top = Tokens.Space.S8.dp, bottom = Tokens.Space.S12.dp + 2.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (state.eyebrow != null) Text(state.eyebrow, style = t.type.data.copy(fontSize = Tokens.DeckBar.EYEBROW_SP.sp), color = t.colors.cyanDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.title, style = t.type.title.copy(fontSize = Tokens.Type.HEADER_SP.sp), color = t.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (state.subtitle != null) Text(state.subtitle.uppercase(), style = t.type.caption.copy(fontSize = Tokens.Strip.LABEL_SP.sp, letterSpacing = 1.2.sp), color = t.colors.cyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.padding(end = t.spacing.m), horizontalArrangement = Arrangement.spacedBy(t.spacing.s), verticalAlignment = Alignment.CenterVertically) {
                state.actions.forEach { DeckActionButton(it, Modifier.padding(top = Tokens.Space.S8.dp)) }
            }
        }
        // The hint sits over the actions' column, above the buttons, so it never shares a line with the text.
        if (state.hint != null) {
            Text(
                state.hint, style = t.type.data.copy(fontSize = Tokens.DeckBar.HINT_SP.sp), color = t.colors.cyanDim, maxLines = 1, softWrap = false,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = Tokens.Space.S4.dp, end = t.spacing.m),
            )
        }
        state.progress?.let { frac ->
            val f = frac.coerceIn(0f, 1f)
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = inner + Tokens.DeckBar.PROGRESS_INSET_DP.dp, end = Tokens.DeckBar.PROGRESS_INSET_DP.dp, bottom = 5.dp)
                    .height(Tokens.DeckBar.PROGRESS_HEIGHT_DP.dp)
                    .drawBehind {
                        val dash = 6.dp.toPx()
                        val gap = 2.dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            drawRect(if (x < size.width * f) t.colors.red else t.colors.redDeep, Offset(x, 0f), Size(minOf(dash, size.width - x), size.height))
                            x += dash + gap
                        }
                    },
            )
        }
    }
}

@Composable
private fun DeckActionButton(act: HudDeckAction, modifier: Modifier) {
    val t = CybrTheme.tokens
    val press = rememberHudPress()
    val l = look(press, enabled = true, selected = false, normalFill = t.colors.scrim.copy(alpha = 0.55f))
    val primary = act.filled && press.phase == PressPhase.Normal
    val fill = if (primary) t.colors.red else l.fill
    val label = if (primary) t.colors.bg else l.label
    val frame = if (primary) t.colors.red else l.frame
    Box(
        modifier
            .defaultMinSize(act.width, Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp)
            .semantics { contentDescription = act.contentDescription }
            .hudPress(press, true, Role.Button, pulseGlitch = true, onClick = act.onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(act.width, Tokens.DeckBar.ACTION_HEIGHT_DP.dp)
                .hudEdgeFrame(Tokens.Strip.CUT_DP.dp, frame, fill, if (primary) t.colors.red.copy(alpha = 0.8f) else if (l.glow) t.colors.red else null, if (press.focused) t.colors.cyanBright else null)
                .drawBehind { act.glyph(this, label) },
        )
    }
}
