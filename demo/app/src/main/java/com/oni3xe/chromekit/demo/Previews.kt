package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.HudButtonSize
import com.oni3xe.chromekit.HudButtonStyle
import com.oni3xe.chromekit.theme.ChromekitThemes
import com.oni3xe.chromekit.theme.CybrTheme

@Composable
private fun PreviewFrame(glass: Boolean = false, content: @Composable () -> Unit) {
    val theme = ChromekitThemes.default
    CybrTheme(if (glass) theme.glassTokens else theme.tokens) {
        Box { GalleryBackdrop(); Column(Modifier.padding(12.dp)) { content() } }
    }
}

@Preview(name = "Chamfer", widthDp = 411) @Composable fun PreviewChamfer() = PreviewFrame { VariantSection(1, HudButtonStyle.Chamfer, VariantNotes[0].second) }
@Preview(name = "Neon", widthDp = 411) @Composable fun PreviewNeon() = PreviewFrame { VariantSection(2, HudButtonStyle.Neon, VariantNotes[1].second) }
@Preview(name = "Bracket", widthDp = 411) @Composable fun PreviewBracket() = PreviewFrame { VariantSection(3, HudButtonStyle.Bracket, VariantNotes[2].second) }
@Preview(name = "Terminal", widthDp = 411) @Composable fun PreviewTerminal() = PreviewFrame { VariantSection(4, HudButtonStyle.Terminal, VariantNotes[3].second) }
@Preview(name = "Glass", widthDp = 411) @Composable fun PreviewGlass() = PreviewFrame(glass = true) { VariantSection(5, HudButtonStyle.Glass, VariantNotes[4].second) }
@Preview(name = "Icon", widthDp = 411) @Composable fun PreviewIcon() = PreviewFrame { IconSection(6) }
@Preview(name = "Segmented", widthDp = 411) @Composable fun PreviewSegmented() = PreviewFrame { SegmentedSection(7) }
@Preview(name = "Compact row", widthDp = 411) @Composable fun PreviewCompact() = PreviewFrame { HudButtonStyle.entries.forEach { VariantRow(it, HudButtonSize.Compact) } }
@Preview(name = "Gallery", widthDp = 411, heightDp = 2000) @Composable fun PreviewGallery() = PreviewFrame { ButtonGallery() }
