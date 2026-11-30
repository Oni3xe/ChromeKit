package com.oni3xe.chromekit.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudHeaderDivider
import com.oni3xe.chromekit.theme.CybrTheme

/** Scrolls the three styles. Not part of the kit. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CybrTheme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    val t = CybrTheme.tokens
                    Column(Modifier.fillMaxWidth().background(t.colors.bg)) {
                        HudHeader(
                            title = { Text("// CHROMEKIT", style = t.type.header, color = t.colors.red) },
                            status = { Text("READY", style = t.type.label, color = t.colors.cyan) },
                        )
                        HudHeaderDivider()
                        Text(
                            "WORK",
                            style = t.type.caption,
                            color = t.colors.textMuted,
                            modifier = Modifier.padding(t.spacing.l),
                        )
                    }
                    Gallery()
                }
            }
        }
    }
}
