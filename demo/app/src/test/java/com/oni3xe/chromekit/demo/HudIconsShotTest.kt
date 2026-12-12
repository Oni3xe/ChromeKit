package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudIcon
import com.oni3xe.chromekit.HudIcons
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

/** HudIcon renders tinted strokes, exposes its description, and the gallery board screenshot. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h1000dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class HudIconsShotTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterRoborazziForIcons()).around(rule)

    @Test fun tintedStrokesOnATransparentGround() {
        var red = 0
        rule.setContent {
            CybrTheme {
                red = CybrTheme.tokens.colors.red.toArgb()
                Box(Modifier.testTag("i")) { HudIcon(HudIcons.Close, "Close", tint = CybrTheme.tokens.colors.red, size = 48.dp) }
            }
        }
        rule.onNodeWithContentDescription("Close").assertExists()
        val px = rule.onNodeWithTag("i").captureToImage().toPixelMap()
        // the cross passes through the centre; the top middle edge is empty
        assertEquals(red or 0xFF000000.toInt(), px[px.width / 2, px.height / 2].toArgb() or 0xFF000000.toInt())
        assertEquals(0, px[px.width / 2, 1].toArgb() ushr 24)
    }

    @Test fun boardShot() {
        rule.setContent { CybrTheme { Column(Modifier.testTag("shot").background(CybrTheme.tokens.colors.bg)) { IconBoard() } } }
        rule.waitForIdle()
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-icons")
        dir.mkdirs()
        val f = File(dir, "hud-icons-411.png")
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue(f.isFile && f.length() > 0)
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterRoborazziForIcons : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
