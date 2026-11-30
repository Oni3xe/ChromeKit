package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.CybrTokens
import kotlinx.coroutines.delay
import kotlin.random.Random

/*
 * Header chrome from cybr-map ui/Fx.kt and MapScreen's HudHeader (about lines 1324-1348).
 * The divider is only the 1dp frame line. Scanlines sit on the header above that line.
 * A burst is 4 steps of 40ms and runs only after pulse() (a kit button press). Each step slices
 * the header, including the line, into horizontal bands that shift by the map's ±4dp / ±2.5dp
 * range. The secondary-coloured ghost is the map's RGB split (-dx * 1.6, alpha 0.7). Nothing is
 * drawn below the line: the effect is clipped to the header bounds.
 */

/** Frame stroke of [hudPanel] and [hudScreenFrame]: primary with Shadow on, otherwise red.dim. */
fun hudFrameColor(tokens: CybrTokens): Color =
    if (tokens.shadow != null) tokens.colors.red else tokens.colors.redDim

/** Secondary accent. Header glitch ghost and tear use this colour. */
fun hudHeaderGlitchColor(tokens: CybrTokens): Color = tokens.colors.cyan

/** Pure numbers from cybr-map `ui/Fx.kt`. No colours, and no idle timer. */
object HudGlitchMath {
    const val SCAN_PERIOD_DP = 3f
    const val SCAN_ALPHA = 0.22f
    const val TEAR_HEIGHT_DP = 1.5f
    const val TEAR_ALPHA = 0.55f
    const val TEAR_GHOST_ALPHA = 0.35f
    const val TEAR_GHOST_X = 0.15f
    const val TEAR_GHOST_W = 0.5f
    const val STEPS = 4
    const val STEP_MS = 40L
    const val SHIFT_FIRST_DP = 4f
    const val SHIFT_LATER_DP = 2.5f
    const val GHOST_SHIFT = 1.6f
    const val GHOST_ALPHA = 0.7f
    const val STATUS_SHIFT = 0.5f
    const val BANDS = 4
    /** The divider is the 1dp frame stroke. */
    const val LINE_DP = 1f
    /** Idle scan line repeats on this range, same as cybr-map's glitch interval. Inclusive start, exclusive end. */
    const val AMBIENT_MIN_MS = 9_000L
    const val AMBIENT_MAX_MS = 24_000L

    fun scanStepPx(density: Float, periodDp: Float = SCAN_PERIOD_DP): Int =
        (periodDp * density).toInt().coerceAtLeast(2)

    /** `(nextFloat * 2 - 1) * span`. Step 0 spans 4dp; later steps span 2.5dp. */
    fun shiftDp(step: Int, nextFloat: Float): Float {
        val span = if (step == 0) SHIFT_FIRST_DP else SHIFT_LATER_DP
        return (nextFloat * 2f - 1f) * span
    }

    /** Tear fraction, or -1 on odd steps (the tear is hidden). */
    fun tearFraction(step: Int, nextFloat: Float): Float = if (step % 2 == 0) nextFloat else -1f

    fun tearTopPx(fraction: Float, heightPx: Float, tearPx: Float): Float =
        fraction * (heightPx - tearPx)

    /** One horizontal-band shift, same span as [shiftDp]. */
    fun bandShiftDp(step: Int, nextFloat: Float): Float = shiftDp(step, nextFloat)

    /** Top of the idle scan line inside the header area above the divider. */
    fun ambientTopPx(fraction: Float, headerPx: Float, thicknessPx: Float): Float =
        fraction.coerceIn(0f, 1f) * (headerPx - thicknessPx).coerceAtLeast(0f)
}

/**
 * Glitch state for a header or a single text. [dx] is the RGB-split shift in dp. [shifts] and
 * [flashes] are one entry per band for the current step. A burst runs only from [pulse].
 */
