package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Layout standard v2: Back leaves at once when clean and asks when the page was edited. */
class HudBackGuardTest {
    @Test fun cleanBackLeavesAtOnce() {
        var left = 0
        val g = HudBackGuard({ false }, { left++ })
        g.request()
        assertEquals(1, left)
        assertFalse(g.confirming)
    }

    @Test fun dirtyBackAsksFirst() {
        var left = 0
        val g = HudBackGuard({ true }, { left++ })
        g.request()
        assertEquals(0, left)
        assertTrue(g.confirming)
    }

    @Test fun confirmLeavesOnceAndDismissStays() {
        var left = 0
        val g = HudBackGuard({ true }, { left++ })
        g.request(); g.dismiss()
        assertEquals(0, left); assertFalse(g.confirming)
        g.request(); g.confirm(); g.confirm()
        assertEquals(1, left); assertFalse(g.confirming)
    }

    @Test fun repeatedRequestDoesNotStack() {
        var left = 0
        val g = HudBackGuard({ true }, { left++ })
        g.request(); g.request(); g.request()
        assertTrue(g.confirming)
        g.confirm()
        assertEquals(1, left)
    }

    @Test fun confirmWithoutAskingDoesNothing() {
        var left = 0
        val g = HudBackGuard({ true }, { left++ })
        g.confirm()
        assertEquals(0, left)
    }

    @Test fun editsAreReadWhenAsked() {
        var dirty = false
        var left = 0
        val g = HudBackGuard({ dirty }, { left++ })
        dirty = true; g.request(); assertTrue(g.confirming); g.dismiss()
        dirty = false; g.request()
        assertEquals(1, left)
    }
}
