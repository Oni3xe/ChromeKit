package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.oni3xe.chromekit.HudBottomAction
import com.oni3xe.chromekit.HudBottomBar
import com.oni3xe.chromekit.HudGlitchHeader
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.HudTabRow
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.CybrTheme

/** The "Navigation and forms" example from the README, compiled so it stays in sync with the API. */
@Composable
fun WorkoutScreen(onCreate: () -> Unit, onStart: () -> Unit) {
    ChromekitTheme {
        val colors = CybrTheme.tokens.colors
        Column(Modifier.fillMaxSize()) {
            HudGlitchHeader(title = "// ONIFIT", status = "READY") {
                HudTabRow(listOf(
                    HudRowTab("Train", "Train", selected = true) {},
                    HudRowTab("Log", "Log") {},
                ))
            }
            Spacer(Modifier.weight(1f))                 // page content sits above the bar
            HudBottomBar(listOf(
                HudBottomAction("Create", colors.green, onCreate, subtitle = "Workout"),
                HudBottomAction("Start", colors.cyan, onStart, subtitle = "Workout"),
            ))
        }
    }
}