@Stable
class HudGlitch {
    var dx by mutableFloatStateOf(0f)
        internal set
    var tear by mutableFloatStateOf(-1f)
        internal set
    var shifts by mutableStateOf(FloatArray(HudGlitchMath.BANDS))
        internal set
    var flashes by mutableStateOf(FloatArray(HudGlitchMath.BANDS))
        internal set
    /** Idle scan-line position, as a fraction of the header above the divider. < 0 hides it. */
    var ambient by mutableFloatStateOf(-1f)
        internal set
    var pulses by mutableIntStateOf(0)
        private set
    var bursts = 0
        private set

    /** Full burst: bands, RGB split, line ghost. The idle scan line does not set this. */
    val bursting: Boolean get() = shifts.any { it != 0f }

    val active: Boolean get() = bursting || tear >= 0f || dx != 0f

    /** Request one burst. Does nothing until something is collecting [pulses]. */
    fun pulse() { pulses++ }

    /** Four 40ms steps. Always clears [dx], [tear] and the bands, including when cancelled. */
    suspend fun burst(rnd: Random = Random) {
        bursts++
        try {
            repeat(HudGlitchMath.STEPS) { step ->
                val span = FloatArray(HudGlitchMath.BANDS) { HudGlitchMath.bandShiftDp(step, rnd.nextFloat()) }
                val flash = FloatArray(HudGlitchMath.BANDS) { rnd.nextFloat() }
                shifts = span
                flashes = flash
                dx = span[0]
                tear = HudGlitchMath.tearFraction(step, rnd.nextFloat())
                delay(HudGlitchMath.STEP_MS)
            }
        }         finally {
            dx = 0f
            tear = -1f
            shifts = FloatArray(HudGlitchMath.BANDS)
            flashes = FloatArray(HudGlitchMath.BANDS)
        }
    }

    /**
     * One pass of the idle scan line, top to bottom of the header, over the same 160ms as a burst.
     * Does not shift or split anything.
     */
    suspend fun sweepAmbient() {
        val frames = (HudGlitchMath.STEPS * HudGlitchMath.STEP_MS / 16L).toInt().coerceAtLeast(1)
        try {
            for (i in 0 until frames) {
                ambient = i.toFloat() / frames
                delay(16)
            }
        } finally {
            ambient = -1f
        }
    }
}

/** A [HudGlitch] pinned on one burst step, for previews and screenshot tests. */
fun hudGlitchPreview(
    dx: Float,
    tear: Float,
    shifts: FloatArray = FloatArray(HudGlitchMath.BANDS),
    flashes: FloatArray = FloatArray(HudGlitchMath.BANDS),
    ambient: Float = -1f,
): HudGlitch = HudGlitch().apply {
    this.dx = dx
    this.tear = tear
    this.shifts = shifts
    this.flashes = flashes
    this.ambient = ambient
}

/** The glitch kit buttons pulse, or null when this screen has no header glitch. */
val LocalHudGlitch = staticCompositionLocalOf<HudGlitch?> { null }

/**
 * One glitch for the composition. The idle scan line repeats every 9-24s. The full burst runs
 * only after [HudGlitch.pulse] (a kit button or the app-name tap). [enabled] false (reduced motion)
 * keeps the scanlines and skips both the moving line and the burst.
 */
@Composable
fun rememberHudGlitch(enabled: Boolean = true): HudGlitch {
    val g = remember { HudGlitch() }
    // Ambient scan line only. This loop only sweeps the line.
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(HudGlitchMath.AMBIENT_MIN_MS, HudGlitchMath.AMBIENT_MAX_MS))
            g.sweepAmbient()
        }
    }
    LaunchedEffect(enabled, g.pulses) {
        if (!enabled || g.pulses == 0) return@LaunchedEffect
        g.burst()
    }
    return g
}

/** Sideways shift of HUD chrome, in dp, multiplied by [scale]. Draw-only. */
fun Modifier.hudGlitchShift(glitch: HudGlitch?, scale: Float = 1f): Modifier =
    if (glitch == null) this else graphicsLayer { translationX = glitch.dx * scale * density }

