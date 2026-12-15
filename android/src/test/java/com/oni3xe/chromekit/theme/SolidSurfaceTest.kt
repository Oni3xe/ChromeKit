package com.oni3xe.chromekit.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Glass off: the HudWindow panel is an opaque theme-bg fill over the wallpaper (it used to be nothing,
 * so the wallpaper showed straight through). Glass on: translucent tint, no solid fill.
 */
class SolidSurfaceTest {
    @Test fun glassOffPaintsAnOpaqueThemeBg() {
        for (th in ChromekitThemes.all) {
            val t = th.tokens(false, false)
            assertNull(t.glass)
            val c = chromekitSolidSurfaceColor(t)
            assertNotNull(th.id, c)
            assertEquals(th.id, 1f, c!!.alpha, 0f)
            assertEquals(th.id, t.colors.bg.copy(alpha = 1f), c)
        }
    }

    @Test fun shadowDoesNotChangeTheSolidSurface() {
        for (th in ChromekitThemes.all) {
            assertEquals(th.id, chromekitSolidSurfaceColor(th.tokens(false, false)), chromekitSolidSurfaceColor(th.tokens(false, true)))
        }
    }

    @Test fun glassOnHasNoSolidFillAndStaysTranslucent() {
        for (th in ChromekitThemes.all) {
            val t = th.tokens(true, false)
            assertNotNull(t.glass)
            assertNull(th.id, chromekitSolidSurfaceColor(t))
            assertTrue(th.id, t.colors.scrim.alpha < 1f)
            assertTrue(th.id, t.colors.surface1.alpha < 1f)
        }
    }

    @Test fun hudWindowPicksTintOrSolidByGlass() {
        val hud = listOf(File("src/main/java/com/oni3xe/chromekit/Hud.kt"), File("android/src/main/java/com/oni3xe/chromekit/Hud.kt"))
            .first { it.exists() }.readText()
        val body = hud.substringAfter("fun HudWindow(").substringBefore("\n}\n")
        assertTrue(body.contains("chromekitGlassTint(t)"))
        assertTrue(body.contains("chromekitSolidSurface(t)"))
        assertTrue(body.contains("t.glass != null"))
    }
}
