package com.oni3xe.chromekit.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.oni3xe.chromekit.HudDock
import com.oni3xe.chromekit.HudDockAction
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudList
import com.oni3xe.chromekit.HudListRow
import com.oni3xe.chromekit.HudNavTabs
import com.oni3xe.chromekit.HudRowTab
import com.oni3xe.chromekit.rememberHudBackGuard
import com.oni3xe.chromekit.theme.ChromekitSettingsContent
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.CybrTheme

/** The "Layout standard v2" example from the README, compiled so it stays in sync with the API. */
@Composable
fun LayoutV2Screen(events: List<String>, onCreate: () -> Unit, onLeave: () -> Unit) {
    ChromekitTheme {
        val t = CybrTheme.tokens
        var tab by remember { mutableStateOf("Today") }
        var settings by remember { mutableStateOf(false) }
        val back = rememberHudBackGuard(dirty = false, onBack = onLeave)
        Column(Modifier.fillMaxSize()) {
            HudHeader(title = { androidx.compose.material3.Text("// ONITIME", style = t.type.header, color = t.colors.red) }, status = {})
            HudNavTabs(
                tabs = listOf("Today", "Week").map { name -> HudRowTab(name, name, selected = !settings && tab == name) { tab = name; settings = false } },
                settingsSelected = settings,
                onSettings = { settings = true },
                modifier = Modifier.padding(horizontal = t.spacing.gutter),
            )
            if (settings) {
                ChromekitSettingsContent(modifier = Modifier.weight(1f))
            } else {
                HudList(events, Modifier.weight(1f)) { HudListRow(it, subtitle = "09:00") }
            }
            HudDock(listOf(HudDockAction("Create", t.colors.green, onCreate)), back = back)
        }
    }
}
