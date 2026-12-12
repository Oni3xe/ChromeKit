package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oni3xe.chromekit.theme.CybrColors
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Chamfer controls: an opt-in family of free-standing controls (text button, icon button, chip,
 * checkbox, badge) drawn on the kit's own cut outline ([opposingChamferOutline]: 45° cuts on the
 * top-start and bottom-end corners, mirrored in RTL) with the shared press latch ([hudPress]: 140ms,
 * phosphor step-off, KEYBOARD_TAP haptic, no VIBRATE permission). Every size and colour is a kit token.
 *
 * They do not read [LocalButtonStyle] / [LocalButtonSize] and change nothing about [HudButton],
 * [HudWindowButton] or the Segmented style: an app picks them per control. The default cut is
 * [Tokens.ChamferControl.CUT_DP] (7dp); the visual height is the 40dp button token inside the 48dp touch target.
 */

private val Hair = Tokens.Shape.BORDER_DP.dp
private val Touch = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp

/** Colours of a chamfer control in one state. [glow] non-null draws the pressed / primary glow. */
@Immutable
data class HudChamferLook(val content: Color, val fill: Color, val frame: Color, val glow: Color?, val dashed: Boolean = false)

/**
 * The look for the current state. Precedence: disabled (dashed) > pressed > decay > filled > selected > normal.
 * [filled] is the primary command (red fill, dark label). [accent] swaps the red of the normal and
 * filled looks for another token colour (a cyan secondary command).
 */
@Composable
fun hudChamferLook(press: HudPress, enabled: Boolean, selected: Boolean, filled: Boolean, accent: Color? = null): HudChamferLook =
    hudChamferLookFor(CybrTheme.tokens.colors, press.phase, enabled, selected, filled, accent)

/** [hudChamferLook] without composition, for tests and custom chrome. */
fun hudChamferLookFor(c: CybrColors, phase: PressPhase, enabled: Boolean, selected: Boolean, filled: Boolean, accent: Color? = null): HudChamferLook {
    val a = accent ?: c.red
    return when {
        !enabled -> HudChamferLook(c.disabled, Color.Transparent, c.disabled, null, dashed = true)
        phase == PressPhase.Pressed -> HudChamferLook(c.bg, c.red, c.redBright, c.red)
        phase == PressPhase.Decay -> HudChamferLook(c.red, c.redDeep, c.redDim, null)
        filled -> HudChamferLook(c.bg, a, a, a.copy(alpha = 0.8f))
        selected -> HudChamferLook(c.cyan, c.cyanDeep, c.cyan, null)
        else -> HudChamferLook(a, c.scrim.copy(alpha = 0.55f), if (accent != null) accent.copy(alpha = 0.75f) else c.redDim, null)
    }
}

/**
 * Fill, 1dp frame (dashed when [dashed]), an optional glow behind and an optional focus ring over, all on
 * the chamfer outline with [cut] on the top-start and bottom-end corners. Content draws on top.
 */
fun Modifier.hudChamferFrame(
    cut: Dp = Tokens.ChamferControl.CUT_DP.dp,
    frame: Color,
    fill: Color = Color.Transparent,
    glow: Color? = null,
    dashed: Boolean = false,
    focusRing: Color? = null,
    stroke: Dp = Hair,
): Modifier = drawWithContent {
    val ltr = layoutDirection == LayoutDirection.Ltr
    val c = cut.toPx()
    val b = stroke.toPx()
    fun outline(inflate: Float) = polygonPath(opposingChamferOutline(size.width, size.height, c, inflate, ltr))
    if (glow != null) {
        Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
            drawPath(outline(o.dp.toPx()), glow.copy(alpha = Tokens.Glow.ALPHA[i]), style = Stroke(b * 2))
        }
    }
    if (fill.alpha > 0f) drawPath(outline(0f), fill)
    drawPath(outline(-b / 2), frame, style = Stroke(b, pathEffect = if (dashed) dashEffect() else null))
    drawContent()
    if (focusRing != null) {
        val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
        drawPath(outline(-r / 2), focusRing, style = Stroke(r))
    }
}

private fun DrawScope.dashEffect() = PathEffect.dashPathEffect(
    floatArrayOf(Tokens.Shape.DISABLED_DASH_DP[0].dp.toPx(), Tokens.Shape.DISABLED_DASH_DP[1].dp.toPx()),
)

/**
 * A chamfered text command. [bracket] draws "[ LABEL ]" (secondary commands); a [filled] primary reads
 * plain. [height] is the visual height inside the 48dp touch target. [fillCell] makes the button fill the
 * width it is given (a weighted cell in a toolbar row) so buttons in one row line up edge to edge.
 * [press] defaults to a live latch; pass [hudPressPreview] to pin a state. Labels are never truncated.
 */
@Composable
fun HudChamferButton(
    label: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    bracket: Boolean = !filled,
    accent: Color? = null,
    height: Dp = Tokens.Layout.BUTTON_VISUAL_HEIGHT_DP.dp,
    cut: Dp = Tokens.ChamferControl.CUT_DP.dp,
    minWidth: Dp = 0.dp,
    style: TextStyle? = null,
    contentDescription: String? = null,
    fillCell: Boolean = false,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
) {
    val t = CybrTheme.tokens
    val look = hudChamferLook(press, enabled, selected, filled, accent)
    val text = if (bracket) buttonLabel(label) else label.uppercase()
    val fill = if (fillCell) Modifier.fillMaxWidth() else Modifier
    Box(
        modifier
            .then(fill)
            .heightIn(min = maxOf(height, Touch))
            .widthIn(min = minWidth)
            .semantics {
                this.contentDescription = contentDescription ?: label
                this.selected = selected
            }
            .hudPress(press, enabled, Role.Button, pulseGlitch = true, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            fill.heightIn(min = height).widthIn(min = minWidth)
                .hudChamferFrame(cut, look.frame, look.fill, look.glow, look.dashed, if (press.focused) t.colors.cyanBright else null)
                .padding(horizontal = Tokens.Layout.BUTTON_PADDING_H_DP.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = style ?: t.type.label, color = look.content, maxLines = 1, softWrap = false)
        }
    }
}

