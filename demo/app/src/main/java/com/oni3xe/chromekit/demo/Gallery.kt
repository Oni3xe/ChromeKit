package com.oni3xe.chromekit.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudButtonSize
import com.oni3xe.chromekit.HudButtonStyle
import com.oni3xe.chromekit.HudIconButton
import com.oni3xe.chromekit.HudPress
import com.oni3xe.chromekit.HudRule
import com.oni3xe.chromekit.HudSegmentedButtons
import com.oni3xe.chromekit.HudVariantButton
import com.oni3xe.chromekit.PressPhase
import com.oni3xe.chromekit.hudPressPreview
import com.oni3xe.chromekit.rememberHudPress
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.chromekitGlassBackground

/** One gallery state column: a pinned press (or null = live), selected, enabled. */
data class GalleryState(val name: String, val phase: PressPhase?, val selected: Boolean, val enabled: Boolean)

val GalleryStates = listOf(
    GalleryState("LIVE", null, selected = false, enabled = true),
    GalleryState("PRESSED", PressPhase.Pressed, selected = false, enabled = true),
    GalleryState("SELECTED", PressPhase.Normal, selected = true, enabled = true),
    GalleryState("DISABLED", PressPhase.Normal, selected = false, enabled = false),
)

/** One line per variant, as shown in the gallery and the PR. */
val VariantNotes = listOf(
    HudButtonStyle.Chamfer to "solid slab, two opposing 45° cuts",
    HudButtonStyle.Neon to "slanted parallelogram, always-on neon edge",
    HudButtonStyle.Bracket to "ghost with corner brackets",
    HudButtonStyle.Terminal to "> MONO text over an underline",
    HudButtonStyle.Glass to "scrim slab with an inner glow",
)

@Composable
private fun pressFor(s: GalleryState): HudPress = if (s.phase == null) rememberHudPress() else remember(s.phase) { hudPressPreview(s.phase) }

/** A wallpaper-like backdrop: tokens only (bg → surface.2 diagonal, a faint grid, two glints). */
@Composable
fun BoxScope.GalleryBackdrop() {
    val t = CybrTheme.tokens
    val c = t.colors
    Box(
        Modifier.matchParentSize().chromekitGlassBackground(t)
            .background(Brush.linearGradient(listOf(c.bg, c.surface2, c.redDeep, c.bg)))
            .drawBehind {
                val step = 24.dp.toPx()
                var x = 0f
                while (x < size.width) { drawLine(c.redDeep, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
                var y = 0f
                while (y < size.height) { drawLine(c.redDeep, Offset(0f, y), Offset(size.width, y), 1f); y += step }
            }
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(c.cyanDeep, c.bg.copy(alpha = 0f)), Offset(size.width * 0.85f, size.height * 0.2f), size.width * 0.6f), size.width * 0.6f, Offset(size.width * 0.85f, size.height * 0.2f))
                drawCircle(Brush.radialGradient(listOf(c.redDeep, c.bg.copy(alpha = 0f)), Offset(size.width * 0.1f, size.height * 0.75f), size.width * 0.7f), size.width * 0.7f, Offset(size.width * 0.1f, size.height * 0.75f))
            },
    )
}

@Composable
fun SectionTitle(index: Int, name: String, note: String) {
    val t = CybrTheme.tokens
    Column(Modifier.fillMaxWidth().padding(top = t.spacing.l)) {
        Text("%02d // %s".format(index, name.uppercase()), style = t.type.section, color = t.colors.cyan)
        Text(note, style = t.type.caption, color = t.colors.textMuted)
        HudRule(Modifier.padding(top = t.spacing.s))
    }
}

@Composable
private fun StateHeader() {
    val t = CybrTheme.tokens
    Row(horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        Text("", Modifier.width(SIZE_COL))
        GalleryStates.forEach { Text(it.name, Modifier.width(CELL), style = t.type.caption, color = t.colors.textMuted) }
    }
}

private val SIZE_COL = 40.dp
private val CELL = 84.dp

