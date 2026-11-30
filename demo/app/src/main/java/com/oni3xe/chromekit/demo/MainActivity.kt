package com.oni3xe.chromekit.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import com.oni3xe.chromekit.HudGlitchHeader
import com.oni3xe.chromekit.theme.CybrTheme

/** Scrolls the three styles. Not part of the kit. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CybrTheme {
                HudGlitchHeader("// SETTINGS", "READY", Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Gallery()
                }
            }
        }
    }
}
