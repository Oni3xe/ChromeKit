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
        assertFalse("no row gap", list.contains("spacedBy"))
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
        val body = code(src("HudDock.kt")).substringAfter("fun HudMainDock(")
        assertTrue(body.contains("HudDock(HudDockEnd.More(onMore), modifier, primary, secondary"))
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
}
