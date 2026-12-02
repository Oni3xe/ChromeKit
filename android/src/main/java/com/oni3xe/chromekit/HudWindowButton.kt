package com.oni3xe.chromekit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Layout standard v2, in-window buttons: the third of the three button kinds. They live inside a
 * window (dialogs, editing menus, form bodies, the SMS message bar, calculator keys, special
 * exceptions) and draw in the style the launcher chose (Classic, Terminal or Segmented) at the
 * launcher's size. When no launcher style applies they are Segmented
 * ([com.oni3xe.chromekit.theme.ButtonStyle.WINDOW_FALLBACK]). Tabs and the bottom dock never
 * follow this style.
 */

/** An in-window button. Same chrome and behaviour as [HudButton]; the name is the kind. */
@Composable
fun HudWindowButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    minWidth: Dp = 0.dp,
    fill: Color = Color.Transparent,
    contentDescription: String? = null,
    press: HudPress = rememberHudPress(),
    onClick: () -> Unit,
) {
    HudButton(label, modifier, enabled, selected, minWidth, fill, contentDescription, press, onClick)
}

/** A row of in-window buttons. Same chrome and behaviour as [HudButtonRow]. */
@Composable
fun HudWindowButtonRow(
    buttons: List<HudRowButton>,
    modifier: Modifier = Modifier,
    presses: List<HudPress>? = null,
) {
    HudButtonRow(buttons, modifier, presses)
}
