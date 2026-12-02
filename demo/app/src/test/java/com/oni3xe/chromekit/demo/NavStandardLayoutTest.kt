package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HUD_BOTTOM_COMMAND_MAX
import com.oni3xe.chromekit.HudBottomAction
import com.oni3xe.chromekit.HudBottomActions
import com.oni3xe.chromekit.HudBottomBar
import com.oni3xe.chromekit.HudBottomCommand
import com.oni3xe.chromekit.HudForm
import com.oni3xe.chromekit.HudFormDefaults
import com.oni3xe.chromekit.HudFormRow
import com.oni3xe.chromekit.HudGlitch
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.HudTabRow
import com.oni3xe.chromekit.HudTextField
import com.oni3xe.chromekit.LocalHudGlitch
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.hudBottomCommandHeight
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
 * Bottom bar (2 and 3 commands, a 4th rejected), form columns that share one field x, and the
 * rendered PNGs of both. Override the PNG directory with -Dchromekit.shots=DIR.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w720dp-h1600dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class NavStandardLayoutTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterNavActivity()).around(rule)

    private fun left(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().left.value
    private fun right(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().right.value
    private fun wide(b: DpRect) = b.right.value - b.left.value
    private fun tall(b: DpRect) = b.bottom.value - b.top.value
    private fun close(expected: Float, actual: Float) {
        assertEquals(expected.toDouble(), actual.toDouble(), 0.6)
    }

    @Test fun twoCommandsShareWidthAndClearTheNavInset() {
        val inset = 30.dp
        rule.setContent {
            CybrTheme {
                val c = CybrTheme.tokens.colors
                Box(Modifier.size(360.dp, 640.dp).testTag("screen")) {
                    HudBottomBar(
                        listOf(
                            HudBottomAction("Create", c.green, {}, subtitle = "Workout"),
                            HudBottomAction("Start", c.cyan, {}, subtitle = "Workout"),
                        ),
                        windowInsets = WindowInsets(bottom = inset),
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }
        }
        rule.waitForIdle()
        val screen = rule.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        val create = rule.onNodeWithText("[ CREATE ]").getUnclippedBoundsInRoot()
        val start = rule.onNodeWithText("[ START ]").getUnclippedBoundsInRoot()
        assertEquals(wide(create).toDouble(), wide(start).toDouble(), 0.6)
        assertEquals(Tokens.Layout.ACTION_GAP_DP.toDouble(), (start.left.value - create.right.value).toDouble(), 0.6)
        assertEquals(Tokens.Layout.ACTION_GUTTER_DP.toDouble(), (create.left.value - screen.left.value).toDouble(), 0.6)
        assertEquals((inset.value + Tokens.Space.S16).toDouble(), (screen.bottom.value - create.bottom.value).toDouble(), 0.6)
        assertEquals(hudBottomCommandHeight(false).value.toDouble(), tall(create).toDouble(), 0.6)
        rule.onAllNodesWithText("WORKOUT").assertCountEquals(2)
    }

    @Test fun threeCommandsShareWidth() {
        rule.setContent {
            CybrTheme {
                val c = CybrTheme.tokens.colors
                Box(Modifier.width(360.dp).testTag("screen")) {
                    HudBottomActions(
                        listOf(
                            HudBottomAction("Create", c.green, {}, subtitle = "Workout"),
                            HudBottomAction("Start", c.cyan, {}, subtitle = "Session"),
                            HudBottomAction("Log", c.gold, {}, subtitle = "History"),
                        ),
                        windowInsets = WindowInsets(0.dp),
                    )
                }
            }
        }
        rule.waitForIdle()
        val a = rule.onNodeWithText("[ CREATE ]").getUnclippedBoundsInRoot()
        val b = rule.onNodeWithText("[ START ]").getUnclippedBoundsInRoot()
        val c = rule.onNodeWithText("[ LOG ]").getUnclippedBoundsInRoot()
        assertEquals(wide(a).toDouble(), wide(b).toDouble(), 0.6)
        assertEquals(wide(b).toDouble(), wide(c).toDouble(), 0.6)
        assertEquals(Tokens.Layout.ACTION_GAP_DP.toDouble(), (b.left.value - a.right.value).toDouble(), 0.6)
        assertEquals(Tokens.Layout.ACTION_GAP_DP.toDouble(), (c.left.value - b.right.value).toDouble(), 0.6)
    }

    @Test fun moreThanThreeCommandsAreRejected() {
        val thrown = runCatching {
            rule.setContent {
                CybrTheme {
                    val red = CybrTheme.tokens.colors.red
                    HudBottomBar(List(HUD_BOTTOM_COMMAND_MAX + 1) { i -> HudBottomAction("N$i", red, onClick = {}) })
                }
            }
        }.exceptionOrNull()
        var cause = thrown
        var found = false
        while (cause != null) {
            if (cause is IllegalArgumentException && cause.message?.contains("got ${HUD_BOTTOM_COMMAND_MAX + 1}") == true) {
                found = true
            }
            cause = cause.cause
        }
        assertTrue("expected the count error, got $thrown", found)
    }

    @Test fun commandPulsesGlitchAndDisabledDoesNot() {
        val glitch = HudGlitch()
        val clicks = intArrayOf(0)
        rule.setContent {
            CybrTheme {
                CompositionLocalProvider(LocalHudGlitch provides glitch) {
                    Column {
                        HudBottomCommand("Create", accent = CybrTheme.tokens.colors.green, subtitle = "Workout") { clicks[0]++ }
                        HudBottomCommand("Stop", accent = CybrTheme.tokens.colors.gold, enabled = false) { clicks[0]++ }
                    }
                }
            }
        }
        rule.onNodeWithText("[ STOP ]").assertIsNotEnabled()
        rule.onNodeWithText("[ CREATE ]").performClick()
        rule.runOnIdle {
            assertEquals(1, glitch.pulses)
            assertEquals(1, clicks[0])
        }
    }

    @Test fun compactCardIsTheShortTokenHeight() {
        rule.setContent {
            CybrTheme {
                HudBottomCommand("Save", accent = CybrTheme.tokens.colors.green, compact = true) {}
            }
        }
        val h = tall(rule.onNodeWithText("[ SAVE ]").getUnclippedBoundsInRoot())
        assertEquals(hudBottomCommandHeight(true).value.toDouble(), h.toDouble(), 0.6)
    }

    @Test fun fieldsShareOneStartAcrossDifferentLabels() {
        showForm()
        val starts = listOf("f-title", "f-location", "f-notes", "f-start", "f-end", "f-zone", "f-rrule").map { left(it) }
        val formLeft = rule.onNodeWithTag("form").getUnclippedBoundsInRoot().left.value
        val expected = formLeft + HudFormDefaults.labelWidth.value + HudFormDefaults.columnGap.value
        starts.forEach { close(expected, it) }
        val second = listOf("f-time", "f-at").map { left(it) }
        close(second[0], second[1])
        assertTrue(second[0] > starts[0])
    }

    @Test fun overriddenColumnsStillAlign() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(360.dp).testTag("form")) {
                    HudForm(labelWidth = 140.dp, pairLabelWidth = 64.dp) {
                        HudFormRow("Title") { FieldSlot("a") }
                        HudFormRow("Location") { FieldSlot("b") }
                        HudFormRow("Start", label2 = "Time", field2 = { FieldSlot("t1") }) { FieldSlot("s1") }
                        HudFormRow("End", label2 = "At", field2 = { FieldSlot("t2") }) { FieldSlot("s2") }
                    }
                }
            }
        }
        rule.waitForIdle()
        val formLeft = rule.onNodeWithTag("form").getUnclippedBoundsInRoot().left.value
        val expected = formLeft + 140f + HudFormDefaults.columnGap.value
        close(expected, left("a"))
        close(expected, left("b"))
        close(expected, left("s1"))
        close(expected, left("s2"))
        close(left("t1"), left("t2"))
    }

    @Test fun pairedFieldsAlignInRtl() {
        rule.setContent {
            CybrTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(Modifier.width(360.dp).testTag("form")) { AlignedRows() }
                }
            }
        }
        rule.waitForIdle()
        val first = listOf("f-title", "f-location", "f-start", "f-end").map { right(it) }
        first.forEach { close(first[0], it) }
        close(right("f-time"), right("f-at"))
        assertTrue(right("f-start") > right("f-time"))
    }

    @Test fun shotBottomBarTwo() = shot("bottom-bar-2.png") { NavScreen(two = true) }

    @Test fun shotBottomBarThree() = shot("bottom-bar-3.png") { NavScreen(two = false) }

    @Test fun shotAlignedForm() = shot("form-aligned.png") { FormScreen() }

    @Composable
    private fun FieldSlot(tag: String) {
        Box(Modifier.fillMaxWidth().height(Tokens.Layout.BUTTON_VISUAL_HEIGHT_DP.dp).testTag(tag))
    }

    @Composable
    private fun AlignedRows() {
        HudForm {
            HudFormRow("Title") { FieldSlot("f-title") }
            HudFormRow("Location") { FieldSlot("f-location") }
            HudFormRow("Notes") { FieldSlot("f-notes") }
            HudFormRow("Start", label2 = "Time", field2 = { FieldSlot("f-time") }) { FieldSlot("f-start") }
            HudFormRow("End", label2 = "At", field2 = { FieldSlot("f-at") }) { FieldSlot("f-end") }
            HudFormRow("Zone") { FieldSlot("f-zone") }
            HudFormRow("Rrule") { FieldSlot("f-rrule") }
        }
    }

    private fun showForm() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(360.dp).testTag("form")) { AlignedRows() }
            }
        }
        rule.waitForIdle()
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent { CybrTheme { Box(Modifier.testTag("shot")) { content() } } }
        rule.waitForIdle()
        val f = out(name)
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue("missing $f", f.isFile && f.length() > 0)
    }

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-nav")
        dir.mkdirs()
        return File(dir, name)
    }
}

