package com.oni3xe.chromekit

/**
 * Route rules for an app whose top level is a few flat panes ([HudPaneScaffold]), generic over the app's route type
 * [R] and pane id [P]. The app keeps its own back stack (a ViewModel list of routes) and hands these three hooks:
 * [paneOf] (the pane a route belongs to, null for a detail page), [rootOf] (the route a pane shows) and [isSurface]
 * (routes that a pane switch replaces instead of stacking on: the pane roots and any sub-page of a pane such as
 * Settings). Pure, so it is unit-tested without a screen.
 */
class HudPaneNav<R, P>(
    private val paneOf: (R) -> P?,
    private val rootOf: (P) -> R,
    private val isSurface: (R) -> Boolean = { true },
) {
    /** What a system Back does. */
    sealed interface Back<out R> {
        /** A pushed page closes; the screen below it shows (a detail page shows its parent first). */
        data object Pop : Back<Nothing>

        /** Panes are flat: Back goes to the home pane, the stack becomes that one route. */
        data class To<R>(val stack: List<R>) : Back<R>

        /** Already on the home pane: the app asks before leaving. */
        data object ConfirmExit : Back<Nothing>
    }

    /** The stack after selecting [pane] (strip tap, swipe, deck bar tap). */
    fun select(stack: List<R>, pane: P): List<R> {
        val top = stack.lastOrNull() ?: return listOf(rootOf(pane))
        if (paneOf(top) == pane) return stack
        return if (isSurface(top)) listOf(rootOf(pane)) else stack + rootOf(pane)
    }

    /**
     * Back, in order: pop a pushed page, then from any other pane go to [home], then on the home pane [Back.ConfirmExit].
     * The app decides [home] (for example the main pane while something plays, else the first pane).
     */
    fun back(stack: List<R>, home: P): Back<R> {
        if (stack.size > 1) return Back.Pop
        val root = rootOf(home)
        return if (stack.lastOrNull() == root) Back.ConfirmExit else Back.To(listOf(root))
    }
}
