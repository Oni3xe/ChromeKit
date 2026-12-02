package com.oni3xe.chromekit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Layout standard v2, the More menu. MORE is the far-right dock button on a main screen. An app
 * either opens its own More page from it (HudMainDock(onMore = ...)) or lets the kit open this
 * menu: an anchored popup list above the dock in the separator-list style (no cards, a full-width
 * thin separator between rows), right-aligned over the More button. The popup sits on a raised
 * surface (`surface1`) with a 2dp theme-accent (`red`) border, so it never reads as bare words
 * over the content behind it.
 */

/**
 * One row of the [HudMoreMenu]. [label] is the bare word (`Import`), drawn in caps. [onClick] runs
 * after the menu closes. A disabled item is drawn in the disabled colour and ignores taps.
 */
data class HudMoreItem(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val contentDescription: String? = null,
)

/** Gap between the menu and the More button. */
const val HUD_MORE_MENU_GAP_DP = Tokens.Layout.ACTION_GAP_DP

/** The menu is at least this wide. */
const val HUD_MORE_MENU_MIN_WIDTH_DP = 160

/** The menu is at most this wide. */
const val HUD_MORE_MENU_MAX_WIDTH_DP = 280

/** The menu scrolls past this height. */
const val HUD_MORE_MENU_MAX_HEIGHT_DP = 360

/**
 * Where the menu goes: right edge on the anchor's right edge, bottom [gapPx] above the anchor's top,
 * kept inside the window. Pure, so it can be tested without a screen.
 */
fun hudMoreMenuOffset(anchor: IntRect, window: IntSize, content: IntSize, gapPx: Int): IntOffset {
    val x = (anchor.right - content.width).coerceIn(0, maxOf(0, window.width - content.width))
    val y = (anchor.top - content.height - gapPx).coerceAtLeast(0)
    return IntOffset(x, y)
}

private class AboveAnchorEnd(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = hudMoreMenuOffset(anchorBounds, windowSize, popupContentSize, gapPx)
}

/**
 * The More menu: [items] as a separator list in a popup above its anchor, on a raised
 * `surface1` fill with a 2dp accent (`red`) border. Call it inside the
 * layout of the More button (as [HudDock] does for `HudDockEnd.MoreMenu`); it opens above that
 * layout, right-aligned. A tap on an item closes it ([onDismiss]) and then runs the item. A tap
 * outside, or the system back, calls [onDismiss]. Items are at least 48dp tall.
 */
@Composable
fun HudMoreMenu(items: List<HudMoreItem>, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    require(items.isNotEmpty()) { "A More menu needs at least one item." }
    val gapPx = with(LocalDensity.current) { HUD_MORE_MENU_GAP_DP.dp.roundToPx() }
    Popup(
        popupPositionProvider = AboveAnchorEnd(gapPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        HudMoreMenuContent(items, onDismiss, modifier)
    }
}

/**
 * The menu's list without the popup: what [HudMoreMenu] draws. For previews and for hosts that place
 * the list themselves. Rows are separated by a full-width thin line; a tap calls [onDismiss], then the item.
 */
@Composable
fun HudMoreMenuContent(items: List<HudMoreItem>, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    require(items.isNotEmpty()) { "A More menu needs at least one item." }
    val t = CybrTheme.tokens
    Column(
        modifier.width(IntrinsicSize.Max)
            .widthIn(min = HUD_MORE_MENU_MIN_WIDTH_DP.dp, max = HUD_MORE_MENU_MAX_WIDTH_DP.dp)
            .heightIn(max = HUD_MORE_MENU_MAX_HEIGHT_DP.dp)
            .background(t.colors.surface1)
            .border(Tokens.Shape.FOCUS_RING_DP.dp, t.colors.red)
            .verticalScroll(rememberScrollState())
            .semantics { contentDescription = "More menu" },
    ) {
        items.forEachIndexed { i, item ->
            HudMoreRow(item) { onDismiss(); item.onClick() }
            if (i < items.lastIndex) HudSeparator()
        }
    }
}

@Composable
private fun HudMoreRow(item: HudMoreItem, onClick: () -> Unit) {
    val t = CybrTheme.tokens
    val press = rememberHudPress()
    val pressed = press.phase == PressPhase.Pressed
    Box(
        Modifier.fillMaxWidth().heightIn(min = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp)
            .hudPress(press, item.enabled, Role.Button, onClick = onClick)
            .background(if (pressed) t.colors.redDeep else androidx.compose.ui.graphics.Color.Transparent)
            .padding(horizontal = Tokens.Space.GUTTER.dp, vertical = Tokens.Space.S8.dp)
            .semantics { contentDescription = item.contentDescription ?: item.label },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            item.label.uppercase(), style = t.type.label, maxLines = 1, softWrap = false,
            color = if (item.enabled) t.colors.text else t.colors.disabled,
        )
    }
}
