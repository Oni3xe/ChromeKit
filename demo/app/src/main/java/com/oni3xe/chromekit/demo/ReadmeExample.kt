package com.oni3xe.chromekit.demo

import androidx.compose.runtime.Composable
import com.oni3xe.chromekit.HudButton
import com.oni3xe.chromekit.HudGlitchHeader
import com.oni3xe.chromekit.theme.ChromekitTheme

/** The "A first screen" example from the README, compiled so it stays in sync with the API. */
@Composable
fun NotesScreen(onSave: () -> Unit) {
    ChromekitTheme {                               // theme the user picked (or the launcher's)
        HudGlitchHeader(title = "// NOTES", status = "READY") {
            HudButton("Save", onClick = onSave)    // pressing it fires the header glitch
        }
    }
}
