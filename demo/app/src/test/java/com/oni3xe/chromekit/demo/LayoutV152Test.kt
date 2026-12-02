package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HUD_LIST_ROW_COMPACT_HEIGHT_DP
import com.oni3xe.chromekit.HudForm
import com.oni3xe.chromekit.HudFormRow
import com.oni3xe.chromekit.HudList
import com.oni3xe.chromekit.HudListRow
import com.oni3xe.chromekit.HudTextField
import com.oni3xe.chromekit.HudMoreItem
import com.oni3xe.chromekit.HudMoreMenuContent
import com.oni3xe.chromekit.HudTimePickerPanel
import com.oni3xe.chromekit.HudWindowButton
import com.oni3xe.chromekit.hudScrollbar
import com.oni3xe.chromekit.theme.CybrTheme
import java.io.File
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * ChromeKit 1.5.2: More menu raised surface, fillCell in-window buttons, reusable hudScrollbar,
 * time picker spacing at 360dp and 411dp, list row long-press / compact / ellipsis / trailing slots,
 * and top-aligned form labels. PNG directory: -Dchromekit.shots=DIR.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w720dp-h1600dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class LayoutV152Test {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterV152Activity()).around(rule)

    @Test fun moreMenuFillIsRaisedAboveThePage() {
        rule.setContent {
            CybrTheme {
                val t = CybrTheme.tokens
                Box(Modifier.size(360.dp, 400.dp).background(t.colors.bg).testTag("page")) {
                    HudList(listOf("06:45  Flight", "07:30  Wake", "09:00  Gym"), Modifier.fillMaxSize()) { HudListRow(it) }
                    HudMoreMenuContent(
                        listOf(HudMoreItem("Import", {}), HudMoreItem("Export", {})), {},
                        Modifier.align(Alignment.Center).testTag("menu"),
                    )
                }
            }
        }
        rule.waitForIdle()
        val page = rule.onNodeWithTag("page").captureToImage()
        val menu = rule.onNodeWithTag("menu").captureToImage()
        val pagePx = IntArray(page.width * page.height).also { page.readPixels(it) }
        val menuPx = IntArray(menu.width * menu.height).also { menu.readPixels(it) }
        val bg = pagePx[2] // a page pixel near the top-start, on the bg, not a separator
        // a pixel inside the menu, inset past the 2dp accent border
        val inner = menuPx[(menu.height / 2) * menu.width + 8]
        assertTrue("menu fill must differ from the page bg (raised surface), menu=$inner bg=$bg", inner != bg)
        rule.onNodeWithText("IMPORT").assertExists()
        rule.onNodeWithText("EXPORT").assertExists()
    }

    @Test fun fillCellMakesKeypadButtonsShareTheRow() {
        rule.setContent {
            CybrTheme {
                Row(Modifier.width(360.dp).height(48.dp).testTag("row")) {
                    listOf("1", "2", "3").forEach { key ->
                        HudWindowButton(key, Modifier.weight(1f).testTag("k$key"), fillCell = true, onClick = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        val row = rule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        val w1 = wide(rule.onNodeWithTag("k1").getUnclippedBoundsInRoot())
        val w2 = wide(rule.onNodeWithTag("k2").getUnclippedBoundsInRoot())
        val w3 = wide(rule.onNodeWithTag("k3").getUnclippedBoundsInRoot())
        val rowW = wide(row)
        assertTrue("keys share the row: $w1 $w2 $w3 of $rowW", kotlin.math.abs(w1 + w2 + w3 - rowW) < 1.0)
        assertTrue("each key fills about a third: $w1", kotlin.math.abs(w1 - rowW / 3) < 1.0)
        assertTrue("keys are equal: $w1 $w2 $w3", kotlin.math.abs(w1 - w2) < 0.6 && kotlin.math.abs(w2 - w3) < 0.6)
    }

    @Test fun hudScrollbarCanDecorateAPlainLazyColumn() {
        rule.setContent {
            CybrTheme {
                val state = rememberLazyListState()
                val items = List(40) { "Row $it" }
                Box(Modifier.size(360.dp, 400.dp).background(CybrTheme.tokens.colors.bg).testTag("list")) {
                    LazyColumn(Modifier.fillMaxSize().hudScrollbar(state), state = state) {
                        items(items) { Text(it, color = CybrTheme.tokens.colors.text, modifier = Modifier.padding(12.dp)) }
                    }
                }
            }
        }
        rule.waitForIdle()
        val img = rule.onNodeWithTag("list").captureToImage()
        val px = IntArray(img.width * img.height)
        img.readPixels(px)
        val bg = px[0]
        var n = 0
        for (x in img.width - 3 until img.width - 1) {
            var run = 0
            for (y in 0 until img.height) {
                if (px[y * img.width + x] != bg) run++ else { if (run > 4) n += run; run = 0 }
            }
            if (run > 4) n += run
        }
        assertTrue("reusable hudScrollbar draws a thumb: edgeRuns=$n", n > 100)
    }

    @Test fun timePickerIsNotCrampedAt360() = timePickerAt(360)

    @Test fun timePickerIsNotCrampedAt411() = timePickerAt(411)

    private fun timePickerAt(widthDp: Int) {
        rule.setContent {
            CybrTheme {
                Box(Modifier.width(widthDp.dp).background(CybrTheme.tokens.colors.bg).padding(24.dp).testTag("picker")) {
                    HudTimePickerPanel(LocalTime.of(9, 30), {}, {}, is24Hour = false)
                }
            }
        }
        rule.waitForIdle()
        assertNoClippedText("picker", "time picker at ${widthDp}dp")
        val minus5 = rule.onNodeWithContentDescription("Minutes down 5").getUnclippedBoundsInRoot()
        val plus5 = rule.onNodeWithContentDescription("Minutes up 5").getUnclippedBoundsInRoot()
        val hourUp = rule.onNodeWithContentDescription("Hour up").getUnclippedBoundsInRoot()
        assertTrue("minute key is at least a 48dp target at ${widthDp}dp: ${wide(minus5)}", wide(minus5) >= 47.0)
        assertTrue("minute keys have room at ${widthDp}dp", wide(plus5) >= 47.0)
        assertTrue("hour keys have room at ${widthDp}dp: ${wide(hourUp)}", wide(hourUp) >= 47.0)
        rule.onNodeWithText("09:30 AM").assertExists()
        rule.onNodeWithText("HOUR").assertExists()
        rule.onNodeWithText("MINUTE").assertExists()
        rule.onNodeWithText("AM/PM").assertExists()
    }


    @Test fun aLongPressOnARowFiresOnLongClickAndLeavesOnClick() {
        var clicks = 0
        var longs = 0
        rule.setContent {
            CybrTheme {
                Box(Modifier.width(360.dp)) {
                    HudListRow("Hold me", modifier = Modifier.testTag("row"), onLongClick = { longs++ }) { clicks++ }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("row").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.runOnIdle { assertEquals("long-press fires onLongClick", 1, longs); assertEquals("click is not also fired", 0, clicks) }
        rule.onNodeWithTag("row").performClick()
        rule.waitForIdle()
        rule.runOnIdle { assertEquals(1, clicks); assertEquals(1, longs) }
    }

    @Test fun aCompactRowIs36dpTall() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(360.dp)) {
                    HudListRow("Regular", modifier = Modifier.testTag("regular"))
                    HudListRow("Compact", modifier = Modifier.testTag("compact"), compact = true)
                }
            }
        }
        rule.waitForIdle()
        fun h(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { (it.bottom.value - it.top.value).toDouble() }
        assertEquals("compact min height", HUD_LIST_ROW_COMPACT_HEIGHT_DP.toDouble(), h("compact"), 0.6)
        assertTrue("default stays taller than compact: ${h("regular")}", h("regular") >= 63.0)
    }

    @Test fun subtitleEllipsisIsOptInAndSingleLine() {
        val long = "Bring the red bag and call Sam about the weekend plans for the long trip north."
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(240.dp)) {
                    HudListRow("Clip", subtitle = long, modifier = Modifier.testTag("clip"))
                    HudListRow("Ellipsis", subtitle = long, subtitleEllipsis = true, modifier = Modifier.testTag("ellip"))
                }
            }
        }
        rule.waitForIdle()
        fun layout(tag: String): TextLayoutResult {
            val node = rule.onNodeWithTag(tag).fetchSemanticsNode()
            val out = mutableListOf<TextLayoutResult>()
            fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
                n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                n.children.forEach(::walk)
            }
            walk(node)
            val body = out.filter { it.layoutInput.text.text == long }
            assertTrue("$tag: subtitle layout missing among ${out.map { it.layoutInput.text.text }}", body.isNotEmpty())
            return body.last()
        }
        val clip = layout("clip")
        val ellip = layout("ellip")
        assertFalse("default subtitle is not ellipsized", clip.isLineEllipsized(0))
        assertTrue("opt-in subtitle is ellipsized", ellip.isLineEllipsized(0))
        assertEquals(1, ellip.lineCount)
    }

    @Test fun trailingIsARowOfSlots() {
        rule.setContent {
            CybrTheme {
                Box(Modifier.width(360.dp)) {
                    HudListRow("Ada", trailing = {
                        Text("NOW", style = CybrTheme.tokens.type.label, color = CybrTheme.tokens.colors.cyan, modifier = Modifier.testTag("a"))
                        Text("OPEN", style = CybrTheme.tokens.type.label, color = CybrTheme.tokens.colors.cyan, modifier = Modifier.testTag("b"))
                    }, modifier = Modifier.testTag("row"))
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("NOW").assertExists()
        rule.onNodeWithText("OPEN").assertExists()
        val a = rule.onNodeWithTag("a").getUnclippedBoundsInRoot()
        val b = rule.onNodeWithTag("b").getUnclippedBoundsInRoot()
        assertTrue("slots sit on one row", kotlin.math.abs(a.top.value - b.top.value) < 1.0)
        assertTrue("second slot is to the right", b.left.value > a.right.value)
    }

    @Test fun formLabelSitsAtTheTopWhenAsked() {
        rule.setContent {
            CybrTheme {
                HudForm(Modifier.width(360.dp)) {
                    HudFormRow("Notes", modifier = Modifier.testTag("center")) {
                        HudTextField("Bring the red bag.\nCall Sam.\nBuy tape.", {}, Modifier.testTag("cfield"), minLines = 3, maxLines = 5)
                    }
                    HudFormRow("Notes", modifier = Modifier.testTag("top"), labelTop = true) {
                        HudTextField("Bring the red bag.\nCall Sam.\nBuy tape.", {}, Modifier.testTag("tfield"), minLines = 3, maxLines = 5)
                    }
                }
            }
        }
        rule.waitForIdle()
        // compare each row's top with the NOTES text inside it via unmerged nodes
        fun labelTop(rowTag: String): Double {
            val row = rule.onNodeWithTag(rowTag).fetchSemanticsNode()
            var top: Float? = null
            fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
                val text = n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
                if (text?.joinToString("") == "NOTES") {
                    top = n.boundsInRoot.top
                }
                n.children.forEach(::walk)
            }
            walk(row)
            assertTrue("NOTES missing in $rowTag", top != null)
            return top!!.toDouble()
        }
        fun fieldTop(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().top.value.toDouble()
        val density = rule.density.density
        val centerLabel = labelTop("center") / density
        val topLabel = labelTop("top") / density
        val centerField = fieldTop("cfield")
        val topField = fieldTop("tfield")
        assertTrue("default label is lower than the field top: label=$centerLabel field=$centerField", centerLabel > centerField + 4)
        assertTrue("labelTop lines the label up with the field: label=$topLabel field=$topField", kotlin.math.abs(topLabel - topField) < 6.0)
    }

    @Test fun shotTimePicker360() = shot("time-picker-360.png") { TimePickerBoard(360) }

    @Test fun shotTimePicker411() = shot("time-picker-411.png") { TimePickerBoard(411) }

    @Test fun shotFillCellKeypad() = shot("window-buttons-fill-cell.png") {
        val t = CybrTheme.tokens
        val keys = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("C", "0", "="))
        Column(Modifier.width(360.dp).background(t.colors.bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("  FILLCELL KEYPAD (360DP)", style = t.type.data, color = t.colors.textMuted)
            keys.forEach { row ->
                Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        HudWindowButton(key, Modifier.weight(1f), fillCell = true, onClick = {})
                    }
                }
            }
        }
    }


    @Test fun shotListRowVariants() = shot("list-row-compact-ellipsis-trailing.png") {
        val t = CybrTheme.tokens
        val long = "Bring the red bag and call Sam about the weekend plans for the long trip north."
        Column(Modifier.width(360.dp).background(t.colors.bg).padding(12.dp)) {
            Text("  DEFAULT 64DP", style = t.type.data, color = t.colors.textMuted, modifier = Modifier.padding(vertical = 8.dp))
            HudListRow("Ada Lovelace", subtitle = "online", trailing = { Text("NOW", style = t.type.label, color = t.colors.cyan) }, onClick = {})
            Text("  COMPACT 36DP + TRAILING SLOTS", style = t.type.data, color = t.colors.textMuted, modifier = Modifier.padding(vertical = 8.dp))
            HudListRow(
                "Grace Hopper", subtitle = "09:41", compact = true,
                trailing = {
                    Text("NOW", style = t.type.label, color = t.colors.cyan)
                    Text("OPEN", style = t.type.label, color = t.colors.red)
                },
                onClick = {},
            )
            Text("  SUBTITLE ELLIPSIS", style = t.type.data, color = t.colors.textMuted, modifier = Modifier.padding(vertical = 8.dp))
            HudListRow("Margaret", subtitle = long, subtitleEllipsis = true, onClick = {})
        }
    }

    @Test fun shotFormRowLabelTop() = shot("form-row-label-top.png") {
        val t = CybrTheme.tokens
        val notes = "Bring the red bag.\nCall Sam about the weekend.\nBuy tape."
        Column(Modifier.width(360.dp).background(t.colors.bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("  DEFAULT: LABEL CENTRED", style = t.type.data, color = t.colors.textMuted)
            HudForm {
                HudFormRow("Notes") { HudTextField(notes, {}, minLines = 3, maxLines = 5) }
            }
            Text("  LABELTOP = TRUE", style = t.type.data, color = t.colors.textMuted)
            HudForm {
                HudFormRow("Notes", labelTop = true) { HudTextField(notes, {}, minLines = 3, maxLines = 5) }
            }
        }
    }

    private fun wide(b: androidx.compose.ui.unit.DpRect) = (b.right.value - b.left.value).toDouble()

    private fun assertNoClippedText(tag: String, what: String) {
        val nodes = rule.onNodeWithTag(tag).fetchSemanticsNode()
        var checked = 0
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            val get = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
            if (get != null) {
                val out = mutableListOf<TextLayoutResult>()
                get(out)
                out.forEach {
                    checked++
                    val need = it.multiParagraph.maxIntrinsicWidth
                    val room = it.layoutInput.constraints.maxWidth
                    assertFalse("$what: '${it.layoutInput.text.text}' needs ${need}px of $room", need > room + 0.5f)
                }
            }
            n.children.forEach(::walk)
        }
        walk(nodes)
        assertTrue("$what: found no text to check", checked > 0)
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent { CybrTheme { Box(Modifier.testTag("shot")) { content() } } }
        rule.waitForIdle()
        val f = out(name)
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue("missing $f", f.isFile && f.length() > 0)
    }

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-layout-v152")
        dir.mkdirs()
        return File(dir, name)
    }
}

@Composable
private fun TimePickerBoard(widthDp: Int) {
    Box(Modifier.width(widthDp.dp).background(CybrTheme.tokens.colors.bg).padding(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HudTimePickerPanel(LocalTime.of(9, 30), {}, {})
            HudTimePickerPanel(LocalTime.of(21, 5), {}, {}, is24Hour = false)
        }
    }
}

private class RegisterV152Activity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
