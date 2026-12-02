package com.oni3xe.chromekit

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Layout standard v2: shape rules checked on source (no Robolectric): the dock card, lists, window buttons. */
class LayoutV2SourceTest {
    private fun src(name: String) = listOf(
        File("src/main/java/com/oni3xe/chromekit/$name"),
        File("android/src/main/java/com/oni3xe/chromekit/$name"),
    ).first { it.exists() }.readText()

    private fun code(s: String) = s.lineSequence()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("/*") || it.trimStart().startsWith("//") }
        .joinToString("\n")

    @Test fun dockUsesTheFixedCardNotTheLauncherStyle() {
        val dock = code(src("HudDock.kt"))
        assertTrue(dock.contains("HudCommandCard("))
        assertFalse(dock.contains("LocalButtonStyle"))
        assertFalse(dock.contains("HudButton("))
        assertFalse(dock.contains("TextOverflow.Ellipsis"))
        assertFalse(Regex("""#[0-9A-Fa-f]{6}""").containsMatchIn(dock))
    }

    @Test fun backConfirmationUsesInWindowButtons() {
        val dock = src("HudDock.kt")
        val dialog = dock.substringAfter("fun HudBackConfirmPanel(")
        assertTrue(dialog.contains("HudWindowButtonRow("))
    }

    @Test fun listsAreNotBoxes() {
        val list = code(src("HudList.kt"))
        assertFalse("no panel", list.contains("hudPanel"))
        assertFalse("no border", list.contains(".border("))
        assertFalse("no chamfer", list.contains("Chamfer"))
        assertFalse("no card", list.contains("Card"))
        assertFalse("no row gap", list.contains("verticalArrangement") && list.contains("spacedBy"))
        assertTrue("trailing slots may sit in a row with a gap", list.contains("Arrangement.spacedBy(Tokens.Space.S8.dp)"))
        assertTrue("separator under every row", list.contains("HudSeparator()"))
        assertTrue("rows stay quiet", !list.contains("pulseGlitch = true"))
    }

    @Test fun windowButtonsDelegateToTheStyledButtons() {
        val w = code(src("HudWindowButton.kt"))
        assertTrue(w.contains("HudButton(label"))
        assertTrue(w.contains("HudButtonRow(buttons"))
    }

    @Test fun editDockPutsSaveInThePrimarySlotDeleteInTheSecondAndBackAtTheEnd() {
        val body = code(src("HudDock.kt")).substringAfter("fun HudEditDock(")
        assertTrue(body.contains("end = HudDockEnd.Back(back)"))
        assertTrue(body.contains("primary = HudDockAction(\"Save\""))
        assertTrue(body.contains("secondary = onDelete?.let { HudDockAction(\"Delete\""))
        assertFalse("no Cancel", body.contains("Cancel"))
    }

    @Test fun mainDockPutsMoreAtTheEnd() {
        val all = code(src("HudDock.kt"))
        assertTrue(all.contains("HudDock(HudDockEnd.More(onMore), modifier, primary, secondary"))
        assertTrue("the menu overload also ends in More", all.contains("HudDock(HudDockEnd.MoreMenu(moreItems), modifier, primary, secondary"))
    }

    @Test fun theDockTakesSlotsNotAList() {
        val sig = code(src("HudDock.kt")).substringAfter("fun HudDock(").substringBefore(") {")
        assertTrue(sig.contains("end: HudDockEnd"))
        assertTrue(sig.contains("primary: HudDockAction?"))
        assertTrue(sig.contains("secondary: HudDockAction?"))
        assertFalse("an ordered list would let apps reorder", sig.contains("List<"))
        assertFalse(sig.contains("onSettings"))
        // the order is built from hudDockSlots, never from the caller
        assertTrue(code(src("HudDock.kt")).substringAfter("fun HudDock(").contains("hudDockSlots(primary != null, secondary != null)"))
    }

    @Test fun oldBottomBarIsDeprecatedNotRemoved() {
        val s = src("HudBottom.kt")
        assertTrue(s.contains("fun HudBottomBar("))
        assertTrue(s.contains("fun HudBottomActions("))
        assertTrue(s.contains("DeprecationLevel.WARNING"))
    }

    @Test fun moreMenuIsASeparatorListNotCards() {
        val menu = code(src("HudMoreMenu.kt"))
        assertTrue(menu.contains("HudSeparator()"))
        assertFalse("no panel", menu.contains("hudPanel"))
        assertFalse("no card", menu.contains("Card"))
        assertFalse("no chamfer", menu.contains("Chamfer"))
        assertFalse("no ellipsis", menu.contains("TextOverflow.Ellipsis"))
        assertTrue("anchored popup", menu.contains("Popup("))
    }

    @Test fun themePickerRowsAreSeparatorRowsNotBoxes() {
        val picker = File("src/main/java/com/oni3xe/chromekit/theme/Customization.kt").takeIf { it.exists() }
            ?: File("android/src/main/java/com/oni3xe/chromekit/theme/Customization.kt")
        val body = code(picker.readText()).substringAfter("fun ChromekitThemePicker(").substringBefore("private fun Modifier.fullBleed")
        assertTrue(body.contains("HudSeparator()"))
        assertFalse("no border", body.contains(".border("))
        assertFalse("no card fill", body.contains("surface1"))
        assertFalse("no gap between rows", body.contains("Column(modifier.fillMaxWidth(), verticalArrangement"))
    }

    @Test fun dockFaceIsMeasuredNotAssumed() {
        val dock = code(src("HudDock.kt"))
        assertTrue(dock.contains("rememberTextMeasurer()"))
        assertTrue(dock.contains("hudDockFace("))
    }

    @Test fun moreMenuHasARaisedSurfaceAndAccentBorder() {
        val menu = code(src("HudMoreMenu.kt"))
        assertTrue(menu.contains("t.colors.surface1"))
        assertTrue(menu.contains("Tokens.Shape.FOCUS_RING_DP.dp"))
        assertTrue(menu.contains("t.colors.red"))
        assertFalse("fill is raised, not the page bg", ".background(t.colors.bg)" in menu)
        assertFalse("border is the accent, not redDeep", "border(Tokens.Shape.BORDER_DP.dp, t.colors.redDeep)" in menu)
        assertFalse("border is the accent, not redDeep", "border(Tokens.Shape.FOCUS_RING_DP.dp, t.colors.redDeep)" in menu)
    }

    @Test fun windowButtonsExposeFillCell() {
        val w = code(src("HudWindowButton.kt"))
        assertTrue(w.contains("fillCell: Boolean = false"))
        assertTrue(w.contains("HudButton(label, modifier, enabled, selected, minWidth, fill, contentDescription, press, fillCell, onClick)"))
        assertTrue(w.contains("HudButtonRow(buttons, modifier, presses, fillCell)"))
    }

    @Test fun listScrollbarIsAReusableModifier() {
        val list = code(src("HudList.kt"))
        assertTrue(list.contains("fun Modifier.hudScrollbar(state: LazyListState)"))
        assertTrue(list.contains("Modifier.hudScrollbar(state)"))
    }
}
