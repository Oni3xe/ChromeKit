package com.oni3xe.chromekit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Navigation standard (v1.4.0). Every Oni app:
 * 1. Navigation buttons sit at the bottom. Only tabs sit at the top. A button that belongs to the
 *    page content stays a [HudButton] wherever that content puts it.
 * 2. The bottom bar is two commands, three at most. Each command is the OniFit card: a chamfered
 *    panel, a colour bar on the start edge, [ LABEL ] in header type, and a smaller subtitle.
 * 3. Forms align every field to one x. That grid is [HudForm] / [HudFormRow], not this file.
 * Every colour and dp comes from the tokens. The card reuses [hudPress] (latch, haptic, glow) with
 * pulseGlitch, so a press fires the header glitch the same way [HudButton] does.
 */

/** Navigation standard: a bottom bar holds two commands. */
const val HUD_BOTTOM_COMMAND_MIN = 2

/** Navigation standard: a bottom bar holds three commands at most. */
const val HUD_BOTTOM_COMMAND_MAX = 3

/**
 * Throws [IllegalArgumentException] unless [count] is [HUD_BOTTOM_COMMAND_MIN]..[HUD_BOTTOM_COMMAND_MAX].
 * A single command is [HudBottomCommand] on its own; the bar is the row of two or three.
 */
fun requireHudBottomCount(count: Int) {
    require(count in HUD_BOTTOM_COMMAND_MIN..HUD_BOTTOM_COMMAND_MAX) {
        "Bottom navigation holds $HUD_BOTTOM_COMMAND_MIN commands, $HUD_BOTTOM_COMMAND_MAX at most; got $count."
    }
}

/**
 * Height of a [HudBottomCommand]. The full card is the list-row height plus 12dp (76). Compact,
 * the SAVE / CANCEL row, is the button touch height plus 4dp (52). Both are token sums.
 */
fun hudBottomCommandHeight(compact: Boolean): Dp = if (compact) {
    (Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP + Tokens.Space.S4).dp
} else {
    (Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP + Tokens.Space.S12).dp
}

/**
 * One bottom command: chamfered panel ([hudPanel]), a [accent] bar on the start edge
 * ([Tokens.Space.S4]), `[ LABEL ]` in header type, and an optional smaller subtitle in data type.
 * [accent] is a theme colour (`CybrTheme.tokens.colors.green`, and so on). [compact] is the short
 * card for a form's SAVE / CANCEL row. Disabled draws the label, subtitle and accent in the
 * disabled token. Pressed fills the panel, latches, ticks the keyboard haptic and pulses
 * [LocalHudGlitch]. [press] defaults to a live latch; pass [hudPressPreview] to pin a state.
 */
@Composable
fun HudBottomCommand(
    label: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: Color = CybrTheme.tokens.colors.red,
    enabled: Boolean = true,
    compact: Boolean = false,
    contentDescription: String? = null,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
) {
    HudCommandCard(
        face = buttonLabel(label),
        modifier = modifier,
        subtitle = subtitle,
        accent = accent,
        enabled = enabled,
        visualHeight = hudBottomCommandHeight(compact),
        faceStyle = CybrTheme.tokens.type.header,
        contentDescription = contentDescription,
        press = press,
        onClick = onClick,
    )
}

/**
 * The one card behind every bottom command ([HudBottomCommand], [HudDock]): chamfered panel
 * ([hudPanel]), an accent bar on the start edge, [face] in [faceStyle], an optional subtitle.
 * [centered] centres the face (the dock does). The card is [visualHeight] tall inside a slot of at least the 48dp touch target, and the press
 * (latch, haptic, glow, header glitch via `pulseGlitch = true`) is on the slot.
 */
