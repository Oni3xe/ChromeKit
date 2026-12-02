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

    // ---- 1.5.1: a dock label always fits -----------------------------------------------------------

    /** Header text 9dp a letter, label text 7dp a letter. */
    private val fake: (String, Boolean) -> Float = { t, header -> t.length * (if (header) 9f else 7f) }

    @Test fun aBracketedLabelThatFitsStaysBracketed() {
        val f = hudDockFace("Create", null, 164f, HudDockLabel.Full, fake) // [ CREATE ] = 10 letters = 90
        assertEquals("[ CREATE ]", f.text)
        assertEquals(1f, f.scale, 0f)
    }

    @Test fun aBracketedLabelThatClipsFallsBackToTheBareLabel() {
        // 107dp card (3 buttons at 360dp): 107 - 4 - 24 - 1 = 78 < 90, bare CREATE = 42 fits at 8dp padding
        val f = hudDockFace("Create", null, 107f, HudDockLabel.Full, fake)
        assertEquals("CREATE", f.text)
        assertEquals(HudDockLabel.Short, f.tier)
        assertEquals(1f, f.scale, 0f)
    }

    @Test fun theShortLabelIsNextAndThenTheTextIsScaled() {
        val short = hudDockFace("Synchronise", "Sync", 70f, HudDockLabel.Tight, fake) // 70-4-8-1 = 57; SYNC 28
        assertEquals("SYNC", short.text)
        val scaled = hudDockFace("Synchronise", null, 70f, HudDockLabel.Tight, fake) // SYNCHRONISE 77 > 57
        assertEquals("SYNCHRONISE", scaled.text)
        assertEquals(57f / 77f * HUD_DOCK_SCALE_SAFETY, scaled.scale, 0.001f)
    }

    @Test fun theCardsOfOneDockShareATier() {
        // at 107dp [ CREATE ] clips (90 > 78) but [ SET ] (45) and [ MORE ] (54) fit: all three go bare together
        val faces = hudDockFaces(listOf("Set" to null, "Create" to null, "More" to null), 107f, HudDockLabel.Full, fake)
        assertEquals(listOf("SET", "CREATE", "MORE"), faces.map { it.text })
        assertTrue(faces.all { it.tier == HudDockLabel.Short })
        // when everything fits they all stay bracketed
        val roomy = hudDockFaces(listOf("Save" to null, "Back" to null), 164f, HudDockLabel.Full, fake)
        assertEquals(listOf("[ SAVE ]", "[ BACK ]"), roomy.map { it.text })
    }

    @Test fun cardsOfOneDockShareTheSmallestScale() {
        val faces = hudDockFaces(listOf("Synchronise" to null, "Go" to null), 70f, HudDockLabel.Tight, fake)
        assertEquals(faces[0].scale, faces[1].scale, 0f)
        assertTrue(faces[0].scale < 1f)
    }

    @Test fun scalingStopsAtTheFloor() {
        val f = hudDockFace("Extraordinarily", null, 40f, HudDockLabel.Tight, fake)
        assertEquals(HUD_DOCK_MIN_TEXT_SCALE, f.scale, 0f)
    }

    @Test fun theMetricsTierIsTheStartingPoint() {
        // a card the metrics call Short never tries the bracketed label first
        assertEquals("CREATE", hudDockFace("Create", null, 90f, HudDockLabel.Short, fake).text)
    }

    @Test fun everyStandardLabelFitsEveryWidthWithoutClipping() {
        val labels = listOf("Create", "Search", "Save", "Delete", "Back", "More", "Set", "Start", "Play", "Connect")
        for (count in 1..3) for (w in 280..480 step 8) {
            val m = hudDockMetrics(count, w.toFloat())
            for (l in labels) {
                val f = hudDockFace(l, null, m.buttonWidthDp, m.label, fake)
                val room = m.buttonWidthDp - 4 - 2 * f.padDp - HUD_DOCK_LABEL_SLACK_DP
                val need = fake(f.text, f.header) * f.scale
                assertTrue("$l at $count x ${w}dp: needs $need of $room", need <= room + 0.01f || f.scale == HUD_DOCK_MIN_TEXT_SCALE)
            }
        }
    }

    // ---- 1.5.1: the More menu -----------------------------------------------------------------------

    @Test fun theMenuOpensAboveTheAnchorRightAligned() {
        val o = hudMoreMenuOffset(
            androidx.compose.ui.unit.IntRect(200, 900, 340, 948), androidx.compose.ui.unit.IntSize(360, 1000),
            androidx.compose.ui.unit.IntSize(180, 200), 8,
        )
        assertEquals(160, o.x) // 340 - 180
        assertEquals(900 - 200 - 8, o.y)
    }

    @Test fun theMenuStaysInsideTheWindow() {
        val left = hudMoreMenuOffset(
            androidx.compose.ui.unit.IntRect(0, 900, 60, 948), androidx.compose.ui.unit.IntSize(360, 1000),
            androidx.compose.ui.unit.IntSize(180, 200), 8,
        )
        assertEquals(0, left.x)
        val tall = hudMoreMenuOffset(
            androidx.compose.ui.unit.IntRect(200, 100, 340, 148), androidx.compose.ui.unit.IntSize(360, 1000),
            androidx.compose.ui.unit.IntSize(180, 360), 8,
        )
        assertEquals(0, tall.y)
        val wideMenu = hudMoreMenuOffset(
            androidx.compose.ui.unit.IntRect(300, 900, 400, 948), androidx.compose.ui.unit.IntSize(360, 1000),
            androidx.compose.ui.unit.IntSize(180, 200), 8,
        )
        assertEquals(180, wideMenu.x)
    }

    @Test fun moreMenuIsAnEndKindAndLabelsMore() {
        assertEquals("More", HudDockEnd.MoreMenu(listOf(HudMoreItem("Import", {}))).label())
        val item = HudMoreItem("Sync", {}, enabled = false, contentDescription = "Sync now")
        assertEquals("Sync now", item.contentDescription)
        assertTrue(!item.enabled)
    }
}
