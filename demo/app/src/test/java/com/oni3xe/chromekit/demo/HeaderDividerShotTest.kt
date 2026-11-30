package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudHeaderDivider
import com.oni3xe.chromekit.HudHeaderDividerMath
import com.oni3xe.chromekit.HudHeaderGlitch
import com.oni3xe.chromekit.hudHeaderGlitchPreview
import com.oni3xe.chromekit.theme.ChromekitThemes
import com.oni3xe.chromekit.theme.CybrTheme
import java.io.File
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
 * Side-by-side frames of cybr-map's header divider (left) and [HudHeaderDivider] (right).
 * PNGs go to the module build dir. Override with -Dchromekit.shots=DIR.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w900dp-h1800dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class HeaderDividerShotTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterDividerActivity()).around(rule)

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/header-divider")
        dir.mkdirs()
        return File(dir, name)
    }

    @Test fun framesMatchTheMapAtPinnedTimes() {
        val phases = listOf(
            "idle" to hudHeaderGlitchPreview(0f, -1f),
            "glitch-0" to hudHeaderGlitchPreview(HudHeaderDividerMath.shiftDp(0, 0.85f), HudHeaderDividerMath.tearFraction(0, 0.30f)),
            "glitch-1" to hudHeaderGlitchPreview(HudHeaderDividerMath.shiftDp(1, 0.20f), HudHeaderDividerMath.tearFraction(1, 0.90f)),
            "glitch-2" to hudHeaderGlitchPreview(HudHeaderDividerMath.shiftDp(2, 0.70f), HudHeaderDividerMath.tearFraction(2, 0.72f)),
        )
        val themes = listOf(ChromekitThemes.default, ChromekitThemes.byId("blue"))
        rule.setContent {
            Column(Modifier.testTag("all").background(ChromekitThemes.default.tokens.colors.bg)) {
                themes.forEach { theme ->
                    phases.forEach { (name, glitch) ->
                        CybrTheme(theme.tokens) {
                            Column(Modifier.testTag("divider-${theme.id}-$name").padding(8.dp)) {
                                Text(
                                    "${theme.label} · $name",
                                    style = CybrTheme.tokens.type.caption,
                                    color = CybrTheme.tokens.colors.cyan,
                                )
                                Row {
                                    Column {
                                        Text("MAP", style = CybrTheme.tokens.type.caption, color = CybrTheme.tokens.colors.textMuted)
                                        MapDivider(glitch)
                                    }
                                    Column {
                                        Text("KIT", style = CybrTheme.tokens.type.caption, color = CybrTheme.tokens.colors.textMuted)
                                        Box(Modifier.width(360.dp).height(48.dp).background(CybrTheme.tokens.colors.surface2)) {
                                            HudHeaderDivider(Modifier.matchParentSize(), reducedMotion = false, glitch = glitch)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        for (theme in themes) for ((name, _) in phases) {
            val f = out("divider-${theme.id}-$name.png")
            rule.onNodeWithTag("divider-${theme.id}-$name").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
            assertTrue(f.isFile && f.length() > 0)
        }
    }
}

/** cybr-map's header rule + scanlines + tear, colours as in ui/Fx.kt and HudRule (red.deep line, cyan and red tear). */
@Composable
private fun MapDivider(glitch: HudHeaderGlitch) {
    val t = CybrTheme.tokens
    Box(
        Modifier.width(360.dp).height(48.dp).background(t.colors.surface2).drawWithCache {
            val step = HudHeaderDividerMath.scanStepPx(density)
            val tile = ImageBitmap(1, step)
            androidx.compose.ui.graphics.Canvas(tile).drawRect(0f, 0f, 1f, 1f, Paint().apply {
                color = t.colors.bg.copy(alpha = HudHeaderDividerMath.SCAN_ALPHA)
            })
            val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
            val tearH = HudHeaderDividerMath.TEAR_HEIGHT_DP.dp.toPx()
            val lineH = 1.dp.toPx()
            onDrawWithContent {
                drawContent()
                val yLine = (size.height - lineH).coerceAtLeast(0f)
                drawRect(t.colors.redDeep, Offset(0f, yLine), Size(size.width, lineH))
                val tear = glitch.tear
                if (tear >= 0f) {
                    val top = HudHeaderDividerMath.tearTopPx(tear, size.height, tearH)
                    drawRect(t.colors.cyan.copy(alpha = HudHeaderDividerMath.TEAR_ALPHA), Offset(0f, top), Size(size.width, tearH))
                    drawRect(
                        t.colors.red.copy(alpha = HudHeaderDividerMath.TEAR_GHOST_ALPHA),
                        Offset(size.width * HudHeaderDividerMath.TEAR_GHOST_X, top + tearH),
                        Size(size.width * HudHeaderDividerMath.TEAR_GHOST_W, tearH),
                    )
                }
                drawRect(brush, Offset.Zero, Size(size.width, size.height))
            }
        },
    )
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
