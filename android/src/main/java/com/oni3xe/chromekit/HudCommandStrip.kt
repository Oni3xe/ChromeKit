package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Command strip (opt-in): the top-level navigation of an app with a few flat panes, as a thin numbered strip
 * of cut segments. It knows nothing about the app: the app supplies the items and owns the selection.
 * Pair it with [HudPaneScaffold] (pager + persistent deck bar) or use it alone. It does not replace
 * HudNavTabs; an app may keep HudNavTabs inside a pane as sub-tabs (Settings stays a sub-tab, not a segment).
 */

/** True inside a [HudPaneScaffold] page: containers that draw their own header and dock should drop them (the strip and the deck bar replace them). */
val LocalHudPane = staticCompositionLocalOf { false }

/**
 * One segment of the strip: an optional index ("02") and a label. [contentDescription] is the accessibility name
 * (default: number and label, so "02 Lists").
 */
data class HudStripItem(
    val label: String,
    val number: String? = null,
    val contentDescription: String = listOfNotNull(number, label).joinToString(" "),
)

/**
 * A thin numbered HUD strip: one cut-corner segment per item, the selected one cyan, wider and underlined. Tap
 * selects ([onSelect] gets the index). Labels are never truncated: give it 2 to 6 short items. Sizes are
 * [Tokens.Strip]; segments press through [hudPress] like every kit button.
 */
@Composable
fun HudCommandStrip(items: List<HudStripItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val t = CybrTheme.tokens
    val cut = Tokens.Strip.CUT_DP.dp
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp).height(Tokens.Strip.HEIGHT_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Strip.GAP_DP.dp),
        ) {
            items.forEachIndexed { i, item ->
                val on = i == selected
                val press = rememberHudPress()
                val l = look(press, enabled = true, selected = on, normalFill = t.colors.scrim.copy(alpha = 0.7f))
                Box(
                    Modifier
                        .weight(if (on) Tokens.Strip.SELECTED_WEIGHT else 1f)
                        .height(Tokens.Strip.HEIGHT_DP.dp)
                        .semantics {
                            contentDescription = item.contentDescription
                            this.selected = on
                        }
                        .hudPress(press, true, Role.Tab, pulseGlitch = true) { onSelect(i) },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(Tokens.Strip.SEGMENT_HEIGHT_DP.dp).hudEdgeFrame(
                            cut,
                            if (on || press.phase != PressPhase.Normal) l.frame else l.frame.copy(alpha = 0.7f),
                            l.fill,
                            if (on) t.colors.cyan.copy(alpha = 0.5f) else if (l.glow) t.colors.red else null,
                            if (press.focused) t.colors.cyanBright else null,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Strip.GAP_DP.dp)) {
                            if (item.number != null) Text(item.number, style = t.type.data.copy(fontSize = Tokens.Strip.NUMBER_SP.sp), color = t.colors.disabled, maxLines = 1, softWrap = false)
                            Text(
                                item.label.uppercase(),
                                style = t.type.label.copy(fontSize = Tokens.Strip.LABEL_SP.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
                                color = if (on) t.colors.cyanBright else l.label,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    if (on) {
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = Tokens.Space.S8.dp).height(Tokens.Strip.UNDERLINE_DP.dp).drawBehind {
                                val g = Tokens.Shape.BORDER_DP.dp.toPx()
                                drawRect(t.colors.cyan.copy(alpha = 0.35f), Offset(0f, -g), Size(size.width, size.height + 2 * g))
                                drawRect(t.colors.cyan)
                            },
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp).height(Tokens.Shape.BORDER_DP.dp).drawBehind { drawRect(t.colors.redDeep) })
    }
}

/**
 * The strip's and the deck bar's frame: fill, 1dp [frame], an optional [glow] behind and a focus ring
 * over, on the kit's cut outline ([cut] on the top-start and bottom-end corners, mirrored in RTL).
 */
internal fun Modifier.hudEdgeFrame(cut: Dp, frame: Color, fill: Color, glow: Color? = null, focusRing: Color? = null): Modifier = drawWithContent {
    val ltr = layoutDirection == LayoutDirection.Ltr
    val c = cut.toPx()
    val b = Tokens.Shape.BORDER_DP.dp.toPx()
    fun outline(inflate: Float) = polygonPath(opposingChamferOutline(size.width, size.height, c, inflate, ltr))
    if (glow != null) {
        Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
            drawPath(outline(o.dp.toPx()), glow.copy(alpha = Tokens.Glow.ALPHA[i]), style = Stroke(b * 2))
        }
    }
    if (fill.alpha > 0f) drawPath(outline(0f), fill)
    drawPath(outline(-b / 2), frame, style = Stroke(b))
    drawContent()
    if (focusRing != null) {
        val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
        drawPath(outline(-r / 2), focusRing, style = Stroke(r))
    }
}
