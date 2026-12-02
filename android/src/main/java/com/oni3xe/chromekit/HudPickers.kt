package com.oni3xe.chromekit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.theme.CybrTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/*
 * Kit date and time pickers (ChromeKit 1.5.1). Each is a dialog in the kit's look: a panel with
 * theme tokens, the controls inside are in-window buttons (so they follow the launcher's button
 * style, Segmented by default), and the two buttons at the bottom are `Back` (dismiss, replaces
 * Cancel) and `Set` (confirm). HudDatePickerButton / HudTimePickerButton are the in-window
 * buttons that open them. No Material picker is used.
 */

/** Date format of [HudDatePickerButton]: `2026-12-01`. */
val HudDateFormat: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

/** Time format of the 24-hour [HudTimePickerButton]: `09:30`. */
val HudTimeFormat24: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Time format of the 12-hour [HudTimePickerButton]: `09:30 PM`. */
val HudTimeFormat12: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)

/** Height of a calendar day cell (a touch target a little under 48dp wide on a phone, 48dp tall). */
const val HUD_DAY_CELL_DP = 48

/**
 * The cells of [month]'s calendar grid, row by row, seven to a row, starting on [firstDayOfWeek]:
 * null for the blanks before the 1st and after the last day, otherwise the date. The size is a
 * multiple of 7. Pure.
 */
fun hudMonthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY): List<LocalDate?> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val days = List(month.lengthOfMonth()) { month.atDay(it + 1) }
    val cells = List<LocalDate?>(lead) { null } + days
    return cells + List<LocalDate?>((7 - cells.size % 7) % 7) { null }
}

/** The seven weekday columns starting on [firstDayOfWeek], as `DayOfWeek`s. */
fun hudWeekdays(firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY): List<DayOfWeek> =
    List(7) { firstDayOfWeek.plus(it.toLong()) }

/** True when [date] is inside the optional [min]..[max] range (both inclusive). */
fun hudDateAllowed(date: LocalDate, min: LocalDate?, max: LocalDate?): Boolean =
    (min == null || !date.isBefore(min)) && (max == null || !date.isAfter(max))

/**
 * Moves the hour by [hours] and the minute by [minutes], each wrapping on its own (59 + 1 minute is 00
 * of the same hour, 23 + 1 hour is 00), like the stepper buttons. Pure.
 */
fun hudStepTime(time: LocalTime, hours: Int = 0, minutes: Int = 0): LocalTime =
    LocalTime.of(Math.floorMod(time.hour + hours, 24), Math.floorMod(time.minute + minutes, 60))

/** The hour as a 12-hour clock shows it: 0 -> 12, 13 -> 1. */
fun hudHour12(hour: Int): Int = if (hour % 12 == 0) 12 else hour % 12

/** The date picker dialog: [HudDatePickerPanel] in a dialog. [onDismiss] is Back, outside tap and the system back. */
@Composable
fun HudDatePicker(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate? = null,
    max: LocalDate? = null,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
) {
    Dialog(onDismissRequest = onDismiss) {
        HudDatePickerPanel(initial, onPick, onDismiss, modifier, min, max, firstDayOfWeek)
    }
}

/**
 * The panel inside [HudDatePicker]: title, month stepper (`<` `>` in-window buttons), weekday header,
 * the day grid, and `Back` / `Set`. The selected day is cyan on `cyan.deep`, today is cyan, days outside
 * [min]..[max] are disabled. [initial] is clamped into the range when it is outside it.
 */
