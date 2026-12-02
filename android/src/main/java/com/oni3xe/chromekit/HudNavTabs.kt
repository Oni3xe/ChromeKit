package com.oni3xe.chromekit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Layout standard v2, tabs (top). Tabs are one of the three button kinds and have one fixed look:
 * the Classic chamfered tab at Regular size. The launcher's button style (LocalButtonStyle /
 * LocalButtonSize) is for in-window buttons only and never reaches these tabs.
 * The leftmost tab is always Settings. When space is short the Settings tab shrinks to a 3-bar
 * (hamburger) icon. Theme lives inside the Settings page, see ChromekitSettingsContent.
 */

/** How [HudNavTabs] lays the row out, widest to narrowest. */
enum class HudNavTabMode {
    /** Every tab at least [Tokens.Layout.TAB_WIDTH_DP], label padding 20, gap 8. */
    Full,

    /** Every tab at least [HUD_NAV_TAB_COMPACT_MIN_DP], label padding 8, gap 4. */
    Compact,

    /** Settings is a 48dp 3-bar icon tab; the page tabs are at least [HUD_NAV_TAB_HAMBURGER_MIN_DP] (the touch target). */
    Hamburger,
}

/** Narrowest page tab in [HudNavTabMode.Compact]. */
const val HUD_NAV_TAB_COMPACT_MIN_DP = 56

/** Gap between tabs in [HudNavTabMode.Compact] and [HudNavTabMode.Hamburger] (and after the hamburger icon). */
const val HUD_NAV_TAB_COMPACT_GAP_DP = 4

/** Label padding of a tab in [HudNavTabMode.Compact]. */
const val HUD_NAV_TAB_COMPACT_PAD_DP = 8

/** Narrowest page tab in [HudNavTabMode.Hamburger]: the 48dp touch target. Label padding there is 4. */
const val HUD_NAV_TAB_HAMBURGER_MIN_DP = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP

/** Label padding of a tab in [HudNavTabMode.Hamburger]. */
const val HUD_NAV_TAB_HAMBURGER_PAD_DP = Tokens.Space.S4

/** The Settings tab in [HudNavTabMode.Hamburger]: a square touch target. */
const val HUD_NAV_HAMBURGER_DP = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP

/** Result of [hudNavTabLayout]. [widthDp] is the width every page tab gets when the row is evenly divided. */
data class HudNavTabLayout(
    val mode: HudNavTabMode,
    val gapDp: Int,
    val padDp: Int,
    /** Minimum width of a page tab (and of the Settings tab unless hamburger). */
    val minTabDp: Int,
    /** Width of the Settings tab, or null when it shares the row evenly with the others. */
    val settingsDp: Int?,
)

private fun fullNeeds(n: Int) = n * Tokens.Layout.TAB_WIDTH_DP + (n - 1) * Tokens.Layout.TAB_GAP_DP
private fun compactNeeds(n: Int) = n * HUD_NAV_TAB_COMPACT_MIN_DP + (n - 1) * HUD_NAV_TAB_COMPACT_GAP_DP

/** Hamburger: the Settings icon, a gap, then [n] page tabs at the touch-target minimum. */
private fun hamburgerNeeds(n: Int) =
    HUD_NAV_HAMBURGER_DP + HUD_NAV_TAB_COMPACT_GAP_DP + n * HUD_NAV_TAB_HAMBURGER_MIN_DP + (n - 1) * HUD_NAV_TAB_COMPACT_GAP_DP

/**
 * Picks the tab-row mode for [pageTabs] page tabs plus the Settings tab in [availableDp] (the
 * header width minus both gutters). Full if everything fits at 80dp, else Compact at 56dp, else
 * Hamburger (Settings 48dp). Throws [IllegalArgumentException] if even Hamburger does not fit
 * ([hudNavTabMax] is the largest page-tab count that does).
 */
