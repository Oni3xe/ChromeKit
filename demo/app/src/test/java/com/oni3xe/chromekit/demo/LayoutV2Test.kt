package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HUD_BACK_CONFIRM_TITLE
import com.oni3xe.chromekit.HudBackConfirmPanel
import com.oni3xe.chromekit.HudDock
import com.oni3xe.chromekit.HudDockAction
import com.oni3xe.chromekit.HudForm
import com.oni3xe.chromekit.HudFormRow
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudList
import com.oni3xe.chromekit.HudListRow
import com.oni3xe.chromekit.HudNavTabs
import com.oni3xe.chromekit.HudRowButton
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.HudSeparator
import com.oni3xe.chromekit.HudTextField
import com.oni3xe.chromekit.HudWindowButton
import com.oni3xe.chromekit.HudWindowButtonRow
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.hudDockMetrics
import com.oni3xe.chromekit.hudPanel
import com.oni3xe.chromekit.rememberHudBackGuard
import com.oni3xe.chromekit.theme.ButtonSize
import com.oni3xe.chromekit.theme.ButtonStyle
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
 * Layout standard v2: dock sizes, Settings tab modes, Back with confirmation, separator list,
 * in-window buttons, and the rendered PNGs. Override the PNG directory with -Dchromekit.shots=DIR.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w720dp-h1600dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class LayoutV2Test {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterV2Activity()).around(rule)

    private fun wide(b: DpRect) = (b.right.value - b.left.value).toDouble()
    private fun tall(b: DpRect) = (b.bottom.value - b.top.value).toDouble()
    private fun bounds(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Composable
    private fun dockActions(n: Int): List<HudDockAction> {
        val c = listOf("Create", "Today", "More", "Search", "Share")
        val k = CybrTheme.tokens.colors
        val colors = listOf(k.green, k.cyan, k.gold, k.cyan, k.gold)
        return List(n) { HudDockAction(c[it], colors[it], {}) }
    }

    @Test fun dockOfTwoMatchesTheMetrics() = dockCase(2)
    @Test fun dockOfThreeMatchesTheMetrics() = dockCase(3)
    @Test fun dockOfFourMatchesTheMetrics() = dockCase(4)
    @Test fun dockOfFiveMatchesTheMetrics() = dockCase(5)

    private fun dockCase(n: Int) {
        run {
            rule.setContent {
                CybrTheme {
                    Box(Modifier.width(360.dp).testTag("dock")) {
                        HudDock(dockActions(n), windowInsets = WindowInsets(0.dp))
                    }
                }
            }
            rule.waitForIdle()
            val m = hudDockMetrics(n, 360f)
            val first = rule.onNodeWithContentDescription("Create").getUnclippedBoundsInRoot()
            assertEquals("count $n width", m.buttonWidthDp.toDouble(), wide(first), 0.6)
            assertEquals("count $n slot height", m.touchHeightDp.toDouble(), tall(first), 0.6)
            assertTrue("a strip, not a box", wide(first) / m.heightDp >= 1.2)
        }
    }

    @Test fun settingsIsLowerLeftAndBackLowerRight() {
        rule.setContent {
            CybrTheme {
                val back = rememberHudBackGuard(dirty = false, onBack = {}, systemBack = false)
                Box(Modifier.width(360.dp)) {
                    HudDock(dockActions(1), onSettings = {}, back = back, windowInsets = WindowInsets(0.dp))
                }
            }
        }
        rule.waitForIdle()
        val s = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        val c = rule.onNodeWithContentDescription("Create").getUnclippedBoundsInRoot()
        val b = rule.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
        assertTrue(s.right.value <= c.left.value && c.right.value <= b.left.value)
        assertEquals(Tokens.Layout.ACTION_GUTTER_DP.toDouble(), s.left.value.toDouble(), 0.6)
        assertEquals((360 - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), b.right.value.toDouble(), 0.6)
    }

    @Test fun cleanBackLeaves() {
        var left = 0
        rule.setContent {
            CybrTheme {
                val back = rememberHudBackGuard(dirty = false, onBack = { left++ }, systemBack = false)
                Box(Modifier.width(360.dp)) { HudDock(emptyList(), back = back, windowInsets = WindowInsets(0.dp)) }
            }
        }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.runOnIdle { assertEquals(1, left) }
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
    }

    @Test fun dirtyBackAsksThenKeepOrDiscard() {
        var left = 0
        rule.setContent {
            CybrTheme {
                val back = rememberHudBackGuard(dirty = true, onBack = { left++ }, systemBack = false)
                Box(Modifier.width(360.dp)) { HudDock(emptyList(), back = back, windowInsets = WindowInsets(0.dp)) }
            }
        }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertExists()
        rule.runOnIdle { assertEquals(0, left) }
        rule.onNodeWithText("[ KEEP EDITING ]").performClick()
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
        rule.runOnIdle { assertEquals(0, left) }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("[ DISCARD ]").performClick()
        rule.runOnIdle { assertEquals(1, left) }
    }

    @Test fun settingsTabIsFirstUnderClassic() = tabsCase(ButtonStyle.Classic)
    @Test fun settingsTabIsFirstUnderTerminal() = tabsCase(ButtonStyle.Terminal)
    @Test fun settingsTabIsFirstUnderSegmented() = tabsCase(ButtonStyle.Segmented)

    private fun tabsCase(style: ButtonStyle) {
        rule.setContent {
            CybrTheme(buttonStyle = style, buttonSize = ButtonSize.Compact) {
                Box(Modifier.width(360.dp).testTag("tabs")) { NavTabs(4) }
            }
        }
        rule.waitForIdle()
        val set = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        val first = rule.onNodeWithContentDescription("T0").getUnclippedBoundsInRoot()
        assertTrue("$style: Settings is leftmost", set.right.value <= first.left.value)
        assertEquals("$style: touch height", Tokens.Layout.TAB_TOUCH_HEIGHT_DP.toDouble(), tall(set), 0.6)
    }

    @Test fun hamburgerSettingsTabIsASquareTouchTarget() {
        rule.setContent { CybrTheme { Box(Modifier.width(280.dp)) { NavTabs(4) } } }
        rule.waitForIdle()
        val set = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertEquals(48.0, wide(set), 0.6)
        rule.onAllNodesWithText("SET").assertCountEquals(0)
    }

    @Test fun compactTabsKeepTheSetLabel() {
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { NavTabs(4) } } }
        rule.waitForIdle()
        rule.onNodeWithText("SET").assertExists()
    }

    @Test fun separatorIsFullWidthAndRowsHaveNoGap() {
        rule.setContent {
            CybrTheme {
                Column(Modifier.width(360.dp)) {
                    Box(Modifier.testTag("sep").fillMaxWidth()) { HudSeparator() }
                    HudListRow("One", Modifier.testTag("r1"))
                    HudSeparator()
                    HudListRow("Two", Modifier.testTag("r2"))
                }
            }
        }
        rule.waitForIdle()
        assertEquals(360.0, wide(bounds("sep")), 0.6)
        assertEquals(wide(bounds("r1")), 360.0, 0.6)
        assertTrue(tall(bounds("r1")) >= Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP - 0.6)
        // r2 starts right under the 1dp line below r1: no gap
        assertEquals(bounds("r1").bottom.value + 1.0, bounds("r2").top.value.toDouble(), 0.6)
    }

    // ---- screenshots -------------------------------------------------------------------------

    @Test fun shotDock() = shot("dock-2-3-4-5.png") { DockBoard() }
    @Test fun shotTabs() = shot("tabs-full-compact-hamburger.png") { TabsBoard() }
    @Test fun shotTabsIgnoreStyle() = shot("tabs-fixed-under-terminal-style.png") {
        CybrTheme(buttonStyle = ButtonStyle.Terminal, buttonSize = ButtonSize.Compact) { Box(Modifier.width(360.dp).background(CybrTheme.tokens.colors.bg).padding(12.dp)) { NavTabs(3) } }
    }
    @Test fun shotScreenWithTabs() = shot("screen-tabs-list-dock.png") { TabbedScreen() }
    @Test fun shotScreenTabless() = shot("screen-tabless-settings-lower-left.png") { TablessScreen() }
    @Test fun shotForm() = shot("screen-form-save-back.png") { FormScreenV2() }
    @Test fun shotList() = shot("list-separators.png") { ListBoard() }
    @Test fun shotWindowButtons() = shot("in-window-buttons-by-style.png") { WindowButtonBoard() }
    @Test fun shotBackConfirm() = shot("back-confirm.png") {
        val t = CybrTheme.tokens
        Box(Modifier.size(360.dp, 420.dp).background(t.colors.bg)) {
            Column(Modifier.fillMaxWidth()) {
                HudHeader(title = { Text("// NEW EVENT", style = t.type.header, color = t.colors.red) }, status = {})
                Spacer(Modifier.weight(1f))
                HudDock(listOf(HudDockAction("Save", t.colors.green, {})), back = rememberHudBackGuard(true, {}, systemBack = false), windowInsets = WindowInsets(0.dp))
            }
            Box(Modifier.matchParentSize().background(t.colors.bg.copy(alpha = 0.6f)))
            Box(Modifier.align(Alignment.Center).padding(horizontal = 24.dp)) { HudBackConfirmPanel({}, {}) }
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
        val dir = File(System.getProperty("chromekit.shots") ?: "build/reports/chromekit-layout-v2")
        dir.mkdirs()
        return File(dir, name)
    }
}