@Composable
private fun NavScreen(two: Boolean) {
    val t = CybrTheme.tokens
    val c = t.colors
    val actions = if (two) {
        listOf(
            HudBottomAction("Create", c.green, {}, subtitle = "Workout"),
            HudBottomAction("Start", c.cyan, {}, subtitle = "Workout"),
        )
    } else {
        listOf(
            HudBottomAction("Create", c.green, {}, subtitle = "Workout"),
            HudBottomAction("Start", c.cyan, {}, subtitle = "Session"),
            HudBottomAction("Log", c.gold, {}, subtitle = "History"),
        )
    }
    Column(Modifier.size(360.dp, 640.dp).background(c.bg)) {
        HudHeader(
            title = { Text("// ONIFIT", style = t.type.header, color = c.red) },
            status = { Text("READY", style = t.type.label, color = c.cyan) },
        )
        HudTabRow(
            listOf(
                HudRowTab("Train", "Train", selected = true) {},
                HudRowTab("Plan", "Plan") {},
                HudRowTab("Log", "Log") {},
            ),
            modifier = Modifier.padding(horizontal = t.spacing.gutter, vertical = t.spacing.m),
        )
        Spacer(Modifier.weight(1f))
        HudBottomBar(actions)
    }
}

@Composable
private fun FormScreen() {
    val t = CybrTheme.tokens
    val c = t.colors
    var title by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("20 NOV") }
    var startTime by remember { mutableStateOf("06:00") }
    var end by remember { mutableStateOf("20 NOV") }
    var endTime by remember { mutableStateOf("07:00") }
    var zone by remember { mutableStateOf("") }
    var rule by remember { mutableStateOf("") }
    Column(Modifier.size(360.dp, 720.dp).background(c.bg)) {
        HudHeader(
            title = { Text("// WORKOUT", style = t.type.header, color = c.red) },
            status = {},
        )
        Column(Modifier.weight(1f).padding(t.spacing.gutter)) {
            HudForm {
                HudFormRow("Title") { HudTextField(title, { title = it }, placeholder = "name") }
                HudFormRow("Location") { HudTextField(place, { place = it }, placeholder = "room") }
                HudFormRow("Notes") { HudTextField(notes, { notes = it }, placeholder = "optional") }
                HudFormRow("Start", label2 = "Time", field2 = { HudTextField(startTime, { startTime = it }) }) {
                    HudTextField(start, { start = it })
                }
                HudFormRow("End", label2 = "Time", field2 = { HudTextField(endTime, { endTime = it }) }) {
                    HudTextField(end, { end = it })
                }
                HudFormRow("Zone") { HudTextField(zone, { zone = it }, placeholder = "a") }
                HudFormRow("Rrule") { HudTextField(rule, { rule = it }, placeholder = "weekly") }
            }
        }
        HudBottomBar(
            listOf(
                HudBottomAction("Cancel", c.red, {}),
                HudBottomAction("Save", c.green, {}),
            ),
            compact = true,
        )
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterNavActivity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
