package com.oni3xe.chromekit.theme

import com.oni3xe.chromekit.views.BlurStyle
import com.oni3xe.chromekit.views.ThemeSyncWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Button style and size on the launcher row: valid ids, and missing or unknown ids stay compatible. */
class ButtonSyncTest {
    private fun row(style: String?, size: String?) =
        LauncherThemeContract.parse("red", 1, 0, 0, null, "default", "glass", style, size)

    @Test fun validIdsRoundTripThroughTheRow() {
        for (style in ButtonStyle.entries) for (size in ButtonSize.entries) {
            val wire = ThemeSyncWire.row("red", false, false, null, "default", BlurStyle.GLASS, style, size)
            val parsed = LauncherThemeContract.parse(
                wire[0] as String, (wire[1] as Int).toLong(), (wire[2] as Int).toLong(), (wire[3] as Int).toLong(),
                wire[4] as String?, wire[5] as String, wire[6] as String, wire[7] as String, wire[8] as String,
            )!!
            assertEquals(style, parsed.buttonStyle)
            assertEquals(size, parsed.buttonSize)
            assertEquals(style.id, wire[ThemeSyncWire.COLUMNS.indexOf(ThemeSyncWire.COLUMN_BUTTON_STYLE)])
            assertEquals(size.id, wire[ThemeSyncWire.COLUMNS.indexOf(ThemeSyncWire.COLUMN_BUTTON_SIZE)])
        }
    }

    @Test fun omittedArgumentsPublishClassicRegularAndParseToTheFallback() {
        val wire = ThemeSyncWire.row("red", false, false, null, "default", BlurStyle.GLASS)
        assertEquals("classic", wire[7])
        assertEquals("regular", wire[8])
        // A launcher that published no style: in-window buttons are Segmented (layout standard v2).
        val parsed = row(null, null)!!
        assertEquals(ButtonStyle.Segmented, parsed.buttonStyle)
        assertEquals(ButtonSize.Regular, parsed.buttonSize)
    }

    @Test fun missingOrUnknownIdsFallBackAndKeepTheRow() {
        for (style in listOf(null, "", " ", "Terminal", "CLASSIC", "neon", "chamfer", "glass", "icon")) {
            for (size in listOf(null, "", "Regular", "SMALL", "huge")) {
                val parsed = row(style, size)
                assertNotNull(style.toString() + "/" + size, parsed)
                assertEquals(ButtonStyle.Segmented, parsed!!.buttonStyle)
                assertEquals(ButtonSize.Regular, parsed.buttonSize)
            }
        }
        // A bad button id must not blank out a good one, and must not reject the theme.
        val mixed = row("segmented", "nope")!!
        assertEquals(ButtonStyle.Segmented, mixed.buttonStyle)
        assertEquals(ButtonSize.Regular, mixed.buttonSize)
        val other = row("nope", "compact")!!
        assertEquals(ButtonStyle.Segmented, other.buttonStyle)
        assertEquals(ButtonSize.Compact, other.buttonSize)
    }

    @Test fun aPublishedClassicStillWins() {
        assertEquals(ButtonStyle.Classic, row("classic", null)!!.buttonStyle)
        assertEquals(ButtonStyle.Terminal, row("terminal", null)!!.buttonStyle)
    }

    @Test fun oldCallShapeStillParses() {
        val parsed = LauncherThemeContract.parse("red", 1, 1, 0, null)!!
        assertEquals(ButtonStyle.Segmented, parsed.buttonStyle)
        assertEquals(ButtonSize.Regular, parsed.buttonSize)
    }
}
