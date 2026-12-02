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

    @Test fun oldBottomBarIsDeprecatedNotRemoved() {
        val s = src("HudBottom.kt")
        assertTrue(s.contains("fun HudBottomBar("))
        assertTrue(s.contains("fun HudBottomActions("))
        assertTrue(s.contains("DeprecationLevel.WARNING"))
    }
}
