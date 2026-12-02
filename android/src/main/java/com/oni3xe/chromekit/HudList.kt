package com.oni3xe.chromekit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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

/**
 * A scrolling list. [row] draws one item (usually a [HudListRow]); [HudList] adds the separator
 * under it. An empty list shows [empty] with [HudEmptyState] when given. [contentPadding] pads the
 * scrolling area only vertically in practice: horizontal padding would inset the separators, so the
 * rows pad themselves.
 */
@Composable
fun <T> HudList(
    items: List<T>,
    modifier: Modifier = Modifier,
    key: ((T) -> Any)? = null,
    empty: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    row: @Composable (T) -> Unit,
) {
    if (items.isEmpty() && empty != null) {
        HudEmptyState(empty, modifier.fillMaxWidth())
        return
    }
    LazyColumn(modifier.fillMaxWidth(), contentPadding = contentPadding) {
        items(items, key = key) { item ->
            Column(Modifier.fillMaxWidth()) {
                row(item)
                HudSeparator()
            }
        }
    }
}

/**
 * One list row: [title] (body), an optional one-line [subtitle] (data, muted), optional [trailing]
 * content (time, checkbox, readout). At least [Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP] tall, padded
 * [Tokens.Space.GUTTER] on the sides. [selected] fills it `cyan.deep` and draws a cyan bar on the
 * start edge. A row with [onClick] is pressable (press fill, no glow, no glitch).
 */
@Composable
fun HudListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    press: HudPress = rememberHudPress(),
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val t = CybrTheme.tokens
    val pressed = press.phase == PressPhase.Pressed
    val fill = when {
        pressed -> t.colors.redDeep
        selected -> t.colors.cyanDeep
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val titleColor = if (enabled) (if (selected) t.colors.cyan else t.colors.text) else t.colors.disabled
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP.dp)
            .then(if (onClick != null) Modifier.hudPress(press, enabled, Role.Button, onClick = onClick) else Modifier)
            .background(fill),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) Box(Modifier.width(Tokens.Space.S4.dp).fillMaxHeight().background(t.colors.cyan))
        Row(
            Modifier.weight(1f).padding(horizontal = Tokens.Space.GUTTER.dp, vertical = Tokens.Space.S8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = t.type.body, color = titleColor)
                if (!subtitle.isNullOrEmpty()) {
                    Text(subtitle, style = t.type.data, color = t.colors.textMuted, maxLines = 1, softWrap = false)
                }
            }
            if (trailing != null) {
                Box(Modifier.padding(start = Tokens.Space.S12.dp)) { trailing() }
            }
        }
    }
}