/**
 * The map's tear, drawn in the theme secondary (both strokes). No-op when [glitch] is null or the
 * tear is hidden.
 */
fun Modifier.hudGlitchTear(glitch: HudGlitch?): Modifier = composed {
    if (glitch == null) return@composed this
    val color = hudHeaderGlitchColor(CybrTheme.tokens)
    drawWithCache {
        val h = HudGlitchMath.TEAR_HEIGHT_DP.dp.toPx()
        onDrawWithContent {
            drawContent()
            val y = glitch.tear
            if (y >= 0f) {
                val top = HudGlitchMath.tearTopPx(y, size.height, h)
                drawRect(color.copy(alpha = HudGlitchMath.TEAR_ALPHA), Offset(0f, top), Size(size.width, h))
                drawRect(
                    color.copy(alpha = HudGlitchMath.TEAR_GHOST_ALPHA),
                    Offset(size.width * HudGlitchMath.TEAR_GHOST_X, top + h),
                    Size(size.width * HudGlitchMath.TEAR_GHOST_W, h),
                )
            }
        }
    }
}

/**
 * Slices this layout into horizontal bands and shifts each one. When [flash] is true, a
 * text-coloured flash sits behind each band. [flash] false keeps the slice and the shift and
 * skips that rect (the launcher Home clock). No-op at rest. Clip the result ([clipToBounds]) so
 * a shift cannot paint outside.
 */
fun Modifier.hudGlitchBands(glitch: HudGlitch?, flash: Boolean = true): Modifier = composed {
    if (glitch == null) return@composed this
    val flashColor = CybrTheme.tokens.colors.text
    drawWithContent {
        if (!glitch.bursting) {
            drawContent()
            return@drawWithContent
        }
        val n = glitch.shifts.size.coerceAtLeast(1)
        val bandH = size.height / n
        for (i in 0 until n) {
            val top = i * bandH
            val shift = glitch.shifts.getOrElse(i) { 0f } * density
            val a = 0.08f + 0.22f * glitch.flashes.getOrElse(i) { 0f }
            clipRect(0f, top, size.width, top + bandH) {
                translate(left = shift) {
                    if (flash) {
                        drawRect(flashColor.copy(alpha = a), Offset(-size.width, 0f), Size(size.width * 3f, size.height))
                    }
                    this@drawWithContent.drawContent()
                }
            }
        }
    }
}

/**
 * The idle scan line: 1.5dp of the theme secondary at 55% alpha, sweeping the header area above
 * the divider. Hidden when [HudGlitch.ambient] is negative. Not sliced and not an RGB split.
 */
fun Modifier.hudAmbientLine(glitch: HudGlitch?): Modifier = composed {
    if (glitch == null) return@composed this
    val color = hudHeaderGlitchColor(CybrTheme.tokens)
    drawWithContent {
        drawContent()
        val y = glitch.ambient
        if (y < 0f || glitch.bursting) return@drawWithContent
        val border = Tokens.Shape.BORDER_DP.dp.toPx()
        val topH = (size.height - border).coerceAtLeast(0f)
        val h = HudGlitchMath.TEAR_HEIGHT_DP.dp.toPx()
        val top = HudGlitchMath.ambientTopPx(y, topH, h)
        clipRect(0f, 0f, size.width, topH) {
            drawRect(color.copy(alpha = HudGlitchMath.TEAR_ALPHA), Offset(0f, top), Size(size.width, h))
        }
    }
}