@Composable
internal fun HudCommandCard(
    face: String,
    modifier: Modifier,
    subtitle: String?,
    accent: Color,
    enabled: Boolean,
    visualHeight: Dp,
    faceStyle: TextStyle,
    contentDescription: String?,
    press: HudPress,
    onClick: () -> Unit,
    padding: Dp = Tokens.Space.S12.dp,
    centered: Boolean = false,
) {
    val t = CybrTheme.tokens
    val l = look(press, enabled, selected = false, normalFill = Color.Transparent)
    val cut = t.shapes.panelCut
    val titleColor = l.label
    val subtitleColor = if (!enabled || press.phase == PressPhase.Pressed) l.label else t.colors.textMuted
    val accentColor = if (enabled) accent else t.colors.disabled
    val line = subtitle?.takeIf { it.isNotEmpty() }
    val touch = maxOf(visualHeight, Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp)
    Box(
        modifier.fillMaxWidth().height(touch)
            .hudPress(press, enabled, role = Role.Button, pulseGlitch = true, onClick = onClick)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.fillMaxWidth().height(visualHeight)
                .drawBehind {
                    if (!l.glow) return@drawBehind
                    val b = Tokens.Shape.BORDER_DP.dp.toPx()
                    val cutPx = cut.toPx()
                    val ltr = layoutDirection == LayoutDirection.Ltr
                    Tokens.Glow.STROKES_DP.forEachIndexed { i, o ->
                        drawPath(
                            polygonPath(opposingChamferOutline(size.width, size.height, cutPx, o.dp.toPx(), ltr)),
                            t.colors.red.copy(alpha = Tokens.Glow.ALPHA[i]),
                            style = Stroke(b * 2),
                        )
                    }
                }
                .hudPanel()
                .drawWithContent {
                    if (l.fill.alpha > 0f) drawRect(l.fill)
                    drawContent()
                    if (press.focused) {
                        val r = Tokens.Shape.FOCUS_RING_DP.dp.toPx()
                        val ltr = layoutDirection == LayoutDirection.Ltr
                        drawPath(
                            polygonPath(opposingChamferOutline(size.width, size.height, cut.toPx(), -r / 2f, ltr)),
                            t.colors.cyanBright,
                            style = Stroke(r),
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(Tokens.Space.S4.dp).fillMaxHeight().background(accentColor))
            Column(
                Modifier.weight(1f).padding(horizontal = padding),
                verticalArrangement = Arrangement.spacedBy(Tokens.Space.S4.dp, Alignment.CenterVertically),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                Text(face, style = faceStyle, color = titleColor, maxLines = 1, softWrap = false)
                if (line != null) {
                    Text(line.uppercase(), style = t.type.data, color = subtitleColor, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/**
 * One command of [HudBottomBar]. [accent] is a theme colour. [label] is the bare word (`Create`),
 * drawn as `[ CREATE ]`. [subtitle] is the smaller line (`Workout`), drawn in caps.
 */
data class HudBottomAction(
    val label: String,
    val accent: Color,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val enabled: Boolean = true,
    val contentDescription: String? = null,
)

/**
 * The bottom navigation bar: [HUD_BOTTOM_COMMAND_MIN] or [HUD_BOTTOM_COMMAND_MAX] [HudBottomCommand]s
 * at equal width, the action gap between them, the action gutter on the sides, and 16dp
 * ([Tokens.Space.S16]) above the navigation-bar [windowInsets]. Place it at the bottom of the
 * screen. Tabs stay at the top ([HudTabRow]). Anything else the count rejects: [requireHudBottomCount].
 * [compact] draws the short cards (a form's SAVE / CANCEL row) in the same style.
 */
@Deprecated(
    "Layout standard v2: use HudDock (compact, vertically scaling, Back with confirmation). Behaviour is unchanged.",
    ReplaceWith("HudDock"),
    level = DeprecationLevel.WARNING,
)
@Composable
fun HudBottomBar(
    actions: List<HudBottomAction>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    requireHudBottomCount(actions.size)
    Row(
        modifier.fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .padding(horizontal = Tokens.Layout.ACTION_GUTTER_DP.dp, vertical = Tokens.Space.S16.dp),
        horizontalArrangement = Arrangement.spacedBy(Tokens.Layout.ACTION_GAP_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            HudBottomCommand(
                label = action.label,
                subtitle = action.subtitle,
                accent = action.accent,
                enabled = action.enabled,
                compact = compact,
                contentDescription = action.contentDescription,
                modifier = Modifier.weight(1f),
                onClick = action.onClick,
            )
        }
    }
}

/**
 * [HudBottomBar] under the name of the bottom-command row. Same layout, same count rule, same insets.
 */
@Deprecated(
    "Layout standard v2: use HudDock (compact, vertically scaling, Back with confirmation). Behaviour is unchanged.",
    ReplaceWith("HudDock"),
    level = DeprecationLevel.WARNING,
)
@Composable
fun HudBottomActions(
    actions: List<HudBottomAction>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    @Suppress("DEPRECATION")
    HudBottomBar(actions, modifier, compact, windowInsets)
}
