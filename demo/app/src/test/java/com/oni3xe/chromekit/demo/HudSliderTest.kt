package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.centerY
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.geometry.Offset
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudSlider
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

/** HudSlider: tap, drag, steps, RTL, disabled, accessibility and a screenshot. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h900dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class HudSliderTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterRoborazziForSlider()).around(rule)

    private var value by mutableFloatStateOf(0f)
    private var finished = 0

    private fun show(
        dir: LayoutDirection = LayoutDirection.Ltr, range: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
        enabled: Boolean = true, start: Float = 0f,
    ) {
        value = start
        finished = 0
        rule.setContent {
            CybrTheme {
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    HudSlider(
                        value, { value = it }, Modifier.width(212.dp).testTag("s"), range, steps, enabled, "Level",
                        onValueChangeFinished = { finished++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun px(dp: Dp) = dp.value * 2f // xhdpi

    @Test fun tapJumpsToThePositionAndFinishes() {
        show()
        // track spans 6dp..206dp of 212dp: the middle is x = 106dp
        rule.onNodeWithTag("s").performTouchInput { click(Offset(px(106.dp), centerY)) }
        rule.waitForIdle()
        assertEquals(0.5f, value, 0.02f)
        assertEquals(1, finished)
    }

    @Test fun dragSlidesAndFinishesOnce() {
        show()
        rule.onNodeWithTag("s").performTouchInput {
            down(Offset(px(6.dp), centerY))
            moveTo(Offset(px(60.dp), centerY))
            moveTo(Offset(px(156.dp), centerY))
            up()
        }
        rule.waitForIdle()
        assertEquals(0.75f, value, 0.03f)
        assertEquals(1, finished)
    }

    @Test fun stepsSnapToStops() {
        show(range = 0f..10f, steps = 4)
        rule.onNodeWithTag("s").performTouchInput { click(Offset(px(100.dp), centerY)) }
        rule.waitForIdle()
        // steps = 4 -> stops every 2 (0, 2, 4, 6, 8, 10); x = 100dp is 47% of the track, nearest stop is 4
        assertEquals(4f, value, 0.01f)
    }

    @Test fun rtlPutsTheMinimumOnTheRight() {
        show(dir = LayoutDirection.Rtl)
        rule.onNodeWithTag("s").performTouchInput { click(Offset(px(8.dp), centerY)) }
        rule.waitForIdle()
        assertEquals("left edge is the maximum in RTL", 1f, value, 0.02f)
        rule.onNodeWithTag("s").performTouchInput { click(Offset(px(204.dp), centerY)) }
        rule.waitForIdle()
        assertEquals(0f, value, 0.02f)
    }

    @Test fun disabledIgnoresTouchAndSemantics() {
        show(enabled = false, start = 0.4f)
        rule.onNodeWithTag("s").performTouchInput { click(Offset(px(150.dp), centerY)) }
        rule.waitForIdle()
        assertEquals(0.4f, value, 0f)
        assertEquals(0, finished)
        rule.onNodeWithTag("s").assertIsNotEnabled()
    }

    @Test fun exposesRangeInfoAndASetProgressAction() {
        show(range = 0f..10f, steps = 4, start = 5f)
        val n = rule.onNodeWithTag("s")
        n.assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, androidx.compose.ui.semantics.ProgressBarRangeInfo(5f, 0f..10f, 4)))
        n.assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Level")))
        n.performSemanticsAction(SemanticsActions.SetProgress) { it(7.4f) }
        rule.waitForIdle()
        assertEquals("7.4 snaps to the nearest stop, 8", 8f, value, 1e-4f)
        assertEquals(1, finished)
    }

    @Test fun touchBandIsAtLeast48dp() {
        show()
        val b = rule.onNodeWithTag("s").getUnclippedBoundsInRoot()
        assertTrue((b.bottom - b.top).value >= 48f)
    }

    @Test fun boardShot() {
        rule.setContent { CybrTheme { Column(Modifier.testTag("shot").background(CybrTheme.tokens.colors.bg)) { SliderBoard() } } }
        rule.waitForIdle()
        rule.onAllNodesWithText("SLIDER").assertCountEquals(1)
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-slider")
        dir.mkdirs()
        val f = File(dir, "slider-411.png")
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue(f.isFile && f.length() > 0)
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterRoborazziForSlider : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
