package cz.kuclab.hertzchat.widget

import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEvent
import cz.kuclab.hertzchat.network.agent.account.AccountTodoItem
import cz.kuclab.hertzchat.network.agent.account.AccountTodoList
import cz.kuclab.hertzchat.network.agent.account.AccountTodos
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class GerinWidgetsTest {

    private fun calEvent(
        id: String,
        title: String,
        date: String,
        endDate: String? = null,
        time: String? = null,
        allDay: Boolean = time == null,
        status: String = "scheduled",
        revision: Long = 1L,
    ) = AccountCalendarEvent(
        id = id,
        revision = revision,
        title = title,
        date = date,
        endDate = endDate,
        time = time,
        endTime = null,
        allDay = allDay,
        timeZone = "Europe/Prague",
        kind = "event",
        calendar = "default",
        notes = null,
        description = null,
        done = false,
        status = status,
        createdAtEpochMs = null,
        updatedAtEpochMs = null,
        deletedAtEpochMs = null,
    )

    @Test
    fun `openUserTodosForWidget returns only undone user tasks`() {
        val todos = AccountTodos(
            user = AccountTodoList(
                id = "user",
                items = listOf(
                    AccountTodoItem(id = "1", text = "Call dentist", status = "open", due = "2026-12-30"),
                    AccountTodoItem(id = "2", text = "Done task", status = "done"),
                    AccountTodoItem(id = "3", text = "Buy milk", status = "open"),
                ),
            ),
            agent = AccountTodoList(
                id = "agent",
                items = listOf(
                    AccountTodoItem(id = "a1", text = "Agent task", status = "open"),
                ),
            ),
        )
        val open = openUserTodosForWidget(todos)
        assertEquals(listOf("1", "3"), open.map { it.id })
    }

    @Test
    fun `upcomingCalendarEventsForWidget filters past and deleted events and sorts chronologically`() {
        val today = LocalDate.of(2026, 12, 29)
        val events = listOf(
            calEvent(id = "past", title = "Old", date = "2026-12-28"),
            calEvent(id = "del", title = "Deleted", date = "2026-12-30", status = "deleted"),
            calEvent(id = "later", title = "Later", date = "2026-12-30", time = "09:00"),
            calEvent(id = "today_pm", title = "Afternoon", date = "2026-12-29", time = "14:00"),
            calEvent(id = "today_am", title = "Morning", date = "2026-12-29", time = "08:30"),
            calEvent(id = "span", title = "Multi-day", date = "2026-12-27", endDate = "2026-12-29"),
        )
        val upcoming = upcomingCalendarEventsForWidget(events, today)
        assertEquals(listOf("span", "today_am", "today_pm", "later"), upcoming.map { it.id })
    }

    @Test
    fun `formatWidgetEventWhen shows time today, today label for all-day, and date for future`() {
        val today = LocalDate.of(2026, 12, 29)
        val timedToday = calEvent(id = "1", title = "Call", date = "2026-12-29", time = "10:15")
        val allDayToday = calEvent(id = "2", title = "TODO", date = "2026-12-29", allDay = true, revision = 0L)
        val futureTimed = calEvent(id = "3", title = "Trip", date = "2027-01-03", time = "08:00")
        assertEquals("10:15", formatWidgetEventWhen(timedToday, today, "Dnes", "Celý den", Locale("cs")))
        assertEquals("Dnes", formatWidgetEventWhen(allDayToday, today, "Dnes", "Celý den", Locale("cs")))
        assertEquals("3. 1. 08:00", formatWidgetEventWhen(futureTimed, today, "Dnes", "Celý den", Locale("cs")))
    }

    @Test
    fun `formatWidgetDueDate formats ISO dates into concise pills`() {
        val today = LocalDate.of(2026, 12, 29)
        assertEquals("Dnes", formatWidgetDueDate("2026-12-29", today, "Dnes", Locale("cs")))
        assertEquals("30. 12.", formatWidgetDueDate("2026-12-30T09:00:00Z", today, "Dnes", Locale("cs")))
        assertEquals("brzy", formatWidgetDueDate("  brzy  ", today, "Dnes", Locale("cs")))
        assertEquals(null, formatWidgetDueDate("   ", today, "Dnes", Locale("cs")))
    }
}
