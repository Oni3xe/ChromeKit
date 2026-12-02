package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Layout standard v2: the Settings tab at the far right and the tab-row modes. No Robolectric. */
class HudNavTabsTest {
    private fun avail(screen: Float) = screen - 2 * Tokens.Layout.ACTION_GUTTER_DP

    @Test fun fourTabsOrFewerKeepASettingsLabel() {
        for (pages in 1..3) {
            val l = hudNavTabLayout(pages, avail(360f))
            assertNull("$pages pages + Settings", l.settingsDp)
            assertTrue(l.mode == HudNavTabMode.Full || l.mode == HudNavTabMode.Compact)
            assertEquals(Tokens.Layout.TAB_WIDTH_DP, l.minTabDp)
        }
        assertEquals(HudNavTabMode.Full, hudNavTabLayout(2, avail(360f)).mode) // 3*80 + 2*8
    }

    @Test fun fourInTotalAt360IsCompactButStillLabelled() {
        val l = hudNavTabLayout(3, avail(360f)) // 4*80 + 3*8 = 344 > 336; 4*80 + 3*4 = 332
        assertEquals(HudNavTabMode.Compact, l.mode)
        assertNull(l.settingsDp)
        assertEquals(HUD_NAV_TAB_COMPACT_GAP_DP, l.gapDp)
    }

    @Test fun moreThanFourInTotalMakesSettingsTheSquareIcon() {
        assertEquals(4, HUD_NAV_LABELLED_MAX)
        for (pages in 4..5) for (screen in listOf(360f, 411f, 600f)) {
            val l = hudNavTabLayout(pages, avail(screen))
            assertEquals("$pages pages at $screen", HudNavTabMode.Hamburger, l.mode)
            assertEquals(HUD_NAV_HAMBURGER_DP, l.settingsDp)
        }
        assertEquals(HUD_NAV_HAMBURGER_DP, Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP) // square, 48 x 48
    }

    @Test fun roomyScreensGiveTheIconRowFullWidthPageTabs() {
        // 600dp: 48 + 8 + 4*80 + 3*8 = 400 <= 576
        val l = hudNavTabLayout(4, avail(600f))
        assertEquals(Tokens.Layout.TAB_WIDTH_DP, l.minTabDp)
        assertEquals(Tokens.Layout.TAB_GAP_DP, l.gapDp)
        // 360dp, four page tabs: 56dp tabs
        assertEquals(56, hudNavTabLayout(4, avail(360f)).minTabDp)
    }

    @Test fun fourDontFitLabelledOnANarrowScreenSoSettingsShrinksToTheIcon() {
        val l = hudNavTabLayout(3, avail(320f)) // 4*80 + 3*4 = 332 > 296
        assertEquals(HudNavTabMode.Hamburger, l.mode)
        assertEquals(HUD_NAV_HAMBURGER_DP, l.settingsDp)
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
        assertEquals(5, hudNavTabMax(avail(360f))) // 48 + 4 + 5*48 + 4*4 = 308 <= 336; six need 360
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

    @Test fun settingsIsDrawnLastNotFirst() {
        val src = listOf(
            File("src/main/java/com/oni3xe/chromekit/HudNavTabs.kt"),
            File("android/src/main/java/com/oni3xe/chromekit/HudNavTabs.kt"),
        ).first { it.exists() }.readText()
        val body = src.substringAfter("fun HudNavTabs(").substringBefore("\n}\n")
        assertTrue(body.indexOf("tabs.forEach") in 0 until body.indexOf("HUD_SETTINGS_TAB_NAME, settingsSelected"))
    }

    @Test fun settingsTabIsNamedSettings() {
        assertEquals("Settings", HUD_SETTINGS_TAB_NAME)
        assertEquals("Settings", HUD_SETTINGS_TAB_LABEL) // drawn in caps: SETTINGS
    }

    // ---- 1.5.1: fit is measured, labels never clip ----------------------------------------------

    @Test fun withoutMeasurementsNothingChanges() {
        for (screen in listOf(280f, 320f, 360f, 411f, 600f)) for (pages in 1..5) {
            val a = runCatching { hudNavTabLayout(pages, avail(screen)) }.getOrNull()
            val b = runCatching { hudNavTabLayout(pages, avail(screen), 0f, 0f) }.getOrNull()
            assertEquals("$pages pages at $screen", a, b)
        }
    }

    @Test fun aSettingsLabelThatDoesNotFitMakesTheSquareIcon() {
        // SETTINGS measured 72dp: four labelled tabs need 4 * (72 + 2*4 + 1) + 3*4 = 336 > 296 (320dp phone)
        val l = hudNavTabLayout(3, avail(320f), widestPageLabelDp = 24f, settingsLabelDp = 72f)
        assertEquals(HudNavTabMode.Hamburger, l.mode)
        assertEquals(HUD_NAV_HAMBURGER_DP, l.settingsDp)
    }

    @Test fun aSettingsLabelThatFitsStaysLabelled() {
        val l = hudNavTabLayout(3, avail(411f), widestPageLabelDp = 24f, settingsLabelDp = 72f) // 336 <= 387
        assertEquals(HudNavTabMode.Compact, l.mode)
        assertNull(l.settingsDp)
    }

    @Test fun aLabelledModeAlwaysHoldsTheWidestLabel() {
        for (screen in 280..620 step 4) for (pages in 1..6) for (settings in listOf(40f, 60f, 72f, 90f)) {
            val a = avail(screen.toFloat())
            val l = runCatching { hudNavTabLayout(pages, a, 30f, settings) }.getOrNull() ?: continue
            if (l.settingsDp != null) continue
            val n = pages + 1
            val share = (a - (n - 1) * l.gapDp) / n
            assertTrue(
                "$pages pages at $screen with SETTINGS $settings: share $share holds ${settings + 2 * l.padDp}",
                share >= settings + 2 * l.padDp,
            )
        }
    }

    @Test fun pageLabelsPickTheRoomiestPaddingTierThatHoldsThem() {
        // five page tabs at 360dp: icon mode; a 40dp label wants padding 20 at 80 (needs 81), then 56 / 8, then 48 / 4
        val roomy = hudNavTabLayout(2, avail(600f), 24f, 72f)
        assertEquals(HudNavTabMode.Full, roomy.mode)
        val tight = hudNavTabLayout(5, avail(360f), 40f, 72f)
        assertEquals(HudNavTabMode.Hamburger, tight.mode)
        assertTrue(tight.minTabDp >= HUD_NAV_TAB_HAMBURGER_MIN_DP)
    }

    @Test fun tabsAreSelectableTabsInSource() {
        val src = listOf(File("src/main/java/com/oni3xe/chromekit/HudNavTabs.kt"), File("android/src/main/java/com/oni3xe/chromekit/HudNavTabs.kt"))
            .first { it.exists() }.readText()
        assertTrue(src.contains("role = Role.Tab"))
        assertTrue(src.contains("this.selected = selected"))
        assertTrue(src.contains("selectableGroup()"))
    }
}
