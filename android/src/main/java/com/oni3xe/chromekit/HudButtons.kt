package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oni3xe.chromekit.theme.CybrColors
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Button variants (exploration, opt-in). [HudButton] and the action bar are unchanged; these are
 * additional looks an app can pick per call site. Every variant keeps the shared state model
 * (disabled > pressed > selected > normal, the press latch and haptic from [hudPress]), a 48dp touch
 * target at both sizes, labels that are never truncated, straight lines only (square or the
 * top-start + bottom-end 45° cut from [opposingChamferOutline]) and token colours only.
 */

/** The look of a variant button. */
enum class HudButtonStyle {
    /** Solid surface.1 slab with the two opposing 45° cuts; glow strokes follow the cut when pressed. */
    Chamfer,

    /** Slanted parallelogram (half-height opposing cuts) with an always-on neon edge glow. */
    Neon,

    /** Ghost: no frame, four corner brackets that tighten and brighten on press. */
    Bracket,

    /** Terminal text button: `> LABEL` in the mono font over a 1dp underline; press inverts it. */
    Terminal,

    /** Glass slab: scrim fill, faint frame and an inner glow stepping in from the edge. */
    Glass,
}

/**
 * Size of a variant button. Both keep the 48dp touch target ([Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP]).
 * Regular uses the standard 40dp visual height and 12dp padding; Compact is 28dp (s24 + s4) with 8dp
 * padding and the caption size for the label.
 */
enum class HudButtonSize(val visualHeight: Dp, val paddingH: Dp, val cut: Dp) {
    Regular(Tokens.Layout.BUTTON_VISUAL_HEIGHT_DP.dp, Tokens.Layout.BUTTON_PADDING_H_DP.dp, Tokens.Shape.CHAMFER_DP.dp),
    Compact((Tokens.Space.S24 + Tokens.Space.S4).dp, Tokens.Space.S8.dp, Tokens.Space.S4.dp),
}

private val Hair = Tokens.Shape.BORDER_DP.dp
private val Touch = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp

/** A [HudPress] fixed in [phase] (and [focused]) for previews, galleries and screenshot tests. */
fun hudPressPreview(phase: PressPhase, focused: Boolean = false): HudPress = HudPress().apply {
    this.phase = phase
    this.focused = focused
}

/** The label style of a variant at [size]: the standard label, or caption-sized when compact; mono for [HudButtonStyle.Terminal]. */
@Composable
fun hudVariantLabelStyle(style: HudButtonStyle, size: HudButtonSize): TextStyle {
    val t = CybrTheme.tokens
    var s = t.type.label
    if (style == HudButtonStyle.Terminal) s = s.copy(fontFamily = t.type.mono)
    if (size == HudButtonSize.Compact) s = s.copy(fontSize = Tokens.Type.CAPTION_SP.sp)
    return s
}

/** The label text a variant draws: Terminal prefixes `> `; every variant uses caps. */
fun hudVariantLabel(style: HudButtonStyle, label: String): String =
    if (style == HudButtonStyle.Terminal) "> ${label.uppercase()}" else label.uppercase()

/**
 * A command button in one of the [HudButtonStyle] looks at [size]. Same contract as [HudButton]:
 * [minWidth] for slots, [fill] is the normal-state fill override (null: the variant's own),
 * never truncated, full state model. [press] can be supplied (e.g. [hudPressPreview]) to pin a state.
 */
@Composable
fun HudVariantButton(
    label: String,
    style: HudButtonStyle,
    modifier: Modifier = Modifier,
    size: HudButtonSize = HudButtonSize.Regular,
    enabled: Boolean = true,
    selected: Boolean = false,
    minWidth: Dp = 0.dp,
    fill: Color? = null,
    contentDescription: String? = null,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
) {
    val c = CybrTheme.tokens.colors
    val l = variantLook(style, press, enabled, selected, fill, c)
    Box(
        modifier.heightIn(min = Touch).widthIn(min = maxOf(minWidth, Touch))
            .hudPress(press, enabled, onClick = onClick)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.widthIn(min = minWidth).heightIn(min = size.visualHeight)
                .variantFrame(style, size, l, press.focused, c)
                .padding(horizontal = size.paddingH),
            contentAlignment = Alignment.Center,
        ) {
            Text(hudVariantLabel(style, label), style = hudVariantLabelStyle(style, size), color = l.label, maxLines = 1, softWrap = false)
        }
    }
}

