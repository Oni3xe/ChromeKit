package com.oni3xe.chromekit

import androidx.compose.ui.graphics.Color
import com.oni3xe.chromekit.theme.ChromekitTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** State precedence and colours of the chamfer controls: every colour is a token, disabled wins over everything. */
class HudChamferLookTest {
    private val c = ChromekitTokens.colors
    private fun look(phase: PressPhase = PressPhase.Normal, enabled: Boolean = true, selected: Boolean = false, filled: Boolean = false, accent: Color? = null) =
        hudChamferLookFor(c, phase, enabled, selected, filled, accent)

    @Test fun disabledIsDashedAndBeatsEveryOtherState() {
        for (phase in PressPhase.entries) for (sel in listOf(false, true)) for (fill in listOf(false, true)) {
            val l = look(phase, enabled = false, selected = sel, filled = fill, accent = c.cyan)
            assertTrue(l.dashed)
            assertEquals(c.disabled, l.frame)
            assertEquals(c.disabled, l.content)
            assertNull(l.glow)
        }
    }

    @Test fun pressedIsRedFillWithGlowEvenWhenSelectedOrFilled() {
        for (sel in listOf(false, true)) for (fill in listOf(false, true)) {
            val l = look(PressPhase.Pressed, selected = sel, filled = fill)
            assertEquals(c.red, l.fill)
            assertEquals(c.redBright, l.frame)
            assertEquals(c.bg, l.content)
            assertEquals(c.red, l.glow)
        }
    }

    @Test fun decayIsTheRedDeepStepOff() {
        val l = look(PressPhase.Decay)
        assertEquals(c.redDeep, l.fill)
        assertEquals(c.redDim, l.frame)
        assertNull(l.glow)
    }

    @Test fun filledIsThePrimaryAndTakesTheAccent() {
        assertEquals(c.red, look(filled = true).fill)
        assertEquals(c.bg, look(filled = true).content)
        assertEquals(c.cyan, look(filled = true, accent = c.cyan).fill)
        assertTrue(look(filled = true).glow != null)
    }

    @Test fun selectedIsCyanOnCyanDeepAndNormalIsTheDimRedFrame() {
        val s = look(selected = true)
        assertEquals(c.cyan, s.content)
        assertEquals(c.cyanDeep, s.fill)
        assertEquals(c.cyan, s.frame)
        val n = look()
        assertEquals(c.red, n.content)
        assertEquals(c.redDim, n.frame)
        assertFalse(n.dashed)
        assertEquals(c.cyan.copy(alpha = 0.75f), look(accent = c.cyan).frame)
    }
}
