package com.oni3xe.chromekit.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.oni3xe.chromekit.PressPhase
import com.oni3xe.chromekit.HudSeparator
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudRule
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.hudPanel
import com.oni3xe.chromekit.hudPress
import com.oni3xe.chromekit.rememberHudPress

/**
 * The shared Customization screen: header, the THEME section (launcher sync row + picker), then the
 * app's own sections in [appOptions] (the extension point; use [ChromekitSection] for each). In the
 * launcher it also shows the "Apply this theme to all cybr apps" checkbox.
 */
@Deprecated(
    "Layout standard v2: theme lives in the Settings page. Use ChromekitSettingsContent behind the Settings tab; Back is the dock's.",
    level = DeprecationLevel.WARNING,
)
@Composable
fun ChromekitCustomizationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    state: ChromekitThemeState = rememberChromekitThemeState(),
    appOptions: @Composable ColumnScope.() -> Unit = {},
) {
    val t = CybrTheme.tokens
    Column(modifier.fillMaxSize().background(t.colors.bg)) {
        HudHeader(
            title = { Text("// CUSTOMIZATION", style = t.type.header, color = t.colors.red) },
            status = { HudButton("Back", onClick = onBack) },
        )
        ChromekitSettingsContent(state, appOptions)
    }
}

/**
 * The body of the Settings page (layout standard v2): the THEME section (launcher sync row, picker,
 * glass, shadow) first, then the app's own sections in [appOptions]. It scrolls and carries no
 * header and no Back button: the Settings tab (or the dock's Settings button) opens the page and
 * the dock's Back leaves it. Theme always lives here.
 */
@Composable
fun ChromekitSettingsContent(
    state: ChromekitThemeState = rememberChromekitThemeState(),
    appOptions: @Composable ColumnScope.() -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val t = CybrTheme.tokens
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(t.spacing.gutter),
        verticalArrangement = Arrangement.spacedBy(t.spacing.xl),
    ) {
        ChromekitSection("Theme") {
            ThemeSyncControls(state)
            ChromekitThemePicker(state, bleed = t.spacing.gutter)
            ChromekitToggleRow("Glass panels (blurred background on Android 12+)", state.glass) { state.useGlass(it) }
            ChromekitToggleRow("Shadow (neon glow around panels)", state.shadow) { state.useShadow(it) }
        }
        appOptions()
    }
}

/** A titled Customization section: caps section label over a red.deep rule, then [content]. */
@Composable
fun ChromekitSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val t = CybrTheme.tokens
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(t.spacing.m)) {
        Text(title.uppercase(), style = t.type.section, color = t.colors.textMuted)
        HudRule()
        content()
    }
}

/** `[x] label` / `[ ] label` toggle row (no Material checkbox), 48dp touch height. */
@Composable
fun ChromekitToggleRow(label: String, checked: Boolean, modifier: Modifier = Modifier, onToggle: (Boolean) -> Unit) {
    val t = CybrTheme.tokens
    val press = rememberHudPress()
    Row(
        modifier.fillMaxWidth().heightIn(min = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp)
            .hudPress(press, role = Role.Checkbox) { onToggle(!checked) }
            .semantics { stateDescription = if (checked) "On" else "Off" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(t.spacing.m),
    ) {
        Text(if (checked) "[x]" else "[ ]", style = t.type.data, color = if (checked) t.colors.cyan else t.colors.red)
        Text(label, style = t.type.body, color = t.colors.text)
    }
}

@Composable
private fun ThemeSyncControls(state: ChromekitThemeState) {
    val t = CybrTheme.tokens
    when {
        state.isLauncher -> ChromekitToggleRow("Apply this theme to all cybr apps (theme, glass, shadow, wallpaper, buttons)", state.shareToAllApps) {
            state.shareWithAllApps(it)
        }
        state.followingLauncher -> Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(t.spacing.l),
        ) {
            Text("Following launcher: ${state.active.displayName}".uppercase(), style = t.type.label, color = t.colors.cyan, modifier = Modifier.weight(1f))
            HudButton("Use local", onClick = { state.useLauncherTheme(false) })
        }
        else -> ChromekitToggleRow("Follow the launcher's theme when it shares one", state.followLauncher) {
            state.useLauncherTheme(it)
        }
    }
}

/**
 * The theme picker: a separator list with one row per theme and its accent swatches, no cards. The
 * active theme's row is selected (cyan fill, cyan bar on the start edge). Picking a theme while
 * following the launcher breaks away to that local theme. Rows pad themselves by the page gutter and
 * every row has a full-width thin separator under it; [bleed] is the horizontal padding of the parent,
 * which the rows and separators extend over so the lines run edge to edge (the Settings page passes
 * its gutter). With no padding around the picker leave it 0.
 */
@Composable
fun ChromekitThemePicker(
    state: ChromekitThemeState = rememberChromekitThemeState(),
    modifier: Modifier = Modifier,
    bleed: Dp = 0.dp,
) {
    val t = CybrTheme.tokens
    Column(modifier.fillMaxWidth().fullBleed(bleed)) {
        ChromekitThemes.all.forEach { theme ->
            val selected = theme.id == state.active.id
            val press = rememberHudPress()
            val c = theme.tokens.colors
            val fill = when {
                press.phase == PressPhase.Pressed -> t.colors.redDeep
                selected -> t.colors.cyanDeep
                else -> Color.Transparent
            }
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP.dp)
                    .hudPress(press, role = Role.RadioButton) { state.selectTheme(theme.id) }
                    .background(fill)
                    .semantics { this.selected = selected; contentDescription = "${theme.displayName} theme" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) Box(Modifier.width(Tokens.Space.S4.dp).fillMaxHeight().background(t.colors.cyan))
                Row(
                    Modifier.weight(1f).padding(horizontal = Tokens.Space.GUTTER.dp, vertical = Tokens.Space.S8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(t.spacing.l),
                ) {
                    Row(Modifier.hudPanel(), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        listOf(c.surface2, c.red, c.redDim, c.cyan).forEach { Box(Modifier.size(16.dp).background(it)) }
                    }
                    Text(
                        theme.displayName.uppercase() + if (theme.lowContrast) " · LOW CONTRAST" else "",
                        style = t.type.label, color = if (selected) t.colors.cyan else t.colors.red, modifier = Modifier.weight(1f),
                    )
                    if (selected) Text("ACTIVE", style = t.type.data, color = t.colors.cyan)
                }
            }
            HudSeparator()
        }
    }
}

/** Lets a child run [extra] past both sides of its parent's width (to cancel the parent's horizontal padding). */
private fun Modifier.fullBleed(extra: Dp): Modifier = if (extra.value <= 0f) this else layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth) {
        val p = measurable.measure(constraints)
        return@layout layout(p.width, p.height) { p.place(0, 0) }
    }
    val e = extra.roundToPx()
    val w = constraints.maxWidth + 2 * e
    val p = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(constraints.maxWidth, p.height) { p.place(-e, 0) }
}
