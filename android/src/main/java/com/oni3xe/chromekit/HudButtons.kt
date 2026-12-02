package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oni3xe.chromekit.theme.ButtonSize
import com.oni3xe.chromekit.theme.ButtonStyle
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.LocalButtonSize
import com.oni3xe.chromekit.theme.LocalButtonStyle

/*
 * Terminal and Segmented chrome. Classic stays in Hud.kt. Every colour is a token; the outline is
 * the shared double cut (top-start + bottom-end) or a straight underline. No second palette.
 */

private val Hair = Tokens.Shape.BORDER_DP.dp
private val Touch = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp

/** Visual height of a button. Regular is the current 40dp; Compact is 24 + 4. */
fun buttonVisualHeight(size: ButtonSize): Dp = when (size) {
    ButtonSize.Regular -> Tokens.Layout.BUTTON_VISUAL_HEIGHT_DP.dp
    ButtonSize.Compact -> (Tokens.Space.S24 + Tokens.Space.S4).dp
}

/** Horizontal label padding. Regular is the current 12dp. */
fun buttonPaddingH(size: ButtonSize): Dp = when (size) {
    ButtonSize.Regular -> Tokens.Layout.BUTTON_PADDING_H_DP.dp
    ButtonSize.Compact -> Tokens.Space.S8.dp
}

/** Chamfer of a segmented strip. Regular is the 6dp token; Compact is 4dp so the cut fits the shorter chrome. */
fun chromeCut(size: ButtonSize): Dp = when (size) {
    ButtonSize.Regular -> Tokens.Shape.CHAMFER_DP.dp
    ButtonSize.Compact -> Tokens.Space.S4.dp
}

/**
 * Visual height of a tab. Classic + Regular is the current [Tokens.Layout.TAB_VISUAL_HEIGHT_DP]
 * (36). Compact is the compact button chrome (shorter). Terminal and Segmented at Regular use the
 * button chrome (40), so the tab grows to that style. The composable uses this as a minimum and
 * can grow with the label; it does not cap the height.
 */
fun tabVisualHeight(style: ButtonStyle, size: ButtonSize): Dp = when {
    style == ButtonStyle.Classic && size == ButtonSize.Regular -> Tokens.Layout.TAB_VISUAL_HEIGHT_DP.dp
    size == ButtonSize.Compact -> buttonVisualHeight(ButtonSize.Compact)
    else -> buttonVisualHeight(ButtonSize.Regular)
}

/**
 * Layout height of a tab slot: the 48dp touch target, or the chrome when that is taller.
 * Classic + Regular stays 48, which is the current touch height.
 */
fun tabLayoutHeight(style: ButtonStyle, size: ButtonSize): Dp =
    maxOf(Tokens.Layout.TAB_TOUCH_HEIGHT_DP.dp, tabVisualHeight(style, size))

/** The string [HudButton] draws for [style]. Classic is [buttonLabel]. */
fun buttonFace(style: ButtonStyle, label: String): String = when (style) {
    ButtonStyle.Classic -> buttonLabel(label)
    ButtonStyle.Terminal -> "> ${label.uppercase()}"
    ButtonStyle.Segmented -> label.uppercase()
}

/** The string [HudTab] draws. Classic has no brackets and no `> ` prefix. */
fun tabFace(style: ButtonStyle, label: String): String = when (style) {
    ButtonStyle.Classic -> label.uppercase()
    else -> buttonFace(style, label)
}

/** Label type for [style] at [size]. Classic + Regular is the theme label, not a copy of it. */
@Composable
fun buttonTextStyle(style: ButtonStyle, size: ButtonSize): TextStyle {
    val type = CybrTheme.tokens.type
    if (style != ButtonStyle.Terminal && size != ButtonSize.Compact) return type.label
    val base = if (style == ButtonStyle.Terminal) type.label.copy(fontFamily = type.mono) else type.label
    return if (size == ButtonSize.Compact) base.copy(fontSize = Tokens.Type.CAPTION_SP.sp) else base
}

/** A [HudPress] fixed in [phase] for previews and screenshot tests. */
fun hudPressPreview(phase: PressPhase, focused: Boolean = false): HudPress = HudPress().apply {
    this.phase = phase
    this.focused = focused
}

/** Where a segment sits in a merged strip. Inner corners stay square; only the outer ends are cut. */
internal enum class SegmentPlace { Only, First, Middle, Last }

