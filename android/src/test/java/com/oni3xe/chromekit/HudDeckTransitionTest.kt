package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Test

class HudDeckTransitionTest {
    @Test fun visibilityFollowsThePagerPosition() {
        assertEquals(0f, HudDeckTransition.visible(2f, 2), 0f)
        assertEquals(0.5f, HudDeckTransition.visible(1.5f, 2), 1e-6f)
        assertEquals(0.25f, HudDeckTransition.visible(2.25f, 2), 1e-6f)
        assertEquals(1f, HudDeckTransition.visible(0f, 2), 0f)
        assertEquals(1f, HudDeckTransition.visible(5f, 2), 0f)
    }

    @Test fun noHiddenPageMeansAlwaysVisible() {
        assertEquals(1f, HudDeckTransition.visible(2f, null), 0f)
        assertEquals(1f, HudDeckTransition.visible(0.3f, null), 0f)
    }

    @Test fun slotHeightBlendsFooterAndDeck() {
        assertEquals(40, HudDeckTransition.slotHeight(0f, 80, 40))
        assertEquals(80, HudDeckTransition.slotHeight(1f, 80, 40))
        assertEquals(60, HudDeckTransition.slotHeight(0.5f, 80, 40))
        assertEquals(80, HudDeckTransition.slotHeight(2f, 80, 40))
        assertEquals(0, HudDeckTransition.slotHeight(0.5f, 0, 0))
    }
}
