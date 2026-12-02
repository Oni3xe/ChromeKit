package com.oni3xe.chromekit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.composed
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Layout standard v2, lists. Listed items are never boxes: a list is a scrolling column of rows
 * with a full-width 1dp separator line under every row. No panel, border, chamfer, card fill or
 * gap between rows. A row is tappable but quiet (no header glitch): it is not a button kind.
 */

/** A full-width 1dp red.deep line. It ignores the page gutter: place it outside any horizontal padding. */
@Composable
fun HudSeparator(modifier: Modifier = Modifier) {
    HudRule(modifier)
}

/** Width of the optional [HudList] scrollbar. */
const val HUD_LIST_SCROLLBAR_DP = 3

/** Shortest scrollbar thumb, as a share of the list height, so it stays grabbable on long lists. */
const val HUD_LIST_SCROLLBAR_MIN_SHARE = 0.08f

/**
 * Where the scrollbar thumb goes, as shares of the track (0..1): `start` and `length`. Null when
 * everything fits ([total] <= [visible]) or there is nothing to show. [firstIndex] is the first
 * visible item and [firstOffsetShare] how far it has scrolled out (0..1 of its own height), so the
 * thumb moves smoothly. Pure math, tested without a screen.
 */
fun hudListScrollbarThumb(
    firstIndex: Int,
    firstOffsetShare: Float,
    visible: Int,
    total: Int,
): Pair<Float, Float>? {
    if (total <= 0 || visible <= 0 || total <= visible) return null
    val length = (visible.toFloat() / total).coerceIn(HUD_LIST_SCROLLBAR_MIN_SHARE, 1f)
    val position = (firstIndex + firstOffsetShare.coerceIn(0f, 1f)) / (total - visible)
    val start = position.coerceIn(0f, 1f) * (1f - length)
    return start to length
}

/**
 * The [HudList] scrollbar, as a reusable [Modifier]: a thin ([HUD_LIST_SCROLLBAR_DP]dp) themed
 * (`redDim`) thumb on the end edge of [state]'s viewport, hidden when everything fits. It is a
 * position indicator, not a drag handle. [HudList] applies it when `scrollbar = true`; an app can
 * put it on any `LazyColumn` (or other lazy list) that uses the same [LazyListState].
 */
fun Modifier.hudScrollbar(state: LazyListState): Modifier = composed {
    val thumbColor = CybrTheme.tokens.colors.redDim
    drawWithContent {
        drawContent()
        val info = state.layoutInfo
        val first = info.visibleItemsInfo.firstOrNull() ?: return@drawWithContent
        val offsetShare = if (first.size > 0) (-first.offset + info.viewportStartOffset).coerceAtLeast(0) / first.size.toFloat() else 0f
        val (start, length) = hudListScrollbarThumb(
            state.firstVisibleItemIndex, offsetShare, info.visibleItemsInfo.size, info.totalItemsCount,
        ) ?: return@drawWithContent
        val w = HUD_LIST_SCROLLBAR_DP.dp.toPx()
        val ltr = layoutDirection == LayoutDirection.Ltr
        drawRect(thumbColor, Offset(if (ltr) size.width - w else 0f, start * size.height), Size(w, length * size.height))
    }
}

/**
 * A scrolling list. [row] draws one item (usually a [HudListRow]); [HudList] adds the separator
 * under it. An empty list shows [empty] with [HudEmptyState] when given. [contentPadding] pads the
 * scrolling area only vertically in practice: horizontal padding would inset the separators, so the
 * rows pad themselves.
 *
 * [state] is the list's scroll state (pass your own to scroll to an item or save the position).
 * [scrollbar] draws [Modifier.hudScrollbar] on the list while it is longer than the screen.
 */
