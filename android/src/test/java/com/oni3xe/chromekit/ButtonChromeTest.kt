package com.oni3xe.chromekit

import com.oni3xe.chromekit.theme.ButtonSize
import com.oni3xe.chromekit.theme.ButtonStyle
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ids, the Classic face, and the tab/button heights each style and size resolve to. */
class ButtonChromeTest {
    @Test fun idsRoundTripAndUnknownIsTheKitDefault() {
        for (style in ButtonStyle.entries) assertEquals(style, ButtonStyle.fromId(style.id))
        for (size in ButtonSize.entries) assertEquals(size, ButtonSize.fromId(size.id))
        assertEquals("classic", ButtonStyle.Classic.id)
        assertEquals("terminal", ButtonStyle.Terminal.id)
        assertEquals("segmented", ButtonStyle.Segmented.id)
        assertEquals("regular", ButtonSize.Regular.id)
        assertEquals("compact", ButtonSize.Compact.id)
        for (bad in listOf(null, "", " ", "Classic", "CLASSIC", "neon", "chamfer", "bracket", "glass", "icon")) {
            assertEquals(bad.toString(), ButtonStyle.Classic, ButtonStyle.fromId(bad))
        }
        for (bad in listOf(null, "", "Regular", "REGULAR", "small")) {
            assertEquals(bad.toString(), ButtonSize.Regular, ButtonSize.fromId(bad))
        }
    }

    @Test fun classicFaceIsTheCurrentBracketLabel() {
        assertEquals("[ RUN ]", buttonLabel("run"))
        assertEquals(buttonLabel("run"), buttonFace(ButtonStyle.Classic, "run"))
        assertEquals("> RUN", buttonFace(ButtonStyle.Terminal, "run"))
        assertEquals("RUN", buttonFace(ButtonStyle.Segmented, "Run"))
        assertEquals("ALL", tabFace(ButtonStyle.Classic, "all"))
        assertEquals("> ALL", tabFace(ButtonStyle.Terminal, "all"))
        assertEquals("ALL", tabFace(ButtonStyle.Segmented, "all"))
    }

    @Test fun classicRegularHeightsAreTheCurrentTokens() {
        assertEquals(Tokens.Layout.BUTTON_VISUAL_HEIGHT_DP.dp, buttonVisualHeight(ButtonSize.Regular))
        assertEquals(Tokens.Layout.BUTTON_PADDING_H_DP.dp, buttonPaddingH(ButtonSize.Regular))
        assertEquals(Tokens.Shape.CHAMFER_DP.dp, chromeCut(ButtonSize.Regular))
        assertEquals(Tokens.Layout.TAB_VISUAL_HEIGHT_DP.dp, tabVisualHeight(ButtonStyle.Classic, ButtonSize.Regular))
        assertEquals(Tokens.Layout.TAB_TOUCH_HEIGHT_DP.dp, tabLayoutHeight(ButtonStyle.Classic, ButtonSize.Regular))
    }

    @Test fun compactShrinksAndTerminalAndSegmentedRegularGrow() {
        val classic = tabVisualHeight(ButtonStyle.Classic, ButtonSize.Regular)
        for (style in ButtonStyle.entries) {
            val regular = tabVisualHeight(style, ButtonSize.Regular)
            val compact = tabVisualHeight(style, ButtonSize.Compact)
            assertTrue("$style compact $compact vs regular $regular", compact < regular)
            assertEquals(buttonVisualHeight(ButtonSize.Compact), compact)
            assertTrue(buttonVisualHeight(ButtonSize.Compact) < buttonVisualHeight(ButtonSize.Regular))
            assertTrue(buttonPaddingH(ButtonSize.Compact) < buttonPaddingH(ButtonSize.Regular))
            assertTrue(chromeCut(ButtonSize.Compact) < chromeCut(ButtonSize.Regular))
            if (style != ButtonStyle.Classic) assertTrue("$style should grow past the classic tab", regular > classic)
        }
        assertEquals(buttonVisualHeight(ButtonSize.Regular), tabVisualHeight(ButtonStyle.Terminal, ButtonSize.Regular))
        assertEquals(buttonVisualHeight(ButtonSize.Regular), tabVisualHeight(ButtonStyle.Segmented, ButtonSize.Regular))
    }

    @Test fun tabSlotIsTheTouchTargetUnlessTheChromeIsTaller() {
        val touch = Tokens.Layout.TAB_TOUCH_HEIGHT_DP.dp
        for (style in ButtonStyle.entries) for (size in ButtonSize.entries) {
            val visual = tabVisualHeight(style, size)
            assertEquals(maxOf(touch, visual), tabLayoutHeight(style, size))
            // Today's chrome is shorter than the touch target, so the slot stays 48dp.
            assertTrue(visual < touch)
            assertEquals(touch, tabLayoutHeight(style, size))
        }
    }
}