@Composable
fun HudDatePickerPanel(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate? = null,
    max: LocalDate? = null,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
) {
    require(min == null || max == null || !min.isAfter(max)) { "min $min is after max $max." }
    val t = CybrTheme.tokens
    val locale = LocalConfiguration.current.locales[0]
    val start = initial.let { d -> if (min != null && d.isBefore(min)) min else if (max != null && d.isAfter(max)) max else d }
    var selected by remember { mutableStateOf(start) }
    var shown by remember { mutableStateOf(YearMonth.from(start)) }
    val today = remember { LocalDate.now() }
    Column(
        modifier.fillMaxWidth().hudPanel().padding(Tokens.Space.S16.dp),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space.S12.dp),
    ) {
        Text("// PICK DATE", style = t.type.header, color = t.colors.red)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space.S8.dp)) {
            HudWindowButton(
                "<", enabled = min == null || shown.atDay(1).isAfter(min),
                contentDescription = "Previous month", onClick = { shown = shown.minusMonths(1) },
            )
            Text(
                shown.month.getDisplayName(DateTextStyle.FULL, locale).uppercase() + " " + shown.year,
                style = t.type.label, color = t.colors.cyan, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            HudWindowButton(
                ">", enabled = max == null || !shown.atEndOfMonth().isAfter(max),
                contentDescription = "Next month", onClick = { shown = shown.plusMonths(1) },
            )
        }
        Row(Modifier.fillMaxWidth()) {
            hudWeekdays(firstDayOfWeek).forEach { d ->
                Text(
                    d.getDisplayName(DateTextStyle.NARROW, locale).uppercase(),
                    style = t.type.label, color = t.colors.textMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        hudMonthGrid(shown, firstDayOfWeek).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Box(Modifier.weight(1f).height(HUD_DAY_CELL_DP.dp))
                    } else {
                        DayCell(
                            date, date == selected, date == today, hudDateAllowed(date, min, max),
                            Modifier.weight(1f),
                        ) { selected = date }
                    }
                }
            }
        }
        HudWindowButtonRow(
            listOf(
                HudRowButton("Back", onClick = onDismiss),
                HudRowButton("Set", onClick = { onPick(selected) }),
            ),
        )
    }
}

@Composable
private fun DayCell(date: LocalDate, selected: Boolean, today: Boolean, allowed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = CybrTheme.tokens
    val press = rememberHudPress()
    val fill = when {
        press.phase == PressPhase.Pressed -> t.colors.redDeep
        selected -> t.colors.cyanDeep
        else -> Color.Transparent
    }
    val color = when {
        !allowed -> t.colors.disabled
        selected || today -> t.colors.cyan
        else -> t.colors.text
    }
    Box(
        modifier.height(HUD_DAY_CELL_DP.dp)
            .hudPress(press, allowed, Role.Button, onClick = onClick)
            .background(fill)
            .semantics {
                contentDescription = date.toString()
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(date.dayOfMonth.toString(), style = t.type.data, color = color)
    }
}

/** The time picker dialog: [HudTimePickerPanel] in a dialog. */
@Composable
fun HudTimePicker(
    initial: LocalTime,
    onPick: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
) {
    Dialog(onDismissRequest = onDismiss) {
        HudTimePickerPanel(initial, onPick, onDismiss, modifier, is24Hour)
    }
}

/**
 * The panel inside [HudTimePicker]: the time in cyan, an HOUR row (`-` `+`), a MINUTE row (`-5` `-1` `+1`
 * `+5`), AM / PM when not [is24Hour], and `Back` / `Set`. Hour and minute wrap on their own ([hudStepTime]).
 * Step labels sit above their buttons and the rows fill the width (`fillCell`), so the panel is not cramped
 * at 360dp or 411dp.
 */
@Composable
fun HudTimePickerPanel(
    initial: LocalTime,
    onPick: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
) {
    val t = CybrTheme.tokens
    var time by remember { mutableStateOf(initial.withSecond(0).withNano(0)) }
    Column(
        modifier.fillMaxWidth().hudPanel().padding(Tokens.Space.S16.dp),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space.S16.dp),
    ) {
        Text("// PICK TIME", style = t.type.header, color = t.colors.red)
        Text(
            (if (is24Hour) HudTimeFormat24 else HudTimeFormat12).format(time).uppercase(),
            style = t.type.display, color = t.colors.cyan, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = Tokens.Space.S8.dp)
                .semantics { contentDescription = "Time ${HudTimeFormat24.format(time)}" },
        )
        StepRow("Hour") {
            HudWindowButtonRow(
                listOf(
                    HudRowButton("-", contentDescription = "Hour down") { time = hudStepTime(time, hours = -1) },
                    HudRowButton("+", contentDescription = "Hour up") { time = hudStepTime(time, hours = 1) },
                ),
                Modifier.fillMaxWidth(), fillCell = true,
            )
        }
        StepRow("Minute") {
            HudWindowButtonRow(
                listOf(
                    HudRowButton("-5", contentDescription = "Minutes down 5") { time = hudStepTime(time, minutes = -5) },
                    HudRowButton("-1", contentDescription = "Minute down") { time = hudStepTime(time, minutes = -1) },
                    HudRowButton("+1", contentDescription = "Minute up") { time = hudStepTime(time, minutes = 1) },
                    HudRowButton("+5", contentDescription = "Minutes up 5") { time = hudStepTime(time, minutes = 5) },
                ),
                Modifier.fillMaxWidth(), fillCell = true,
            )
        }
        if (!is24Hour) {
            StepRow("AM/PM") {
                HudWindowButtonRow(
                    listOf(
                        HudRowButton("AM", selected = time.hour < 12) { if (time.hour >= 12) time = time.minusHours(12) },
                        HudRowButton("PM", selected = time.hour >= 12) { if (time.hour < 12) time = time.plusHours(12) },
                    ),
                    Modifier.fillMaxWidth(), fillCell = true,
                )
            }
        }
        HudWindowButtonRow(
            listOf(
                HudRowButton("Back", onClick = onDismiss),
                HudRowButton("Set", onClick = { onPick(time) }),
            ),
            Modifier.fillMaxWidth(), fillCell = true,
        )
    }
}

