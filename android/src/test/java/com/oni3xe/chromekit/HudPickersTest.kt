package com.oni3xe.chromekit

import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ChromeKit 1.5.1: the pure parts of the date / time pickers, the list scrollbar thumb, and source rules. */
class HudPickersTest {
    private fun src(name: String) = listOf(
        File("src/main/java/com/oni3xe/chromekit/$name"),
        File("android/src/main/java/com/oni3xe/chromekit/$name"),
    ).first { it.exists() }.readText()

    private fun code(s: String) = s.lineSequence()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("/*") || it.trimStart().startsWith("//") }
        .joinToString("\n")

    @Test fun monthGridStartsOnTheFirstWeekday() {
        // December 2026 starts on a Tuesday
        val mon = hudMonthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(0, mon.size % 7)
        assertNull(mon[0])
        assertEquals(LocalDate.of(2026, 12, 1), mon[1])
        assertEquals(LocalDate.of(2026, 12, 31), mon.filterNotNull().last())
        val sun = hudMonthGrid(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertEquals(2, sun.indexOfFirst { it != null })
        assertEquals(LocalDate.of(2026, 12, 1), sun[2])
    }

    @Test fun monthGridHoldsEveryDayOnceInOrder() {
        for (m in 1..12) {
            val ym = YearMonth.of(2028, m) // a leap year
            val days = hudMonthGrid(ym).filterNotNull()
            assertEquals("$ym", ym.lengthOfMonth(), days.size)
            assertEquals(days.sorted(), days)
            assertTrue(days.all { YearMonth.from(it) == ym })
        }
        assertEquals(29, hudMonthGrid(YearMonth.of(2028, 2)).filterNotNull().size)
    }

    @Test fun aMonthStartingOnTheFirstColumnHasNoLeadingBlanks() {
        // 2026-06-01 is a Monday and June has 30 days: 30 cells + 5 trailing blanks
        val g = hudMonthGrid(YearMonth.of(2026, 6), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 6, 1), g[0])
        assertEquals(35, g.size)
    }

    @Test fun weekdaysStartWhereAsked() {
        assertEquals(DayOfWeek.MONDAY, hudWeekdays().first())
        assertEquals(DayOfWeek.SUNDAY, hudWeekdays().last())
        assertEquals(DayOfWeek.SUNDAY, hudWeekdays(DayOfWeek.SUNDAY).first())
        assertEquals(7, hudWeekdays(DayOfWeek.WEDNESDAY).toSet().size)
    }

    @Test fun dateRangeIsInclusive() {
        val a = LocalDate.of(2026, 12, 10)
        val b = LocalDate.of(2026, 12, 20)
        assertTrue(hudDateAllowed(a, a, b))
        assertTrue(hudDateAllowed(b, a, b))
        assertFalse(hudDateAllowed(a.minusDays(1), a, b))
        assertFalse(hudDateAllowed(b.plusDays(1), a, b))
        assertTrue(hudDateAllowed(a, null, null))
        assertTrue(hudDateAllowed(a.minusYears(5), null, b))
    }

    @Test fun timeStepsWrapHourAndMinuteOnTheirOwn() {
        assertEquals(LocalTime.of(0, 30), hudStepTime(LocalTime.of(23, 30), hours = 1))
        assertEquals(LocalTime.of(23, 30), hudStepTime(LocalTime.of(0, 30), hours = -1))
        // minutes wrap inside the hour, they do not carry
        assertEquals(LocalTime.of(9, 0), hudStepTime(LocalTime.of(9, 59), minutes = 1))
        assertEquals(LocalTime.of(9, 55), hudStepTime(LocalTime.of(9, 0), minutes = -5))
        assertEquals(LocalTime.of(9, 4), hudStepTime(LocalTime.of(9, 59), minutes = 5))
        assertEquals(LocalTime.of(10, 31), hudStepTime(LocalTime.of(9, 30), hours = 1, minutes = 1))
    }

    @Test fun twelveHourClockShowsNoonAndMidnightAsTwelve() {
        assertEquals(12, hudHour12(0))
        assertEquals(12, hudHour12(12))
        assertEquals(1, hudHour12(13))
        assertEquals(11, hudHour12(23))
    }

    @Test fun formatsAreStable() {
        assertEquals("2026-12-01", HudDateFormat.format(LocalDate.of(2026, 12, 1)))
        assertEquals("09:30", HudTimeFormat24.format(LocalTime.of(9, 30)))
        assertEquals("09:30 PM", HudTimeFormat12.format(LocalTime.of(21, 30)))
    }

    @Test fun localeIsObservableInTheDatePicker() {
        val s = code(src("HudPickers.kt"))
        assertFalse("NonObservableLocale", s.contains("Locale.getDefault()"))
        assertTrue(s.contains("LocalConfiguration.current.locales[0]"))
    }

    @Test fun timePickerFillsItsStepperRows() {
        val s = code(src("HudPickers.kt")).substringAfter("fun HudTimePickerPanel(")
        assertTrue(s.contains("fillCell = true"))
        assertTrue(s.contains("Arrangement.spacedBy(Tokens.Space.S16.dp)"))
        assertFalse("labels no longer sit beside the keys", "Box(Modifier.weight(1f))" in s.substringBefore("fun HudDatePickerButton"))
    }

    @Test fun pickersUseTheKitNotMaterial() {
        val s = code(src("HudPickers.kt"))
        assertTrue(s.contains("HudWindowButton"))
        assertTrue(s.contains("hudPanel()"))
        assertFalse("no Material picker", Regex("""(?<![A-Za-z])(DatePicker|TimePicker|DatePickerDialog|TimePickerDialog)\(""").containsMatchIn(s) || s.contains("material3.Date") || s.contains("material3.Time"))
        assertFalse("Cancel is retired", s.contains("\"Cancel\""))
        assertFalse(s.contains("TextOverflow.Ellipsis"))
        assertFalse(Regex("""#[0-9A-Fa-f]{6}|Color\(0x""").containsMatchIn(s))
        assertTrue("Back dismisses", s.contains("HudRowButton(\"Back\""))
    }

    // ---- list scrollbar thumb ---------------------------------------------------------------------

    @Test fun noThumbWhenEverythingFits() {
        assertNull(hudListScrollbarThumb(0, 0f, visible = 5, total = 5))
        assertNull(hudListScrollbarThumb(0, 0f, visible = 6, total = 5))
        assertNull(hudListScrollbarThumb(0, 0f, visible = 0, total = 5))
        assertNull(hudListScrollbarThumb(0, 0f, visible = 5, total = 0))
    }

    @Test fun thumbIsTheVisibleShareAndMovesFromTopToBottom() {
        val top = hudListScrollbarThumb(0, 0f, visible = 5, total = 20)!!
        assertEquals(0f, top.first, 0.0001f)
        assertEquals(0.25f, top.second, 0.0001f)
        val bottom = hudListScrollbarThumb(15, 0f, visible = 5, total = 20)!!
        assertEquals(1f - 0.25f, bottom.first, 0.0001f)
        val mid = hudListScrollbarThumb(7, 0.5f, visible = 5, total = 20)!!
        assertTrue(mid.first > top.first && mid.first < bottom.first)
        // sub-item scrolling moves it a little
        assertTrue(hudListScrollbarThumb(3, 0.5f, 5, 20)!!.first > hudListScrollbarThumb(3, 0f, 5, 20)!!.first)
    }

    @Test fun thumbNeverShrinksBelowTheMinimumAndStaysInsideTheTrack() {
        val t = hudListScrollbarThumb(500, 0f, visible = 5, total = 10_000)!!
        assertEquals(HUD_LIST_SCROLLBAR_MIN_SHARE, t.second, 0.0001f)
        for (i in 0..20) {
            val (s, l) = hudListScrollbarThumb(i, 0.3f, 5, 25)!!
            assertTrue(s >= 0f && s + l <= 1.0001f)
        }
        assertNotNull(hudListScrollbarThumb(0, 5f, 5, 20)) // offset share is clamped
    }

    @Test fun listAndRowSourceRules() {
        val s = code(src("HudList.kt"))
        assertTrue(s.contains("state: LazyListState"))
        assertTrue(s.contains("scrollbar: Boolean = false"))
        assertTrue("scrollbar is a reusable modifier", s.contains("fun Modifier.hudScrollbar"))
        assertTrue("HudList uses the modifier", s.contains("Modifier.hudScrollbar(state)"))
        assertTrue("dimmed stays tappable", s.contains("dimmed: Boolean = false") && !s.contains("enabled && !dimmed"))
        assertFalse(s.contains(".border("))
        assertTrue(s.contains("onLongClick: (() -> Unit)? = null"))
        assertTrue(s.contains("compact: Boolean = false"))
        assertTrue(s.contains("subtitleEllipsis: Boolean = false"))
        assertTrue(s.contains("HUD_LIST_ROW_COMPACT_HEIGHT_DP"))
        assertTrue("trailing is a RowScope", s.contains("trailing: (@Composable RowScope.() -> Unit)? = null"))
        // onClick stays the last parameter of the row so a trailing lambda still binds to it
        val sig = s.substringAfter("fun HudListRow(").substringBefore(") {")
        assertTrue(sig.trimEnd().endsWith("onClick: (() -> Unit)? = null,"))
    }

    @Test fun formRowLabelTopIsOptInAndFieldStaysLast() {
        val sig = code(src("HudForm.kt")).substringAfter("fun HudFormRow(").substringBefore(") {")
        assertTrue(sig.contains("labelTop: Boolean = false"))
        assertTrue(sig.trimEnd().endsWith("field: @Composable () -> Unit,"))
    }

    @Test fun multilineFieldKeepsTheSingleLineDefault() {
        val s = code(src("Hud.kt")).substringAfter("fun HudTextField(").substringBefore(") {")
        assertTrue(s.contains("minLines: Int = 1"))
        assertTrue(s.contains("maxLines: Int = 1"))
    }
}
