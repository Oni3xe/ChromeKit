package com.oni3xe.chromekit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Layout standard v2, action buttons (bottom). One dock, one style: the OniFit card (chamfered
 * panel, colour bar on the start edge, [ LABEL ]). Only the size changes so more buttons fit, and
 * it scales vertically too (height follows width) so a card is a strip, never a box. Order, left to
 * right: Settings (apps without tabs only), the page's actions, Back. Back asks first when the
 * page was edited. The launcher's button style never reaches the dock.
 */

/** A dock holds at least one button. */
const val HUD_DOCK_MIN = 1

/** A dock holds five buttons at most (the size shrinks to fit them). */
const val HUD_DOCK_MAX = 5

/** Shortest dock card (visual); the touch target stays 48dp. */
const val HUD_DOCK_HEIGHT_MIN_DP = 40f

/** Tallest dock card (visual). */
const val HUD_DOCK_HEIGHT_MAX_DP = 52f

/** Card height as a share of its width, before the clamp. */
const val HUD_DOCK_HEIGHT_RATIO = 0.30f

/**
 * How much of a label a dock card can show. [Full]: header type, `[ LABEL ]`, 12dp padding. [Short]:
 * label type, bare `LABEL`, 8dp padding. [Tight]: label type, the action's `shortLabel` (or its
 * label) bare, 4dp padding.
 */
enum class HudDockLabel { Full, Short, Tight }

/** Width and height of every dock card for a given count and screen width. */
data class HudDockMetrics(
    val buttonWidthDp: Float,
    /** Visual card height, [HUD_DOCK_HEIGHT_MIN_DP]..[HUD_DOCK_HEIGHT_MAX_DP]. */
    val heightDp: Float,
    /** Slot height: the visual height, at least the 48dp touch target. */
    val touchHeightDp: Float,
    val label: HudDockLabel,
)

/** Throws [IllegalArgumentException] unless [count] is [HUD_DOCK_MIN]..[HUD_DOCK_MAX]. */
fun requireHudDockCount(count: Int) {
    require(count in HUD_DOCK_MIN..HUD_DOCK_MAX) {
        "The dock holds $HUD_DOCK_MIN to $HUD_DOCK_MAX buttons (settings and back included); got $count."
    }
}

/**
 * The dock geometry. [widthDp] is the screen width. Equal-width cards separated by
 * [Tokens.Layout.ACTION_GAP_DP] with [Tokens.Layout.ACTION_GUTTER_DP] on both sides; the height is
 * 30% of the width, clamped to 40..52dp, so more (narrower) buttons are also shorter.
 */
fun hudDockMetrics(count: Int, widthDp: Float): HudDockMetrics {
    requireHudDockCount(count)
    val gutter = Tokens.Layout.ACTION_GUTTER_DP
    val gap = Tokens.Layout.ACTION_GAP_DP
    val w = (widthDp - 2 * gutter - (count - 1) * gap) / count
    val h = (w * HUD_DOCK_HEIGHT_RATIO).coerceIn(HUD_DOCK_HEIGHT_MIN_DP, HUD_DOCK_HEIGHT_MAX_DP)
    val label = when {
        w >= Tokens.Layout.ACTION_SLOT_DP -> HudDockLabel.Full
        w >= Tokens.Layout.MENU_SLOT_DP -> HudDockLabel.Short
        else -> HudDockLabel.Tight
    }
    return HudDockMetrics(w, h, maxOf(h, Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.toFloat()), label)
}

/**
 * One dock button. [label] is the bare word (`Create`). [shortLabel] replaces it at the [HudDockLabel.Tight]
 * tier when the full word will not fit. [accent] is a theme colour: `green` for Create/Save, `cyan`
 * for More/Settings, `red` for Back, `error` for Delete.
 */
data class HudDockAction(
    val label: String,
    val accent: Color,
    val onClick: () -> Unit,
    val shortLabel: String? = null,
    val enabled: Boolean = true,
    val contentDescription: String? = null,
)

/**
 * The bottom dock. Place it at the bottom of the screen, under the page content (the content scrolls
 * above it; it stays above the keyboard and the navigation bar).
 *
 * Left to right: [onSettings] (a cyan `Set` button named Settings, only for apps without tabs; apps with tabs
 * have the Settings tab instead), then [actions], then [back] (the red `Back` button, lower right,
 * which asks first when the guard says the page was edited). The count, settings and back
 * included, is [HUD_DOCK_MIN]..[HUD_DOCK_MAX]; see [hudDockMetrics] for the sizes.
 */
