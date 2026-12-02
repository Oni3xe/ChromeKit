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
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme
import kotlin.math.ceil

/*
 * Layout standard v2, tabs (top). Tabs are one of the three button kinds and have one fixed look:
 * the Classic chamfered tab at Regular size. The launcher's button style (LocalButtonStyle /
 * LocalButtonSize) is for in-window buttons only and never reaches these tabs.
 * The Settings tab is always the last tab, at the far right. With four tabs or fewer (Settings
 * included) it is a full tab labelled SETTINGS; with more than four it is a small square tab with a
 * 3-bar (hamburger) icon. It also becomes the icon when even four labelled tabs do not fit the
 * width. Theme lives inside the Settings page, see ChromekitSettingsContent.
 */

/** How [HudNavTabs] lays the row out. */
enum class HudNavTabMode {
    /** Settings is a full tab labelled SETTINGS; every tab at least [Tokens.Layout.TAB_WIDTH_DP], gap 8, padding 20. */
    Full,

    /** Settings is a full tab labelled SETTINGS; every tab at least 80dp, gap 4, padding 4. */
    Compact,

    /** Settings is a 48dp square tab with a 3-bar icon, at the far right. The page tabs share the rest. */
    Hamburger,
}

/** More tabs than this (Settings included) and Settings is the icon tab. */
const val HUD_NAV_LABELLED_MAX = 4

/** Gap between tabs in [HudNavTabMode.Compact] and [HudNavTabMode.Hamburger]. */
const val HUD_NAV_TAB_COMPACT_GAP_DP = 4

/** The Settings tab in [HudNavTabMode.Hamburger]: a square touch target. */
const val HUD_NAV_HAMBURGER_DP = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP

/** Narrowest page tab anywhere: the 48dp touch target. */
const val HUD_NAV_TAB_HAMBURGER_MIN_DP = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP

/** Label padding of a tab in the tightest [HudNavTabMode.Hamburger] tier. */
const val HUD_NAV_TAB_HAMBURGER_PAD_DP = Tokens.Space.S4

/** Result of [hudNavTabLayout]. */
data class HudNavTabLayout(
    val mode: HudNavTabMode,
    val gapDp: Int,
    val padDp: Int,
    /** Minimum width of a page tab (and of the Settings tab unless [settingsDp] is set). */
    val minTabDp: Int,
    /** Width of the icon Settings tab, or null when it is a labelled tab that shares the row evenly. */
    val settingsDp: Int?,
)

/** [n] tabs each at least [min] wide with [gap] between. */
private fun labelledNeeds(n: Int, min: Int, gap: Int) = n * min + (n - 1) * gap

/** The icon Settings tab, a gap, then [n] page tabs of [min] with [gap] between. */
private fun iconNeeds(n: Int, min: Int, gap: Int) = HUD_NAV_HAMBURGER_DP + gap + n * min + (n - 1) * gap

/** Whole dp a tab needs to show a label [textDp] wide with [pad] on both sides (and never less than [min]). */
private fun tabNeeds(min: Int, textDp: Float, pad: Int): Int = maxOf(min, ceil(textDp + 2 * pad + HUD_NAV_LABEL_SLACK_DP).toInt())

/** Slack added to a measured label so rounding never clips its last pixel. */
const val HUD_NAV_LABEL_SLACK_DP = 1f

/** (min width, gap, padding) tiers tried for the page tabs next to the icon, roomiest first. */
private val iconTiers = listOf(
    Triple(Tokens.Layout.TAB_WIDTH_DP, Tokens.Layout.TAB_GAP_DP, Tokens.Layout.TAB_PADDING_H_MIN_DP),
    Triple(56, HUD_NAV_TAB_COMPACT_GAP_DP, Tokens.Space.S8),
    Triple(HUD_NAV_TAB_HAMBURGER_MIN_DP, HUD_NAV_TAB_COMPACT_GAP_DP, HUD_NAV_TAB_HAMBURGER_PAD_DP),
)

/**
 * Picks the tab-row mode for [pageTabs] page tabs plus the Settings tab in [availableDp] (the
 * header width minus both gutters). Four tabs or fewer in total (Settings included) that fit: Full,
 * then Compact (tighter gap and padding). More than four, or four that do not fit: Hamburger
 * (Settings is the 48dp icon tab), with the page tabs at the roomiest of 80, 56 or 48dp that fits.
 * Throws [IllegalArgumentException] if even that does not fit ([hudNavTabMax] is the largest
 * page-tab count that does).
 *
 * Fit is measured, not just counted: [widestPageLabelDp] and [settingsLabelDp] are the widths of the
 * widest page label and of the SETTINGS label as drawn ([HudNavTabs] measures them). Tabs share the
 * row evenly, so a labelled mode is chosen only when an equal share holds the widest label plus its
 * padding; otherwise Settings becomes the icon tab and a label is never clipped. Pass 0 (the
 * default) to size by the 80dp minimum alone.
 */
