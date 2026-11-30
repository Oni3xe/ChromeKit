package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Only real buttons pulse the header glitch. The plain hudPress form (rows, list items, scrims)
 * never does; kit buttons, tabs and segments opt in. Behaviour is covered in demo/ GlitchPulseTest.
 */
class GlitchPulseSourceTest {
    private fun src(name: String): String = listOf(
        File("src/main/java/com/oni3xe/chromekit/$name"),
        File("android/src/main/java/com/oni3xe/chromekit/$name"),
    ).first { it.exists() }.readText()

    @Test fun plainHudPressNeverPulses() {
        val hud = src("Hud.kt")
        val plain = hud.substringAfter("fun Modifier.hudPress(").substringBefore("fun Modifier.hudPress(")
        assertTrue(plain.contains("pulseGlitch = false"))
        assertFalse(plain.contains("pulse()"))
        val full = hud.substringAfter("pulseGlitch: Boolean,")
        assertTrue(full.contains("val glitch = if (pulseGlitch) LocalHudGlitch.current else null"))
    }

    @Test fun kitButtonsTabsAndSegmentsOptIn() {
        val hud = src("Hud.kt")
        val buttons = src("HudButtons.kt")
        // HudButton (Classic) and HudTab (Classic); Terminal and Segmented controls; row segments.
        assertEquals(2, Regex("""\.hudPress\([^)]*pulseGlitch = true""").findAll(hud).count())
        assertEquals(3, Regex("""\.hudPress\([^)]*pulseGlitch = true""").findAll(buttons).count())
    }

    @Test fun menuRowsAndCustomizationRowsStayQuiet() {
        val menuRow = src("Hud.kt").substringAfter("private fun MenuRow(").substringBefore("\n}\n")
        assertFalse(menuRow.contains("pulseGlitch = true"))
        assertFalse(src("theme/Customization.kt").contains("pulseGlitch"))
    }

    @Test fun headerTitleTapStillPulses() {
        val header = src("Hud.kt").substringAfter("fun HudHeader(").substringBefore("\n}\n")
        assertTrue(header.contains("glitch?.pulse()"))
    }
}
