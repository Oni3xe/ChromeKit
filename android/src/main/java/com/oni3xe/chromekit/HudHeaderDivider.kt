package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.CybrTokens
import kotlinx.coroutines.delay
import kotlin.random.Random

/*
 * The divider under a header, from cybr-map's header chrome (ui/Fx.kt and the HudRule HudHeader
 * draws under the top bar). Scanlines and the tear are that file's numbers. The line colour is the
 * kit frame (hudPanel / hudScreenFrame), and the tear is the theme secondary. Reduced motion draws
 * the line only, which is what cybr-map does when the animator scale is 0 (FX off).
 */

/** Frame stroke of [hudPanel] and [hudScreenFrame]: primary with Shadow on, otherwise red.dim. */
fun hudFrameColor(tokens: CybrTokens): Color =
    if (tokens.shadow != null) tokens.colors.red else tokens.colors.redDim

/** Secondary accent. The header-divider glitch is drawn in this colour. */
fun hudHeaderGlitchColor(tokens: CybrTokens): Color = tokens.colors.cyan

/**
 * Pure numbers from cybr-map `ui/Fx.kt` (scanlines, glitch burst) and the 1dp rule under the header.
 * No colours here.
 */
object HudHeaderDividerMath {
    /** A dark 1px line every 3dp. */
    const val SCAN_PERIOD_DP = 3f
    /** Scanline alpha on the background token (cybr-map `scanlines` alpha). */
    const val SCAN_ALPHA = 0.22f
    /** Tear stroke, dp. */
    const val TEAR_HEIGHT_DP = 1.5f
    /** Full-width tear alpha. */
    const val TEAR_ALPHA = 0.55f
    /** Short ghost tear alpha. */
    const val TEAR_GHOST_ALPHA = 0.35f
    /** Ghost tear starts at this fraction of the width. */
    const val TEAR_GHOST_X = 0.15f
    /** Ghost tear width, as a fraction of the width. */
    const val TEAR_GHOST_W = 0.5f
    const val STEPS = 4
    const val STEP_MS = 40L
    /** [kotlin.random.Random.nextLong] lower bound, inclusive. */
    const val INTERVAL_MIN_MS = 9_000L
    /** [kotlin.random.Random.nextLong] upper bound, exclusive. */
    const val INTERVAL_MAX_MS = 24_000L
    /** First step's sideways shift, dp. Later steps use [SHIFT_LATER_DP]. */
    const val SHIFT_FIRST_DP = 4f
    const val SHIFT_LATER_DP = 2.5f

    /** Tile height in px: `(periodDp * density).toInt()`, at least 2. */
    fun scanStepPx(density: Float, periodDp: Float = SCAN_PERIOD_DP): Int =
        (periodDp * density).toInt().coerceAtLeast(2)

    /**
     * Horizontal shift in dp for burst step [step], from one [nextFloat] in 0..1
     * (`(r * 2 - 1) * span`). Step 0 spans 4dp; the other three span 2.5dp.
     */
    fun shiftDp(step: Int, nextFloat: Float): Float {
        val span = if (step == 0) SHIFT_FIRST_DP else SHIFT_LATER_DP
        return (nextFloat * 2f - 1f) * span
    }

    /** Tear position as a fraction of the height, or -1 when this step hides it (odd steps). */
    fun tearFraction(step: Int, nextFloat: Float): Float = if (step % 2 == 0) nextFloat else -1f

    fun tearTopPx(fraction: Float, heightPx: Float, tearPx: Float): Float =
        fraction * (heightPx - tearPx)
}

/** Glitch state of one divider. [dx] is the sideways shift in dp; [tear] < 0 hides the tear. */
@Stable
class HudHeaderGlitch {
    var dx by mutableFloatStateOf(0f)
        internal set
    var tear by mutableFloatStateOf(-1f)
        internal set
    var pulses by mutableIntStateOf(0)
        private set
    var bursts = 0
        private set

    val active get() = dx != 0f || tear >= 0f

    fun pulse() { pulses++ }

    internal suspend fun burst(rnd: Random = Random) {
        bursts++
        try {
            repeat(HudHeaderDividerMath.STEPS) { i ->
                dx = HudHeaderDividerMath.shiftDp(i, rnd.nextFloat())
                tear = HudHeaderDividerMath.tearFraction(i, rnd.nextFloat())
                delay(HudHeaderDividerMath.STEP_MS)
            }
        } finally {
            dx = 0f
            tear = -1f
        }
    }
}

