package com.oni3xe.chromekit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The generic route rules of the pane scaffold, with a made-up app: four panes, one sub-page of pane A, one detail page. */
class HudPaneNavTest {
    private enum class Pane { A, B, C, D }

    private sealed interface Route {
        data object ARoot : Route
        data object ASub : Route
        data object BRoot : Route
        data object CRoot : Route
        data object DRoot : Route
        data class Detail(val id: Int) : Route
    }

    private val nav = HudPaneNav<Route, Pane>(
        paneOf = {
            when (it) {
                Route.ARoot, Route.ASub -> Pane.A
                Route.BRoot -> Pane.B
                Route.CRoot -> Pane.C
                Route.DRoot -> Pane.D
                is Route.Detail -> null
            }
        },
        rootOf = {
            when (it) {
                Pane.A -> Route.ARoot
                Pane.B -> Route.BRoot
                Pane.C -> Route.CRoot
                Pane.D -> Route.DRoot
            }
        },
        isSurface = { it !is Route.Detail },
    )

    @Test fun selectingTheCurrentPaneKeepsTheStack() {
        val s = listOf(Route.ARoot, Route.ASub)
        assertEquals(s, nav.select(s, Pane.A))
    }

    @Test fun selectingFromASurfaceReplacesTheStack() {
        assertEquals(listOf(Route.CRoot), nav.select(listOf(Route.ARoot), Pane.C))
        assertEquals(listOf(Route.BRoot), nav.select(listOf(Route.ARoot, Route.ASub), Pane.B))
    }

    @Test fun selectingFromADetailPagePushesSoBackReturnsToIt() {
        val s = listOf(Route.ARoot, Route.Detail(1))
        assertEquals(s + Route.CRoot, nav.select(s, Pane.C))
    }

    @Test fun selectingOnAnEmptyStackStartsAtThePaneRoot() {
        assertEquals(listOf(Route.DRoot), nav.select(emptyList(), Pane.D))
    }

    @Test fun backPopsPushedPagesFirst() {
        assertEquals(HudPaneNav.Back.Pop, nav.back(listOf(Route.ARoot, Route.Detail(1)), Pane.A))
        assertEquals(HudPaneNav.Back.Pop, nav.back(listOf(Route.ARoot, Route.Detail(1), Route.CRoot), Pane.C))
    }

    @Test fun backFromAnotherPaneGoesHome() {
        assertEquals(HudPaneNav.Back.To(listOf(Route.CRoot)), nav.back(listOf(Route.BRoot), Pane.C))
        assertEquals(HudPaneNav.Back.To(listOf(Route.ARoot)), nav.back(listOf(Route.ASub), Pane.A))
    }

    @Test fun backOnTheHomePaneAsksBeforeExit() {
        assertEquals(HudPaneNav.Back.ConfirmExit, nav.back(listOf(Route.CRoot), Pane.C))
        assertEquals(HudPaneNav.Back.ConfirmExit, nav.back(listOf(Route.ARoot), Pane.A))
    }

    @Test fun backWalksDetailThenHomeThenExit() {
        var s = listOf(Route.ARoot, Route.Detail(1), Route.BRoot)
        assertTrue(nav.back(s, Pane.B) == HudPaneNav.Back.Pop); s = s.dropLast(1)
        assertTrue(nav.back(s, Pane.B) == HudPaneNav.Back.Pop); s = s.dropLast(1)
        assertEquals(HudPaneNav.Back.To(listOf(Route.BRoot)), nav.back(s, Pane.B)); s = listOf(Route.BRoot)
        assertEquals(HudPaneNav.Back.ConfirmExit, nav.back(s, Pane.B))
    }
}
