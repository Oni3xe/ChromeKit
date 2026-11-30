package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudGlitch
import com.oni3xe.chromekit.HudGlitchHeader
import com.oni3xe.chromekit.HudGlitchMath
import com.oni3xe.chromekit.HudGlitchText
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.LocalHudGlitch
import com.oni3xe.chromekit.hudGlitchPreview
import com.oni3xe.chromekit.theme.ChromekitThemes
import com.oni3xe.chromekit.theme.ChromekitTokens
import com.oni3xe.chromekit.theme.CybrTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * KATANA header frames: cybr-map's header on the left, [HudGlitchHeader] on the right, at rest and
 * at each of the four burst steps. PNGs go to the module build dir.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w900dp-h1400dp-mdpi")
@OptIn(ExperimentalRoborazziApi::class)
class HeaderDividerShotTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterDividerActivity()).around(rule)

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/header-glitch")
        dir.mkdirs()
        return File(dir, name)
    }

    private fun step(index: Int): HudGlitch {
        val units = floatArrayOf(0.15f, 0.8f, 0.35f, 0.95f)
        val shifts = FloatArray(HudGlitchMath.BANDS) { HudGlitchMath.bandShiftDp(index, units[it]) }
        return hudGlitchPreview(
            dx = shifts[0],
            tear = HudGlitchMath.tearFraction(index, 0.42f),
            shifts = shifts,
            flashes = floatArrayOf(0.2f, 0.7f, 0.4f, 0.9f),
        )
    }

    @Test fun katanaFramesAtIdleAndEachBurstStep() {
        val frames = listOf(
            "idle" to hudGlitchPreview(0f, -1f, ambient = 0.42f),
            "press" to step(0),
            "title" to step(2),
        )
        rule.setContent {
            Column(Modifier.testTag("all").background(CybrTheme.tokens.colors.bg)) {
                frames.forEach { (name, glitch) ->
                    CybrTheme(ChromekitThemes.default.tokens) {
                        Column(Modifier.testTag("frame-$name").padding(8.dp)) {
                            Text(name.uppercase(), style = CybrTheme.tokens.type.caption, color = CybrTheme.tokens.colors.cyan)
                            Row {
                                Column {
                                    Text("MAP", style = CybrTheme.tokens.type.caption, color = CybrTheme.tokens.colors.textMuted)
                                    MapHeader(glitch)
                                }
                                Column {
                                    Text("KIT", style = CybrTheme.tokens.type.caption, color = CybrTheme.tokens.colors.textMuted)
                                    Box(Modifier.width(360.dp)) {
                                        HudGlitchHeader("// SETTINGS", "READY", reducedMotion = false, glitch = glitch)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        frames.forEach { (name, _) ->
            val f = out("header-katana-$name.png")
            rule.onNodeWithTag("frame-$name").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
            assertTrue(f.isFile && f.length() > 0)
        }
    }

    @Test fun glitchDoesNotDrawBelowTheDivider() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.testTag("clip").width(240.dp).background(CybrTheme.tokens.colors.bg)) {
                    HudGlitchHeader("// SETTINGS", "READY", reducedMotion = false, glitch = step(0))
                    Box(Modifier.fillMaxWidth().height(16.dp).background(CybrTheme.tokens.colors.bg))
                }
            }
        }
        rule.waitForIdle()
        val image = rule.onNodeWithTag("clip").captureToImage()
        val pixels = IntArray(image.width * image.height)
        image.readPixels(pixels)
        val bg = ChromekitTokens.colors.bg.toArgb()
        val below = 16
        assertTrue(image.height > below + 8)
        for (y in image.height - below until image.height) {
            for (x in 0 until image.width step 3) {
                assertEquals("pixel $x,$y", bg, pixels[y * image.width + x])
            }
        }
    }

    @Test fun buttonPressPulsesTheLocalGlitch() {
        val g = HudGlitch()
        rule.setContent {
            CybrTheme {
                CompositionLocalProvider(LocalHudGlitch provides g) {
                    HudButton("Run") {}
                }
            }
        }
        assertEquals(0, g.pulses)
        rule.onNodeWithText("[ RUN ]").performClick()
        rule.waitForIdle()
        assertEquals(1, g.pulses)
    }

    @Test fun titleTapPulsesTheLocalGlitch() {
        val g = HudGlitch()
        var extra = 0
        rule.setContent {
            CybrTheme {
                CompositionLocalProvider(LocalHudGlitch provides g) {
                    HudHeader(
                        onTitleClick = { extra++ },
                        title = { Text("// SETTINGS", style = CybrTheme.tokens.type.header, color = CybrTheme.tokens.colors.red) },
                        status = { Text("READY", style = CybrTheme.tokens.type.label, color = CybrTheme.tokens.colors.cyan) },
                    )
                }
            }
        }
        rule.onNodeWithText("// SETTINGS").performClick()
        rule.waitForIdle()
        assertEquals(1, g.pulses)
        assertEquals(1, extra)
        assertEquals(0, g.bursts)
    }

    @Test fun flashFalseLeavesGapsTransparentAndFlashTruePaintsThem() {
        val g = step(0)
        rule.setContent {
            CybrTheme {
                Column {
                    HudGlitchText(
                        "12:00",
                        style = CybrTheme.tokens.type.header,
                        color = CybrTheme.tokens.colors.red,
                        modifier = Modifier.testTag("no-flash").width(200.dp).height(48.dp),
                        glitch = g,
                        bands = true,
                        flash = false,
                    )
                    HudGlitchText(
                        "12:00",
                        style = CybrTheme.tokens.type.header,
                        color = CybrTheme.tokens.colors.red,
                        modifier = Modifier.testTag("flash").width(200.dp).height(48.dp),
                        glitch = g,
                        bands = true,
                        flash = true,
                    )
                }
            }
        }
        rule.waitForIdle()
        val quiet = pixels("no-flash")
        val loud = pixels("flash")
        assertEquals(quiet.width, loud.width)
        assertTrue(glyphAlphas(quiet).any { it > 0 })
        assertTrue(gapAlphas(quiet).all { it == 0 })
        assertTrue(gapAlphas(loud).any { it > 0 })
    }

    private fun pixels(tag: String): Captured {
        val image = rule.onNodeWithTag(tag).captureToImage()
        val pixels = IntArray(image.width * image.height)
        image.readPixels(pixels)
        return Captured(image.width, image.height, pixels)
    }

    private fun glyphAlphas(shot: Captured): List<Int> {
        val out = ArrayList<Int>()
        val xEnd = shot.width / 4
        for (y in 0 until shot.height) {
            for (x in 0 until xEnd) out += alpha(shot, x, y)
        }
        return out
    }

    private fun gapAlphas(shot: Captured): List<Int> {
        val out = ArrayList<Int>()
        for (y in 0 until shot.height) {
            for (x in shot.width - 16 until shot.width) out += alpha(shot, x, y)
        }
        return out
    }

    private fun alpha(shot: Captured, x: Int, y: Int): Int = (shot.pixels[y * shot.width + x] ushr 24) and 0xFF
}

private class Captured(val width: Int, val height: Int, val pixels: IntArray)

/** cybr-map's header at one pinned step: ghost title, shifted title and status, cyan/red tear, red.deep rule. */
@Composable
private fun MapHeader(glitch: HudGlitch) {
    val t = CybrTheme.tokens
    Column(Modifier.width(360.dp).background(t.colors.bg)) {
        Box(
            Modifier.fillMaxWidth().height(48.dp).background(t.colors.bg).drawWithCache {
                val step = HudGlitchMath.scanStepPx(density)
                val tile = ImageBitmap(1, step)
                androidx.compose.ui.graphics.Canvas(tile).drawRect(
                    0f, 0f, 1f, 1f,
                    Paint().apply { color = t.colors.bg.copy(alpha = HudGlitchMath.SCAN_ALPHA) },
                )
                val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
                val tearH = HudGlitchMath.TEAR_HEIGHT_DP.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    val y = glitch.tear
                    if (y >= 0f) {
                        val top = HudGlitchMath.tearTopPx(y, size.height, tearH)
                        drawRect(t.colors.cyan.copy(alpha = HudGlitchMath.TEAR_ALPHA), Offset(0f, top), Size(size.width, tearH))
                        drawRect(
                            t.colors.red.copy(alpha = HudGlitchMath.TEAR_GHOST_ALPHA),
                            Offset(size.width * HudGlitchMath.TEAR_GHOST_X, top + tearH),
                            Size(size.width * HudGlitchMath.TEAR_GHOST_W, tearH),
                        )
                    }
                    drawRect(brush)
                    val sweep = glitch.ambient
                    if (sweep >= 0f && !glitch.bursting) {
                        val top = HudGlitchMath.ambientTopPx(sweep, size.height, tearH)
                        drawRect(t.colors.cyan.copy(alpha = HudGlitchMath.TEAR_ALPHA), Offset(0f, top), Size(size.width, tearH))
                    }
                }
            },
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (glitch.active) {
                        Text(
                            "// SETTINGS",
                            style = t.type.header,
                            color = t.colors.cyan.copy(alpha = HudGlitchMath.GHOST_ALPHA),
                            modifier = Modifier.graphicsLayer { translationX = -glitch.dx * HudGlitchMath.GHOST_SHIFT * density },
                        )
                    }
                    Text(
                        "// SETTINGS",
                        style = t.type.header,
                        color = t.colors.red,
                        modifier = Modifier.graphicsLayer { translationX = glitch.dx * density },
                    )
                }
                Text(
                    "READY",
                    style = t.type.label,
                    color = t.colors.cyan,
                    modifier = Modifier.graphicsLayer { translationX = glitch.dx * HudGlitchMath.STATUS_SHIFT * density },
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.colors.redDeep))
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterDividerActivity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
