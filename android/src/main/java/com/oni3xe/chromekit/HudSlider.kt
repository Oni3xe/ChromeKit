package com.oni3xe.chromekit

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme
import kotlin.math.roundToInt

/*
 * HudSlider: an opt-in linear slider. Square cyan thumb on a thin rail (red.deep, red where it is filled),
 * square everywhere, glow drawn as strokes. Tap to jump, drag to slide; the value snaps to [steps] stops.
 */

/** Pure maths of [HudSlider], so it is tested without a screen. [steps] is the count of stops strictly between the ends (Material's convention): steps + 2 stops in all. */
object HudSliderMath {
    /** Arrow keys / page keys move this share of the range when the slider has no steps. */
    const val KEY_FRACTION = 0.05f

    /** [value] as 0..1 of [range] (0 for an empty range). */
    fun fraction(value: Float, range: ClosedFloatingPointRange<Float>): Float {
        val span = range.endInclusive - range.start
        return if (span <= 0f) 0f else ((value - range.start) / span).coerceIn(0f, 1f)
    }

    /** The nearest stop of [range] to [value]; the value itself (clamped) when [steps] is 0. */
    fun snap(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int): Float {
        val v = value.coerceIn(range.start, range.endInclusive)
        if (steps <= 0) return v
        val f = fraction(v, range)
        val stop = (f * (steps + 1)).roundToInt()
        return range.start + (range.endInclusive - range.start) * stop / (steps + 1)
    }

    /** x (px from the slider's start edge, [pad] px inset each side) to a snapped value. RTL reverses the direction. */
    fun valueAt(x: Float, width: Float, pad: Float, ltr: Boolean, range: ClosedFloatingPointRange<Float>, steps: Int): Float {
        val span = (width - 2 * pad).coerceAtLeast(1f)
        val f = ((x - pad) / span).coerceIn(0f, 1f)
        val directed = if (ltr) f else 1f - f
        return snap(range.start + (range.endInclusive - range.start) * directed, range, steps)
    }

    /** Thumb centre x for a 0..1 [fraction] (the inverse of [valueAt], before snapping). */
    fun xOf(fraction: Float, width: Float, pad: Float, ltr: Boolean): Float {
        val f = fraction.coerceIn(0f, 1f)
        return pad + (width - 2 * pad).coerceAtLeast(0f) * (if (ltr) f else 1f - f)
    }

    /** One keyboard step from [value]: [direction] +1 / -1 along the value axis, one stop (or [KEY_FRACTION]). */
    fun stepped(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, direction: Int): Float {
        val span = range.endInclusive - range.start
        val delta = if (steps > 0) span / (steps + 1) else span * KEY_FRACTION
        return snap(value + delta * direction, range, steps)
    }
}

/**
 * A linear slider; it fills the width it is given unless [modifier] sets one. [value] is in [valueRange]; [onValueChange] fires on every change while the user taps or
 * drags (values already snapped to [steps] stops); [onValueChangeFinished] fires once when the gesture ends.
 * Drag starts after the touch slop, so a slider inside a vertical scroller still scrolls. [enabled] false draws a
 * dashed rail and thumb in the disabled colour. Under RTL the minimum is on the right. Accessibility: a progress
 * range with a set-progress action, plus arrow / page keys when focused. [press] can pin the dragging look
 * ([hudPressPreview]); it is Pressed while a gesture is active.
 */
