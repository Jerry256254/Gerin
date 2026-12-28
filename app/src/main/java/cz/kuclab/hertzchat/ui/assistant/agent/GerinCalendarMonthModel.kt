package cz.kuclab.hertzchat.ui.assistant.agent

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale

/** Fixed six-week geometry keeps the floating month window from changing height. */
internal const val CALENDAR_DAYS_PER_WEEK = 7
internal const val CALENDAR_MONTH_CELL_COUNT = 42

/** A bounded way to test event occupancy without iterating a potentially long range. */
internal data class CalendarEventSpan(
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        require(!end.isBefore(start)) { "Calendar event end must not precede its start" }
    }

    fun includes(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)
}

internal data class CalendarDayCell(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isSelected: Boolean,
    val isToday: Boolean,
    val eventCount: Int,
) {
    val hasEvents: Boolean
        get() = eventCount > 0
}

internal data class CalendarMonthModel(
    val month: YearMonth,
    val locale: Locale,
    val firstDayOfWeek: DayOfWeek,
    val weekdays: List<DayOfWeek>,
    val cells: List<CalendarDayCell>,
)

/**
 * Parses the API's ISO dates into a span. Invalid and reversed ranges are ignored
 * by the grid rather than crashing composition or producing misleading markers.
 */
internal fun parseCalendarEventSpan(date: String, endDate: String? = null): CalendarEventSpan? {
    val start = parseIsoCalendarDate(date) ?: return null
    val end = if (endDate.isNullOrBlank()) {
        start
    } else {
        parseIsoCalendarDate(endDate) ?: return null
    }
    if (end.isBefore(start)) return null
    return CalendarEventSpan(start = start, end = end)
}

/**
 * Builds exactly 42 cells in the locale's first-day-of-week order. Event spans
 * are tested against each cell, so a multi-year event cannot allocate a huge list.
 */
internal fun buildCalendarMonth(
    month: YearMonth,
    locale: Locale,
    today: LocalDate,
    selectedDate: LocalDate? = null,
    eventSpans: List<CalendarEventSpan> = emptyList(),
): CalendarMonthModel {
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val weekdays = List(CALENDAR_DAYS_PER_WEEK) { index ->
        firstDayOfWeek.plus(index.toLong())
    }
    val firstOfMonth = month.atDay(1)
    val leadingCells = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + CALENDAR_DAYS_PER_WEEK) %
        CALENDAR_DAYS_PER_WEEK
    val gridStart = firstOfMonth.minusDays(leadingCells.toLong())
    val cells = List(CALENDAR_MONTH_CELL_COUNT) { index ->
        val date = gridStart.plusDays(index.toLong())
        CalendarDayCell(
            date = date,
            isCurrentMonth = YearMonth.from(date) == month,
            isSelected = date == selectedDate,
            isToday = date == today,
            eventCount = eventSpans.count { span -> span.includes(date) },
        )
    }
    return CalendarMonthModel(
        month = month,
        locale = locale,
        firstDayOfWeek = firstDayOfWeek,
        weekdays = weekdays,
        cells = cells,
    )
}

/** Today is the useful initial selection only when its month is visible. */
internal fun defaultCalendarSelectedDate(month: YearMonth, today: LocalDate): LocalDate =
    if (YearMonth.from(today) == month) today else month.atDay(1)

/** Interactive single-day or inclusive start–end date range inside the event editor. */
internal data class CalendarDateRangeSelection(
    val start: LocalDate,
    val end: LocalDate? = null,
) {
    val effectiveEnd: LocalDate
        get() = end ?: start

    fun isEndpoint(date: LocalDate): Boolean =
        date == start || (end != null && date == end)

    fun isInBetween(date: LocalDate): Boolean =
        end != null && date.isAfter(start) && date.isBefore(end)
}

/**
 * Pure tap transition for the interactive calendar range picker:
 * - When a single day is selected and the user taps a later date -> creates an inclusive range.
 * - When a single day is selected and the user taps an earlier/same date -> moves the single day.
 * - When a range is already active -> starts a fresh single-day selection on the tapped date.
 */
internal fun selectCalendarDateRange(
    current: CalendarDateRangeSelection,
    tapped: LocalDate,
): CalendarDateRangeSelection = when {
    current.end != null -> CalendarDateRangeSelection(start = tapped, end = null)
    tapped.isAfter(current.start) -> CalendarDateRangeSelection(start = current.start, end = tapped)
    else -> CalendarDateRangeSelection(start = tapped, end = null)
}

internal fun parseIsoCalendarDateOrNull(value: String?): LocalDate? =
    value?.let(::parseIsoCalendarDate)

internal fun parseCalendarTimeMinutes(value: String?): Int? {
    if (value.isNullOrBlank() || value.length != 5 || value[2] != ':') return null
    val hour = value.substring(0, 2).toIntOrNull() ?: return null
    val minute = value.substring(3, 5).toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

internal fun formatCalendarTimeMinutes(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
    return "%02d:%02d".format(Locale.US, clamped / 60, clamped % 60)
}

private fun parseIsoCalendarDate(value: String): LocalDate? {
    if (value.length != 10) return null
    return runCatching { LocalDate.parse(value) }
        .getOrNull()
        ?.takeIf { parsed -> parsed.toString() == value }
}
