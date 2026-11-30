package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudButtonRow
import com.oni3xe.chromekit.HudGlitch
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudRowButton
import com.oni3xe.chromekit.HudTab
import com.oni3xe.chromekit.LocalHudGlitch
import com.oni3xe.chromekit.hudPress
import com.oni3xe.chromekit.rememberHudPress
import com.oni3xe.chromekit.theme.ButtonStyle
import com.oni3xe.chromekit.theme.CybrTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The burst fires only on a kit button, tab or segment press, or the header-title tap. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class GlitchPulseTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterPulseActivity()).around(rule)

    private fun show(style: ButtonStyle, glitch: HudGlitch, clicks: IntArray) {
        rule.setContent {
            CybrTheme(buttonStyle = style) {
                CompositionLocalProvider(LocalHudGlitch provides glitch) {
                    Column {
                        HudHeader(title = { Text("// APP") }, status = {})
                        HudButton("Go") { clicks[0]++ }
                        HudTab("Tab", "Tab", selected = false) { clicks[1]++ }
                        HudButtonRow(listOf(HudRowButton("Seg") { clicks[2]++ }))
                        Text("Row", Modifier.testTag("row").size(80.dp, 48.dp).hudPress(rememberHudPress()) { clicks[3]++ })
                        Text("Opt", Modifier.testTag("opt").size(80.dp, 48.dp).hudPress(rememberHudPress(), pulseGlitch = true) { clicks[4]++ })
                    }
                }
            }
        }
    }

    private fun check(style: ButtonStyle) {
        val glitch = HudGlitch()
        val clicks = IntArray(5)
        show(style, glitch, clicks)
        rule.onNodeWithTag("row").performClick()
        rule.runOnIdle { assertEquals("plain hudPress must not pulse", 0, glitch.pulses); assertEquals(1, clicks[3]) }
        rule.onNodeWithText("GO", substring = true, ignoreCase = true).performClick()
        rule.runOnIdle { assertEquals(1, glitch.pulses) }
        rule.onNodeWithText("TAB", substring = true, ignoreCase = true).performClick()
        rule.runOnIdle { assertEquals(2, glitch.pulses) }
        rule.onNodeWithText("SEG", substring = true, ignoreCase = true).performClick()
        rule.runOnIdle { assertEquals(3, glitch.pulses) }
        rule.onNodeWithTag("opt").performClick()
        rule.runOnIdle { assertEquals(4, glitch.pulses) }
        rule.onNodeWithText("// APP").performClick()
        rule.runOnIdle {
            assertEquals(5, glitch.pulses)
            assertEquals(listOf(1, 1, 1, 1, 1), clicks.toList())
        }
    }

    @Test fun classicButtonsPulseRowsDoNot() = check(ButtonStyle.Classic)
    @Test fun terminalButtonsPulseRowsDoNot() = check(ButtonStyle.Terminal)
    @Test fun segmentedButtonsPulseRowsDoNot() = check(ButtonStyle.Segmented)
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterPulseActivity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
