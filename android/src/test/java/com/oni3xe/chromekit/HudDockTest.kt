package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Layout standard v2: the dock count rule and its size scaling. Pure functions, no Robolectric. */
class HudDockTest {
    @Test fun countIsOneToThree() {
        assertEquals(3, HUD_DOCK_MAX)
        for (ok in 1..3) requireHudDockCount(ok)
        for (bad in listOf(0, 4, 5, 6, -1)) {
            val e = runCatching { requireHudDockCount(bad) }.exceptionOrNull()
            assertTrue("$bad: $e", e is IllegalArgumentException)
            assertTrue(e!!.message!!.contains("got $bad"))
        }
    }

    @Test fun widthsFillTheScreenMinusGuttersAndGaps() {
        for (count in 1..3) for (w in listOf(320f, 360f, 411f, 600f)) {
            val m = hudDockMetrics(count, w)
            val total = m.buttonWidthDp * count + (count - 1) * Tokens.Layout.ACTION_GAP_DP + 2 * Tokens.Layout.ACTION_GUTTER_DP
            assertEquals("count $count width $w", w, total, 0.001f)
        }
    }

    @Test fun heightScalesWithWidthAndStaysAStrip() {
        var last = Float.MAX_VALUE
        for (count in 1..3) {
            val m = hudDockMetrics(count, 360f)
            assertTrue("$count: ${m.heightDp}", m.heightDp in HUD_DOCK_HEIGHT_MIN_DP..HUD_DOCK_HEIGHT_MAX_DP)
            assertTrue("never taller as buttons get narrower", m.heightDp <= last)
            last = m.heightDp
            assertTrue("a strip, not a box", m.buttonWidthDp / m.heightDp >= 1.2f)
            assertTrue("touch target", m.touchHeightDp >= Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP)
        }
    }

    @Test fun phoneNumbersAt360() {
        val two = hudDockMetrics(2, 360f)
        assertEquals(164f, two.buttonWidthDp, 0.001f)
        assertEquals(49.2f, two.heightDp, 0.001f)
        assertEquals(HudDockLabel.Full, two.label)
        val three = hudDockMetrics(3, 360f)
        assertEquals(40f, three.heightDp, 0f)
        assertEquals(HudDockLabel.Full, three.label)
        // a narrow phone: three buttons drop to the bare-label tier
        assertEquals(HudDockLabel.Short, hudDockMetrics(3, 320f).label)
        for (count in 1..3) assertTrue(hudDockMetrics(count, 720f).heightDp <= HUD_DOCK_HEIGHT_MAX_DP)
    }

    @Test fun labelTiersSwitchAtTheSlotTokens() {
        // width where one button is exactly ACTION_SLOT / MENU_SLOT wide, 2 buttons
        fun screen(button: Int) = (2 * button + Tokens.Layout.ACTION_GAP_DP + 2 * Tokens.Layout.ACTION_GUTTER_DP).toFloat()
        assertEquals(HudDockLabel.Full, hudDockMetrics(2, screen(Tokens.Layout.ACTION_SLOT_DP)).label)
        assertEquals(HudDockLabel.Short, hudDockMetrics(2, screen(Tokens.Layout.ACTION_SLOT_DP) - 1f).label)
        assertEquals(HudDockLabel.Short, hudDockMetrics(2, screen(Tokens.Layout.MENU_SLOT_DP)).label)
        assertEquals(HudDockLabel.Tight, hudDockMetrics(2, screen(Tokens.Layout.MENU_SLOT_DP) - 1f).label)
    }

    @Test fun cancelIsRetired() {
        for (label in listOf("Cancel", "cancel", " CANCEL ")) {
            val e = runCatching { requireNoCancel(label) }.exceptionOrNull()
            assertTrue(label, e is IllegalArgumentException)
            assertTrue(e!!.message!!.contains("Back"))
        }
        requireNoCancel("Back")
        requireNoCancel("Cancel order") // only the bare word is the retired pattern
    }

    @Test fun editDockOrderIsFixed() {
        assertEquals(listOf("Delete", "Save", "Back"), hudEditDockLabels(hasDelete = true))
        assertEquals(listOf("Save", "Back"), hudEditDockLabels(hasDelete = false))
        assertEquals("Back", hudEditDockLabels(true).last())
        assertEquals("Back", hudEditDockLabels(false).last())
    }

    @Test fun slotsAreFixedLeftToRight() {
        // 1 button: just the end button
        assertEquals(listOf(HudDockSlot.End), hudDockSlots(hasPrimary = false, hasSecondary = false))
        // 2 buttons: primary LEFT, end RIGHT
        assertEquals(listOf(HudDockSlot.Primary, HudDockSlot.End), hudDockSlots(true, false))
        // 3 buttons: secondary LEFT, primary CENTER, end RIGHT
        assertEquals(listOf(HudDockSlot.Secondary, HudDockSlot.Primary, HudDockSlot.End), hudDockSlots(true, true))
        for (p in listOf(false, true)) for (sec in listOf(false, true)) {
            if (sec && !p) continue
            val slots = hudDockSlots(p, sec)
            assertEquals("the far-right slot is always the end", HudDockSlot.End, slots.last())
            assertTrue(slots.size <= HUD_DOCK_MAX)
            assertEquals(1, slots.count { it == HudDockSlot.End })
        }
    }

    @Test fun secondaryNeedsAPrimary() {
        val e = runCatching { hudDockSlots(hasPrimary = false, hasSecondary = true) }.exceptionOrNull()
        assertTrue(e is IllegalArgumentException)
    }

    @Test fun backAndMoreAreNotActions() {
        for (label in listOf("Back", "back", " BACK ", "More", "MORE")) {
            val e = runCatching { requireNotReserved(label) }.exceptionOrNull()
            assertTrue(label, e is IllegalArgumentException)
            assertTrue(e!!.message!!.contains("far-right"))
        }
        requireNotReserved("Backup")
        requireNotReserved("Create")
    }

    @Test fun theEndButtonIsBackOrMore() {
        assertEquals("More", HudDockEnd.More {}.label())
        assertEquals("Back", HudDockEnd.Back(HudBackGuard({ false }, {})).label())
    }

    @Test fun metricsRejectBadCounts() {
        try { hudDockMetrics(0, 360f); fail() } catch (_: IllegalArgumentException) {}
        try { hudDockMetrics(4, 360f); fail() } catch (_: IllegalArgumentException) {}
    }
}
