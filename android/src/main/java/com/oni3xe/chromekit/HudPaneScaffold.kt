package com.oni3xe.chromekit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import kotlin.math.abs
import kotlin.math.roundToInt

/** Shared-transition maths of [HudPaneScaffold], pure. */
object HudDeckTransition {
    /**
     * How present the deck bar is while the pager is at [position] (page + offset fraction): 0 on [hiddenPage],
     * 1 one page away or more; a null [hiddenPage] means always 1.
     */
    fun visible(position: Float, hiddenPage: Int?): Float = if (hiddenPage == null) 1f else abs(position - hiddenPage).coerceIn(0f, 1f)

    /** Height of the bottom slot: the footer's when the deck is hidden, the deck's when fully shown, linear between. */
    fun slotHeight(visible: Float, deckPx: Int, footerPx: Int): Int = (footerPx + (deckPx - footerPx) * visible.coerceIn(0f, 1f)).roundToInt()
}

/**
 * The bottom slot of the scaffold. ONE deck bar and ONE footer live here, outside the pager. The slot's height,
 * and the deck's offset and alpha, follow [visible] (read at layout time, so a swipe does not recompose): the deck
 * slides in from below as the pager leaves the hidden page and out again as it returns; the footer does the
 * opposite in the same space. Neither is composed while it is fully hidden.
 */
@Composable
private fun DeckSlot(visible: () -> Float, deck: (@Composable () -> Unit)?, footer: (@Composable () -> Unit)?, modifier: Modifier = Modifier) {
    val deckOn = deck != null
    val footerOn = footer != null
    val showDeck by remember(deckOn) { derivedStateOf { deckOn && visible() > 0f } }
    val showFooter by remember(footerOn) { derivedStateOf { footerOn && visible() < 1f } }
    Layout(
        content = {
            if (showDeck) Box(Modifier.layoutId("deck")) { deck?.invoke() }
            if (showFooter) Box(Modifier.layoutId("footer")) { footer?.invoke() }
        },
        modifier = modifier.clipToBounds(),
    ) { measurables, c ->
        val v = visible().coerceIn(0f, 1f)
        val loose = Constraints(minWidth = c.maxWidth, maxWidth = c.maxWidth, minHeight = 0, maxHeight = Constraints.Infinity)
        val d = measurables.firstOrNull { it.layoutId == "deck" }?.measure(loose)
        val f = measurables.firstOrNull { it.layoutId == "footer" }?.measure(loose)
        val dh = d?.height ?: 0
        val fh = f?.height ?: 0
        layout(c.maxWidth, HudDeckTransition.slotHeight(v, dh, fh)) {
            d?.placeRelativeWithLayer(0, ((1f - v) * dh).roundToInt()) { alpha = v }
            f?.placeRelativeWithLayer(0, (v * fh).roundToInt()) { alpha = 1f - v }
        }
    }
}

/**
 * Pane scaffold (opt-in): [HudCommandStrip] on top, [content] for each item in a swipeable pager, and a bottom slot.
 * The app owns [selected] (its route, so it survives rotation and drives the back stack, see [HudPaneNav]); a
 * settled swipe calls [onSelect], a [selected] change animates the pager (a jump under reduce motion).
 * [deckBar] is the persistent deck bar (null = none); it is hidden on [deckHiddenOnPage], where [footer] takes its
 * place. Page content runs with [LocalHudPane] = true. [swipeEnabled] false keeps strip taps but stops page swipes
 * (for panes with sideways gestures such as a map).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HudPaneScaffold(
    items: List<HudStripItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    deckBar: HudDeckBarState? = null,
    deckHiddenOnPage: Int? = null,
    onDeckOpen: () -> Unit = {},
    swipeEnabled: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable (page: Int) -> Unit,
) {
    require(items.isNotEmpty()) { "A pane scaffold needs at least one pane" }
    val reduce = LocalReduceMotion.current
    val pager = rememberPagerState(initialPage = selected.coerceIn(0, items.lastIndex)) { items.size }
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(selected) {
        if (pager.currentPage != selected) {
            if (reduce) pager.scrollToPage(selected) else pager.animateScrollToPage(selected)
        }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { p -> if (p != current) select(p) }
    }
    val hidden by rememberUpdatedState(deckHiddenOnPage)
    val visible: () -> Float = { HudDeckTransition.visible(pager.currentPage + pager.currentPageOffsetFraction, hidden) }
    Column(modifier.fillMaxSize()) {
        HudCommandStrip(items, selected, onSelect)
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().weight(1f), userScrollEnabled = swipeEnabled, key = { it }) { page ->
            CompositionLocalProvider(LocalHudPane provides true) { content(page) }
        }
        DeckSlot(
            visible = visible,
            deck = deckBar?.let { s -> { HudDeckBar(s, onDeckOpen) } },
            footer = footer,
        )
    }
}