/**
 * Icon-only square button: a one- or two-character [glyph] (mono font) in a [size].visualHeight square
 * drawn in [style], centred in a 48 x 48dp touch target. [contentDescription] is required.
 */
@Composable
fun HudIconButton(
    glyph: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    style: HudButtonStyle = HudButtonStyle.Chamfer,
    size: HudButtonSize = HudButtonSize.Regular,
    enabled: Boolean = true,
    selected: Boolean = false,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
) {
    val t = CybrTheme.tokens
    val l = variantLook(style, press, enabled, selected, null, t.colors)
    val glyphStyle = t.type.label.copy(fontFamily = t.type.mono, fontSize = if (size == HudButtonSize.Compact) Tokens.Type.LABEL_SP.sp else Tokens.Type.HEADER_SP.sp)
    Box(
        modifier.size(Touch).hudPress(press, enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription; this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(size.visualHeight).variantFrame(style, size, l, press.focused, t.colors),
            contentAlignment = Alignment.Center,
        ) {
            // Terminal draws no "> " on an icon: the glyph alone.
            Text(glyph, style = glyphStyle, color = l.label, maxLines = 1, softWrap = false)
        }
    }
}

/**
 * Segmented control: one chamfered frame split into equal-height segments by 1dp red.dim rules; the
 * [selectedIndex] segment is filled cyan.deep with a cyan label. Each segment is its own 48dp-tall
 * press target (Role.Tab). Never wraps or scrolls: keep [options] short.
 */