@Composable
private fun NavTabs(pageTabs: Int, selected: Int = 0, settingsSelected: Boolean = false) {
    val names = listOf("TML", "DAY", "MON", "TASKS", "MAP", "LOG")
    HudNavTabs(
        tabs = List(pageTabs) { i -> HudRowTab(names[i], "T$i", selected = !settingsSelected && i == selected) {} },
        settingsSelected = settingsSelected,
        onSettings = {},
    )
}

@Composable
private fun Caption(text: String) {
    Text(text, style = CybrTheme.tokens.type.data, color = CybrTheme.tokens.colors.textMuted, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun DockBoard() {
    val c = CybrTheme.tokens.colors
    Column(Modifier.width(360.dp).background(c.bg).padding(bottom = 8.dp)) {
        listOf(
            2 to listOf("Create" to c.green, "Today" to c.cyan),
            3 to listOf("Create" to c.green, "Today" to c.cyan, "More" to c.cyan),
            4 to listOf("Create" to c.green, "Today" to c.cyan, "Search" to c.cyan, "Back" to c.red),
            5 to listOf("Set" to c.cyan, "Create" to c.green, "Today" to c.cyan, "More" to c.cyan, "Back" to c.red),
        ).forEach { (n, items) ->
            val m = hudDockMetrics(n, 360f)
            Caption("  $n BUTTONS  ${"%.0f".format(m.buttonWidthDp)} x ${"%.0f".format(m.heightDp)} DP")
            HudDock(items.map { (l, col) -> HudDockAction(l, col, {}, shortLabel = mapOf("Create" to "New", "Today" to "Day")[l]) }, windowInsets = WindowInsets(0.dp))
        }
    }
}

@Composable
private fun TabsBoard() {
    val c = CybrTheme.tokens.colors
    Column(Modifier.background(c.bg).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Caption("  FULL  360DP  SET + 2 TABS")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(2) }
        Caption("  COMPACT  360DP  SET + 4 TABS (OniTime)")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(4, selected = 1) }
        Caption("  HAMBURGER  280DP  SET + 4 TABS")
        Box(Modifier.width(280.dp).padding(horizontal = 12.dp)) { NavTabs(4, selected = 2) }
        Caption("  SETTINGS SELECTED  360DP")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(4, settingsSelected = true) }
    }
}