@Composable
private fun StepRow(label: String, content: @Composable () -> Unit) {
    val t = CybrTheme.tokens
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Tokens.Space.S8.dp)) {
        Text(label.uppercase(), style = t.type.label, color = t.colors.textMuted)
        content()
    }
}

/**
 * An in-window button that shows [date] (ISO, `2026-12-01`) or [label] while it is null, and opens the
 * [HudDatePicker] on tap. [onPick] gets the chosen date; Back or an outside tap leaves it unchanged.
 */
@Composable
fun HudDatePickerButton(
    date: LocalDate?,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Pick date",
    enabled: Boolean = true,
    min: LocalDate? = null,
    max: LocalDate? = null,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
) {
    var open by remember { mutableStateOf(false) }
    HudWindowButton(
        date?.let { HudDateFormat.format(it) } ?: label, modifier, enabled,
        contentDescription = label, onClick = { open = true },
    )
    if (open) {
        HudDatePicker(
            initial = date ?: LocalDate.now(), min = min, max = max, firstDayOfWeek = firstDayOfWeek,
            onPick = { open = false; onPick(it) }, onDismiss = { open = false },
        )
    }
}

/** Like [HudDatePickerButton] for a time (`09:30`, or `09:30 PM` when not [is24Hour]) and the [HudTimePicker]. */
@Composable
fun HudTimePickerButton(
    time: LocalTime?,
    onPick: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Pick time",
    enabled: Boolean = true,
    is24Hour: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    HudWindowButton(
        time?.let { (if (is24Hour) HudTimeFormat24 else HudTimeFormat12).format(it) } ?: label, modifier, enabled,
        contentDescription = label, onClick = { open = true },
    )
    if (open) {
        HudTimePicker(
            initial = time ?: LocalTime.now(), is24Hour = is24Hour,
            onPick = { open = false; onPick(it) }, onDismiss = { open = false },
        )
    }
}
