package com.oni3xe.chromekit

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The navigation count rule, the command height tokens, and the glitch opt-in. No Robolectric. */
class NavStandardTest {
    @Test fun countAllowsTwoAndThreeOnly() {
        requireHudBottomCount(HUD_BOTTOM_COMMAND_MIN)
        requireHudBottomCount(HUD_BOTTOM_COMMAND_MAX)
        requireHudBottomCount(2)
        requireHudBottomCount(3)
        for (bad in listOf(0, 1, 4, 5)) {
            val error = runCatching { requireHudBottomCount(bad) }.exceptionOrNull()
            assertTrue("$bad: $error", error is IllegalArgumentException)
            assertTrue(error!!.message!!.contains("got $bad"))
            assertTrue(error.message!!.contains(HUD_BOTTOM_COMMAND_MAX.toString()))
        }
    }

    @Test fun heightsAreTokenSums() {
        assertEquals((Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP + Tokens.Space.S12).dp, hudBottomCommandHeight(false))
        assertEquals((Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP + Tokens.Space.S4).dp, hudBottomCommandHeight(true))
        assertEquals(HudFormDefaults.labelWidth, Tokens.Layout.ACTION_SLOT_DP.dp)
        assertEquals(HudFormDefaults.pairLabelWidth, Tokens.Layout.MENU_SLOT_DP.dp)
        assertEquals(HudFormDefaults.columnGap, Tokens.Layout.ACTION_GAP_DP.dp)
    }

    @Test fun bottomCommandPulsesTheHeaderGlitch() {
        val src = listOf(
            File("src/main/java/com/oni3xe/chromekit/HudBottom.kt"),
            File("android/src/main/java/com/oni3xe/chromekit/HudBottom.kt"),
        ).first { it.exists() }.readText()
        val command = src.substringAfter("fun HudBottomCommand(").substringBefore("\ndata class HudBottomAction")
        assertTrue(command.contains("HudCommandCard("))
        val card = src.substringAfter("internal fun HudCommandCard(").substringBefore("\ndata class HudBottomAction")
        assertTrue(card.contains("pulseGlitch = true"))
        assertTrue(card.contains("hudPanel()"))
        assertFalse(card.contains("TextOverflow.Ellipsis"))
        assertFalse(Regex("""#[0-9A-Fa-f]{6}""").containsMatchIn(card))
    }
}