@Composable
fun <T> HudList(
    items: List<T>,
    modifier: Modifier = Modifier,
    key: ((T) -> Any)? = null,
    empty: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    state: LazyListState = rememberLazyListState(),
    scrollbar: Boolean = false,
    row: @Composable (T) -> Unit,
) {
    if (items.isEmpty() && empty != null) {
        HudEmptyState(empty, modifier.fillMaxWidth())
        return
    }
    LazyColumn(
        modifier.fillMaxWidth().then(if (scrollbar) Modifier.hudScrollbar(state) else Modifier),
        state = state, contentPadding = contentPadding,
    ) {
        items(items, key = key) { item ->
            Column(Modifier.fillMaxWidth()) {
                row(item)
                HudSeparator()
            }
        }
    }
}

/** Share of full strength a [HudListRow] with `dimmed = true` is drawn at. */
const val HUD_LIST_DIM_ALPHA = 0.55f

/** Minimum height of a [HudListRow] with `compact = true` (the default stays [Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP]). */
const val HUD_LIST_ROW_COMPACT_HEIGHT_DP = 36

/**
 * One list row: an optional [leading] (avatar, icon, checkbox), [title] (body), an optional one-line
 * [subtitle] (data, muted), optional [trailing] content (time, checkbox, readout). At least
 * [Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP] tall, or [HUD_LIST_ROW_COMPACT_HEIGHT_DP] when [compact] is true,
 * padded [Tokens.Space.GUTTER] on the sides. [selected] fills it `cyan.deep` and draws a cyan bar on the
 * start edge. A row with [onClick] or [onLongClick] is pressable (press fill, no glow, no glitch); the
 * press fill is on the whole row, so it covers [leading] and [trailing] too. [onClick] stays the last
 * parameter so a trailing lambda still binds to it.
 *
 * [dimmed] draws the row at [HUD_LIST_DIM_ALPHA] in muted colours but keeps it tappable (an archived
 * message, a finished task): unlike `enabled = false` it still calls [onClick] / [onLongClick]. It reads
 * as "Dimmed" to accessibility services. [subtitleEllipsis] (default false) draws a single-line subtitle
 * with `TextOverflow.Ellipsis`; the default still clips without an ellipsis. [trailing] is a [RowScope],
 * so a row can hold several trailing slots.
 */
@Composable
fun HudListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    dimmed: Boolean = false,
    compact: Boolean = false,
    subtitleEllipsis: Boolean = false,
    press: HudPress = rememberHudPress(),
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val t = CybrTheme.tokens
    val pressed = press.phase == PressPhase.Pressed
    val fill = when {
        pressed -> t.colors.redDeep
        selected -> t.colors.cyanDeep
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val titleColor = when {
        !enabled -> t.colors.disabled
        dimmed -> t.colors.textMuted
        selected -> t.colors.cyan
        else -> t.colors.text
    }
    val minHeight = if (compact) HUD_LIST_ROW_COMPACT_HEIGHT_DP.dp else Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP.dp
    val vPad = if (compact) Tokens.Space.S4.dp else Tokens.Space.S8.dp
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = minHeight)
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.hudPress(press, enabled, Role.Button, onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                } else Modifier,
            )
            .background(fill)
            // with a leading element the accent is painted over the gutter, so the avatar does not jump sideways when the row is selected
            .then(if (selected && leading != null) Modifier.drawBehind { drawRect(t.colors.cyan, size = Size(Tokens.Space.S4.dp.toPx(), size.height)) } else Modifier)
            .then(if (dimmed) Modifier.alpha(HUD_LIST_DIM_ALPHA).semantics { stateDescription = "Dimmed" } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected && leading == null) Box(Modifier.width(Tokens.Space.S4.dp).fillMaxHeight().background(t.colors.cyan))
        Row(
            Modifier.weight(1f).padding(horizontal = Tokens.Space.GUTTER.dp, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                Box(Modifier.padding(end = Tokens.Space.S12.dp)) { leading() }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = t.type.body, color = titleColor)
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        subtitle, style = t.type.data, color = t.colors.textMuted,
                        maxLines = 1, softWrap = false,
                        overflow = if (subtitleEllipsis) TextOverflow.Ellipsis else TextOverflow.Clip,
                    )
                }
            }
            if (trailing != null) {
                Row(
                    Modifier.padding(start = Tokens.Space.S12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Space.S8.dp),
                    content = trailing,
                )
            }
        }
    }
}
