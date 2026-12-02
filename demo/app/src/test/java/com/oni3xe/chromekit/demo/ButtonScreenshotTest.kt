package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudTab
import com.oni3xe.chromekit.theme.ButtonStyle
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
 * Renders each style (both sizes, every button state, tab bars) into the module build dir.
 * Override the directory with -Dchromekit.shots=DIR. Nothing here points at a machine path.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w720dp-h1600dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class ButtonScreenshotTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterRoborazziActivity()).around(rule)

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-buttons")
        dir.mkdirs()
        return File(dir, name)
    }

    private fun shot(style: ButtonStyle, name: String) {
        rule.setContent {
            CybrTheme {
                Column(Modifier.testTag("shot")) { StyleBoard(style) }
            }
        }
        rule.waitForIdle()
        // Captions, not button faces: the face changes with the style, these do not.
        rule.onAllNodesWithText("LIVE").assertCountEquals(2)
        rule.onAllNodesWithText("TABS").assertCountEquals(2)
        rule.onAllNodesWithText("ROW").assertCountEquals(2)
        val f = out(name)
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue("missing $f", f.isFile && f.length() > 0)
    }

    @Test fun classic() = shot(ButtonStyle.Classic, "classic.png")
    @Test fun terminal() = shot(ButtonStyle.Terminal, "terminal.png")
    @Test fun segmented() = shot(ButtonStyle.Segmented, "segmented.png")

    @Test fun unstyledButtonsAreSegmentedByDefault() {
        rule.setContent { CybrTheme { HudButton("Run") {} } }
        rule.onNodeWithText("RUN").assertExists()
        rule.onNodeWithText("[ RUN ]").assertDoesNotExist()
    }

    @Test fun classicLabelIsUnchanged() {
        rule.setContent {
            CybrTheme(buttonStyle = ButtonStyle.Classic) {
                Column {
                    HudButton("Run") {}
                    HudTab("All", "All", selected = false) {}
                }
            }
        }
        rule.onNodeWithText("[ RUN ]").assertExists()
        rule.onNodeWithText("> RUN").assertDoesNotExist()
        rule.onNodeWithText("ALL").assertExists()
        rule.onNodeWithText("> ALL").assertDoesNotExist()
        rule.onNodeWithText("[ ALL ]").assertDoesNotExist()
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterRoborazziActivity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