/**
 * Outline of one segment. [Only] is the full top-start + bottom-end chamfer (a lone button).
 * [First] keeps the top-start cut, [Last] the bottom-end cut, [Middle] is a rectangle. No inner cut.
 */
internal fun segmentOutline(w: Float, h: Float, cut: Float, place: SegmentPlace, ltr: Boolean): FloatArray = when (place) {
    SegmentPlace.Only -> opposingChamferOutline(w, h, cut, 0f, ltr)
    SegmentPlace.Middle -> opposingChamferOutline(w, h, 0f, 0f, ltr)
    SegmentPlace.First -> squareOneCut(opposingChamferOutline(w, h, cut, 0f, ltr), w, h, keepTop = true, ltr = ltr)
    SegmentPlace.Last -> squareOneCut(opposingChamferOutline(w, h, cut, 0f, ltr), w, h, keepTop = false, ltr = ltr)
}

internal fun segmentPlace(index: Int, count: Int): SegmentPlace = when {
    count <= 1 -> SegmentPlace.Only
    index <= 0 -> SegmentPlace.First
    index >= count - 1 -> SegmentPlace.Last
    else -> SegmentPlace.Middle
}

/**
 * From the 6-point double-cut outline [p], square the bottom-end cut ([keepTop]) or the top-start
 * cut, leaving one 45° cut: the end segments of a segmented row, which share the group's cuts.
 */
internal fun squareOneCut(p: FloatArray, w: Float, h: Float, keepTop: Boolean, ltr: Boolean): FloatArray {
    if (p.size != 12) return p
    return if (ltr) {
        if (keepTop) floatArrayOf(p[0], p[1], p[2], p[3], w, h, p[8], p[9], p[10], p[11])
        else floatArrayOf(0f, 0f, p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9])
    } else {
        if (keepTop) floatArrayOf(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], 0f, h)
        else floatArrayOf(p[0], p[1], w, 0f, p[6], p[7], p[8], p[9], p[10], p[11])
    }
}

@Composable
internal fun TerminalControl(
    text: String,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    press: HudPress,
    minWidth: Dp,
    visualHeight: Dp,
    layoutHeight: Dp,
    padH: Dp,
    textStyle: TextStyle,
    fill: Color,
    role: Role,
    contentDescription: String?,
    fillCell: Boolean = false,
    onClick: () -> Unit,
) {
    val c = CybrTheme.tokens.colors
    val base = look(press, enabled, selected, fill)
    // Live underline is the accent itself. The other states keep the shared frame colour.
    val l = if (enabled && !selected && press.phase == PressPhase.Normal) base.copy(frame = c.red) else base
    Box(
        modifier.then(if (fillCell) Modifier.fillMaxSize() else Modifier)
            .heightIn(min = layoutHeight).widthIn(min = minWidth)
            .hudPress(press, enabled, role = role, pulseGlitch = true, onClick = onClick)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            (if (fillCell) Modifier.fillMaxSize() else Modifier.widthIn(min = minWidth).heightIn(min = visualHeight))
                .drawWithContent {
                    val b = Hair.toPx()
                    if (l.fill.alpha > 0f) drawRect(l.fill)
                    val y = size.height - b / 2
                    drawLine(l.frame, Offset(0f, y), Offset(size.width, y), b, pathEffect = if (l.dashed) dash() else null)
                    drawContent()
                    if (press.focused) {
                        val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
                        drawRect(c.cyanBright, Offset(r / 2, r / 2), Size(size.width - r, size.height - r), style = Stroke(r))
                    }
                }
                .padding(horizontal = padH),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = textStyle, color = l.label, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
internal fun SegmentControl(
    text: String,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    press: HudPress,
    minWidth: Dp,
    visualHeight: Dp,
    layoutHeight: Dp,
    padH: Dp,
    cut: Dp,
    textStyle: TextStyle,
    fill: Color,
    role: Role,
    contentDescription: String?,
    fillCell: Boolean = false,
    onClick: () -> Unit,
) {
    val c = CybrTheme.tokens.colors
    val l = look(press, enabled, selected, fill)
    Box(
        modifier.then(if (fillCell) Modifier.fillMaxSize() else Modifier)
            .heightIn(min = layoutHeight).widthIn(min = minWidth)
            .hudPress(press, enabled, role = role, pulseGlitch = true, onClick = onClick)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            (if (fillCell) Modifier.fillMaxSize() else Modifier.widthIn(min = minWidth).heightIn(min = visualHeight))
                .drawWithContent {
                    val ltr = layoutDirection == LayoutDirection.Ltr
                    val b = Hair.toPx()
                    val cutPx = cut.toPx()
                    fun outline(inflate: Float) = polygonPath(opposingChamferOutline(size.width, size.height, cutPx, inflate, ltr))
                    if (l.glow) {
                        Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
                            drawPath(outline(o.dp.toPx()), c.red.copy(alpha = Tokens.Glow.ALPHA[i]), style = Stroke(b * 2))
                        }
                    }
                    if (l.fill.alpha > 0f) drawPath(outline(0f), l.fill)
                    drawPath(outline(-b / 2), l.frame, style = Stroke(b, pathEffect = if (l.dashed) dash() else null))
                    drawContent()
                    if (press.focused) {
                        val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
                        drawPath(outline(-r / 2), c.cyanBright, style = Stroke(r))
                    }
                }
                .padding(horizontal = padH),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = textStyle, color = l.label, maxLines = 1, softWrap = false)
        }
    }
}

