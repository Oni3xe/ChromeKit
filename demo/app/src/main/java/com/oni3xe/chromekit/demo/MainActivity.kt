package com.oni3xe.chromekit.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.oni3xe.chromekit.HudButtonSize
import com.oni3xe.chromekit.HudButtonStyle
import com.oni3xe.chromekit.HudVariantButton
import com.oni3xe.chromekit.HudWindow
import com.oni3xe.chromekit.theme.ChromekitThemes
import com.oni3xe.chromekit.theme.CybrTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            var themeIx by remember { mutableIntStateOf(ChromekitThemes.all.indexOf(ChromekitThemes.default)) }
            var glass by remember { mutableStateOf(false) }
            val theme = ChromekitThemes.all[themeIx]
            CybrTheme(if (glass) theme.glassTokens else theme.tokens) {
                val t = CybrTheme.tokens
                HudWindow(backdrop = { GalleryBackdrop() }) {
                    Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState())) {
                        ButtonGallery(header = {
                            Text("// CHROMEKIT BUTTONS", style = t.type.title, color = t.colors.red)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
                                HudVariantButton("Theme", HudButtonStyle.Chamfer, size = HudButtonSize.Compact) { themeIx = (themeIx + 1) % ChromekitThemes.all.size }
                                HudVariantButton("Glass", HudButtonStyle.Bracket, size = HudButtonSize.Compact, selected = glass) { glass = !glass }
                                Text(theme.displayName.uppercase(), style = t.type.caption, color = t.colors.cyan)
                            }
                        })
                    }
                }
            }
        }
    }
}