@Composable
fun HudSegmentedButtons(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    size: HudButtonSize = HudButtonSize.Regular,
    enabled: Boolean = true,
    presses: List<HudPress>? = null,
) {
    val t = CybrTheme.tokens
    val c = t.colors
    val frame = if (enabled) c.redDim else c.disabled
    val labelStyle = hudVariantLabelStyle(HudButtonStyle.Chamfer, size)
    val spec = size
    Box(modifier.heightIn(min = Touch), contentAlignment = Alignment.Center) {
        Row(
            Modifier.height(spec.visualHeight).drawWithContent {
                drawContent()
                val ltr = layoutDirection == LayoutDirection.Ltr
                val b = Hair.toPx()
                val path = polygonPath(opposingChamferOutline(this.size.width, this.size.height, spec.cut.toPx(), -b / 2, ltr))
                drawPath(path, frame, style = Stroke(b, pathEffect = if (enabled) null else dash()))
            },
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { i, option ->
                val press = presses?.getOrNull(i) ?: rememberHudPress()
                val sel = i == selectedIndex
                val l = lookOf(press, enabled, sel, Color.Transparent, c)
                // The group's top-start cut lands on the first segment, its bottom-end cut on the last (both in RTL too).
                val first = i == 0
                val last = i == options.lastIndex
                Box(
                    Modifier.heightIn(min = Touch).hudPress(press, enabled, role = Role.Tab) { onSelect(i) }
                        .semantics { selected = sel },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.height(spec.visualHeight).drawWithContent {
                            val ltr = layoutDirection == LayoutDirection.Ltr
                            val cut = spec.cut.toPx()
                            val shape = segmentPath(if (first) cut else 0f, if (last) cut else 0f, ltr)
                            if (l.glow) Tokens.Glow.STROKES_DP.forEachIndexed { k, o ->
                                drawPath(polygonPath(opposingChamferOutline(this.size.width, this.size.height, 0f, o.dp.toPx(), ltr)), c.red.copy(alpha = Tokens.Glow.ALPHA[k]), style = Stroke(Hair.toPx() * 2))
                            }
                            if (l.fill.alpha > 0f) drawPath(shape, l.fill)
                            if (!last) {
                                val x = if (ltr) this.size.width - Hair.toPx() / 2 else Hair.toPx() / 2
                                drawLine(frame, Offset(x, 0f), Offset(x, this.size.height), Hair.toPx())
                            }
                            drawContent()
                            if (press.focused) drawPath(shape, c.cyanBright, style = Stroke(Tokens.Shape.FOCUS_RING_DP.dp.toPx()))
                        }.padding(horizontal = spec.paddingH + t.spacing.s),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(option.uppercase(), style = labelStyle, color = l.label, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

// ---- drawing -------------------------------------------------------------------------------------

private fun variantLook(style: HudButtonStyle, press: HudPress, enabled: Boolean, selected: Boolean, fill: Color?, c: CybrColors): Look {
    val normalFill = fill ?: when (style) {
        HudButtonStyle.Chamfer -> c.surface1
        HudButtonStyle.Glass -> c.scrim
        HudButtonStyle.Neon, HudButtonStyle.Bracket, HudButtonStyle.Terminal -> Color.Transparent
    }
    val base = lookOf(press, enabled, selected, normalFill, c)
    return when (style) {
        // Neon rests on the bright edge, not the dim frame.
        HudButtonStyle.Neon -> if (enabled && press.phase == PressPhase.Normal && !selected) base.copy(frame = c.red) else base
        else -> base
    }
}

/** [look] without the composable read, for the variants (same precedence and colours). */
private fun lookOf(press: HudPress, enabled: Boolean, selected: Boolean, normalFill: Color, c: CybrColors): Look = when {
    !enabled -> Look(c.disabled, Color.Transparent, c.disabled, glow = false, dashed = true)
    press.phase == PressPhase.Pressed -> Look(c.bg, c.red, c.redBright, glow = true, dashed = false)
    press.phase == PressPhase.Decay -> Look(c.red, c.redDeep, c.redDim, glow = false, dashed = false)
    selected -> Look(c.cyan, c.cyanDeep, c.cyan, glow = false, dashed = false)
    else -> Look(c.red, normalFill, c.redDim, glow = false, dashed = false)
}

private fun DrawScope.dash() = PathEffect.dashPathEffect(floatArrayOf(Tokens.Shape.DISABLED_DASH_DP[0].dp.toPx(), Tokens.Shape.DISABLED_DASH_DP[1].dp.toPx()))

/** The cut a style uses in px: Neon slants by half the height; Bracket and Terminal are square. */
private fun DrawScope.cutFor(style: HudButtonStyle, size: HudButtonSize): Float = when (style) {
    HudButtonStyle.Chamfer, HudButtonStyle.Glass -> size.cut.toPx()
    HudButtonStyle.Neon -> this.size.height / 2f
    HudButtonStyle.Bracket, HudButtonStyle.Terminal -> 0f
}

private fun Modifier.variantFrame(style: HudButtonStyle, size: HudButtonSize, l: Look, focused: Boolean, c: CybrColors) = drawWithContent {
    val ltr = layoutDirection == LayoutDirection.Ltr
    val b = Hair.toPx()
    val w = this.size.width
    val h = this.size.height
    val cut = cutFor(style, size)
    fun outline(inflate: Float) = polygonPath(opposingChamferOutline(w, h, cut, inflate, ltr))
    when (style) {
        HudButtonStyle.Chamfer, HudButtonStyle.Neon, HudButtonStyle.Glass -> {
            val restingGlow = style == HudButtonStyle.Neon && !l.dashed
            if (l.glow || restingGlow) {
                val scale = if (l.glow) 1f else NEON_REST
                val glowColor = if (l.label == c.cyan) c.cyan else c.red
                Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
                    drawPath(outline(o.dp.toPx()), glowColor.copy(alpha = Tokens.Glow.ALPHA[i] * scale), style = Stroke(b * 2))
                }
            }
            if (l.fill.alpha > 0f) drawPath(outline(0f), l.fill)
            if (style == HudButtonStyle.Glass && !l.dashed) {
                // Inner glow: the glow strokes stepped inward, in the frame colour.
                val inner = if (l.glow) c.redBright else if (l.label == c.cyan) c.cyan else c.red
                Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
                    drawPath(outline(-o.dp.toPx()), inner.copy(alpha = Tokens.Glow.ALPHA[i]), style = Stroke(b * 2))
                }
            }
            val frameColor = if (style == HudButtonStyle.Glass && !l.glow && !l.dashed) l.frame.copy(alpha = GLASS_FRAME) else l.frame
            drawPath(outline(-b / 2), frameColor, style = Stroke(if (style == HudButtonStyle.Neon && !l.dashed) b * 1.5f else b, pathEffect = if (l.dashed) dash() else null))
        }
        HudButtonStyle.Bracket -> {
            if (l.glow) Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
                drawPath(outline(o.dp.toPx()), c.red.copy(alpha = Tokens.Glow.ALPHA[i]), style = Stroke(b * 2))
            }
            if (l.fill.alpha > 0f) drawRect(l.fill)
            val arm = minOf(if (l.glow) h / 2f else Tokens.Space.S8.dp.toPx(), w / 2f, h / 2f)
            val sw = if (l.glow || l.label == c.cyan) b * 2 else b * 1.5f
            val col = if (l.glow) c.redBright else l.frame
            val i = sw / 2
            for ((x, dx) in listOf(i to 1f, w - i to -1f)) for ((y, dy) in listOf(i to 1f, h - i to -1f)) {
                drawLine(col, Offset(x - dx * i, y), Offset(x + dx * arm, y), sw)
                drawLine(col, Offset(x, y - dy * i), Offset(x, y + dy * arm), sw)
            }
        }
        HudButtonStyle.Terminal -> {
            if (l.fill.alpha > 0f) drawRect(l.fill)
            val sw = if (l.label == c.cyan) b * 2 else b
            val y = h - sw / 2
            drawLine(l.frame, Offset(0f, y), Offset(w, y), sw, pathEffect = if (l.dashed) dash() else null)
        }
    }
    drawContent()
    if (focused) drawPath(outline(-Tokens.Shape.FOCUS_RING_DP.dp.toPx() / 2), c.cyanBright, style = Stroke(Tokens.Shape.FOCUS_RING_DP.dp.toPx()))
}

/** Segment outline: a rectangle with the top-start cut on the first segment and the bottom-end cut on the last. */
private fun DrawScope.segmentPath(cutStart: Float, cutEnd: Float, ltr: Boolean) = when {
    cutStart > 0f && cutEnd > 0f -> polygonPath(opposingChamferOutline(size.width, size.height, cutStart, 0f, ltr))
    cutStart <= 0f && cutEnd <= 0f -> polygonPath(opposingChamferOutline(size.width, size.height, 0f, 0f, ltr))
    else -> {
        // One cut only: take the double-cut outline and square the other corner (drop its cut points).
        val p = opposingChamferOutline(size.width, size.height, maxOf(cutStart, cutEnd), 0f, ltr)
        val keepTop = cutStart > 0f
        polygonPath(squareOneCut(p, size.width, size.height, keepTop, ltr))
    }
}

/**
 * From the 6-point double-cut outline [p], square the bottom-end cut ([keepTop]) or the top-start
 * cut, leaving one 45° cut: the end segments of a segmented row, which share the group's cuts.
 */
internal fun squareOneCut(p: FloatArray, w: Float, h: Float, keepTop: Boolean, ltr: Boolean): FloatArray {
    if (p.size != 12) return p
    // ltr: (c,0) (w,0) (w,h-c) (w-c,h) (0,h) (0,c); rtl: (0,0) (w-c,0) (w,c) (w,h) (c,h) (0,h-c)
    return if (ltr) {
        if (keepTop) floatArrayOf(p[0], p[1], p[2], p[3], w, h, p[8], p[9], p[10], p[11])
        else floatArrayOf(0f, 0f, p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9])
    } else {
        if (keepTop) floatArrayOf(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], 0f, h)
        else floatArrayOf(p[0], p[1], w, 0f, p[6], p[7], p[8], p[9], p[10], p[11])
    }
}

/** Neon's resting glow, as a share of the pressed glow alphas. */
private const val NEON_REST = 0.6f

/** Glass frame opacity at rest (the inner glow carries the edge). */
private const val GLASS_FRAME = 0.5f