/** Static scanlines over this layout: a 1px background line every 3dp at 22% alpha. */
fun Modifier.hudScanlines(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val scan = CybrTheme.tokens.colors.bg.copy(alpha = HudGlitchMath.SCAN_ALPHA)
    drawWithCache {
        val step = HudGlitchMath.scanStepPx(density)
        val tile = ImageBitmap(1, step)
        androidx.compose.ui.graphics.Canvas(tile).drawRect(0f, 0f, 1f, 1f, Paint().apply { color = scan })
        val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
        val line = Tokens.Shape.BORDER_DP.dp.toPx()
        onDrawWithContent {
            drawContent()
            val topH = (size.height - line).coerceAtLeast(0f)
            clipRect(0f, 0f, size.width, topH) {
                drawRect(brush, Offset.Zero, Size(size.width, topH))
            }
        }
    }
}

/**
 * Text with the map's RGB split during a burst: a secondary ghost at `-dx * 1.6`, alpha 0.7, and
 * the real text. [bands] true (the launcher clock) also slices this text. A header passes false
 * because [HudGlitchHeader] slices the whole header, including this text. [flash] is passed to
 * [hudGlitchBands] when [bands] is true; false skips the background-band flash.
 */
@Composable
fun HudGlitchText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    glitch: HudGlitch? = LocalHudGlitch.current,
    bands: Boolean = true,
    flash: Boolean = true,
) {
    val ghost = hudHeaderGlitchColor(CybrTheme.tokens)
    val shift = if (bands) modifier.clipToBounds().hudGlitchBands(glitch, flash) else modifier
    Box(shift) {
        if (glitch != null && glitch.bursting) {
            Text(
                text,
                style = style,
                color = ghost.copy(alpha = HudGlitchMath.GHOST_ALPHA),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer { translationX = -glitch.dx * HudGlitchMath.GHOST_SHIFT * density },
            )
        }
        Text(text, style = style, color = color, maxLines = 1, softWrap = false)
    }
}

/**
 * The header's bottom border: a straight 1dp line in [hudFrameColor], full width. No scanlines
 * and no extra height. During a burst it also draws the secondary ghost of that line, shifted by
 * `-dx * 1.6`, still 1dp tall. [HudGlitchHeader] slices this line with the header above it.
 */
@Composable
fun HudHeaderDivider(modifier: Modifier = Modifier, glitch: HudGlitch? = null) {
    val line = hudFrameColor(CybrTheme.tokens)
    val ghost = hudHeaderGlitchColor(CybrTheme.tokens)
    Box(
        Modifier.fillMaxWidth().then(modifier).height(Tokens.Shape.BORDER_DP.dp).drawWithContent {
            drawRect(line)
            val g = glitch
            if (g != null && g.bursting) {
                val dx = -g.dx * HudGlitchMath.GHOST_SHIFT * density
                drawRect(ghost.copy(alpha = HudGlitchMath.GHOST_ALPHA), Offset(dx, 0f), Size(size.width, size.height))
            }
        },
    )
}

/**
 * Header plus its 1dp frame line. Scanlines cover only the area above the line. A burst slices the
 * header and the line together and clips to those bounds. [content] is below the line and is not
 * drawn on; kit buttons inside it pulse [glitch].
 */
@Composable
fun HudGlitchHeader(
    title: String,
    status: String,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = systemReduceMotion() || LocalReduceMotion.current,
    glitch: HudGlitch = rememberHudGlitch(enabled = !reducedMotion),
    content: @Composable () -> Unit = {},
) {
    val t = CybrTheme.tokens
    val live = if (reducedMotion) null else glitch
    CompositionLocalProvider(LocalHudGlitch provides live) {
        Column(modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth()
                    .clipToBounds()
                    .hudAmbientLine(live)
                    .hudScanlines(enabled = true)
                    .hudGlitchBands(live),
            ) {
                HudHeader(
                    modifier = Modifier.hudGlitchTear(live),
                    rule = false,
                    title = { HudGlitchText(title, t.type.header, t.colors.red, bands = false, glitch = live) },
                    status = { HudGlitchText(status, t.type.label, t.colors.cyan, bands = false, glitch = live) },
                )
                HudHeaderDivider(glitch = live)
            }
            content()
        }
    }
}