@Composable
fun HudSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    contentDescription: String? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    press: HudPress = rememberHudPress(),
) {
    require(steps >= 0) { "steps must be >= 0" }
    require(valueRange.endInclusive > valueRange.start) { "valueRange must not be empty" }
    val t = CybrTheme.tokens
    val view = LocalView.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val current = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val range by rememberUpdatedState(valueRange)
    val stops by rememberUpdatedState(steps)
    val now by rememberUpdatedState(current)
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    val thumb = Tokens.Slider.THUMB_DP.dp
    val track = Tokens.Slider.TRACK_DP.dp
    val dragging = press.phase == PressPhase.Pressed

    fun keyStep(direction: Int, ltr: Boolean) {
        val next = HudSliderMath.stepped(now, range, stops, if (ltr) direction else -direction)
        if (next != now) { change(next); finished?.invoke() }
    }

    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = Tokens.Slider.TOUCH_HEIGHT_DP.dp)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(current, valueRange, steps)
                if (!enabled) disabled()
                setProgress { target ->
                    val v = HudSliderMath.snap(target, valueRange, steps)
                    if (!enabled || v == now) false else { change(v); finished?.invoke(); true }
                }
            }
            .pointerInput(enabled, isLtr) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val ltr = isLtr
                    val pad = thumb.toPx() / 2
                    fun report(x: Float) {
                        val v = HudSliderMath.valueAt(x, size.width.toFloat(), pad, ltr, range, stops)
                        if (v != now) change(v)
                    }
                    press.phase = PressPhase.Pressed
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                    if (slop != null) {
                        report(slop.position.x)
                        horizontalDrag(slop.id) { c -> report(c.position.x); c.consume() }
                        finished?.invoke()
                    } else if (currentEvent.changes.any { it.id == down.id && !it.pressed && !it.isConsumed }) {
                        report(down.position.x)
                        finished?.invoke()
                    }
                    press.phase = PressPhase.Normal
                }
            }
            .focusable(enabled, focus)
            .onKeyEvent { e ->
                if (!enabled || e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key) {
                    Key.DirectionRight -> { keyStep(+1, isLtr); true }
                    Key.DirectionLeft -> { keyStep(-1, isLtr); true }
                    Key.PageUp -> { keyStep(+1, true); true }
                    Key.PageDown -> { keyStep(-1, true); true }
                    else -> false
                }
            }
            .drawBehind {
                val ltr = layoutDirection == LayoutDirection.Ltr
                val pad = thumb.toPx() / 2
                val w = size.width
                val cy = size.height / 2
                val h = track.toPx()
                val b = Tokens.Shape.BORDER_DP.dp.toPx()
                val x = HudSliderMath.xOf(HudSliderMath.fraction(current, valueRange), w, pad, ltr)
                val dash = PathEffect.dashPathEffect(floatArrayOf(Tokens.Shape.DISABLED_DASH_DP[0].dp.toPx(), Tokens.Shape.DISABLED_DASH_DP[1].dp.toPx()))
                val left = pad
                val right = w - pad
                if (enabled) {
                    drawRect(t.colors.redDeep, Offset(left, cy - h / 2), Size(right - left, h))
                    val a = if (ltr) left else x
                    val z = if (ltr) x else right
                    drawRect(t.colors.red, Offset(a, cy - h / 2), Size((z - a).coerceAtLeast(0f), h))
                    if (steps > 0) for (i in 0..steps + 1) {
                        val sx = HudSliderMath.xOf(i.toFloat() / (steps + 1), w, pad, ltr)
                        drawRect(t.colors.redDim, Offset(sx - b / 2, cy - h), Size(b, h * 2))
                    }
                } else {
                    drawLine(t.colors.disabled, Offset(left, cy), Offset(right, cy), h, pathEffect = dash)
                }
                val s = thumb.toPx()
                val tl = Offset(x - s / 2, cy - s / 2)
                if (!enabled) {
                    drawRect(t.colors.disabled, Offset(tl.x + b / 2, tl.y + b / 2), Size(s - b, s - b), style = Stroke(b, pathEffect = dash))
                } else {
                    if (dragging) {
                        Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
                            val off = o.dp.toPx()
                            drawRect(t.colors.cyan.copy(alpha = Tokens.Glow.ALPHA[i]), Offset(tl.x - off, tl.y - off), Size(s + 2 * off, s + 2 * off), style = Stroke(b * 2))
                        }
                    }
                    drawRect(if (dragging) t.colors.cyanBright else t.colors.cyan, tl, Size(s, s))
                    if (focused) {
                        val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
                        val o = r + b
                        drawRect(t.colors.cyanBright, Offset(tl.x - o + r / 2, tl.y - o + r / 2), Size(s + 2 * o - r, s + 2 * o - r), style = Stroke(r))
                    }
                }
            },
    )
}