/** One button in [HudButtonRow]. */
data class HudRowButton(
    val label: String,
    val enabled: Boolean = true,
    val selected: Boolean = false,
    val contentDescription: String? = null,
    val onClick: () -> Unit,
)

/** One tab in [HudTabRow]. */
data class HudRowTab(
    val label: String,
    val fullName: String,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * A row of buttons. Classic and Terminal lay them out as separate controls with the action gap.
 * Segmented merges them into one strip: one shared outline, 1dp dividers, square inner corners,
 * and the 45° cuts only on the outer ends. A [HudButton] that is not in this row stays a single
 * segment, with both cuts. [fillCell] (default false) shares the row's width equally and fills each cell.
 */
@Composable
fun HudButtonRow(
    buttons: List<HudRowButton>,
    modifier: Modifier = Modifier,
    presses: List<HudPress>? = null,
    fillCell: Boolean = false,
) {
    if (buttons.isEmpty()) return
    val style = LocalButtonStyle.current
    val size = LocalButtonSize.current
    if (style == ButtonStyle.Segmented) {
        SegmentStrip(
            segments = buttons.map { b ->
                StripSegment(buttonFace(style, b.label), b.enabled, b.selected, 0.dp, Role.Button, b.contentDescription, b.onClick)
            },
            modifier = modifier,
            visual = buttonVisualHeight(size),
            cut = chromeCut(size),
            pad = buttonPaddingH(size),
            textStyle = buttonTextStyle(style, size),
            presses = presses,
            fillCell = fillCell,
        )
    } else {
        Row(
            modifier.then(if (fillCell) Modifier.fillMaxWidth() else Modifier),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Layout.ACTION_GAP_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            buttons.forEachIndexed { i, b ->
                val press = presses?.getOrNull(i) ?: rememberHudPress()
                HudButton(
                    b.label, if (fillCell) Modifier.weight(1f) else Modifier,
                    enabled = b.enabled, selected = b.selected,
                    contentDescription = b.contentDescription, press = press, fillCell = fillCell, onClick = b.onClick,
                )
            }
        }
    }
}

/**
 * A tab bar. Classic and Terminal are separate tabs with the tab gap (Classic + Regular is the
 * current chamfered tab). Segmented merges them into the same strip as [HudButtonRow] and
 * [HudSegmentedButtons].
 */
@Composable
fun HudTabRow(
    tabs: List<HudRowTab>,
    modifier: Modifier = Modifier,
    presses: List<HudPress>? = null,
) {
    if (tabs.isEmpty()) return
    val style = LocalButtonStyle.current
    val size = LocalButtonSize.current
    if (style == ButtonStyle.Segmented) {
        SegmentStrip(
            segments = tabs.map { tab ->
                StripSegment(
                    tabFace(style, tab.label), true, tab.selected, Tokens.Layout.TAB_WIDTH_DP.dp,
                    Role.Tab, tab.fullName, tab.onClick,
                )
            },
            modifier = modifier,
            visual = tabVisualHeight(style, size),
            cut = chromeCut(size),
            pad = buttonPaddingH(size),
            textStyle = buttonTextStyle(style, size),
            presses = presses,
        )
    } else {
        Row(
            modifier,
            horizontalArrangement = Arrangement.spacedBy(Tokens.Layout.TAB_GAP_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, tab ->
                val press = presses?.getOrNull(i) ?: rememberHudPress()
                HudTab(tab.label, tab.fullName, tab.selected, press = press, onClick = tab.onClick)
            }
        }
    }
}

/**
 * One chamfered strip of [options]. Same drawing as a Segmented [HudButtonRow] or [HudTabRow]:
 * one shared outline, 1dp dividers, square inner corners, cuts only on the outer ends. The
 * selected segment is filled with the secondary tint (`cyan.deep`); a pressed segment is filled
 * with the accent; a disabled strip is dashed. [size] defaults to the theme. A lone [HudButton]
 * in [ButtonStyle.Segmented] is this strip with one segment.
 */
@Composable
fun HudSegmentedButtons(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: ButtonSize = LocalButtonSize.current,
    presses: List<HudPress>? = null,
) {
    if (options.isEmpty()) return
    SegmentStrip(
        segments = options.mapIndexed { i, option ->
            StripSegment(option.uppercase(), enabled, enabled && i == selectedIndex, 0.dp, Role.Tab, null) { onSelect(i) }
        },
        modifier = modifier,
        visual = buttonVisualHeight(size),
        cut = chromeCut(size),
        pad = buttonPaddingH(size),
        textStyle = buttonTextStyle(ButtonStyle.Segmented, size),
        presses = presses,
    )
}

private data class StripSegment(
    val text: String,
    val enabled: Boolean,
    val selected: Boolean,
    val minWidth: Dp,
    val role: Role,
    val contentDescription: String?,
    val onClick: () -> Unit,
)

/** The shared segmented strip. One outline for the whole row; segments do not draw their own frame. */
@Composable
private fun SegmentStrip(
    segments: List<StripSegment>,
    modifier: Modifier,
    visual: Dp,
    cut: Dp,
    pad: Dp,
    textStyle: TextStyle,
    presses: List<HudPress>?,
    fillCell: Boolean = false,
) {
    val c = CybrTheme.tokens.colors
    val alive = segments.any { it.enabled }
    val frame = if (alive) c.redDim else c.disabled
    Box(
        modifier.then(if (fillCell) Modifier.fillMaxWidth() else Modifier).heightIn(min = Touch),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.then(if (fillCell) Modifier.fillMaxWidth() else Modifier).height(Touch).drawWithContent {
                drawContent()
                val box = this.size
                val ltr = layoutDirection == LayoutDirection.Ltr
                val b = Hair.toPx()
                val band = visual.toPx()
                translate(top = (box.height - band) / 2f) {
                    val path = polygonPath(opposingChamferOutline(box.width, band, cut.toPx(), -b / 2f, ltr))
                    drawPath(path, frame, style = Stroke(b, pathEffect = if (alive) null else dash()))
                }
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            segments.forEachIndexed { i, segment ->
                val own = rememberHudPress()
                val press = presses?.getOrNull(i) ?: own
                val l = look(press, segment.enabled, segment.selected, Color.Transparent)
                val place = segmentPlace(i, segments.size)
                val last = i == segments.lastIndex
                Box(
                    Modifier.then(if (fillCell) Modifier.weight(1f) else Modifier)
                        .fillMaxHeight().widthIn(min = segment.minWidth)
                        .hudPress(press, segment.enabled, role = segment.role, pulseGlitch = true, onClick = segment.onClick)
                        .semantics {
                            segment.contentDescription?.let { contentDescription = it }
                            selected = segment.selected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        (if (fillCell) Modifier.fillMaxSize() else Modifier.height(visual).widthIn(min = segment.minWidth)).drawWithContent {
                            val box = this.size
                            val ltr = layoutDirection == LayoutDirection.Ltr
                            val shape = polygonPath(segmentOutline(box.width, box.height, cut.toPx(), place, ltr))
                            if (l.fill.alpha > 0f) drawPath(shape, l.fill)
                            if (!last) {
                                val x = if (ltr) box.width - Hair.toPx() / 2 else Hair.toPx() / 2
                                drawLine(frame, Offset(x, 0f), Offset(x, box.height), Hair.toPx())
                            }
                            drawContent()
                            if (press.focused) drawPath(shape, c.cyanBright, style = Stroke(Tokens.Shape.FOCUS_RING_DP.dp.toPx()))
                        }.padding(horizontal = pad),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(segment.text, style = textStyle, color = l.label, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private fun DrawScope.dash() = PathEffect.dashPathEffect(
    floatArrayOf(Tokens.Shape.DISABLED_DASH_DP[0].dp.toPx(), Tokens.Shape.DISABLED_DASH_DP[1].dp.toPx()),
)
