package com.oni3xe.chromekit.theme

import org.junit.Assert.assertEquals
import org.junit.Test

/** Layout standard v2: in-window buttons are Segmented unless a launcher style or a stored local choice says otherwise. */
class WindowButtonDefaultTest {
    private class MapPrefs(val m: MutableMap<String, Any> = mutableMapOf()) : ThemePrefs {
        override fun getString(key: String): String? = m[key] as String?
        override fun getBoolean(key: String, default: Boolean): Boolean = (m[key] as Boolean?) ?: default
        override fun put(key: String, value: String) { m[key] = value }
        override fun put(key: String, value: Boolean) { m[key] = value }
    }

    @Test fun fallbackIsSegmented() {
        assertEquals(ButtonStyle.Segmented, ButtonStyle.WINDOW_FALLBACK)
    }

    @Test fun unstoredLocalStyleIsTheFallback() {
        assertEquals(ButtonStyle.Segmented, ThemeSettings(MapPrefs()).buttonStyle)
    }

    @Test fun storedLocalChoiceWins() {
        val prefs = MapPrefs()
        val s = ThemeSettings(prefs)
        s.buttonStyle = ButtonStyle.Terminal
        assertEquals(ButtonStyle.Terminal, ThemeSettings(prefs).buttonStyle)
        s.buttonStyle = ButtonStyle.Classic
        assertEquals(ButtonStyle.Classic, ThemeSettings(prefs).buttonStyle)
    }

    @Test fun appDefaultStillOverridesTheFallback() {
        assertEquals(ButtonStyle.Terminal, ThemeSettings(MapPrefs(), appDefaultStyle = ButtonStyle.Terminal).buttonStyle)
    }

    @Test fun launcherAbsentResolvesToSegmented() {
        val r = resolveTheme(localThemeId = null, followLauncher = true, shared = null)
        assertEquals(ButtonStyle.Segmented, r.buttonStyle)
        assertEquals(ThemeSource.Local, r.source)
    }

    @Test fun wireIdsStayFailClosed() {
        assertEquals(ButtonStyle.Classic, ButtonStyle.fromId(null))
        assertEquals(ButtonStyle.Classic, ButtonStyle.fromId("nonsense"))
        assertEquals(ButtonStyle.Terminal, ButtonStyle.fromId("terminal"))
    }
}
