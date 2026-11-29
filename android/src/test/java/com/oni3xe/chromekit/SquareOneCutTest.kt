package com.oni3xe.chromekit

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** The end segments of a segmented strip keep one of the group's two opposing cuts. */
class SquareOneCutTest {
    private val w = 100f
    private val h = 40f
    private val c = 6f

    @Test fun ltrKeepsTopStart() = assertArrayEquals(
        floatArrayOf(c, 0f, w, 0f, w, h, 0f, h, 0f, c),
        squareOneCut(opposingChamferOutline(w, h, c, 0f, true), w, h, keepTop = true, ltr = true), 0f,
    )

    @Test fun ltrKeepsBottomEnd() = assertArrayEquals(
        floatArrayOf(0f, 0f, w, 0f, w, h - c, w - c, h, 0f, h),
        squareOneCut(opposingChamferOutline(w, h, c, 0f, true), w, h, keepTop = false, ltr = true), 0f,
    )

    @Test fun rtlKeepsTopStart() = assertArrayEquals(
        floatArrayOf(0f, 0f, w - c, 0f, w, c, w, h, 0f, h),
        squareOneCut(opposingChamferOutline(w, h, c, 0f, false), w, h, keepTop = true, ltr = false), 0f,
    )

    @Test fun rtlKeepsBottomEnd() = assertArrayEquals(
        floatArrayOf(0f, 0f, w, 0f, w, h, c, h, 0f, h - c),
        squareOneCut(opposingChamferOutline(w, h, c, 0f, false), w, h, keepTop = false, ltr = false), 0f,
    )

    @Test fun noCutIsUnchanged() {
        val p = opposingChamferOutline(w, h, 0f, 0f, true)
        assertArrayEquals(p, squareOneCut(p, w, h, keepTop = true, ltr = true), 0f)
    }

    @Test fun onlySegmentHasBothOuterCuts() {
        assertArrayEquals(opposingChamferOutline(w, h, c, 0f, true), segmentOutline(w, h, c, SegmentPlace.Only, true), 0f)
    }

    @Test fun middleSegmentIsSquare() {
        assertArrayEquals(floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), segmentOutline(w, h, c, SegmentPlace.Middle, true), 0f)
        assertArrayEquals(floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), segmentOutline(w, h, c, SegmentPlace.Middle, false), 0f)
    }

    @Test fun firstSegmentKeepsOnlyTheTopStartCut() {
        assertArrayEquals(
            squareOneCut(opposingChamferOutline(w, h, c, 0f, true), w, h, keepTop = true, ltr = true),
            segmentOutline(w, h, c, SegmentPlace.First, true), 0f,
        )
        assertArrayEquals(
            squareOneCut(opposingChamferOutline(w, h, c, 0f, false), w, h, keepTop = true, ltr = false),
            segmentOutline(w, h, c, SegmentPlace.First, false), 0f,
        )
    }

    @Test fun lastSegmentKeepsOnlyTheBottomEndCut() {
        assertArrayEquals(
            squareOneCut(opposingChamferOutline(w, h, c, 0f, true), w, h, keepTop = false, ltr = true),
            segmentOutline(w, h, c, SegmentPlace.Last, true), 0f,
        )
        assertArrayEquals(
            squareOneCut(opposingChamferOutline(w, h, c, 0f, false), w, h, keepTop = false, ltr = false),
            segmentOutline(w, h, c, SegmentPlace.Last, false), 0f,
        )
    }

    @Test fun placeFollowsIndex() {
        assertEquals(SegmentPlace.Only, segmentPlace(0, 1))
        assertEquals(SegmentPlace.First, segmentPlace(0, 3))
        assertEquals(SegmentPlace.Middle, segmentPlace(1, 3))
        assertEquals(SegmentPlace.Last, segmentPlace(2, 3))
    }
}
