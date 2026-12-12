package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.center
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudBadge
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudChamferButton
import com.oni3xe.chromekit.HudChamferChip
import com.oni3xe.chromekit.HudChamferIconButton
import com.oni3xe.chromekit.HudCheckBox
import com.oni3xe.chromekit.HudPress
import com.oni3xe.chromekit.PressPhase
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The opt-in chamfer controls: behaviour, semantics, layout, RTL outline, the press latch, and a screenshot per width. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h900dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class HudChamferTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterRoborazziForChamfer()).around(rule)

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-chamfer")
        dir.mkdirs()
        return File(dir, name)
    }

    private fun isSelected(on: Boolean) = SemanticsMatcher.expectValue(SemanticsProperties.Selected, on)

    @Test fun boardShotsAt360And411() {
        for (w in listOf(360, 411)) {
            RuntimeEnvironment.setQualifiers("w" + w + "dp-h1000dp-xhdpi")
            rule.setContent { CybrTheme { Column(Modifier.testTag("shot").background(CybrTheme.tokens.colors.bg)) { ChamferBoard() } } }
            rule.waitForIdle()
            rule.onAllNodesWithText("CHAMFER").assertCountEquals(1)
            val f = out("chamfer-" + w + ".png")
            rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
            assertTrue("missing " + f, f.isFile && f.length() > 0)
        }
    }

    @Test fun buttonClicksLabelsAndSelectedState() {
        var n = 0
        rule.setContent {
            CybrTheme {
                Column {
                    HudChamferButton("Run", contentDescription = "run it") { n++ }
                    HudChamferButton("Go", filled = true) {}
                    HudChamferButton("Mode", selected = true) {}
                    HudChamferButton("Off", enabled = false) { n += 100 }
                }
            }
        }
        rule.onNodeWithText("[ RUN ]").assertExists()
        rule.onNodeWithText("GO").assertExists()
        rule.onNodeWithText("[ GO ]").assertDoesNotExist()
        rule.onNodeWithContentDescription("run it").performClick()
        assertEquals(1, n)
        rule.onNodeWithContentDescription("Mode").assert(isSelected(true))
        rule.onNodeWithContentDescription("Go").assert(isSelected(false))
        rule.onNodeWithContentDescription("Off").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Off").performClick()
        assertEquals("a disabled button never fires", 1, n)
    }

    @Test fun buttonsKeepTheTouchTargetAndFillCellFillsTheWeightedCell() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(300.dp)) {
                    Row { HudChamferButton("A", Modifier.width(200.dp)) {} }
                    Row(Modifier.fillMaxWidth()) {
                        HudChamferButton("Wide", Modifier.weight(2f), fillCell = true) {}
                        HudChamferButton("Narrow", Modifier.weight(1f), fillCell = true) {}
                    }
                }
            }
        }
        val a = rule.onNodeWithContentDescription("A").getUnclippedBoundsInRoot()
        assertTrue("touch target is at least 48dp", (a.bottom - a.top).value >= 48f)
        val wide = rule.onNodeWithContentDescription("Wide").getUnclippedBoundsInRoot()
        val narrow = rule.onNodeWithContentDescription("Narrow").getUnclippedBoundsInRoot()
        assertEquals(300f, (narrow.right - wide.left).value, 1f)
        assertEquals("weights 2:1 fill the cells", 2f, (wide.right - wide.left) / (narrow.right - narrow.left), 0.05f)
    }

    @Test fun iconButtonSemanticsAndMinimumTouchTarget() {
        var hit = 0
        rule.setContent {
            CybrTheme {
                HudChamferIconButton("Add", DpSize(36.dp, 36.dp), selected = true, state = "On", caption = "ADD", onClick = { hit++ }) {}
            }
        }
        val b = rule.onNodeWithContentDescription("Add")
        b.assertHasClickAction().assert(isSelected(true))
        b.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "On"))
        val box = b.getUnclippedBoundsInRoot()
        assertTrue(box.right - box.left >= 48.dp && box.bottom - box.top >= 48.dp)
        b.performClick()
        assertEquals(1, hit)
        rule.onNodeWithText("ADD").assertExists()
    }

    @Test fun chipIsASelectableButton() {
        rule.setContent { CybrTheme { Column { HudChamferChip("Recent", selected = true) {}; HudChamferChip("Old", selected = false) {} } } }
        rule.onNodeWithContentDescription("Recent").assert(isSelected(true))
        rule.onNodeWithContentDescription("Old").assert(isSelected(false))
        rule.onNodeWithText("RECENT").assertExists()
    }

    @Test fun checkBoxTogglesAndExposesItsState() {
        var checked by mutableStateOf(false)
        rule.setContent { CybrTheme { HudCheckBox("Sound", checked, { checked = it }) } }
        val c = rule.onNodeWithContentDescription("Sound")
        c.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
        c.performClick()
        rule.waitForIdle()
        assertTrue(checked)
        c.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test fun badgeRendersItsText() {
        rule.setContent { CybrTheme { HudBadge("NEW", CybrTheme.tokens.colors.cyan) } }
        rule.onNodeWithText("NEW").assertExists()
    }

    @Test fun pressLatchHoldsAtLeastTheTokenTimeThenReturnsToNormal() {
        val press = HudPress()
        rule.mainClock.autoAdvance = false
        rule.setContent { CybrTheme { HudChamferButton("Run", press = press) {} } }
        rule.mainClock.advanceTimeBy(50)
        rule.onNodeWithContentDescription("Run").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(20)
        assertEquals(PressPhase.Pressed, press.phase)
        rule.onNodeWithContentDescription("Run").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(60)
        assertEquals("still latched 80ms after press-down", PressPhase.Pressed, press.phase)
        rule.mainClock.advanceTimeBy(400)
        assertEquals(PressPhase.Normal, press.phase)
    }

    /** The cut is top-start + bottom-end: in RTL the corners swap. Sampled from the rendered pixels. */
    @Test fun cutCornersFollowTheLayoutDirection() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        rule.setContent {
            CybrTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    HudChamferButton("Run", Modifier.testTag("b").width(120.dp), filled = true, fillCell = true) {}
                }
            }
        }
        fun corners(dir: LayoutDirection): List<Boolean> {
            direction = dir
            rule.waitForIdle()
            val px = rule.onNodeWithTag("b").captureToImage().toPixelMap()
            val w = px.width
            val h = px.height
            // The 40dp visual box is centred in the 48dp target (xhdpi: 2px per dp): sample just inside each corner of it.
            val top = (h - 40 * 2) / 2 + 3
            val bottom = h - (h - 40 * 2) / 2 - 4
            // The glow around a filled button is red but translucent: only the opaque fill counts.
            fun filled(x: Int, y: Int) = px[x, y].alpha > 0.9f && px[x, y].red > 0.5f
            return listOf(filled(3, top), filled(w - 4, top), filled(3, bottom), filled(w - 4, bottom))
        }
        assertEquals("LTR: top-left and bottom-right are cut", listOf(false, true, true, false), corners(LayoutDirection.Ltr))
        assertEquals("RTL: top-right and bottom-left are cut", listOf(true, false, false, true), corners(LayoutDirection.Rtl))
    }

    @Test fun existingButtonsAreUntouched() {
        rule.setContent { CybrTheme { HudButton("Run") {} } }
        rule.onNodeWithText("RUN").assertExists()
        rule.onNodeWithText("[ RUN ]").assertDoesNotExist()
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterRoborazziForChamfer : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