@Composable
fun HudDock(
    actions: List<HudDockAction>,
    modifier: Modifier = Modifier,
    onSettings: (() -> Unit)? = null,
    back: HudBackGuard? = null,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    val colors = CybrTheme.tokens.colors
    val all = buildList {
        if (onSettings != null) add(HudDockAction("Set", colors.cyan, onSettings, contentDescription = "Settings"))
        addAll(actions)
        if (back != null) add(HudDockAction("Back", colors.red, back::request))
    }
    requireHudDockCount(all.size)
    BoxWithConstraints(modifier.fillMaxWidth().windowInsetsPadding(windowInsets)) {
        val m = hudDockMetrics(all.size, maxWidth.value)
        Row(
            Modifier.fillMaxWidth().padding(
                start = Tokens.Layout.ACTION_GUTTER_DP.dp, end = Tokens.Layout.ACTION_GUTTER_DP.dp,
                top = Tokens.Space.S8.dp, bottom = Tokens.Space.S8.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(Tokens.Layout.ACTION_GAP_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            all.forEach { a -> HudDockButton(a, m, Modifier.weight(1f)) }
        }
    }
    if (back != null) HudBackConfirmDialog(back)
}

@Composable
private fun HudDockButton(action: HudDockAction, m: HudDockMetrics, modifier: Modifier) {
    val type = CybrTheme.tokens.type
    val face = when (m.label) {
        HudDockLabel.Full -> buttonLabel(action.label)
        HudDockLabel.Short -> action.label.uppercase()
        HudDockLabel.Tight -> (action.shortLabel ?: action.label).uppercase()
    }
    val pad = when (m.label) {
        HudDockLabel.Full -> Tokens.Space.S12
        HudDockLabel.Short -> Tokens.Space.S8
        HudDockLabel.Tight -> Tokens.Space.S4
    }
    HudCommandCard(
        face = face,
        modifier = modifier,
        subtitle = null,
        accent = action.accent,
        enabled = action.enabled,
        visualHeight = m.heightDp.dp,
        faceStyle = if (m.label == HudDockLabel.Full) type.header else type.label,
        contentDescription = action.contentDescription ?: action.label,
        press = rememberHudPress(),
        onClick = action.onClick,
        padding = pad.dp,
        centered = true,
    )
}

/**
 * Back with confirmation. [request] is what the Back button and the system back gesture call: it
 * leaves at once when nothing was edited, and otherwise sets [confirming] so the dialog shows.
 * [confirm] (Discard) leaves; [dismiss] (Keep editing) stays. Create one with [rememberHudBackGuard].
 */
@Stable
class HudBackGuard(private val isDirty: () -> Boolean, private val leave: () -> Unit) {
    var confirming by mutableStateOf(false)
        private set

    fun request() {
        if (isDirty()) confirming = true else leave()
    }

    fun confirm() {
        if (!confirming) return
        confirming = false
        leave()
    }

    fun dismiss() {
        confirming = false
    }
}

/**
 * A [HudBackGuard] for a page. [dirty] is true once the user changed something that is not saved;
 * [onBack] leaves the page. With [systemBack] (default) the system back gesture goes through the
 * guard too, so there is one rule.
 */
@Composable
fun rememberHudBackGuard(dirty: Boolean, onBack: () -> Unit, systemBack: Boolean = true): HudBackGuard {
    val currentDirty by rememberUpdatedState(dirty)
    val currentBack by rememberUpdatedState(onBack)
    val guard = remember { HudBackGuard({ currentDirty }, { currentBack() }) }
    if (systemBack) BackHandler(enabled = !guard.confirming) { guard.request() }
    return guard
}

/** Confirmation text of [HudBackConfirmDialog]. */
const val HUD_BACK_CONFIRM_TITLE = "Discard changes?"
const val HUD_BACK_CONFIRM_BODY = "Your edits will be lost."

/**
 * The window shown while [HudBackGuard.confirming]: [HUD_BACK_CONFIRM_TITLE], one line, and two
 * in-window buttons (Keep editing, Discard). [HudDock] shows it for its `back` guard.
 */
@Composable
fun HudBackConfirmDialog(guard: HudBackGuard) {
    if (!guard.confirming) return
    Dialog(onDismissRequest = guard::dismiss) {
        HudBackConfirmPanel(onKeepEditing = guard::dismiss, onDiscard = guard::confirm)
    }
}

/** The panel inside [HudBackConfirmDialog]: title, one line, and the two in-window buttons. */
@Composable
fun HudBackConfirmPanel(onKeepEditing: () -> Unit, onDiscard: () -> Unit, modifier: Modifier = Modifier) {
    val t = CybrTheme.tokens
    Column(
        modifier.fillMaxWidth().hudPanel().padding(Tokens.Space.S16.dp),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space.S12.dp),
    ) {
        Text(HUD_BACK_CONFIRM_TITLE.uppercase(), style = t.type.header, color = t.colors.red)
        Text(HUD_BACK_CONFIRM_BODY, style = t.type.body, color = t.colors.text)
        HudWindowButtonRow(
            listOf(
                HudRowButton("Keep editing", onClick = onKeepEditing),
                HudRowButton("Discard", onClick = onDiscard),
            ),
        )
    }
}
