package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import com.oni3xe.chromekit.theme.ButtonStyle
import com.oni3xe.chromekit.HudTextField
import com.oni3xe.chromekit.HudTimePickerPanel
import com.oni3xe.chromekit.HudTimePickerButton
import com.oni3xe.chromekit.HudTimePicker
import com.oni3xe.chromekit.HudDatePickerPanel
import com.oni3xe.chromekit.HudDatePickerButton
import com.oni3xe.chromekit.HudDatePicker
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HudDockAction
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudList
import com.oni3xe.chromekit.HudListRow
import com.oni3xe.chromekit.HudMainDock
import com.oni3xe.chromekit.HudMoreItem
import com.oni3xe.chromekit.HudMoreMenuContent
import com.oni3xe.chromekit.HudNavTabs
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.theme.ChromekitSettingsContent
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.CybrTheme
import java.io.File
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
 * ChromeKit 1.5.1: tab and dock labels never clip, the More menu, tab accessibility, the theme
 * picker as a separator list, and the previews of those. PNG directory: -Dchromekit.shots=DIR.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w720dp-h1600dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class LayoutV151Test {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterV151Activity()).around(rule)

    private val noInset = WindowInsets(0.dp)

    private fun wide(b: DpRect) = (b.right.value - b.left.value).toDouble()

    /** Every text node under [tag] with the text-layout result it reports. A clipped label is wider than the room its box gave it. */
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
                    // didOverflowWidth is true for any unwrapped text narrower than its box, so compare the text's own width with the room it was given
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

    // ---- 1. tabs: 3 page tabs + SETTINGS never clip ------------------------------------------

    private fun tabsAt(widthDp: Int, pages: Int) {
        rule.setContent {
            CybrTheme {
                Box(Modifier.width(widthDp.dp).padding(horizontal = 12.dp).testTag("tabs")) { Tabs(pages) }
            }
        }
        rule.waitForIdle()
        assertNoClippedText("tabs", "$pages tabs + Settings at ${widthDp}dp")
        val set = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertEquals("Settings is the far-right tab", (widthDp - 12).toDouble(), set.right.value.toDouble(), 0.6)
    }

    @Test fun clockTabsAt411DoNotClip() = tabsAt(411, 3)
    @Test fun clockTabsAt400DoNotClip() = tabsAt(400, 3)
    @Test fun clockTabsAt392DoNotClip() = tabsAt(392, 3)
    @Test fun clockTabsAt360DoNotClip() = tabsAt(360, 3)
    @Test fun clockTabsAt344DoNotClip() = tabsAt(344, 3)
    @Test fun clockTabsAt320DoNotClip() = tabsAt(320, 3)
    @Test fun twoTabsAt280DoNotClip() = tabsAt(280, 2)
    @Test fun fiveTabsAt360DoNotClip() = tabsAt(360, 4)

    @Test fun settingsFallsBackToTheSquareIconWhenTheLabelDoesNotFit() {
        rule.setContent { CybrTheme { Box(Modifier.width(320.dp).padding(horizontal = 12.dp)) { Tabs(3) } } }
        rule.waitForIdle()
        val set = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        // 4 labelled tabs do not hold SETTINGS in 296dp: the square icon tab is used instead of clipping it
        assertEquals(48.0, wide(set), 0.6)
        rule.onAllNodesWithText("SETTINGS").assertCountEquals(0)
    }

    @Test fun settingsKeepsItsLabelWhenItFits() {
        rule.setContent { CybrTheme { Box(Modifier.width(600.dp).padding(horizontal = 12.dp)) { Tabs(2) } } }
        rule.waitForIdle()
        rule.onNodeWithText("SETTINGS").assertExists()
    }

    // ---- 2. dock: labels always fit ----------------------------------------------------------

    private fun dockAt(widthDp: Int) {
        rule.setContent {
            CybrTheme {
                val c = CybrTheme.tokens.colors
                Box(Modifier.width(widthDp.dp).testTag("dock")) {
                    HudMainDock(HudDockAction("Create", c.green, {}), onMore = {}, secondary = HudDockAction("Search", c.cyan, {}), windowInsets = noInset)
                }
            }
        }
        rule.waitForIdle()
        assertNoClippedText("dock", "3 buttons at ${widthDp}dp")
    }

    @Test fun dockLabelsFitAt360() = dockAt(360)
    @Test fun dockLabelsFitAt344() = dockAt(344)
    @Test fun dockLabelsFitAt320() = dockAt(320)
    @Test fun dockLabelsFitAt280() = dockAt(280)

    @Test fun aLongLabelIsScaledOrBareNotClipped() {
        rule.setContent {
            CybrTheme {
                val c = CybrTheme.tokens.colors
                Box(Modifier.width(320.dp).testTag("dock")) {
                    HudMainDock(HudDockAction("Synchronise", c.green, {}), onMore = {}, secondary = HudDockAction("Customize", c.cyan, {}), windowInsets = noInset)
                }
            }
        }
        rule.waitForIdle()
        assertNoClippedText("dock", "long labels at 320dp")
    }

    @Test fun twoButtonsKeepTheBracketedLabel() {
        rule.setContent {
            CybrTheme { Box(Modifier.width(360.dp)) { HudMainDock(HudDockAction("Create", CybrTheme.tokens.colors.green, {}), onMore = {}, windowInsets = noInset) } }
        }
        rule.waitForIdle()
        rule.onNodeWithText("[ CREATE ]").assertExists()
    }

    // ---- 3. the More menu ---------------------------------------------------------------------

    @Test fun moreOpensTheMenuAboveTheDockAndItemsRun() {
        var imported = 0
        rule.setContent {
            CybrTheme {
                val c = CybrTheme.tokens.colors
                Box(Modifier.size(360.dp, 600.dp)) {
                    Box(Modifier.align(androidx.compose.ui.Alignment.BottomStart).width(360.dp)) {
                        HudMainDock(
                            HudDockAction("Create", c.green, {}),
                            moreItems = listOf(HudMoreItem("Import", { imported++ }), HudMoreItem("Export", {}), HudMoreItem("Sync", {}, enabled = false)),
                            windowInsets = noInset,
                        )
                    }
                }
            }
        }
        rule.onAllNodesWithText("IMPORT").assertCountEquals(0)
        rule.onNodeWithContentDescription("More").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("IMPORT").assertExists()
        rule.onNodeWithText("EXPORT").assertExists()
        val more = rule.onNodeWithContentDescription("More").getUnclippedBoundsInRoot()
        val imp = rule.onNodeWithText("IMPORT").getUnclippedBoundsInRoot()
        val sync = rule.onNodeWithText("SYNC").getUnclippedBoundsInRoot()
        assertTrue("the menu sits above the dock", sync.bottom.value <= more.top.value)
        assertTrue("items are a column", imp.bottom.value <= rule.onNodeWithText("EXPORT").getUnclippedBoundsInRoot().top.value)
        assertTrue("right-aligned over More", imp.right.value <= more.right.value + 0.6)
        rule.onNodeWithText("IMPORT").performClick()
        rule.waitForIdle()
        rule.runOnIdle { assertEquals(1, imported) }
        rule.onAllNodesWithText("IMPORT").assertCountEquals(0)
    }

    @Test fun aDisabledMenuItemDoesNothing() {
        var ran = 0
        rule.setContent {
            CybrTheme {
                Box(Modifier.size(360.dp, 600.dp)) {
                    Box(Modifier.align(androidx.compose.ui.Alignment.BottomStart).width(360.dp)) {
                        HudMainDock(HudDockAction("Create", CybrTheme.tokens.colors.green, {}), moreItems = listOf(HudMoreItem("Sync", { ran++ }, enabled = false)), windowInsets = noInset)
                    }
                }
            }
        }
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("SYNC").performClick()
        rule.runOnIdle { assertEquals(0, ran) }
    }

    @Test fun anAppPageMoreStillWorks() {
        var more = 0
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { HudMainDock(HudDockAction("Create", CybrTheme.tokens.colors.green, {}), onMore = { more++ }, windowInsets = noInset) } } }
        rule.onNodeWithContentDescription("More").performClick()
        rule.runOnIdle { assertEquals(1, more) }
    }

    // ---- 4. tab accessibility -----------------------------------------------------------------

    @Test fun tabsExposeRoleTabAndSelectedState() {
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { Tabs(2, selected = 1) } } }
        rule.waitForIdle()
        val isTab = SemanticsMatcher("Role.Tab") { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
        rule.onNodeWithContentDescription("T1").assert(isTab).assertIsSelected()
        rule.onNodeWithContentDescription("T0").assert(isTab).assertIsNotSelected()
        rule.onNodeWithContentDescription("Settings").assert(isTab).assertIsNotSelected()
    }

    @Test fun settingsTabIsSelectedWhenOpen() {
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { Tabs(2, settingsSelected = true) } } }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Settings").assertIsSelected()
        rule.onNodeWithContentDescription("T0").assertIsNotSelected()
    }

    @Test fun theIconSettingsTabIsAlsoATabAndSelectable() {
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { Tabs(4, settingsSelected = true) } } }
        rule.waitForIdle()
        val isTab = SemanticsMatcher("Role.Tab") { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
        rule.onNodeWithContentDescription("Settings").assert(isTab).assertIsSelected()
    }

    // ---- 5. the theme picker is a separator list ----------------------------------------------

    @Test fun themeRowsRunEdgeToEdgeAndHaveNoBox() {
        rule.setContent { ChromekitTheme { Box(Modifier.size(360.dp, 900.dp).background(CybrTheme.tokens.colors.bg)) { ChromekitSettingsContent() } } }
        rule.waitForIdle()
        val rows = rule.onAllNodes(SemanticsMatcher("theme row") { it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.endsWith(" theme") } == true })
        val n = rows.fetchSemanticsNodes().size
        assertTrue("the picker lists the themes", n >= 2)
        for (i in 0 until n) {
            val b = rows[i].getUnclippedBoundsInRoot()
            assertEquals("row $i starts at the screen edge", 0.0, b.left.value.toDouble(), 0.6)
            assertEquals("row $i ends at the screen edge", 360.0, b.right.value.toDouble(), 0.6)
        }
        if (n >= 2) {
            val first = rows[0].getUnclippedBoundsInRoot()
            val second = rows[1].getUnclippedBoundsInRoot()
            // no gap between rows but the 1dp separator
            assertEquals(first.bottom.value + 1.0, second.top.value.toDouble(), 0.6)
        }
    }

    // ---- 1.5.1 additions: list state and scrollbar, leading, dimmed, multi-line, pickers -------------

    @Test fun aTapOnTheLeadingAvatarPressesTheWholeRow() {
        var taps = 0
        rule.setContent {
            CybrTheme {
                Box(Modifier.width(360.dp)) {
                    HudListRow("Ada", Modifier.testTag("row"), subtitle = "online", leading = { Box(Modifier.size(40.dp).testTag("avatar")) }, onClick = { taps++ })
                }
            }
        }
        rule.waitForIdle()
        val row = rule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        val av = rule.onNodeWithTag("avatar", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("the avatar is inside the row, after the gutter", av.left.value >= row.left.value + Tokens.Space.GUTTER - 0.6f)
        assertTrue(av.right.value <= row.right.value && av.bottom.value <= row.bottom.value)
        rule.onNodeWithTag("avatar", useUnmergedTree = true).performClick()
        rule.runOnIdle { assertEquals(1, taps) }
    }

    @Test fun selectingARowWithAnAvatarDoesNotMoveTheAvatar() {
        var sel by mutableStateOf(false)
        rule.setContent {
            CybrTheme { Box(Modifier.width(360.dp)) { HudListRow("Ada", selected = sel, leading = { Box(Modifier.size(40.dp).testTag("avatar")) }, onClick = {}) } }
        }
        rule.waitForIdle()
        val before = rule.onNodeWithTag("avatar", useUnmergedTree = true).getUnclippedBoundsInRoot().left
        rule.runOnIdle { sel = true }
        rule.waitForIdle()
        assertEquals(before.value, rule.onNodeWithTag("avatar", useUnmergedTree = true).getUnclippedBoundsInRoot().left.value, 0.01f)
    }

    @Test fun aDimmedRowIsStillTappableAndSaysSo() {
        var taps = 0
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(360.dp)) {
                    HudListRow("Archived", Modifier.testTag("dim"), dimmed = true, onClick = { taps++ })
                    HudListRow("Off", Modifier.testTag("off"), enabled = false, onClick = { taps += 100 })
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("dim").performClick()
        rule.runOnIdle { assertEquals(1, taps) }
        rule.onNodeWithTag("dim").assert(SemanticsMatcher("Dimmed") { it.config.getOrNull(SemanticsProperties.StateDescription) == "Dimmed" })
        rule.onNodeWithTag("off").performClick()
        rule.runOnIdle { assertEquals("a disabled row ignores the tap", 1, taps) }
    }

    @Test fun listTakesAStateAndDrawsAThinScrollbarOnlyWhenAsked() {
        lateinit var state: androidx.compose.foundation.lazy.LazyListState
        var bar by mutableStateOf(false)
        rule.setContent {
            CybrTheme {
                state = androidx.compose.foundation.lazy.rememberLazyListState()
                Box(Modifier.size(360.dp, 400.dp).background(CybrTheme.tokens.colors.bg).testTag("list")) {
                    HudList(List(60) { "Item $it" }, state = state, scrollbar = bar) { HudListRow(it) }
                }
            }
        }
        rule.waitForIdle()
        fun edgePixels(): Int {
            val img = rule.onNodeWithTag("list").captureToImage()
            val px = IntArray(img.width * img.height)
            img.readPixels(px)
            val bg = px[0]
            var n = 0
            // the 2 px just inside the end edge, skipping the 1dp separators by counting only runs taller than 4px
            for (x in img.width - 3 until img.width - 1) {
                var run = 0
                for (y in 0 until img.height) {
                    if (px[y * img.width + x] != bg) run++ else { if (run > 4) n += run; run = 0 }
                }
                if (run > 4) n += run
            }
            return n
        }
        val without = edgePixels()
        rule.runOnIdle { bar = true }
        rule.waitForIdle()
        val with = edgePixels()
        assertTrue("scrollbar drawn: $with vs $without", with > without + 100)
        rule.runOnIdle { kotlinx.coroutines.runBlocking { state.scrollToItem(30) } }
        rule.waitForIdle()
        assertTrue("the hoisted state scrolled the list", state.firstVisibleItemIndex >= 29)
        rule.onNodeWithText("Item 30").assertExists()
    }

    @Test fun noScrollbarWhenTheListFits() {
        var bar by mutableStateOf(true)
        rule.setContent {
            CybrTheme { Box(Modifier.size(360.dp, 600.dp).background(CybrTheme.tokens.colors.bg).testTag("list")) { HudList(listOf("a", "b"), scrollbar = bar) { HudListRow(it) } } }
        }
        rule.waitForIdle()
        val img = rule.onNodeWithTag("list").captureToImage()
        val px = IntArray(img.width * img.height)
        img.readPixels(px)
        val bg = px[0]
        var run = 0
        var tall = 0
        for (y in 0 until img.height) { if (px[y * img.width + img.width - 2] != bg) run++ else { if (run > 4) tall++; run = 0 } }
        assertEquals(0, tall)
    }

    @Test fun multilineFieldGrowsToMaxLinesAndSingleLineIsUnchanged() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(360.dp)) {
                    HudTextField("one line", {}, Modifier.testTag("f1"))
                    HudTextField("", {}, Modifier.testTag("f3"), label = "Notes", minLines = 3, maxLines = 3)
                    HudTextField("a\nb\nc\nd\ne", {}, Modifier.testTag("f5"), minLines = 1, maxLines = 5)
                    HudTextField("a\nb\nc\nd\ne\nf\ng\nh", {}, Modifier.testTag("f3cap"), minLines = 1, maxLines = 3)
                }
            }
        }
        rule.waitForIdle()
        fun h(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { (it.bottom.value - it.top.value).toDouble() }
        assertEquals("single line keeps its 48dp slot", Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.toDouble(), h("f1"), 0.6)
        assertTrue("minLines 3 is taller than one line: ${h("f3")} vs ${h("f1")}", h("f3") > h("f1") + 24)
        assertTrue("five lines are taller than three: ${h("f5")} vs ${h("f3")}", h("f5") > h("f3") + 20)
        assertEquals("eight lines stop at maxLines 3", h("f3"), h("f3cap"), 6.0)
    }

    @Test fun multilineRejectsMaxBelowMin() {
        val thrown = runCatching {
            rule.setContent { CybrTheme { HudTextField("", {}, minLines = 3, maxLines = 2) } }
        }.exceptionOrNull()
        var c = thrown
        var found = false
        while (c != null) { if (c is IllegalArgumentException && c.message?.contains("maxLines") == true) found = true; c = c.cause }
        assertTrue("got $thrown", found)
    }

    @Test fun datePickerPicksADayInANextMonthAndSetReturnsIt() {
        var picked: java.time.LocalDate? = null
        rule.setContent { CybrTheme { HudDatePicker(java.time.LocalDate.of(2026, 12, 1), { picked = it }, {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("// PICK DATE").assertExists()
        rule.onNodeWithText("DECEMBER 2026").assertExists()
        rule.onNodeWithContentDescription("2026-12-01").assertIsSelected()
        rule.onNodeWithContentDescription("Next month").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("JANUARY 2027").assertExists()
        rule.onNodeWithContentDescription("2027-01-15").performClick()
        rule.onNodeWithContentDescription("2027-01-15").assertIsSelected()
        rule.onNodeWithText("SET").performClick()
        rule.runOnIdle { assertEquals(java.time.LocalDate.of(2027, 1, 15), picked) }
    }

    @Test fun datePickerHonoursTheRangeAndClampsTheStart() {
        var picked: java.time.LocalDate? = null
        rule.setContent {
            CybrTheme {
                HudDatePicker(
                    java.time.LocalDate.of(2026, 12, 1), { picked = it }, {},
                    min = java.time.LocalDate.of(2026, 12, 5), max = java.time.LocalDate.of(2026, 12, 20),
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("2026-12-05").assertIsSelected()
        rule.onNodeWithContentDescription("2026-12-03").performClick() // disabled: ignored
        rule.onNodeWithContentDescription("2026-12-05").assertIsSelected()
        rule.onNodeWithContentDescription("2026-12-25").performClick() // disabled: ignored
        rule.onNodeWithContentDescription("2026-12-05").assertIsSelected()
        rule.onNodeWithContentDescription("2026-12-12").performClick()
        rule.onNodeWithText("SET").performClick()
        rule.runOnIdle { assertEquals(java.time.LocalDate.of(2026, 12, 12), picked) }
    }

    @Test fun backDismissesWithoutPicking() {
        var picked = 0
        var dismissed = 0
        rule.setContent { CybrTheme { HudDatePicker(java.time.LocalDate.of(2026, 12, 1), { picked++ }, { dismissed++ }) } }
        rule.waitForIdle()
        rule.onNodeWithText("BACK").performClick()
        rule.runOnIdle { assertEquals(0, picked); assertEquals(1, dismissed) }
    }

    @Test fun timePickerStepsHoursAndMinutes() {
        var picked: java.time.LocalTime? = null
        rule.setContent { CybrTheme { HudTimePicker(java.time.LocalTime.of(23, 30), { picked = it }, {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("23:30").assertExists()
        rule.onNodeWithContentDescription("Hour up").performClick()
        rule.onNodeWithText("00:30").assertExists()
        rule.onNodeWithContentDescription("Minutes up 5").performClick()
        rule.onNodeWithContentDescription("Minute down").performClick()
        rule.onNodeWithText("00:34").assertExists()
        rule.onNodeWithText("SET").performClick()
        rule.runOnIdle { assertEquals(java.time.LocalTime.of(0, 34), picked) }
    }

    @Test fun twelveHourPickerHasAmPm() {
        var picked: java.time.LocalTime? = null
        rule.setContent { CybrTheme { HudTimePicker(java.time.LocalTime.of(9, 30), { picked = it }, {}, is24Hour = false) } }
        rule.waitForIdle()
        rule.onNodeWithText("09:30 AM").assertExists()
        rule.onNodeWithText("PM").performClick()
        rule.onNodeWithText("09:30 PM").assertExists()
        rule.onNodeWithText("SET").performClick()
        rule.runOnIdle { assertEquals(java.time.LocalTime.of(21, 30), picked) }
    }

    @Test fun pickerButtonsAreInWindowButtonsThatOpenTheDialogs() {
        var date by mutableStateOf<java.time.LocalDate?>(null)
        var time by mutableStateOf<java.time.LocalTime?>(null)
        rule.setContent {
            CybrTheme {
                Column {
                    HudDatePickerButton(date, { date = it })
                    HudTimePickerButton(time, { time = it })
                }
            }
        }
        rule.waitForIdle()
        // segmented by default: bare caps, never a plain box and never bracketed
        rule.onNodeWithText("PICK DATE").assertExists()
        rule.onNodeWithText("PICK TIME").assertExists()
        rule.onAllNodesWithText("[ PICK DATE ]").assertCountEquals(0)
        rule.onNodeWithText("PICK DATE").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("// PICK DATE").assertExists()
        rule.onNodeWithText("SET").performClick()
        rule.waitForIdle()
        rule.runOnIdle { assertTrue(date != null) }
        rule.onAllNodesWithText("// PICK DATE").assertCountEquals(0)
        rule.onNodeWithText(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE.format(date)).assertExists()
        rule.onNodeWithText("PICK TIME").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("// PICK TIME").assertExists()
        rule.onNodeWithText("BACK").performClick()
        rule.waitForIdle()
        rule.runOnIdle { assertEquals("Back leaves the time unchanged", null, time) }
    }

    @Test fun pickerButtonsFollowTheLauncherStyle() {
        rule.setContent { CybrTheme(buttonStyle = ButtonStyle.Terminal) { HudDatePickerButton(null, {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("> PICK DATE").assertExists()
    }

    // ---- previews -----------------------------------------------------------------------------

    @Test fun shotClockTabs411() = shot("tabs-411dp-settings-fits.png") {
        val c = CybrTheme.tokens.colors
        Column(Modifier.background(c.bg).padding(vertical = 8.dp)) {
            listOf(411, 392, 360, 344, 320).forEach { w ->
                Text("  3 PAGE TABS + SETTINGS AT ${w}DP", style = CybrTheme.tokens.type.data, color = c.textMuted, modifier = Modifier.padding(vertical = 8.dp))
                Box(Modifier.width(w.dp).padding(horizontal = 12.dp)) { Tabs(3, selected = 0, names = listOf("ALL", "ON", "OFF")) }
            }
        }
    }

    @Test fun shotDockLabels360() = shot("dock-labels-fit-360.png") {
        val c = CybrTheme.tokens.colors
        Column(Modifier.background(c.bg).padding(bottom = 8.dp)) {
            listOf(360, 344, 320, 280).forEach { w ->
                Text("  3 BUTTONS AT ${w}DP", style = CybrTheme.tokens.type.data, color = c.textMuted, modifier = Modifier.padding(vertical = 8.dp))
                Box(Modifier.width(w.dp)) {
                    HudMainDock(HudDockAction("Create", c.green, {}), onMore = {}, secondary = HudDockAction("Set", c.cyan, {}, contentDescription = "Settings"), windowInsets = noInset)
                }
            }
        }
    }

    @Test fun shotMoreMenu() = shot("more-menu.png") {
        MoreMenuScreen()
    }

    @Test fun shotThemePickerList() = shot("settings-theme-list.png") {
        ChromekitTheme { Box(Modifier.size(360.dp, 640.dp).background(CybrTheme.tokens.colors.bg)) { ChromekitSettingsContent() } }
    }

    @Test fun shotDatePicker() = shot("date-picker.png") {
        PickerBoard { HudDatePickerPanel(java.time.LocalDate.of(2026, 12, 15), {}, {}, max = java.time.LocalDate.of(2026, 12, 28)) }
    }

    @Test fun shotTimePicker() = shot("time-picker.png") {
        val c = CybrTheme.tokens.colors
        Column(Modifier.background(c.bg).padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) {
            Text("  360DP", style = CybrTheme.tokens.type.data, color = c.textMuted)
            Box(Modifier.width(360.dp).padding(horizontal = 24.dp)) {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) {
                    HudTimePickerPanel(java.time.LocalTime.of(9, 30), {}, {})
                    HudTimePickerPanel(java.time.LocalTime.of(21, 5), {}, {}, is24Hour = false)
                }
            }
            Text("  411DP", style = CybrTheme.tokens.type.data, color = c.textMuted)
            Box(Modifier.width(411.dp).padding(horizontal = 24.dp)) {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) {
                    HudTimePickerPanel(java.time.LocalTime.of(9, 30), {}, {})
                    HudTimePickerPanel(java.time.LocalTime.of(21, 5), {}, {}, is24Hour = false)
                }
            }
        }
    }

    @Test fun shotListRows() = shot("list-leading-dimmed-scrollbar.png") { ListRowsBoard() }

    @Test fun shotMultilineField() = shot("text-field-multiline.png") {
        val c = CybrTheme.tokens.colors
        Column(Modifier.width(360.dp).background(c.bg).padding(12.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            HudTextField("Gym", {}, label = "Title")
            HudTextField("Bring the red bag.\nCall Sam about the weekend.\nBuy tape.", {}, label = "Notes", minLines = 3, maxLines = 5)
            HudTextField("", {}, label = "Notes", placeholder = "Three lines, then it grows", minLines = 3, maxLines = 5)
        }
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent { CybrTheme { Box(Modifier.testTag("shot")) { content() } } }
        rule.waitForIdle()
        val f = out(name)
        rule.onNodeWithTag("shot").captureRoboImage(f, RoborazziOptions(taskType = RoborazziTaskType.Record))
        assertTrue("missing $f", f.isFile && f.length() > 0)
    }

    private fun out(name: String): File {
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-layout-v151")
        dir.mkdirs()
        return File(dir, name)
    }
}

@Composable
private fun PickerBoard(content: @Composable () -> Unit) {
    Box(Modifier.width(360.dp).background(CybrTheme.tokens.colors.bg).padding(24.dp)) { content() }
}

@Composable
private fun ListRowsBoard() {
    val t = CybrTheme.tokens
    val people = listOf("Ada Lovelace" to "online", "Grace Hopper" to "09:41", "Linus" to "archived", "Margaret" to "yesterday", "Alan" to "Mon",
        "Barbara" to "Sun", "Edsger" to "Sat", "Donald" to "Fri", "Ken" to "Thu", "Dennis" to "Wed")
    Box(Modifier.size(360.dp, 520.dp).background(t.colors.bg)) {
        HudList(people, scrollbar = true) { (name, sub) ->
            HudListRow(
                name, subtitle = sub, dimmed = name == "Linus", selected = name == "Grace Hopper",
                leading = {
                    Box(Modifier.size(40.dp).background(t.colors.redDeep), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text(name.take(1), style = t.type.header, color = t.colors.red)
                    }
                },
                onClick = {},
            )
        }
    }
}

@Composable
private fun Tabs(pages: Int, selected: Int = 0, settingsSelected: Boolean = false, names: List<String> = listOf("TML", "DAY", "MON", "TASKS", "MAP", "LOG")) {
    HudNavTabs(
        tabs = List(pages) { i -> HudRowTab(names[i], "T$i", selected = !settingsSelected && i == selected) {} },
        settingsSelected = settingsSelected,
        onSettings = {},
    )
}

/** The preview of the More menu: a list screen, the dock, and the menu list open above More (drawn inline). */
@Composable
private fun MoreMenuScreen() {
    val t = CybrTheme.tokens
    val items = listOf(HudMoreItem("Import", {}), HudMoreItem("Export", {}), HudMoreItem("Sync now", {}), HudMoreItem("About", {}))
    Box(Modifier.size(360.dp, 560.dp).background(t.colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            HudHeader(title = { Text("// ONICLOCK", style = t.type.header, color = t.colors.red) }, status = {})
            HudList(listOf("06:45  Flight", "07:30  Wake", "09:00  Gym", "22:15  Lights out"), Modifier.weight(1f)) { HudListRow(it) }
            HudMainDock(HudDockAction("Create", t.colors.green, {}), moreItems = items, windowInsets = WindowInsets(0.dp))
        }
        // the popup opens 8dp above the More button's 48dp slot; the dock has 8dp padding below it
        HudMoreMenuContent(
            items, {},
            Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(end = 12.dp, bottom = 8.dp + 48.dp + 8.dp + 8.dp),
        )
    }
}

private class RegisterV151Activity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
