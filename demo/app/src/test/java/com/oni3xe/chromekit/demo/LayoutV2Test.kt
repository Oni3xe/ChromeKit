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
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import com.oni3xe.chromekit.HudDockEnd
import com.oni3xe.chromekit.HudMainDock
import com.oni3xe.chromekit.hudSettingsAction
import com.oni3xe.chromekit.HudEditDock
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

    private val noInset = WindowInsets(0.dp)

    @Composable
    private fun act(label: String) = HudDockAction(
        label, CybrTheme.tokens.colors.let { if (label == "Create") it.green else it.cyan }, {},
    )

    @Test fun twoButtonsArePrimaryLeftMoreRight() = twoCase()
    @Test fun threeButtonsAreSecondaryLeftPrimaryCenterMoreRight() = threeCase()

    private fun twoCase() {
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { HudMainDock(act("Create"), onMore = {}, windowInsets = noInset) } } }
        rule.waitForIdle()
        val c = rule.onNodeWithContentDescription("Create").getUnclippedBoundsInRoot()
        val m = rule.onNodeWithContentDescription("More").getUnclippedBoundsInRoot()
        val metrics = hudDockMetrics(2, 360f)
        assertTrue("[CREATE][MORE]", c.right.value <= m.left.value)
        assertEquals(metrics.buttonWidthDp.toDouble(), wide(c), 0.6)
        assertEquals(wide(c), wide(m), 0.6)
        assertEquals(metrics.touchHeightDp.toDouble(), tall(c), 0.6)
        assertEquals(Tokens.Layout.ACTION_GUTTER_DP.toDouble(), c.left.value.toDouble(), 0.6)
        assertEquals((360 - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), m.right.value.toDouble(), 0.6)
    }

    private fun threeCase() {
        rule.setContent {
            CybrTheme { Box(Modifier.width(360.dp)) { HudMainDock(act("Create"), onMore = {}, secondary = act("Search"), windowInsets = noInset) } }
        }
        rule.waitForIdle()
        val s = rule.onNodeWithContentDescription("Search").getUnclippedBoundsInRoot()
        val c = rule.onNodeWithContentDescription("Create").getUnclippedBoundsInRoot()
        val m = rule.onNodeWithContentDescription("More").getUnclippedBoundsInRoot()
        val metrics = hudDockMetrics(3, 360f)
        assertTrue("[SEARCH][CREATE][MORE]", s.right.value <= c.left.value && c.right.value <= m.left.value)
        assertEquals(metrics.buttonWidthDp.toDouble(), wide(c), 0.6)
        assertEquals(wide(s), wide(c), 0.6)
        assertEquals(wide(c), wide(m), 0.6)
        assertEquals(metrics.touchHeightDp.toDouble(), tall(s), 0.6)
        assertTrue("a strip, not a box", wide(c) / metrics.heightDp >= 1.2)
        assertEquals((360 - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), m.right.value.toDouble(), 0.6)
    }

    private fun failsWith(text: String, content: @Composable () -> Unit) {
        val thrown = runCatching { rule.setContent { CybrTheme { content() } } }.exceptionOrNull()
        var cause = thrown
        var found = false
        while (cause != null) {
            if (cause is IllegalArgumentException && cause.message?.contains(text) == true) found = true
            cause = cause.cause
        }
        assertTrue("expected '$text', got $thrown", found)
    }

    @Test fun cancelIsRejected() = failsWith("Cancel is retired") {
        HudDock(HudDockEnd.More {}, primary = HudDockAction("Cancel", CybrTheme.tokens.colors.red, {}), windowInsets = noInset)
    }

    @Test fun backAsAnActionIsRejected() = failsWith("far-right slot") {
        HudDock(HudDockEnd.More {}, primary = HudDockAction("Back", CybrTheme.tokens.colors.red, {}), windowInsets = noInset)
    }

    @Test fun moreAsAnActionIsRejected() = failsWith("far-right slot") {
        HudDock(HudDockEnd.Back(rememberHudBackGuard(false, {}, systemBack = false)), primary = HudDockAction("More", CybrTheme.tokens.colors.cyan, {}), windowInsets = noInset)
    }

    @Test fun secondaryWithoutPrimaryIsRejected() = failsWith("needs a primary") {
        HudDock(HudDockEnd.More {}, secondary = HudDockAction("Search", CybrTheme.tokens.colors.cyan, {}), windowInsets = noInset)
    }

    @Test fun editDockLaysOutDeleteSaveBackLeftToRight() {
        rule.setContent {
            CybrTheme {
                val back = rememberHudBackGuard(dirty = false, onBack = {}, systemBack = false)
                Box(Modifier.width(360.dp)) { HudEditDock(onSave = {}, back = back, onDelete = {}, windowInsets = noInset) }
            }
        }
        rule.waitForIdle()
        val d = rule.onNodeWithContentDescription("Delete").getUnclippedBoundsInRoot()
        val s = rule.onNodeWithContentDescription("Save").getUnclippedBoundsInRoot()
        val b = rule.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
        assertTrue("Delete | Save | Back", d.right.value <= s.left.value && s.right.value <= b.left.value)
        assertEquals((360 - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), b.right.value.toDouble(), 0.6)
        assertEquals(Tokens.Layout.ACTION_GUTTER_DP.toDouble(), d.left.value.toDouble(), 0.6)
    }

    @Test fun editDockWithoutDeleteIsSaveLeftBackRight() {
        rule.setContent {
            CybrTheme {
                val back = rememberHudBackGuard(dirty = false, onBack = {}, systemBack = false)
                Box(Modifier.width(360.dp)) { HudEditDock(onSave = {}, back = back, windowInsets = noInset) }
            }
        }
        rule.waitForIdle()
        val s = rule.onNodeWithContentDescription("Save").getUnclippedBoundsInRoot()
        val b = rule.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
        assertTrue(s.right.value <= b.left.value)
        assertEquals(Tokens.Layout.ACTION_GUTTER_DP.toDouble(), s.left.value.toDouble(), 0.6)
        rule.onAllNodesWithContentDescription("Delete").assertCountEquals(0)
    }

    @Test fun tabLessAppHasSettingsLowerLeftAndMoreFarRight() {
        rule.setContent {
            CybrTheme {
                Box(Modifier.width(360.dp)) {
                    HudMainDock(act("Create"), onMore = {}, secondary = hudSettingsAction {}, windowInsets = noInset)
                }
            }
        }
        rule.waitForIdle()
        val s = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        val c = rule.onNodeWithContentDescription("Create").getUnclippedBoundsInRoot()
        val m = rule.onNodeWithContentDescription("More").getUnclippedBoundsInRoot()
        assertTrue(s.right.value <= c.left.value && c.right.value <= m.left.value)
        assertEquals(Tokens.Layout.ACTION_GUTTER_DP.toDouble(), s.left.value.toDouble(), 0.6)
        assertEquals((360 - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), m.right.value.toDouble(), 0.6)
    }

    @Test fun cleanBackLeaves() {
        var left = 0
        rule.setContent {
            CybrTheme {
                val back = rememberHudBackGuard(dirty = false, onBack = { left++ }, systemBack = false)
                Box(Modifier.width(360.dp)) { HudDock(HudDockEnd.Back(back), windowInsets = noInset) }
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
                Box(Modifier.width(360.dp)) { HudDock(HudDockEnd.Back(back), windowInsets = noInset) }
            }
        }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertExists()
        rule.runOnIdle { assertEquals(0, left) }
        rule.onNodeWithText("KEEP EDITING").performClick()
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
        rule.runOnIdle { assertEquals(0, left) }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("DISCARD").performClick()
        rule.runOnIdle { assertEquals(1, left) }
    }

    @Test fun settingsTabIsLastUnderClassic() = tabsCase(ButtonStyle.Classic)
    @Test fun settingsTabIsLastUnderTerminal() = tabsCase(ButtonStyle.Terminal)
    @Test fun settingsTabIsLastUnderSegmented() = tabsCase(ButtonStyle.Segmented)

    private fun tabsCase(style: ButtonStyle) {
        rule.setContent {
            CybrTheme(buttonStyle = style, buttonSize = ButtonSize.Compact) {
                Box(Modifier.width(360.dp).testTag("tabs")) { NavTabs(2) }
            }
        }
        rule.waitForIdle()
        val set = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        val last = rule.onNodeWithContentDescription("T1").getUnclippedBoundsInRoot()
        assertTrue("$style: Settings is the far-right tab", last.right.value <= set.left.value)
        assertEquals("$style: Settings is the far-right tab", 360.0, set.right.value.toDouble(), 0.6)
        assertEquals("$style: touch height", Tokens.Layout.TAB_TOUCH_HEIGHT_DP.toDouble(), tall(set), 0.6)
        rule.onNodeWithText("SETTINGS").assertExists()
    }

    @Test fun moreThanFourTabsMakeSettingsASquareIconAtTheFarRight() {
        rule.setContent { CybrTheme { Box(Modifier.width(360.dp)) { NavTabs(4) } } }
        rule.waitForIdle()
        val set = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        val last = rule.onNodeWithContentDescription("T3").getUnclippedBoundsInRoot()
        assertEquals(48.0, wide(set), 0.6)
        assertEquals(48.0, tall(set), 0.6)
        assertTrue(last.right.value <= set.left.value)
        rule.onAllNodesWithText("SETTINGS").assertCountEquals(0)
    }

    @Test fun windowButtonsDefaultToSegmentedNeverAPlainBox() {
        rule.setContent { CybrTheme { Column { HudWindowButton("Pick date") {}; HudWindowButtonRow(listOf(HudRowButton("Pick time") {})) } } }
        rule.waitForIdle()
        rule.onNodeWithText("PICK DATE").assertExists()
        rule.onNodeWithText("PICK TIME").assertExists()
        rule.onAllNodesWithText("[ PICK DATE ]").assertCountEquals(0)
    }

    @Test fun windowButtonsFollowTheLauncherStyleWhenPresent() {
        rule.setContent { CybrTheme(buttonStyle = ButtonStyle.Terminal) { HudWindowButton("Pick date") {} } }
        rule.waitForIdle()
        rule.onNodeWithText("> PICK DATE").assertExists()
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

    @Test fun shotDock() = shot("dock-fixed-slots.png") { DockBoard() }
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
                HudEditDock(onSave = {}, back = rememberHudBackGuard(true, {}, systemBack = false), windowInsets = WindowInsets(0.dp))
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
    val noInset = WindowInsets(0.dp)
    fun a(label: String, color: androidx.compose.ui.graphics.Color) = HudDockAction(label, color, {})
    Column(Modifier.width(360.dp).background(c.bg).padding(bottom = 8.dp)) {
        val m2 = hudDockMetrics(2, 360f)
        val m3 = hudDockMetrics(3, 360f)
        Caption("  MAIN, 2: PRIMARY | MORE  ${"%.0f".format(m2.buttonWidthDp)} x ${"%.0f".format(m2.heightDp)} DP")
        HudMainDock(a("Create", c.green), onMore = {}, windowInsets = noInset)
        Caption("  MAIN, 3: SECONDARY | PRIMARY | MORE  ${"%.0f".format(m3.buttonWidthDp)} x ${"%.0f".format(m3.heightDp)} DP")
        HudMainDock(a("Create", c.green), onMore = {}, secondary = a("Search", c.cyan), windowInsets = noInset)
        Caption("  EDIT, 2: SAVE | BACK")
        HudEditDock(onSave = {}, back = rememberHudBackGuard(false, {}, systemBack = false), windowInsets = noInset)
        Caption("  EDIT, 3: DELETE | SAVE | BACK")
        HudEditDock(onSave = {}, back = rememberHudBackGuard(false, {}, systemBack = false), onDelete = {}, windowInsets = noInset)
        Caption("  TAB-LESS APP: SETTINGS | CREATE | MORE")
        HudMainDock(a("Create", c.green), onMore = {}, secondary = hudSettingsAction {}, windowInsets = noInset)
        Caption("  DETAIL SCREEN, 1 BUTTON: BACK")
        HudDock(HudDockEnd.Back(rememberHudBackGuard(false, {}, systemBack = false)), windowInsets = noInset)
        Caption("  MAIN, 3 ON A 320DP PHONE: BARE")
        Box(Modifier.width(320.dp)) { HudMainDock(a("Create", c.green), onMore = {}, secondary = a("Search", c.cyan), windowInsets = noInset) }
    }
}

