package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Test

/** The slider maths: range fraction, snapping to stops, x <-> value in both directions, keyboard steps. */
class HudSliderMathTest {
    private val unit = 0f..1f
    private val db = -15f..15f
    private val eps = 1e-4f

    @Test fun fractionIsClampedAndEmptyRangeIsZero() {
        assertEquals(0.5f, HudSliderMath.fraction(0f, db), eps)
        assertEquals(0f, HudSliderMath.fraction(-99f, db), eps)
        assertEquals(1f, HudSliderMath.fraction(99f, db), eps)
        assertEquals(0f, HudSliderMath.fraction(3f, 2f..2f), eps)
    }

    @Test fun snapWithoutStepsOnlyClamps() {
        assertEquals(0.37f, HudSliderMath.snap(0.37f, unit, 0), eps)
        assertEquals(1f, HudSliderMath.snap(4f, unit, 0), eps)
    }

    @Test fun snapWithStepsGoesToTheNearestOfStepsPlusTwoStops() {
        // steps = 3 -> stops at 0, 1/4, 1/2, 3/4, 1
        assertEquals(0.25f, HudSliderMath.snap(0.30f, unit, 3), eps)
        assertEquals(0.5f, HudSliderMath.snap(0.45f, unit, 3), eps)
        assertEquals(1f, HudSliderMath.snap(0.9f, unit, 3), eps)
        assertEquals(-15f, HudSliderMath.snap(-14f, db, 5), eps)
        assertEquals(-10f, HudSliderMath.snap(-9f, db, 5), eps)
    }

    @Test fun valueAtMapsXAcrossThePaddedTrackLeftToRight() {
        val w = 112f
        val pad = 6f
        assertEquals(0f, HudSliderMath.valueAt(0f, w, pad, true, unit, 0), eps)
        assertEquals(0f, HudSliderMath.valueAt(6f, w, pad, true, unit, 0), eps)
        assertEquals(0.5f, HudSliderMath.valueAt(56f, w, pad, true, unit, 0), eps)
        assertEquals(1f, HudSliderMath.valueAt(106f, w, pad, true, unit, 0), eps)
        assertEquals(1f, HudSliderMath.valueAt(500f, w, pad, true, unit, 0), eps)
    }

    @Test fun rtlPutsTheMinimumOnTheRight() {
        val w = 112f
        val pad = 6f
        assertEquals(1f, HudSliderMath.valueAt(6f, w, pad, false, unit, 0), eps)
        assertEquals(0f, HudSliderMath.valueAt(106f, w, pad, false, unit, 0), eps)
        assertEquals(0.5f, HudSliderMath.valueAt(56f, w, pad, false, unit, 0), eps)
    }

    @Test fun xOfIsTheInverseOfValueAtInBothDirections() {
        for (ltr in listOf(true, false)) for (f in listOf(0f, 0.2f, 0.5f, 1f)) {
            val x = HudSliderMath.xOf(f, 200f, 6f, ltr)
            assertEquals(f, HudSliderMath.valueAt(x, 200f, 6f, ltr, unit, 0), eps)
        }
    }

    @Test fun keyStepsMoveOneStopOrFivePercent() {
        assertEquals(0.55f, HudSliderMath.stepped(0.5f, unit, 0, +1), eps)
        assertEquals(0.45f, HudSliderMath.stepped(0.5f, unit, 0, -1), eps)
        assertEquals(0.75f, HudSliderMath.stepped(0.5f, unit, 3, +1), eps)
        assertEquals(0f, HudSliderMath.stepped(0f, unit, 3, -1), eps)
        assertEquals(1f, HudSliderMath.stepped(1f, unit, 0, +1), eps)
    }
}