/**
 * A chamfered icon control. [glyph] draws the icon into the control's box in the colour it is given.
 * [caption] is a small mono label under the control; [state] is its spoken state ("On", "Off").
 * The box is [size] but the touch target is never below 48dp.
 */
@Composable
fun HudChamferIconButton(
    contentDescription: String,
    size: DpSize,
    modifier: Modifier = Modifier,
    cut: Dp = Tokens.ChamferControl.CUT_DP.dp,
    selected: Boolean = false,
    filled: Boolean = false,
    enabled: Boolean = true,
    accent: Color? = null,
    caption: String? = null,
    captionColor: Color? = null,
    state: String? = null,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
    glyph: DrawScope.(Color) -> Unit,
) {
    val t = CybrTheme.tokens
    val look = hudChamferLook(press, enabled, selected, filled, accent)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Tokens.Space.S4.dp)) {
        Box(
            Modifier
                .defaultMinSize(Touch, Touch)
                .semantics {
                    this.contentDescription = contentDescription
                    if (state != null) stateDescription = state
                    this.selected = selected
                }
                .hudPress(press, enabled, Role.Button, pulseGlitch = true, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(size)
                    .hudChamferFrame(cut, look.frame, look.fill, look.glow, look.dashed, if (press.focused) t.colors.cyanBright else null)
                    .drawBehind { glyph(look.content) },
            )
        }
        if (caption != null) Text(caption, style = t.type.data.copy(fontSize = Tokens.Type.CAPTION_SP.sp * 0.75f), color = captionColor ?: look.frame, maxLines = 1)
    }
}

/**
 * A filter or suggestion chip: a short chamfer button, cyan when [selected]. Chips never wrap or scroll
 * sideways; in a row give each [Modifier.weight] and set [fillCell] so they fit the width.
 */
@Composable
fun HudChamferChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    accent: Color? = null,
    contentDescription: String? = null,
    enabled: Boolean = true,
    fillCell: Boolean = false,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
) {
    val t = CybrTheme.tokens
    HudChamferButton(
        label, modifier, selected = selected, enabled = enabled, bracket = false, accent = accent,
        height = Tokens.ChamferControl.CHIP_HEIGHT_DP.dp, cut = Tokens.ChamferControl.CHIP_CUT_DP.dp,
        style = t.type.label.copy(fontSize = Tokens.Type.CAPTION_SP.sp), contentDescription = contentDescription,
        fillCell = fillCell, press = press, onClick = onClick,
    )
}

/** Side of the checkbox square. */
private val CheckSide = Tokens.ChamferControl.CHECK_SIDE_DP.dp

/**
 * Square HUD checkbox with its label; the whole row toggles ([onToggle] gets the new value). Checked is a
 * cyan square with a dark tick; unchecked a red-dim frame; disabled a dashed frame. Semantics: a checkbox
 * with a toggleable state.
 */
@Composable
fun HudCheckBox(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    press: HudPress = rememberHudPress(),
) {
    val t = CybrTheme.tokens
    Row(
        modifier
            .heightIn(min = Touch)
            .semantics {
                contentDescription = label
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .hudPress(press, enabled, Role.Checkbox, pulseGlitch = true) { onToggle(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(t.spacing.l),
    ) {
        val on = checked && enabled
        val frame = if (enabled) t.colors.redDim else t.colors.disabled
        Box(
            Modifier.size(CheckSide).drawWithContent {
                val b = Hair.toPx()
                if (on) drawRect(t.colors.cyan) else drawRect(
                    frame, Offset(b / 2, b / 2), Size(size.width - b, size.height - b),
                    style = Stroke(b, pathEffect = if (enabled) null else dashEffect()),
                )
                if (on) {
                    val w = 2.4.dp.toPx()
                    val knee = Offset(size.width * 0.42f, size.height * 0.72f)
                    drawLine(t.colors.bg, Offset(size.width * 0.22f, size.height * 0.52f), knee, w)
                    drawLine(t.colors.bg, knee, Offset(size.width * 0.8f, size.height * 0.3f), w)
                }
                if (press.focused) {
                    val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
                    drawRect(t.colors.cyanBright, Offset(r / 2, r / 2), Size(size.width - r, size.height - r), style = Stroke(r))
                }
            },
        )
        Text(label.uppercase(), style = t.type.label, color = if (enabled) t.colors.text else t.colors.disabled, maxLines = 1)
    }
}

/** A small framed status badge ("NEW", "LIVE"): a square frame and mono text, both in [color]. */
@Composable
fun HudBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    val t = CybrTheme.tokens
    Box(
        modifier
            .drawBehind {
                val b = Hair.toPx()
                drawRect(color.copy(alpha = 0.8f), Offset(b / 2, b / 2), Size(size.width - b, size.height - b), style = Stroke(b))
            }
            .padding(horizontal = Tokens.Space.S4.dp + 2.dp, vertical = 1.dp),
    ) {
        Text(text, style = t.type.data.copy(fontSize = (Tokens.Type.CAPTION_SP - 2f).sp), color = color, maxLines = 1)
    }
}