fun hudNavTabLayout(pageTabs: Int, availableDp: Float): HudNavTabLayout {
    require(pageTabs >= 1) { "A screen with tabs has at least one page tab; got $pageTabs." }
    val n = pageTabs + 1
    return when {
        fullNeeds(n) <= availableDp -> HudNavTabLayout(
            HudNavTabMode.Full, Tokens.Layout.TAB_GAP_DP, Tokens.Layout.TAB_PADDING_H_MIN_DP, Tokens.Layout.TAB_WIDTH_DP, null,
        )
        compactNeeds(n) <= availableDp -> HudNavTabLayout(
            HudNavTabMode.Compact, HUD_NAV_TAB_COMPACT_GAP_DP, HUD_NAV_TAB_COMPACT_PAD_DP, HUD_NAV_TAB_COMPACT_MIN_DP, null,
        )
        hamburgerNeeds(pageTabs) <= availableDp -> HudNavTabLayout(
            HudNavTabMode.Hamburger, HUD_NAV_TAB_COMPACT_GAP_DP, HUD_NAV_TAB_HAMBURGER_PAD_DP, HUD_NAV_TAB_HAMBURGER_MIN_DP, HUD_NAV_HAMBURGER_DP,
        )
        else -> throw IllegalArgumentException(
            "$pageTabs page tabs do not fit in ${availableDp}dp even with the hamburger Settings tab; at most ${hudNavTabMax(availableDp)}.",
        )
    }
}

/** The most page tabs [hudNavTabLayout] accepts in [availableDp]. */
fun hudNavTabMax(availableDp: Float): Int {
    var n = 0
    while (hamburgerNeeds(n + 1) <= availableDp) n++
    return n
}

/** Label of the Settings tab and its accessibility name. */
const val HUD_SETTINGS_TAB_LABEL = "Set"
const val HUD_SETTINGS_TAB_NAME = "Settings"

/**
 * The tab bar of the layout standard: a Settings tab on the left, then [tabs]. Put it in the
 * header slot where `HudTabRow` used to go. Settings is selected when [settingsSelected] is true
 * (then no page tab should be). Tabs share the width evenly and never scroll or wrap; see
 * [hudNavTabLayout] for the three modes. The look is fixed and ignores `LocalButtonStyle`.
 */
@Composable
fun HudNavTabs(
    tabs: List<HudRowTab>,
    settingsSelected: Boolean,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val layout = hudNavTabLayout(tabs.size, maxWidth.value)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(layout.gapDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (layout.settingsDp != null) {
                HudNavTab(
                    HUD_SETTINGS_TAB_NAME, settingsSelected, Modifier.width(layout.settingsDp.dp), layout.settingsDp.dp, 0.dp, onSettings,
                ) { color -> HamburgerIcon(color) }
            } else {
                HudNavTab(
                    HUD_SETTINGS_TAB_NAME, settingsSelected, Modifier.weight(1f), layout.minTabDp.dp, layout.padDp.dp, onSettings,
                ) { color -> TabLabel(HUD_SETTINGS_TAB_LABEL, color) }
            }
            tabs.forEach { tab ->
                HudNavTab(
                    tab.fullName, tab.selected, Modifier.weight(1f), layout.minTabDp.dp, layout.padDp.dp, tab.onClick,
                ) { color -> TabLabel(tab.label, color) }
            }
        }
    }
}

@Composable
private fun TabLabel(label: String, color: Color) {
    Text(label.uppercase(), style = CybrTheme.tokens.type.label, color = color, maxLines = 1, softWrap = false)
}

/** Three 2dp bars, [color], in a 20 x 14dp box. */
@Composable
private fun HamburgerIcon(color: Color) {
    Canvas(Modifier.size(20.dp, 14.dp)) {
        val bar = 2.dp.toPx()
        listOf(0f, (size.height - bar) / 2f, size.height - bar).forEach { y ->
            drawRect(color, Offset(0f, y), Size(size.width, bar))
        }
    }
}

/**
 * One tab with the fixed chrome: Classic + Regular (36dp visual in a 48dp touch target, 6dp
 * chamfer top-start / bottom-end, selected = cyan on cyan.deep). [content] gets the label colour.
 */
@Composable
internal fun HudNavTab(
    fullName: String,
    selected: Boolean,
    modifier: Modifier,
    minWidth: Dp,
    padding: Dp,
    onClick: () -> Unit,
    press: HudPress = rememberHudPress(),
    content: @Composable (Color) -> Unit,
) {
    val t = CybrTheme.tokens
    val l = look(press, true, selected, Color.Transparent)
    val shape = t.shapes.chamfer
    Box(
        modifier.heightIn(min = Tokens.Layout.TAB_TOUCH_HEIGHT_DP.dp).widthIn(min = minWidth)
            .hudPress(press, role = Role.Tab, pulseGlitch = true, onClick = onClick)
            .semantics { contentDescription = fullName },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxWidth().height(Tokens.Layout.TAB_VISUAL_HEIGHT_DP.dp)
                .clip(shape).background(l.fill).border(Tokens.Shape.BORDER_DP.dp, l.frame, shape)
                .padding(horizontal = padding),
            contentAlignment = Alignment.Center,
        ) { content(l.label) }
    }
}
