package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudCommandStrip
import com.oni3xe.chromekit.HudDeckAction
import com.oni3xe.chromekit.HudDeckBar
import com.oni3xe.chromekit.HudDeckBarState
import com.oni3xe.chromekit.Tokens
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

/** The opt-in command strip, deck bar and pane scaffold: semantics, taps, swipes, one persistent deck bar, the handover, RTL. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h900dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class HudCommandStripTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterRoborazziForStrip()).around(rule)

    private fun isSelected(on: Boolean) = SemanticsMatcher.expectValue(SemanticsProperties.Selected, on)

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-strip")
        dir.mkdirs()
        return File(dir, name)
    }

    private fun board(swipe: Boolean = true, start: Int = 0, open: (() -> Unit)? = null) {
        rule.setContent { CybrTheme { Column(Modifier.background(CybrTheme.tokens.colors.bg).height(700.dp)) { CommandStripBoard(swipeEnabled = swipe, start = start, onDeckOpen = open) } } }
        rule.waitForIdle()
    }

    @Test fun stripNamesItsSegmentsAndMarksTheSelectedOne() {
        board()
        rule.onNodeWithContentDescription("01 Inbox").assert(isSelected(true))
        rule.onNodeWithContentDescription("02 Tasks").assert(isSelected(false))
        rule.onNodeWithContentDescription("02 Tasks").performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("02 Tasks").assert(isSelected(true))
        rule.onNodeWithContentDescription("01 Inbox").assert(isSelected(false))
    }

    @Test fun stripLabelsAreNeverTruncated() {
        board()
        for (p in DemoPanes) rule.onNodeWithContentDescription((p.number ?: "") + " " + p.label).assertExists()
        val h = rule.onNodeWithContentDescription("01 Inbox").getUnclippedBoundsInRoot().height
        assertEquals(Tokens.Strip.HEIGHT_DP.toFloat(), h.value, 0.5f)
    }

    @Test fun swipingThePagerSelectsThePaneWhenEnabled() {
        board()
        rule.onNodeWithTag("pane-0").performTouchInput { swipeLeft() }; rule.waitForIdle()
        rule.onNodeWithContentDescription("02 Tasks").assert(isSelected(true))
    }

    @Test fun swipeEnabledFalseKeepsStripTapsButStopsPageSwipes() {
        board(swipe = false)
        rule.onNodeWithTag("pane-0").performTouchInput { swipeLeft() }; rule.waitForIdle()
        rule.onNodeWithContentDescription("01 Inbox").assert(isSelected(true))
        rule.onNodeWithContentDescription("02 Tasks").performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("02 Tasks").assert(isSelected(true))
    }

    @Test fun deckBarIsOneInstanceThatSurvivesPaneChanges() {
        board()
        rule.onAllNodesWithContentDescription("Deck bar").assertCountEquals(1)
        rule.onNodeWithContentDescription("02 Tasks").performClick(); rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Deck bar").assertCountEquals(1)
        rule.onNodeWithContentDescription("03 Focus").performClick(); rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Deck bar").assertCountEquals(0)
        rule.onAllNodesWithText("< TASKS    LOG >").assertCountEquals(1)
        rule.onNodeWithContentDescription("04 Log").performClick(); rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Deck bar").assertCountEquals(1)
        rule.onAllNodesWithText("< TASKS    LOG >").assertCountEquals(0)
    }

    @Test fun deckBarHandsOverToTheFooterWithoutAGap() {
        board(start = 1)
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("03 Focus").performClick()
        var both = 0
        repeat(14) {
            rule.mainClock.advanceTimeBy(40)
            val deck = rule.onAllNodesWithContentDescription("Deck bar").fetchSemanticsNodes().size
            val foot = rule.onAllNodesWithText("< TASKS    LOG >").fetchSemanticsNodes().size
            assertTrue("frame $it: deck=$deck footer=$foot leaves the bottom slot empty", deck + foot > 0 || it == 0)
            if (deck == 1 && foot == 1) both++
        }
        assertTrue("the deck slides out while the footer slides in (both present for $both samples)", both >= 2)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("Deck bar").assertCountEquals(0)
    }

    @Test fun tappingOrSwipingUpOnTheDeckBarOpensIt() {
        var opened = 0
        board(open = { opened++ })
        rule.onNodeWithContentDescription("Deck bar").performClick()
        assertEquals(1, opened)
        rule.onNodeWithContentDescription("Deck bar").performTouchInput { swipeUp() }; rule.waitForIdle()
        assertEquals(2, opened)
    }

    @Test fun deckActionsAreNamedClickableAndSeparateFromTheBar() {
        var paused = 0
        rule.setContent {
            CybrTheme {
                HudDeckBar(HudDeckBarState(title = "Title", actions = listOf(HudDeckAction("Pause", { paused++ }, glyph = {}))), onOpen = {})
            }
        }
        rule.onNodeWithContentDescription("Pause").performClick()
        assertEquals(1, paused)
    }

    @Test fun stripMirrorsInRtl() {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CybrTheme { Column(Modifier.background(CybrTheme.tokens.colors.bg)) { CommandStripBoard() } }
            }
        }
        rule.waitForIdle()
        val first = rule.onNodeWithContentDescription("01 Inbox").getUnclippedBoundsInRoot()
        val last = rule.onNodeWithContentDescription("04 Log").getUnclippedBoundsInRoot()
        assertTrue("segment 1 is on the right in RTL", first.left > last.left)
    }

    private fun shot(w: Int) {
        RuntimeEnvironment.setQualifiers("w" + w + "dp-h760dp-xhdpi")
        rule.setContent { CybrTheme { Column(Modifier.testTag("shot").background(CybrTheme.tokens.colors.bg).height(700.dp).fillMaxWidth()) { CommandStripBoard(start = 1) } } }
        rule.waitForIdle()
        rule.onNodeWithTag("shot").captureRoboImage(out("command-strip-" + w + ".png").path, roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record))
    }

    @Test fun boardShotAt360() = shot(360)

    @Test fun boardShotAt411() = shot(411)
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterRoborazziForStrip : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
