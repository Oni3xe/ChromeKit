package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Caret position math for HudTextField's block cursor. Regression: the block was drawn in unscrolled
 * text coordinates, so a scrolled field put it over the last letter (single line) or under the frame
 * (multi-line after Enter past [maxLines]).
 */
class HudCaretPositionTest {
    // --- where the block goes ---------------------------------------------------------------------------

    @Test fun blockStartsAtTheCaretSoItNeverCoversTheLastLetter() {
        // "Hello" laid out 40px wide: the caret after the last letter is at x = 40; the block begins there.
        val b = caretBlock(left = 40f, top = 0f, height = 20f, blockWidth = 9f)
        assertEquals(40f, b.x, 0f)
        assertEquals(9f, b.width, 0f)
        assertEquals(20f, b.height, 0f)
    }

    @Test fun emptyFieldCaretIsAtTheStart() {
        assertEquals(0f, caretBlock(0f, 0f, 20f, 9f).x, 0f)
    }

    @Test fun caretAfterEnterIsOnTheNewLineAtTheStart() {
        // "Hi\n" is two 20px lines: the caret rect is the empty second line.
        val b = caretBlock(left = 0f, top = 20f, height = 20f, blockWidth = 9f)
        assertEquals(0f, b.x, 0f)
        assertEquals(20f, b.y, 0f)
    }

    @Test fun midTextCaretIsAtItsOwnOffset() {
        assertEquals(17f, caretBlock(left = 17f, top = 0f, height = 20f, blockWidth = 9f).x, 0f)
    }

    @Test fun scrolledSingleLineBlockIsShiftedByTheScroll() {
        // Text 300px wide in a 100px field, caret at the end, scrolled to 202 (caret + 2dp thickness visible).
        val b = caretBlock(left = 300f, top = 0f, height = 20f, blockWidth = 9f, scrollX = 202f)
        assertEquals(98f, b.x, 0f)
    }

    @Test fun overhangIsThePaddingLessTheFrame() {
        assertEquals(6f, caretOverhang(padding = 8f, frame = 2f), 0f)
        assertEquals(0f, caretOverhang(padding = 1f, frame = 2f), 0f)
    }

    // --- following the caret ----------------------------------------------------------------------------

    @Test fun caretBelowTheViewportScrollsItIntoView() {
        // Four 20px lines visible (viewport 80), caret on line 5 (top 80, bottom 100).
        assertEquals(20f, scrollFollowTarget(start = 80f, end = 100f, offset = 0f, viewport = 80f)!!, 0f)
    }

    @Test fun caretAboveTheViewportScrollsBackUp() {
        assertEquals(20f, scrollFollowTarget(start = 20f, end = 40f, offset = 60f, viewport = 80f)!!, 0f)
    }

    @Test fun caretInsideTheViewportKeepsTheScroll() {
        assertNull(scrollFollowTarget(start = 40f, end = 60f, offset = 20f, viewport = 80f))
    }

    @Test fun caretTallerThanTheViewportShowsItsBottom() {
        assertEquals(10f, scrollFollowTarget(start = 0f, end = 30f, offset = 20f, viewport = 20f)!!, 0f)
    }

    // --- single-line scroll mirror ----------------------------------------------------------------------

    @Test fun shortTextNeverScrolls() {
        val s = CaretScroll()
        assertEquals(0f, s.update(caretLeft = 40f, caretTop = 0f, thickness = 2f, viewport = 100f, content = 100f), 0f)
    }

    @Test fun typingPastTheEdgeScrollsSoTheCaretStaysVisible() {
        val s = CaretScroll()
        var x = 0f
        for (i in 1..40) {
            val caret = i * 8f
            x = s.update(caret, 0f, 2f, 100f, maxOf(100f, caret))
            // The scroll never passes the text width, so at the very end the caret sits on the edge.
            assertTrue("caret visible at $i", caret - x >= 0f && caret - x <= 100f)
        }
        assertEquals(40 * 8f - 100f, x, 0f)
    }

    @Test fun movingTheCaretHomeScrollsBackToTheStart() {
        val s = CaretScroll()
        s.update(320f, 0f, 2f, 100f, 320f)
        assertEquals(0f, s.update(0f, 0f, 2f, 100f, 320f), 0f)
    }

    @Test fun movingTheCaretInsideTheVisibleTextKeepsTheScroll() {
        val s = CaretScroll()
        val end = s.update(320f, 0f, 2f, 100f, 320f)
        assertEquals(end, s.update(end + 30f, 0f, 2f, 100f, 320f), 0f)
    }

    @Test fun deletingTextClampsTheScrollToTheNewWidth() {
        val s = CaretScroll()
        s.update(320f, 0f, 2f, 100f, 320f)
        assertEquals(0f, s.update(60f, 0f, 2f, 100f, 100f), 0f)
    }

    // --- never reintroduce the stale-layout crash -------------------------------------------------------

    @Test fun staleLayoutAsksForNoRect() {
        var asked = false
        assertNull(cursorRectForLayout(selection = 6, text = "14:001", laidOut = "14:00") { asked = true; it })
        assertFalse("getCursorRect must not be called on a stale layout", asked)
    }

    @Test fun outOfRangeSelectionIsClampedBeforeTheLayoutIsAsked() {
        assertEquals(5, cursorRectForLayout(selection = 99, text = "14:00", laidOut = "14:00") { it })
        assertEquals(0, cursorRectForLayout(selection = -3, text = "14:00", laidOut = "14:00") { it })
    }

    @Test fun aLayoutThatStillRejectsTheOffsetIsSkippedNotThrown() {
        assertNull(cursorRectForLayout(selection = 2, text = "ab", laidOut = "ab") { throw IllegalArgumentException("offset($it) is out of bounds [0, 1]") })
        assertNull(cursorRectForLayout(selection = 2, text = "ab", laidOut = "ab") { throw IndexOutOfBoundsException() })
    }

    @Test fun emptyFieldHasARect() {
        assertNotNull(cursorRectForLayout(selection = 0, text = "", laidOut = "") { it })
    }

    @Test fun textFieldOnlyReadsTheCaretThroughTheGuard() {
        val src = listOf(File("src/main/java/com/oni3xe/chromekit/Hud.kt"), File("android/src/main/java/com/oni3xe/chromekit/Hud.kt"))
            .first { it.exists() }.readText()
        val field = src.substringAfter("fun HudTextField(").substringBefore("private fun rememberBlink")
        val calls = Regex("""getCursorRect\(""").findAll(field).count()
        val guarded = Regex("""cursorRectForLayout\(""").findAll(field).count()
        assertTrue("every getCursorRect in HudTextField sits inside cursorRectForLayout", calls > 0 && calls == guarded)
    }
}