@JvmOverloads
fun hudNavTabLayout(
    pageTabs: Int,
    availableDp: Float,
    widestPageLabelDp: Float = 0f,
    settingsLabelDp: Float = 0f,
): HudNavTabLayout {
    require(pageTabs >= 1) { "A screen with tabs has at least one page tab; got $pageTabs." }
    val n = pageTabs + 1
    val widest = maxOf(widestPageLabelDp, settingsLabelDp)
    if (n <= HUD_NAV_LABELLED_MAX) {
        val full = tabNeeds(Tokens.Layout.TAB_WIDTH_DP, widest, Tokens.Layout.TAB_PADDING_H_MIN_DP)
        if (labelledNeeds(n, full, Tokens.Layout.TAB_GAP_DP) <= availableDp) {
            return HudNavTabLayout(
                HudNavTabMode.Full, Tokens.Layout.TAB_GAP_DP, Tokens.Layout.TAB_PADDING_H_MIN_DP, Tokens.Layout.TAB_WIDTH_DP, null,
            )
        }
        val compact = tabNeeds(Tokens.Layout.TAB_WIDTH_DP, widest, HUD_NAV_TAB_HAMBURGER_PAD_DP)
        if (labelledNeeds(n, compact, HUD_NAV_TAB_COMPACT_GAP_DP) <= availableDp) {
            return HudNavTabLayout(
                HudNavTabMode.Compact, HUD_NAV_TAB_COMPACT_GAP_DP, HUD_NAV_TAB_HAMBURGER_PAD_DP, Tokens.Layout.TAB_WIDTH_DP, null,
            )
        }
    }
    fun fits(tier: Triple<Int, Int, Int>, withLabels: Boolean): Boolean {
        val (min, gap, pad) = tier
        val need = if (withLabels) tabNeeds(min, widestPageLabelDp, pad) else min
        return iconNeeds(pageTabs, need, gap) <= availableDp
    }
    val tier = iconTiers.firstOrNull { fits(it, withLabels = true) }
        ?: iconTiers.firstOrNull { fits(it, withLabels = false) }
        ?: throw IllegalArgumentException(
            "$pageTabs page tabs do not fit in ${availableDp}dp even with the icon Settings tab; at most ${hudNavTabMax(availableDp)}.",
        )
    return HudNavTabLayout(HudNavTabMode.Hamburger, tier.second, tier.third, tier.first, HUD_NAV_HAMBURGER_DP)
}

/** The most page tabs [hudNavTabLayout] accepts in [availableDp]. */
fun hudNavTabMax(availableDp: Float): Int {
    var n = 0
    val (min, gap, _) = iconTiers.last()
    while (iconNeeds(n + 1, min, gap) <= availableDp) n++
    return n
}

/** Label of the Settings tab (drawn in caps: SETTINGS) and its accessibility name. */
const val HUD_SETTINGS_TAB_LABEL = "Settings"
const val HUD_SETTINGS_TAB_NAME = "Settings"

/**
 * The tab bar of the layout standard: the page [tabs] in order, then the Settings tab at the far
 * right. Put it in the header slot where `HudTabRow` used to go. Settings is selected when
 * [settingsSelected] is true (then no page tab should be). Tabs share the width evenly and never
 * scroll or wrap; see [hudNavTabLayout] for the modes. The look is fixed and ignores `LocalButtonStyle`.
 */
@Composable
fun HudNavTabs(
    tabs: List<HudRowTab>,
    settingsSelected: Boolean,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = CybrTheme.tokens.type.label
    fun widthDp(label: String): Float =
        measurer.measure(label.uppercase(), style, maxLines = 1, softWrap = false).size.width / density.density
    val widestPage = tabs.maxOfOrNull { widthDp(it.label) } ?: 0f
    val settingsLabel = widthDp(HUD_SETTINGS_TAB_LABEL)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val layout = hudNavTabLayout(tabs.size, maxWidth.value, widestPage, settingsLabel)
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(layout.gapDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                HudNavTab(
                    tab.fullName, tab.selected, Modifier.weight(1f), layout.minTabDp.dp, layout.padDp.dp, tab.onClick,
                ) { color -> TabLabel(tab.label, color) }
            }
            if (layout.settingsDp != null) {
                HudNavTab(
                    HUD_SETTINGS_TAB_NAME, settingsSelected, Modifier.width(layout.settingsDp.dp), layout.settingsDp.dp, 0.dp, onSettings,
                ) { color -> HamburgerIcon(color) }
            } else {
                HudNavTab(
                    HUD_SETTINGS_TAB_NAME, settingsSelected, Modifier.weight(1f), layout.minTabDp.dp, layout.padDp.dp, onSettings,
                ) { color -> TabLabel(HUD_SETTINGS_TAB_LABEL, color) }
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
            .semantics {
                contentDescription = fullName
                this.selected = selected
            },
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
