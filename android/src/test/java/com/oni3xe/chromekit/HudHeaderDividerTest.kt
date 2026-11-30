package com.oni3xe.chromekit

import com.oni3xe.chromekit.theme.ChromekitThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Timing and geometry from cybr-map ui/Fx.kt, and the frame/secondary colour rule. */
class HudHeaderDividerTest {
    @Test fun scanStepMatchesTheMapTile() {
        assertEquals(6, HudHeaderDividerMath.scanStepPx(2f))
        assertEquals(3, HudHeaderDividerMath.scanStepPx(1f))
        assertEquals(2, HudHeaderDividerMath.scanStepPx(0.1f))
        assertEquals(HudHeaderDividerMath.SCAN_ALPHA, 0.22f, 0f)
        assertEquals(HudHeaderDividerMath.SCAN_PERIOD_DP, 3f, 0f)
    }

    @Test fun burstIsFourStepsOfFortyMilliseconds() {
        assertEquals(4, HudHeaderDividerMath.STEPS)
        assertEquals(40L, HudHeaderDividerMath.STEP_MS)
        assertEquals(160L, HudHeaderDividerMath.STEPS * HudHeaderDividerMath.STEP_MS)
        assertEquals(9_000L, HudHeaderDividerMath.INTERVAL_MIN_MS)
        assertEquals(24_000L, HudHeaderDividerMath.INTERVAL_MAX_MS)
        assertTrue(HudHeaderDividerMath.INTERVAL_MIN_MS < HudHeaderDividerMath.INTERVAL_MAX_MS)
    }

    @Test fun shiftAndTearMatchTheMapBurst() {
        assertEquals(-4f, HudHeaderDividerMath.shiftDp(0, 0f), 0f)
        assertEquals(4f, HudHeaderDividerMath.shiftDp(0, 1f), 0f)
        assertEquals(0f, HudHeaderDividerMath.shiftDp(0, 0.5f), 0f)
        assertEquals(-2.5f, HudHeaderDividerMath.shiftDp(1, 0f), 0f)
        assertEquals(2.5f, HudHeaderDividerMath.shiftDp(3, 1f), 0f)
        assertEquals(0.35f, HudHeaderDividerMath.tearFraction(0, 0.35f), 0f)
        assertEquals(-1f, HudHeaderDividerMath.tearFraction(1, 0.35f), 0f)
        assertEquals(0.8f, HudHeaderDividerMath.tearFraction(2, 0.8f), 0f)
        assertEquals(20f, HudHeaderDividerMath.tearTopPx(0.5f, 48f, 8f), 0f)
        assertEquals(HudHeaderDividerMath.TEAR_HEIGHT_DP, 1.5f, 0f)
        assertEquals(HudHeaderDividerMath.TEAR_ALPHA, 0.55f, 0f)
        assertEquals(HudHeaderDividerMath.TEAR_GHOST_ALPHA, 0.35f, 0f)
        assertEquals(HudHeaderDividerMath.TEAR_GHOST_X, 0.15f, 0f)
        assertEquals(HudHeaderDividerMath.TEAR_GHOST_W, 0.5f, 0f)
    }

    @Test fun lineIsTheFrameColorAndGlitchIsSecondaryInEveryTheme() {
        assertTrue(ChromekitThemes.all.isNotEmpty())
        for (theme in ChromekitThemes.all) for (shadow in listOf(false, true)) {
            val tokens = theme.tokens(glass = false, shadow = shadow)
            val frame = if (tokens.shadow != null) tokens.colors.red else tokens.colors.redDim
            assertEquals("${theme.id} shadow=$shadow line", frame, hudFrameColor(tokens))
            assertEquals("${theme.id} glitch", tokens.colors.cyan, hudHeaderGlitchColor(tokens))
            if (!shadow) assertEquals(tokens.colors.redDim, hudFrameColor(tokens))
            else assertEquals(tokens.colors.red, hudFrameColor(tokens))
        }
    }
}
