package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Layout standard v2: the Settings tab and the three tab-row modes. No Robolectric. */
class HudNavTabsTest {
    private fun avail(screen: Float) = screen - 2 * Tokens.Layout.ACTION_GUTTER_DP

    @Test fun threeTabsPlusSettingsFitFullAt360() {
        val l = hudNavTabLayout(2, avail(360f)) // Settings + 2 = 3: 3*80 + 2*8 = 256
        assertEquals(HudNavTabMode.Full, l.mode)
        assertEquals(Tokens.Layout.TAB_WIDTH_DP, l.minTabDp)
        assertEquals(Tokens.Layout.TAB_GAP_DP, l.gapDp)
        assertNull(l.settingsDp)
    }

    @Test fun fourPlusSettingsIsCompactAt360() {
        val l = hudNavTabLayout(4, avail(360f)) // N = 5: Full needs 5*80+4*8 = 432; Compact 5*56+4*4 = 296
        assertEquals(HudNavTabMode.Compact, l.mode)
        assertEquals(HUD_NAV_TAB_COMPACT_MIN_DP, l.minTabDp)
        assertEquals(HUD_NAV_TAB_COMPACT_GAP_DP, l.gapDp)
        assertNull(l.settingsDp)
    }

    @Test fun narrowScreenCollapsesSettingsToTheHamburger() {
        // 280dp screen: available 256. Settings + 4 = 5 tabs need 296 compact; hamburger needs 48 + 4 + 4*48 + 3*4 = 256.
        val l = hudNavTabLayout(4, avail(280f))
        assertEquals(HudNavTabMode.Hamburger, l.mode)
        assertEquals(HUD_NAV_HAMBURGER_DP, l.settingsDp)
        assertEquals(HUD_NAV_TAB_HAMBURGER_MIN_DP, l.minTabDp)
        assertEquals(HUD_NAV_TAB_HAMBURGER_PAD_DP, l.padDp)
    }

    @Test fun tooManyTabsThrowWithTheMax() {
        val width = avail(360f)
        val max = hudNavTabMax(width)
        hudNavTabLayout(max, width)
        val far = runCatching { hudNavTabLayout(max + 1, width) }.exceptionOrNull()
        assertTrue(far is IllegalArgumentException)
        assertTrue(far!!.message!!.contains("at most $max"))
    }

    @Test fun maxPageTabsAtCommonWidths() {
        assertEquals(5, hudNavTabMax(avail(360f))) // 48 + 5*48 + 5*4 = 308 <= 336; six need 360
        assertEquals(4, hudNavTabMax(avail(320f)))
        assertEquals(6, hudNavTabMax(avail(411f)))
    }

    @Test fun everyModeFitsItsMinimums() {
        for (screen in listOf(280f, 320f, 360f, 411f, 600f)) for (tabs in 1..6) {
            val a = avail(screen)
            val l = runCatching { hudNavTabLayout(tabs, a) }.getOrNull() ?: continue
            val n = tabs + 1
            val need = if (l.settingsDp != null) l.settingsDp + l.gapDp + tabs * l.minTabDp + (tabs - 1) * l.gapDp
            else n * l.minTabDp + (n - 1) * l.gapDp
            assertTrue("$screen/$tabs: need $need <= $a", need <= a)
        }
    }

    @Test fun modesGetNarrowerAsTheScreenShrinks() {
        val order = listOf(HudNavTabMode.Full, HudNavTabMode.Compact, HudNavTabMode.Hamburger)
        var last = 0
        for (screen in listOf(600f, 411f, 360f, 320f, 280f)) {
            val m = hudNavTabLayout(4, avail(screen)).mode
            assertTrue("$screen: $m", order.indexOf(m) >= last)
            last = order.indexOf(m)
        }
    }

    @Test fun needsAtLeastOnePageTab() {
        assertTrue(runCatching { hudNavTabLayout(0, 300f) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun tabsIgnoreTheLaunchersButtonStyle() {
        val src = listOf(
            File("src/main/java/com/oni3xe/chromekit/HudNavTabs.kt"),
            File("android/src/main/java/com/oni3xe/chromekit/HudNavTabs.kt"),
        ).first { it.exists() }.readText()
        val code = src.lineSequence().filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("/*") || it.trimStart().startsWith("//") }.joinToString("\n")
        assertFalse(code.contains("LocalButtonStyle"))
        assertFalse(code.contains("LocalButtonSize"))
        assertTrue(code.contains("pulseGlitch = true"))
        assertFalse(code.contains("TextOverflow.Ellipsis"))
        assertFalse(Regex("""#[0-9A-Fa-f]{6}""").containsMatchIn(code))
    }

    @Test fun settingsTabIsNamedSettings() {
        assertEquals("Settings", HUD_SETTINGS_TAB_NAME)
        assertEquals("Set", HUD_SETTINGS_TAB_LABEL)
        assertEquals(Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP, HUD_NAV_HAMBURGER_DP)
    }
}