private val sampleEvents = listOf(
    "Stand-up" to "09:00 - 09:15", "Design review" to "10:30 - 11:30", "Lunch with Sam" to "12:00 - 13:00",
    "Dentist" to "15:00 - 15:45", "Gym" to "18:00 - 19:00", "Call parents" to "20:00 - 20:30",
)

@Composable
private fun TabbedScreen() {
    val t = CybrTheme.tokens
    Column(Modifier.size(360.dp, 640.dp).background(t.colors.bg)) {
        HudHeader(title = { Text("// ONITIME", style = t.type.header, color = t.colors.red) }, status = { Text("TUE 01 DEC", style = t.type.label, color = t.colors.cyan) })
        Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { NavTabs(4, selected = 1) }
        HudList(sampleEvents, Modifier.weight(1f)) { (title, time) -> HudListRow(title, subtitle = time, trailing = { Text("OPEN", style = t.type.label, color = t.colors.cyan) }) }
        HudDock(
            listOf(HudDockAction("Create", t.colors.green, {}), HudDockAction("Today", t.colors.cyan, {}), HudDockAction("More", t.colors.cyan, {})),
            windowInsets = WindowInsets(0.dp),
        )
    }
}

@Composable
private fun TablessScreen() {
    val t = CybrTheme.tokens
    Column(Modifier.size(360.dp, 640.dp).background(t.colors.bg)) {
        HudHeader(title = { Text("// ONIDOCS", style = t.type.header, color = t.colors.red) }, status = {})
        HudList(listOf("Report.pdf" to "2.1 MB", "Notes.txt" to "4 KB", "Budget.xlsx" to "88 KB", "Plan.md" to "12 KB"), Modifier.weight(1f)) { (n, s) -> HudListRow(n, subtitle = s) }
        HudDock(listOf(HudDockAction("Create", t.colors.green, {}), HudDockAction("More", t.colors.cyan, {})), onSettings = {}, windowInsets = WindowInsets(0.dp))
    }
}

