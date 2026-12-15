package com.oni3xe.chromekit

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.VectorPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The icon set stays one grid, one stroke, square caps, inside the safe area, uniquely named. */
class HudIconsTest {
    @Test fun focusedSetOfTwentyToThirty() {
        assertTrue(HudIcons.all.size in 20..30)
        assertEquals(HudIcons.all.size, HudIcons.all.map { it.name }.toSet().size)
    }

    @Test fun coversTheMessagingVerbs() {
        val names = HudIcons.specs.keys
        for (n in listOf("Send", "Attach", "Search", "Clear", "Close", "Back", "Menu", "More", "Settings", "Pin", "Unpin",
            "Archive", "Unarchive", "Delete", "Copy", "Call", "Contact", "Image", "Notification", "Check", "Warning", "Edit", "MarkRead")) {
            assertTrue(n, n in names)
        }
    }

    @Test fun oneGridOneStrokeSquareCaps() {
        for (v in HudIcons.all) {
            assertEquals(24f, v.viewportWidth, 0f)
            assertEquals(24f, v.viewportHeight, 0f)
            val paths = (0 until v.root.size).map { v.root[it] as VectorPath }
            assertTrue(v.name, paths.isNotEmpty())
            for (p in paths) {
                if (p.stroke != null) {
                    assertEquals(v.name, HudIcons.STROKE, p.strokeLineWidth, 0f)
                    assertEquals(v.name, StrokeCap.Square, p.strokeLineCap)
                    assertEquals(v.name, StrokeJoin.Miter, p.strokeLineJoin)
                    assertEquals(v.name, null, p.fill)
                } else {
                    assertTrue(v.name, p.fill != null)
                }
            }
        }
    }

    @Test fun pointsStayInsideTheTwoUnitSafeArea() {
        for ((name, shapes) in HudIcons.specs) {
            for (s in shapes) {
                assertTrue(name, s.p.size >= 4 && s.p.size % 2 == 0)
                for (c in s.p) assertTrue("$name: $c", c in 2f..22f)
            }
        }
    }

    @Test fun vectorsAreCachedAndGlyphLookupKnowsEveryIcon() {
        assertTrue(HudIcons.Send === HudIcons.all.first { it.name == "HudIcons.Send" })
        for (v in HudIcons.all) assertTrue(HudIcons.shapesOf(v).isNotEmpty())
    }
}