/** A [HudHeaderGlitch] pinned in [dx] and [tear] for previews and screenshot tests. */
fun hudHeaderGlitchPreview(dx: Float = 0f, tear: Float = -1f): HudHeaderGlitch = HudHeaderGlitch().apply {
    this.dx = dx
    this.tear = tear
}

/**
 * Runs the cybr-map glitch schedule while [enabled]: a burst every 9-24s, and immediately when
 * [HudHeaderGlitch.pulse] bumps. [everyMs] replaces the random interval.
 */
@Composable
fun rememberHudHeaderGlitch(enabled: Boolean, everyMs: Long? = null): HudHeaderGlitch {
    val g = remember { HudHeaderGlitch() }
    LaunchedEffect(enabled, everyMs) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            delay(everyMs ?: Random.nextLong(HudHeaderDividerMath.INTERVAL_MIN_MS, HudHeaderDividerMath.INTERVAL_MAX_MS))
            g.burst()
        }
    }
    LaunchedEffect(enabled, g.pulses) {
        if (enabled && g.pulses > 0) g.burst()
    }
    return g
}

/**
 * Divider under a header bar. The line is [hudFrameColor] (the panel and screen-frame stroke),
 * full width, 1dp, no inset and no chamfer, sitting on the bottom edge. Scanlines are a 1px
 * background line every 3dp at 22% alpha. A glitch burst (four 40ms steps) draws the tear in
 * [hudHeaderGlitchColor]. [reducedMotion] defaults to the system animator scale at 0 and then
 * draws only the line.
 *
 * The default height is the header chrome (48dp), which is the surface cybr-map's scanlines and
 * tear are measured against. Pass a height to use another band; the line stays 1dp at the bottom.
 */
@Composable
fun HudHeaderDivider(
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = systemReduceMotion(),
    glitch: HudHeaderGlitch = rememberHudHeaderGlitch(enabled = !reducedMotion),
) {
    val t = CybrTheme.tokens
    val line = hudFrameColor(t)
    val glitchColor = hudHeaderGlitchColor(t)
    val scan = t.colors.bg.copy(alpha = HudHeaderDividerMath.SCAN_ALPHA)
    Box(
        Modifier.fillMaxWidth().height(Tokens.Layout.HEADER_HEIGHT_DP.dp).then(modifier).drawHeaderDivider(
            line = line,
            glitchColor = glitchColor,
            scan = scan,
            glitch = glitch,
            effects = !reducedMotion,
        ),
    )
}

private fun Modifier.drawHeaderDivider(
    line: Color,
    glitchColor: Color,
    scan: Color,
    glitch: HudHeaderGlitch,
    effects: Boolean,
): Modifier = drawWithCache {
    val step = HudHeaderDividerMath.scanStepPx(density)
    val tile = ImageBitmap(1, step)
    androidx.compose.ui.graphics.Canvas(tile).drawRect(
        0f, 0f, 1f, 1f,
        Paint().apply { color = scan },
    )
    val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
    val tearH = HudHeaderDividerMath.TEAR_HEIGHT_DP.dp.toPx()
    val lineH = Tokens.Shape.BORDER_DP.dp.toPx()
    onDrawWithContent {
        drawContent()
        drawDividerChrome(line, glitchColor, brush, glitch, effects, tearH, lineH)
    }
}

private fun DrawScope.drawDividerChrome(
    line: Color,
    glitchColor: Color,
    scan: ShaderBrush,
    glitch: HudHeaderGlitch,
    effects: Boolean,
    tearH: Float,
    lineH: Float,
) {
    val yLine = (size.height - lineH).coerceAtLeast(0f)
    drawRect(line, Offset(0f, yLine), Size(size.width, lineH))
    if (!effects) return
    val tear = glitch.tear
    if (tear >= 0f) {
        val top = HudHeaderDividerMath.tearTopPx(tear, size.height, tearH)
        drawRect(glitchColor.copy(alpha = HudHeaderDividerMath.TEAR_ALPHA), Offset(0f, top), Size(size.width, tearH))
        drawRect(
            glitchColor.copy(alpha = HudHeaderDividerMath.TEAR_GHOST_ALPHA),
            Offset(size.width * HudHeaderDividerMath.TEAR_GHOST_X, top + tearH),
            Size(size.width * HudHeaderDividerMath.TEAR_GHOST_W, tearH),
        )
    }
    drawRect(scan, Offset.Zero, Size(size.width, size.height))
}
