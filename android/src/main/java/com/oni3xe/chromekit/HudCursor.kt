package com.oni3xe.chromekit

/**
 * Offset for `TextLayoutResult.getCursorRect`, or null when [laidOut] is stale.
 *
 * HudTextField's block cursor reads the layout from the previous frame. Typing updates the
 * selection immediately, and `getCursorRect` throws if that offset is past the layout it is given
 * (`offset(6) is out of bounds [0, 5]` when a digit is appended to "14:00"). Ported from opsync #19.
 */
internal fun cursorOffsetForLayout(selection: Int, text: String, laidOut: String): Int? {
    if (text != laidOut) return null
    return selection.coerceIn(0, laidOut.length)
}

/**
 * [rectFor] at the caret, or null when the caret cannot be drawn this frame: the layout is stale
 * ([cursorOffsetForLayout]) or the layout still rejects the offset. `getCursorRect` throws
 * IllegalArgumentException for an offset outside its text, and a throw in a draw lambda crashes the app.
 */
internal inline fun <R : Any> cursorRectForLayout(selection: Int, text: String, laidOut: String, rectFor: (Int) -> R): R? {
    val offset = cursorOffsetForLayout(selection, text, laidOut) ?: return null
    return try {
        rectFor(offset)
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IndexOutOfBoundsException) {
        null
    }
}

/**
 * The scroll offset that brings the caret span [start]..[end] into a [viewport] that is showing
 * `offset..offset + viewport`, or null when it is already inside. The bottom (or end) of the caret wins
 * when it is taller than the viewport. Same rule as Compose's own text field scroller.
 */
internal fun scrollFollowTarget(start: Float, end: Float, offset: Float, viewport: Float): Float? {
    val visibleEnd = offset + viewport
    return when {
        end > visibleEnd -> end - viewport
        start < offset && end - start > viewport -> end - viewport
        start < offset -> start
        else -> null
    }
}

/**
 * Mirror of the horizontal scroll that a single-line `BasicTextField` applies to its text, so the block
 * caret can be drawn where the text really is. The text moves left by [offset] once it is wider than the
 * field; the caret rect that `getCursorRect` returns is in unscrolled text coordinates, which put the
 * block over the last letter (or far to the right) on a long line.
 *
 * Compose keeps this offset private. [update] repeats its rule: when the caret moved, scroll the least
 * that shows the caret ([thickness] wide, as Compose treats it); otherwise keep the offset, then keep it
 * inside 0..(content - viewport).
 */
internal class CaretScroll {
    var offset = 0f
        private set
    private var lastLeft = 0f
    private var lastTop = 0f

    fun update(caretLeft: Float, caretTop: Float, thickness: Float, viewport: Float, content: Float): Float {
        val max = (content - viewport).coerceAtLeast(0f)
        if (caretLeft != lastLeft || caretTop != lastTop) {
            scrollFollowTarget(caretLeft, caretLeft + thickness, offset, viewport)?.let { offset = it }
            lastLeft = caretLeft
            lastTop = caretTop
        }
        offset = offset.coerceIn(0f, max)
        return offset
    }
}

/** Where the block goes: it starts at the caret ([left] in unscrolled text coordinates), after the last glyph. */
internal data class CaretBlock(val x: Float, val y: Float, val width: Float, val height: Float)

internal fun caretBlock(left: Float, top: Float, height: Float, blockWidth: Float, scrollX: Float = 0f) =
    CaretBlock(left - scrollX, top, blockWidth, height)

/**
 * How far past the viewport's right edge the block may be drawn: into the field's padding, not onto
 * its frame. A caret at the end of a full line is [thickness]-visible to the scroller but the block is wider.
 */
internal fun caretOverhang(padding: Float, frame: Float): Float = (padding - frame).coerceAtLeast(0f)