@Composable
private fun TabsBoard() {
    val c = CybrTheme.tokens.colors
    Column(Modifier.background(c.bg).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Caption("  3 TABS: SETTINGS IS A FULL TAB (360DP)")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(2) }
        Caption("  4 TABS: STILL A FULL TAB (360DP)")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(3, selected = 1) }
        Caption("  5 TABS: SQUARE 3-BAR TAB (360DP, OniTime)")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(4, selected = 2) }
        Caption("  SETTINGS SELECTED, 5 TABS")
        Box(Modifier.width(360.dp).padding(horizontal = 12.dp)) { NavTabs(4, settingsSelected = true) }
        Caption("  4 TABS ON A 320DP PHONE: ICON TO FIT")
        Box(Modifier.width(320.dp).padding(horizontal = 12.dp)) { NavTabs(3) }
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
        HudMainDock(
            primary = HudDockAction("Create", t.colors.green, {}),
            onMore = {},
            secondary = HudDockAction("Search", t.colors.cyan, {}),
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
        HudMainDock(HudDockAction("Create", t.colors.green, {}), onMore = {}, secondary = hudSettingsAction {}, windowInsets = WindowInsets(0.dp))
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
        HudEditDock(onSave = {}, back = back, onDelete = {}, windowInsets = WindowInsets(0.dp))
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