@Composable
private fun SizeTag(size: HudButtonSize) {
    val t = CybrTheme.tokens
    Text(if (size == HudButtonSize.Regular) "REG" else "CMP", Modifier.width(SIZE_COL), style = t.type.caption, color = t.colors.textMuted)
}

/** Every state of [style] at [size], one row. */
@Composable
fun VariantRow(style: HudButtonStyle, size: HudButtonSize, label: String = "RUN") {
    val t = CybrTheme.tokens
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        SizeTag(size)
        GalleryStates.forEach { s ->
            Box(Modifier.width(CELL), contentAlignment = Alignment.CenterStart) {
                HudVariantButton(label, style, size = size, enabled = s.enabled, selected = s.selected, press = pressFor(s)) {}
            }
        }
    }
}

@Composable
fun VariantSection(index: Int, style: HudButtonStyle, note: String) {
    SectionTitle(index, style.name, note)
    StateHeader()
    HudButtonSize.entries.forEach { VariantRow(style, it) }
}

private val Glyphs = listOf("+", "▶", "×", "≡", "◆")

@Composable
fun IconSection(index: Int) {
    val t = CybrTheme.tokens
    SectionTitle(index, "Icon", "icon-only squares in every style; 48dp touch at both sizes")
    HudButtonSize.entries.forEach { size ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            SizeTag(size)
            HudButtonStyle.entries.forEachIndexed { i, style ->
                HudIconButton(Glyphs[i], style.name, style = style, size = size) {}
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("STATE", Modifier.width(SIZE_COL), style = t.type.caption, color = t.colors.textMuted)
        GalleryStates.forEach { s ->
            HudIconButton("▶", s.name, style = HudButtonStyle.Chamfer, enabled = s.enabled, selected = s.selected, press = pressFor(s)) {}
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("", Modifier.width(SIZE_COL))
        GalleryStates.forEach { s ->
            HudIconButton("▶", s.name, style = HudButtonStyle.Bracket, size = HudButtonSize.Compact, enabled = s.enabled, selected = s.selected, press = pressFor(s)) {}
        }
    }
}

@Composable
fun SegmentedSection(index: Int) {
    val t = CybrTheme.tokens
    SectionTitle(index, "Segmented", "one chamfered strip; selected segment cyan; pressed / disabled below")
    HudButtonSize.entries.forEach { size ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
            SizeTag(size)
            HudSegmentedButtons(listOf("DAY", "WEEK", "MONTH"), selectedIndex = 1, onSelect = {}, size = size)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        Text("STATE", Modifier.width(SIZE_COL), style = t.type.caption, color = t.colors.textMuted)
        val pressed = remember { listOf(hudPressPreview(PressPhase.Normal), hudPressPreview(PressPhase.Normal), hudPressPreview(PressPhase.Pressed)) }
        HudSegmentedButtons(listOf("A", "B", "C"), 0, {}, size = HudButtonSize.Compact, presses = pressed)
        HudSegmentedButtons(listOf("A", "B", "C"), 0, {}, size = HudButtonSize.Compact, enabled = false)
    }
}

/** The current button, for comparison. */
@Composable
fun CurrentSection() {
    val t = CybrTheme.tokens
    SectionTitle(0, "HudButton (current)", "unchanged; for comparison")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        HudButton("RUN") {}
        HudButton("RUN", selected = true) {}
        HudButton("RUN", enabled = false) {}
    }
}

/** The whole gallery: current button, the five styles, icon and segmented. */
@Composable
fun ButtonGallery(modifier: Modifier = Modifier, header: @Composable () -> Unit = {}) {
    val t = CybrTheme.tokens
    Column(modifier.fillMaxWidth().padding(horizontal = t.spacing.gutter), verticalArrangement = Arrangement.spacedBy(t.spacing.s)) {
        header()
        CurrentSection()
        VariantNotes.forEachIndexed { i, (style, note) -> VariantSection(i + 1, style, note) }
        IconSection(VariantNotes.size + 1)
        SegmentedSection(VariantNotes.size + 2)
    }
}
