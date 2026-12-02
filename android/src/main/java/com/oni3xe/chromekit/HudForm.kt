package com.oni3xe.chromekit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme

/*
 * Form standard (v1.4.0), rule 3: every input starts at the same x. Labels sit in a fixed-width
 * column, so TITLE and LOCATION no longer push their fields apart. A second label and field on
 * the same row (START date, TIME) use a second fixed column, so that pair lines up on every row.
 * Widths default to tokens and a [HudForm] can override them for the rows inside it.
 */

/**
 * The form grid. [labelWidth] is the first column (default the 104dp action slot, wide enough for
 * LOCATION). [pairLabelWidth] is the second column on a paired row (default the 72dp menu slot,
 * wide enough for TIME). [columnGap] sits between a label and its field. [rowGap] sits between rows.
 */
object HudFormDefaults {
    val labelWidth: Dp = Tokens.Layout.ACTION_SLOT_DP.dp
    val pairLabelWidth: Dp = Tokens.Layout.MENU_SLOT_DP.dp
    val columnGap: Dp = Tokens.Layout.ACTION_GAP_DP.dp
    val rowGap: Dp = Tokens.Space.S8.dp
}

/** The label widths [HudFormRow] reads. [HudForm] publishes a value for its rows. */
@Immutable
data class HudFormMetrics(
    val labelWidth: Dp = HudFormDefaults.labelWidth,
    val pairLabelWidth: Dp = HudFormDefaults.pairLabelWidth,
)

/**
 * Shared label widths. The default is [HudFormDefaults], so [HudFormRow]s line up even outside a
 * [HudForm]. [HudForm] replaces it for the rows it holds.
 */
val LocalHudFormMetrics = staticCompositionLocalOf { HudFormMetrics() }

/**
 * A form column. Rows inside share [labelWidth] and [pairLabelWidth] (null keeps the width already
 * in [LocalHudFormMetrics], which starts at [HudFormDefaults]). Every first field starts at the
 * same x; every second field on a paired row starts at the same x.
 */
@Composable
fun HudForm(
    modifier: Modifier = Modifier,
    labelWidth: Dp? = null,
    pairLabelWidth: Dp? = null,
    content: @Composable () -> Unit,
) {
    val inherited = LocalHudFormMetrics.current
    val metrics = HudFormMetrics(
        labelWidth = labelWidth ?: inherited.labelWidth,
        pairLabelWidth = pairLabelWidth ?: inherited.pairLabelWidth,
    )
    CompositionLocalProvider(LocalHudFormMetrics provides metrics) {
        Column(
            modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(HudFormDefaults.rowGap),
            content = { content() },
        )
    }
}

/**
 * The fixed-width label of a [HudFormRow], caps in label type. [width] null uses the form's first
 * column. The text is clipped to the column so a long label cannot push the field.
 */
@Composable
fun HudFormLabelColumn(
    text: String,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    color: Color = CybrTheme.tokens.colors.textMuted,
) {
    val w = width ?: LocalHudFormMetrics.current.labelWidth
    Box(modifier.width(w).clipToBounds(), contentAlignment = Alignment.CenterStart) {
        Text(
            text.uppercase(),
            style = CybrTheme.tokens.type.label,
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * One form row. [field] starts after the shared label column, so it lines up with every other row
 * whatever [label] says. Pass [label2] and [field2] together for a second pair on the same row
 * (START date beside TIME); that second field lines up with the second field of every other paired
 * row. Put a [HudTextField] in the slot with no label of its own. [labelTop] (default false) top-aligns
 * the label with a multiline field; the default keeps the label vertically centred. [field] stays the
 * last parameter so a trailing lambda still binds to it.
 */
@Composable
fun HudFormRow(
    label: String,
    modifier: Modifier = Modifier,
    label2: String? = null,
    field2: (@Composable () -> Unit)? = null,
    labelTop: Boolean = false,
    field: @Composable () -> Unit,
) {
    val metrics = LocalHudFormMetrics.current
    Row(
        modifier.fillMaxWidth().heightIn(min = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp),
        verticalAlignment = if (labelTop) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HudFormDefaults.columnGap),
    ) {
        HudFormLabelColumn(label, width = metrics.labelWidth)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { field() }
        if (label2 != null && field2 != null) {
            HudFormLabelColumn(label2, width = metrics.pairLabelWidth)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { field2() }
        }
    }
}
