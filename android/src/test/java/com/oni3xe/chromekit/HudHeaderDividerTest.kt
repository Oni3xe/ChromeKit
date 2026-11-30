package com.oni3xe.chromekit

import com.oni3xe.chromekit.theme.ChromekitThemes
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** Burst steps, the idle scan line, the 1dp frame line, and secondary glitch colour. */
class HudHeaderDividerTest {
    @Test fun burstIsFourStepsOfFortyMilliseconds() {
        assertEquals(4, HudGlitchMath.STEPS)
        assertEquals(40L, HudGlitchMath.STEP_MS)
        assertEquals(160L, HudGlitchMath.STEPS * HudGlitchMath.STEP_MS)
        assertEquals(4, HudGlitchMath.BANDS)
        assertEquals(1.6f, HudGlitchMath.GHOST_SHIFT, 0f)
        assertEquals(0.7f, HudGlitchMath.GHOST_ALPHA, 0f)
    }

    @Test fun shiftAndTearMatchTheMapBurst() {
        assertEquals(-4f, HudGlitchMath.shiftDp(0, 0f), 0f)
        assertEquals(4f, HudGlitchMath.shiftDp(0, 1f), 0f)
        assertEquals(0f, HudGlitchMath.shiftDp(0, 0.5f), 0f)
        assertEquals(-2.5f, HudGlitchMath.shiftDp(1, 0f), 0f)
        assertEquals(2.5f, HudGlitchMath.bandShiftDp(3, 1f), 0f)
        assertEquals(0.35f, HudGlitchMath.tearFraction(0, 0.35f), 0f)
        assertEquals(-1f, HudGlitchMath.tearFraction(1, 0.35f), 0f)
        assertEquals(0.8f, HudGlitchMath.tearFraction(2, 0.8f), 0f)
        assertEquals(6, HudGlitchMath.scanStepPx(2f))
        assertEquals(0.22f, HudGlitchMath.SCAN_ALPHA, 0f)
    }

    @Test fun ambientLineNeverShiftsOrSplits() {
        val idle = HudGlitch()
        idle.ambient = 0.42f
        assertEquals(0.42f, idle.ambient, 0f)
        assertFalse(idle.bursting)
        assertFalse(idle.active)
        assertEquals(0, idle.pulses)
        assertEquals(0, idle.bursts)
        assertEquals(0f, idle.dx, 0f)
        assertEquals(-1f, idle.tear, 0f)
        assertTrue(idle.shifts.all { it == 0f })
        assertEquals(1.5f, HudGlitchMath.TEAR_HEIGHT_DP, 0f)
        assertEquals(0.55f, HudGlitchMath.TEAR_ALPHA, 0f)
        assertEquals(9_000L, HudGlitchMath.AMBIENT_MIN_MS)
        assertEquals(24_000L, HudGlitchMath.AMBIENT_MAX_MS)
        assertEquals(48f, HudGlitchMath.ambientTopPx(0.5f, 100f, 4f), 0f)
    }

    @Test fun ambientSweepClearsWithoutABurst() = runBlocking {
        val g = HudGlitch()
        g.sweepAmbient()
        assertEquals(-1f, g.ambient, 0f)
        assertEquals(0f, g.dx, 0f)
        assertEquals(-1f, g.tear, 0f)
        assertTrue(g.shifts.all { it == 0f })
        assertEquals(0, g.bursts)
        assertFalse(g.bursting)
    }

    @Test fun fullBurstOnlyAfterAPulseNotTheAmbientTimer() {
        val idle = HudGlitch()
        assertEquals(0, idle.pulses)
        assertEquals(0, idle.bursts)
        val src = sequenceOf(
            File("src/main/java/com/oni3xe/chromekit/HudHeaderDivider.kt"),
            File("android/src/main/java/com/oni3xe/chromekit/HudHeaderDivider.kt"),
        ).first { it.isFile }.readText()
        val ambient = src.substringAfter("// Ambient scan line only").substringBefore("LaunchedEffect(enabled, g.pulses)")
        assertTrue(ambient.contains("nextLong"))
        assertTrue(ambient.contains("sweepAmbient"))
        assertFalse(ambient.contains("g.burst"))
        val burst = src.substringAfter("LaunchedEffect(enabled, g.pulses)")
        assertTrue(burst.contains("g.pulses == 0"))
        assertTrue(burst.contains("g.burst()"))
    }

    @Test fun burstClearsTheShiftWhenItFinishes() = runBlocking {
        val g = HudGlitch()
        g.burst(Random(1))
        assertEquals(1, g.bursts)
        assertEquals(0f, g.dx, 0f)
        assertEquals(-1f, g.tear, 0f)
        assertTrue(g.shifts.all { it == 0f })
        assertFalse(g.active)
    }

    @Test fun lineIsOneDpFrameColorAndGlitchIsSecondaryInEveryTheme() {
        assertEquals(1f, Tokens.Shape.BORDER_DP, 0f)
        assertEquals(Tokens.Shape.BORDER_DP, HudGlitchMath.LINE_DP, 0f)
        assertTrue(ChromekitThemes.all.isNotEmpty())
        for (theme in ChromekitThemes.all) for (shadow in listOf(false, true)) {
            val tokens = theme.tokens(glass = false, shadow = shadow)
            val frame = if (tokens.shadow != null) tokens.colors.red else tokens.colors.redDim
            assertEquals("${theme.id} shadow=$shadow line", frame, hudFrameColor(tokens))
            assertEquals("${theme.id} glitch", tokens.colors.cyan, hudHeaderGlitchColor(tokens))
        }
    }
}
