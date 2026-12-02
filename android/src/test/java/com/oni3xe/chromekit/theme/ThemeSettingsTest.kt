package com.oni3xe.chromekit.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSettingsTest {
    private class MapPrefs : ThemePrefs {
        val m = HashMap<String, Any>()
        override fun getString(key: String) = m[key] as String?
        override fun getBoolean(key: String, default: Boolean) = m[key] as Boolean? ?: default
        override fun put(key: String, value: String) { m[key] = value }
        override fun put(key: String, value: Boolean) { m[key] = value }
    }

    @Test fun defaults() {
        val s = ThemeSettings(MapPrefs())
        assertEquals("red", s.localThemeId)
        assertTrue(s.followLauncher)
        assertFalse(s.shareToAllApps)
        assertFalse(s.glass)
        assertFalse(s.shadow)
    }

    @Test fun persistsAcrossInstances() {
        val prefs = MapPrefs()
        ThemeSettings(prefs).apply { localThemeId = "cyan"; followLauncher = false; shareToAllApps = true; glass = true; shadow = true }
        val s = ThemeSettings(prefs)
        assertEquals("cyan", s.localThemeId)
        assertFalse(s.followLauncher)
        assertTrue(s.shareToAllApps)
        assertTrue(s.glass)
        assertTrue(s.shadow)
    }

    @Test fun unknownStoredIdReadsAsDefault() {
        val prefs = MapPrefs().apply { m[ThemeSettings.KEY_THEME] = "removed-theme" }
        assertEquals("red", ThemeSettings(prefs).localThemeId)
        ThemeSettings(prefs).localThemeId = "bogus"
        assertEquals("red", prefs.m[ThemeSettings.KEY_THEME])
    }

    @Test fun resolveUsesTheLaunchersWholeLookOnlyWhenFollowing() {
        val shared = SharedTheme("blue", glass = true, shadow = true, wallpaperUri = "content://com.oni3xe.cybrlauncher.chromekit.theme/wallpaper/w1")
        val r = resolveTheme("green", true, shared, localGlass = false, localShadow = false)
        assertEquals(ThemeSource.Launcher, r.source)
        assertEquals("blue", r.theme.id)
        assertTrue(r.glass && r.shadow)
        assertEquals(shared.wallpaperUri, r.wallpaperUri)
        assertEquals(r.theme.glass, r.tokens.glass)

        val local = resolveTheme("green", false, shared, localGlass = false, localShadow = true)
        assertEquals(ThemeSource.Local, local.source)
        assertEquals("green", local.theme.id)
        assertFalse(local.glass)
        assertTrue(local.shadow)
        assertEquals(null, local.wallpaperUri)

        assertEquals("green", resolveTheme("green", true, null).theme.id)
        assertEquals("red", resolveTheme(null, true, null).theme.id)
        assertEquals(ButtonStyle.WINDOW_FALLBACK, r.buttonStyle)
        assertEquals(ButtonSize.Regular, r.buttonSize)
        assertEquals(ButtonStyle.WINDOW_FALLBACK, local.buttonStyle)
    }

    @Test fun buttonChoiceDefaultsAndRoundTrips() {
        val fresh = ThemeSettings(MapPrefs())
        assertEquals(ButtonStyle.WINDOW_FALLBACK, fresh.buttonStyle)
        assertEquals(ButtonSize.Regular, fresh.buttonSize)

        val prefs = MapPrefs()
        ThemeSettings(prefs).apply { buttonStyle = ButtonStyle.Terminal; buttonSize = ButtonSize.Compact }
        val again = ThemeSettings(prefs)
        assertEquals(ButtonStyle.Terminal, again.buttonStyle)
        assertEquals(ButtonSize.Compact, again.buttonSize)
        assertEquals("terminal", prefs.m[ThemeSettings.KEY_BUTTON_STYLE])
        assertEquals("compact", prefs.m[ThemeSettings.KEY_BUTTON_SIZE])
    }

    @Test fun unstoredAppDefaultAppliesAndStoredOrUnknownDoesNot() {
        val open = ThemeSettings(MapPrefs(), ButtonStyle.Segmented, ButtonSize.Compact)
        assertEquals(ButtonStyle.Segmented, open.buttonStyle)
        assertEquals(ButtonSize.Compact, open.buttonSize)

        val prefs = MapPrefs()
        prefs.m[ThemeSettings.KEY_BUTTON_STYLE] = "classic"
        prefs.m[ThemeSettings.KEY_BUTTON_SIZE] = "nope"
        val stored = ThemeSettings(prefs, ButtonStyle.Segmented, ButtonSize.Compact)
        assertEquals(ButtonStyle.Classic, stored.buttonStyle)
        assertEquals(ButtonSize.Regular, stored.buttonSize)

        stored.defaultButtonStyle = ButtonStyle.Terminal
        assertEquals(ButtonStyle.Classic, stored.buttonStyle)
        prefs.m.remove(ThemeSettings.KEY_BUTTON_STYLE)
        assertEquals(ButtonStyle.Terminal, stored.buttonStyle)
    }

    @Test fun followingLauncherCarriesSharedButtonChoice() {
        val shared = SharedTheme("blue", false, false, null, buttonStyle = ButtonStyle.Segmented, buttonSize = ButtonSize.Compact)
        val followed = resolveTheme("green", true, shared, localButtonStyle = ButtonStyle.Terminal, localButtonSize = ButtonSize.Regular)
        assertEquals(ThemeSource.Launcher, followed.source)
        assertEquals(ButtonStyle.Segmented, followed.buttonStyle)
        assertEquals(ButtonSize.Compact, followed.buttonSize)
        val local = resolveTheme("green", false, shared, localButtonStyle = ButtonStyle.Terminal, localButtonSize = ButtonSize.Regular)
        assertEquals(ButtonStyle.Terminal, local.buttonStyle)
        assertEquals(ButtonSize.Regular, local.buttonSize)
    }
}