@Composable
private fun FormScreenV2() {
    val t = CybrTheme.tokens
    var title by remember { mutableStateOf("Design review") }
    var place by remember { mutableStateOf("") }
    var s by remember { mutableStateOf("01 DEC") }
    var st by remember { mutableStateOf("10:30") }
    Column(Modifier.size(360.dp, 560.dp).background(t.colors.bg)) {
        HudHeader(title = { Text("// EDIT EVENT", style = t.type.header, color = t.colors.red) }, status = {})
        Column(Modifier.weight(1f).padding(12.dp)) {
            HudForm {
                HudFormRow("Title") { HudTextField(title, { title = it }) }
                HudFormRow("Place") { HudTextField(place, { place = it }, placeholder = "room") }
                HudFormRow("Start", label2 = "Time", field2 = { HudTextField(st, { st = it }) }) { HudTextField(s, { s = it }) }
            }
            Spacer(Modifier.size(12.dp))
            HudWindowButtonRow(listOf(HudRowButton("Pick date") {}, HudRowButton("Pick time") {}))
        }
        val back = rememberHudBackGuard(dirty = false, onBack = {}, systemBack = false)
        HudDock(listOf(HudDockAction("Save", t.colors.green, {}), HudDockAction("Delete", t.colors.error, {})), back = back, windowInsets = WindowInsets(0.dp))
    }
}

@Composable
private fun ListBoard() {
    val t = CybrTheme.tokens
    Column(Modifier.width(360.dp).background(t.colors.bg)) {
        Caption("  SEPARATOR LIST  (FULL-WIDTH 1DP LINES, NO BOXES)")
        sampleEvents.forEachIndexed { i, (title, time) ->
            HudListRow(title, subtitle = time, selected = i == 1, trailing = { if (i == 0) Text("NOW", style = t.type.label, color = t.colors.cyan) })
            HudSeparator()
        }
    }
}

@Composable
private fun WindowButtonBoard() {
    val t = CybrTheme.tokens
    Column(Modifier.width(360.dp).background(t.colors.bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(ButtonStyle.Segmented to "SEGMENTED (FALLBACK, LAUNCHER ABSENT)", ButtonStyle.Classic to "CLASSIC (LAUNCHER)", ButtonStyle.Terminal to "TERMINAL (LAUNCHER)").forEach { (style, name) ->
            CybrTheme(buttonStyle = style) {
                Column(Modifier.fillMaxWidth().hudPanel().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(name, style = t.type.data, color = t.colors.textMuted)
                    HudWindowButtonRow(listOf(HudRowButton("Attach") {}, HudRowButton("Send") {}))
                    HudWindowButton("Pick date") {}
                }
            }
        }
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterV2Activity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}
