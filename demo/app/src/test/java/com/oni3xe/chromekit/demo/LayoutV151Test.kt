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
