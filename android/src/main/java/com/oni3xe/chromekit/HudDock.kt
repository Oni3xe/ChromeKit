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
 * panel, colour bar on the start edge, [ LABEL ]). At most three buttons; only the size changes, and
 * it scales vertically too (height follows width) so a card is a strip, never a box. The slots are
 * fixed: the far right is always Back (edit and detail screens) or More (main screens); with two
 * buttons the primary action is on the left; with three the secondary is left and the primary in
 * the center. Apps cannot reorder them (HudDockEnd, hudDockSlots). Back asks first when the page was
 * edited. The launcher's button style never reaches the dock.
 */

/** A dock holds at least one button. */
const val HUD_DOCK_MIN = 1

/** A dock holds three buttons at most (Settings and Back included). Only their size scales. */
const val HUD_DOCK_MAX = 3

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

/** Cancel is retired: Back (with confirmation when edited) replaces it everywhere. */
const val HUD_DOCK_RETIRED_LABEL = "cancel"

/** Throws [IllegalArgumentException] for a dock action named Cancel; use `back = rememberHudBackGuard(...)`. */
fun requireNoCancel(label: String) {
    require(!label.trim().equals(HUD_DOCK_RETIRED_LABEL, ignoreCase = true)) {
        "Cancel is retired. Use Back: HudDock(back = rememberHudBackGuard(dirty, onBack)) asks first when the page was edited."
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
 * Labels that belong to the far-right slot only. A primary or secondary action named Back or More
 * is rejected, so the far-right button cannot be moved or duplicated.
 */
fun requireNotReserved(label: String) {
    val l = label.trim()
    require(!l.equals("back", ignoreCase = true) && !l.equals("more", ignoreCase = true)) {
        "Back and More are not actions: they are the far-right slot (HudDockEnd.Back / HudDockEnd.More)."
    }
}

/** The slots of a dock, left to right. */
enum class HudDockSlot { Secondary, Primary, End }

/**
 * The slots in use, left to right. The far-right [HudDockSlot.End] is always there. With
 * two buttons the primary action is on the left and the end button on the right; with three the
 * secondary action is on the left, the primary in the center and the end button on the right.
 * [secondary] without [primary] is not a dock ([IllegalArgumentException]). Apps never choose
 * the order: it comes from this function.
 */
fun hudDockSlots(hasPrimary: Boolean, hasSecondary: Boolean): List<HudDockSlot> {
    require(hasPrimary || !hasSecondary) { "A secondary action needs a primary action." }
    return buildList {
        if (hasSecondary) add(HudDockSlot.Secondary)
        if (hasPrimary) add(HudDockSlot.Primary)
        add(HudDockSlot.End)
    }
}

/**
 * What sits in the far-right slot: [Back] on edit and detail screens (red, asks first when the
 * guard says the page was edited) or [More] on main screens (cyan, opens the app's menu).
 */
sealed interface HudDockEnd {
    class Back(val guard: HudBackGuard) : HudDockEnd
    class More(val onClick: () -> Unit) : HudDockEnd
}

/** Label of the far-right button. */
fun HudDockEnd.label(): String = when (this) {
    is HudDockEnd.Back -> "Back"
    is HudDockEnd.More -> "More"
}

/**
 * The Settings action for a tab-less app, for the [secondary] slot (lower left): a cyan `Set` button
 * named Settings. Apps with tabs have the Settings tab and never use it.
 */
@Composable
fun hudSettingsAction(onClick: () -> Unit): HudDockAction =
    HudDockAction("Set", CybrTheme.tokens.colors.cyan, onClick, contentDescription = "Settings")

/**
 * The bottom dock, in fixed slots. Place it at the bottom of the screen, under the page content (the
 * content scrolls above it; it stays above the keyboard and the navigation bar).
 *
 * - [end] is always the far-right button: [HudDockEnd.Back] (edit and detail screens) or [HudDockEnd.More] (main screens).
 * - [primary] is the page's main action. With two buttons it is on the left; with three it is the center.
 * - [secondary] (optional, needs [primary]) is the left button of three: Delete on an edit screen, Search or
 *   Settings (`hudSettingsAction`) on a main screen.
 *
 * Examples: `[ SAVE ] [ BACK ]`, `[ DELETE ] [ SAVE ] [ BACK ]`, `[ CREATE ] [ MORE ]`, `[ SEARCH ] [ CREATE ] [ MORE ]`.
 * At most three buttons; only their size scales ([hudDockMetrics]). The order comes from [hudDockSlots],
 * and Cancel, Back and More cannot be passed as actions ([requireNoCancel], [requireNotReserved]).
 */
@Composable
fun HudDock(
    end: HudDockEnd,
    modifier: Modifier = Modifier,
    primary: HudDockAction? = null,
    secondary: HudDockAction? = null,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    val colors = CybrTheme.tokens.colors
    listOfNotNull(primary, secondary).forEach { requireNoCancel(it.label); requireNotReserved(it.label) }
    val endAction = when (end) {
        is HudDockEnd.Back -> HudDockAction("Back", colors.red, end.guard::request)
        is HudDockEnd.More -> HudDockAction("More", colors.cyan, end.onClick)
    }
    val slots = hudDockSlots(primary != null, secondary != null)
    requireHudDockCount(slots.size)
    val all = slots.map {
        when (it) {
            HudDockSlot.Secondary -> secondary!!
            HudDockSlot.Primary -> primary!!
            HudDockSlot.End -> endAction
        }
    }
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
    if (end is HudDockEnd.Back) HudBackConfirmDialog(end.guard)
}

/**
 * The dock of a main screen, fixed: `[ PRIMARY ] [ MORE ]`, or with [secondary] `[ SECONDARY ] [ PRIMARY ] [ MORE ]`
 * (`[ SEARCH ] [ CREATE ] [ MORE ]`). More is the far-right button and cannot be moved.
 */
@Composable
fun HudMainDock(
    primary: HudDockAction,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    secondary: HudDockAction? = null,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    HudDock(HudDockEnd.More(onMore), modifier, primary, secondary, windowInsets)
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

/** Labels of an edit dock, left to right: Delete (only when [hasDelete]), Save, Back. */
fun hudEditDockLabels(hasDelete: Boolean): List<String> =
    if (hasDelete) listOf("Delete", "Save", "Back") else listOf("Save", "Back")

/**
 * The edit dock of the layout standard, in fixed slots apps cannot change: `[ DELETE ]` left (only
 * when [onDelete] is given), `[ SAVE ]` center, `[ BACK ]` right. Without Delete it is `[ SAVE ]`
 * `[ BACK ]`. Delete is the `error` accent, Save `green`, Back `red` and asks first when [back] says
 * the page was edited. Use this for every create/edit form. See [hudEditDockLabels].
 */
@Composable
fun HudEditDock(
    onSave: () -> Unit,
    back: HudBackGuard,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    saveEnabled: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    val colors = CybrTheme.tokens.colors
    HudDock(
        end = HudDockEnd.Back(back),
        modifier = modifier,
        primary = HudDockAction("Save", colors.green, onSave, enabled = saveEnabled),
        secondary = onDelete?.let { HudDockAction("Delete", colors.error, it) },
        windowInsets = windowInsets,
    )
}
