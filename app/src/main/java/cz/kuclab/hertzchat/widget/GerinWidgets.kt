package cz.kuclab.hertzchat.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import cz.kuclab.hertzchat.MainActivity
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentNotifier
import cz.kuclab.hertzchat.data.agent.features.GerinHomeCache
import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEvent
import cz.kuclab.hertzchat.network.agent.account.AccountTodoItem
import cz.kuclab.hertzchat.network.agent.account.AccountTodos
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal const val ACTION_GERIN_WIDGET_REFRESH = "cz.kuclab.gerin.widget.ACTION_REFRESH"

object GerinWidgetUpdater {
    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
        updateProvider(appContext, manager, GerinTodosWidgetProvider::class.java) { ids ->
            GerinTodosWidgetProvider.renderAll(appContext, manager, ids)
        }
        updateProvider(appContext, manager, GerinCalendarWidgetProvider::class.java) { ids ->
            GerinCalendarWidgetProvider.renderAll(appContext, manager, ids)
        }
        updateProvider(appContext, manager, GerinDashboardWidgetProvider::class.java) { ids ->
            GerinDashboardWidgetProvider.renderAll(appContext, manager, ids)
        }
    }

    private fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        cls: Class<out AppWidgetProvider>,
        render: (IntArray) -> Unit,
    ) {
        val ids = runCatching { manager.getAppWidgetIds(ComponentName(context, cls)) }.getOrNull()
        if (ids != null && ids.isNotEmpty()) {
            runCatching { render(ids) }
        }
    }
}

/** Pure helpers for widget data projection (also unit-tested). */
internal fun openUserTodosForWidget(todos: AccountTodos?): List<AccountTodoItem> =
    todos?.user?.items.orEmpty().filterNot { it.done }

internal fun upcomingCalendarEventsForWidget(
    events: List<AccountCalendarEvent>,
    today: LocalDate = LocalDate.now(),
): List<AccountCalendarEvent> {
    val todayStr = today.toString()
    return events
        .filter { event ->
            val end = event.endDate?.takeIf { it.isNotBlank() } ?: event.date
            end >= todayStr && event.status != "deleted"
        }
        .sortedWith(
            compareBy<AccountCalendarEvent>({ it.date }, { it.time ?: "99:99" }, { it.title }),
        )
}

internal fun formatWidgetEventWhen(
    event: AccountCalendarEvent,
    today: LocalDate,
    todayLabel: String,
    allDayLabel: String,
    locale: Locale = Locale.getDefault(),
): String {
    val date = runCatching { LocalDate.parse(event.date) }.getOrNull()
    val dayPart = when {
        date == null -> event.date
        date == today -> if (!event.time.isNullOrBlank()) event.time else todayLabel
        else -> {
            val formatted = date.format(DateTimeFormatter.ofPattern("d. M.", locale))
            if (!event.time.isNullOrBlank()) "$formatted ${event.time}" else formatted
        }
    }
    return dayPart.ifBlank { allDayLabel }
}

/** Formats an ISO due date (YYYY-MM-DD...) into a short human pill like "Dnes" or "30. 12.". */
internal fun formatWidgetDueDate(
    raw: String?,
    today: LocalDate,
    todayLabel: String,
    locale: Locale = Locale.getDefault(),
): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val isoPrefix = trimmed.take(10)
    val parsed = runCatching { LocalDate.parse(isoPrefix) }.getOrNull() ?: return trimmed
    return if (parsed == today) {
        todayLabel
    } else {
        parsed.format(DateTimeFormatter.ofPattern("d. M.", locale))
    }
}

private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

private fun openChatIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        action = GerinAgentNotifier.ACTION_OPEN_GERIN_AGENT
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

private fun refreshIntent(
    context: Context,
    cls: Class<out AppWidgetProvider>,
    requestCode: Int,
): PendingIntent {
    val intent = Intent(context, cls).apply { action = ACTION_GERIN_WIDGET_REFRESH }
    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class GerinTodosWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAll(context, appWidgetManager, appWidgetIds)
        GerinWidgetRefreshWorker.enqueue(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_GERIN_WIDGET_REFRESH) {
            GerinWidgetRefreshWorker.enqueue(context)
        }
    }

    companion object {
        private val rowIds = intArrayOf(
            R.id.todo_row_0,
            R.id.todo_row_1,
            R.id.todo_row_2,
            R.id.todo_row_3,
            R.id.todo_row_4,
        )
        private val textIds = intArrayOf(
            R.id.todo_text_0,
            R.id.todo_text_1,
            R.id.todo_text_2,
            R.id.todo_text_3,
            R.id.todo_text_4,
        )
        private val dueIds = intArrayOf(
            R.id.todo_due_0,
            R.id.todo_due_1,
            R.id.todo_due_2,
            R.id.todo_due_3,
            R.id.todo_due_4,
        )

        fun renderAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val cache = GerinHomeCache(context.applicationContext)
            val openTodos = openUserTodosForWidget(cache.loadTodos())
            val today = LocalDate.now()
            val locale = Locale.getDefault()
            val todayLabel = context.getString(R.string.gerin_calendar_today)

            ids.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_gerin_todos)
                views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, 7101))
                views.setOnClickPendingIntent(
                    R.id.widget_refresh,
                    refreshIntent(context, GerinTodosWidgetProvider::class.java, 7102),
                )
                views.setTextViewText(R.id.widget_count, openTodos.size.toString())

                for (i in rowIds.indices) {
                    val item = openTodos.getOrNull(i)
                    if (item != null) {
                        views.setViewVisibility(rowIds[i], View.VISIBLE)
                        views.setTextViewText(
                            textIds[i],
                            item.text.ifBlank { context.getString(R.string.gerin_todos_untitled) },
                        )
                        val due = formatWidgetDueDate(item.due, today, todayLabel, locale)
                        if (due != null) {
                            views.setViewVisibility(dueIds[i], View.VISIBLE)
                            views.setTextViewText(dueIds[i], due)
                        } else {
                            views.setViewVisibility(dueIds[i], View.GONE)
                        }
                    } else {
                        views.setViewVisibility(rowIds[i], View.GONE)
                    }
                }

                if (openTodos.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_more, View.GONE)
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    val remaining = openTodos.size - rowIds.size
                    if (remaining > 0) {
                        views.setViewVisibility(R.id.widget_more, View.VISIBLE)
                        views.setTextViewText(R.id.widget_more, "+$remaining")
                    } else {
                        views.setViewVisibility(R.id.widget_more, View.GONE)
                    }
                }
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

class GerinCalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAll(context, appWidgetManager, appWidgetIds)
        GerinWidgetRefreshWorker.enqueue(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_GERIN_WIDGET_REFRESH) {
            GerinWidgetRefreshWorker.enqueue(context)
        }
    }

    companion object {
        private val rowIds = intArrayOf(
            R.id.cal_row_0,
            R.id.cal_row_1,
            R.id.cal_row_2,
            R.id.cal_row_3,
            R.id.cal_row_4,
        )
        private val barIds = intArrayOf(
            R.id.cal_bar_0,
            R.id.cal_bar_1,
            R.id.cal_bar_2,
            R.id.cal_bar_3,
            R.id.cal_bar_4,
        )
        private val whenIds = intArrayOf(
            R.id.cal_when_0,
            R.id.cal_when_1,
            R.id.cal_when_2,
            R.id.cal_when_3,
            R.id.cal_when_4,
        )
        private val titleIds = intArrayOf(
            R.id.cal_title_0,
            R.id.cal_title_1,
            R.id.cal_title_2,
            R.id.cal_title_3,
            R.id.cal_title_4,
        )

        fun renderAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val cache = GerinHomeCache(context.applicationContext)
            val today = LocalDate.now()
            val locale = Locale.getDefault()
            val dayNum = today.dayOfMonth.toString()
            val monthShort = today.format(DateTimeFormatter.ofPattern("LLL", locale))
                .trimEnd('.')
                .take(3)
                .uppercase(locale)
            val weekday = today.format(DateTimeFormatter.ofPattern("EEEE", locale))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            val monthFull = today.format(DateTimeFormatter.ofPattern("LLLL", locale))
            val headerDate = "$weekday · $monthFull"
            val upcoming = upcomingCalendarEventsForWidget(
                cache.loadCalendar()?.second?.events.orEmpty(),
                today,
            )
            val todayLabel = context.getString(R.string.gerin_calendar_today)
            val allDayLabel = context.getString(R.string.gerin_calendar_all_day)
            val subtitle = if (upcoming.isEmpty()) {
                context.getString(R.string.gerin_profile_open_calendar)
            } else {
                "${context.getString(R.string.gerin_profile_open_calendar)} · ${upcoming.size}"
            }

            ids.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_gerin_calendar)
                views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, 7201))
                views.setOnClickPendingIntent(
                    R.id.widget_refresh,
                    refreshIntent(context, GerinCalendarWidgetProvider::class.java, 7202),
                )
                views.setTextViewText(R.id.widget_day_num, dayNum)
                views.setTextViewText(R.id.widget_month_short, monthShort)
                views.setTextViewText(R.id.widget_date_header, headerDate)
                views.setTextViewText(R.id.widget_cal_subtitle, subtitle)

                for (i in rowIds.indices) {
                    val event = upcoming.getOrNull(i)
                    if (event != null) {
                        views.setViewVisibility(rowIds[i], View.VISIBLE)
                        views.setImageViewResource(
                            barIds[i],
                            if (event.isFromTodo) {
                                R.drawable.widget_event_todo_bar
                            } else {
                                R.drawable.widget_event_accent_bar
                            },
                        )
                        views.setTextViewText(
                            whenIds[i],
                            formatWidgetEventWhen(event, today, todayLabel, allDayLabel, locale),
                        )
                        views.setTextViewText(titleIds[i], event.title)
                    } else {
                        views.setViewVisibility(rowIds[i], View.GONE)
                    }
                }
                views.setViewVisibility(
                    R.id.widget_empty,
                    if (upcoming.isEmpty()) View.VISIBLE else View.GONE,
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

class GerinDashboardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAll(context, appWidgetManager, appWidgetIds)
        GerinWidgetRefreshWorker.enqueue(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_GERIN_WIDGET_REFRESH) {
            GerinWidgetRefreshWorker.enqueue(context)
        }
    }

    companion object {
        private val todoRowIds = intArrayOf(R.id.dash_todo_0, R.id.dash_todo_1, R.id.dash_todo_2)
        private val todoTextIds = intArrayOf(R.id.dash_todo_text_0, R.id.dash_todo_text_1, R.id.dash_todo_text_2)
        private val todoDueIds = intArrayOf(R.id.dash_todo_due_0, R.id.dash_todo_due_1, R.id.dash_todo_due_2)

        fun renderAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val cache = GerinHomeCache(context.applicationContext)
            val today = LocalDate.now()
            val locale = Locale.getDefault()
            val todayCompact = today.format(DateTimeFormatter.ofPattern("EEE d. M.", locale))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            val nextEvent = upcomingCalendarEventsForWidget(
                cache.loadCalendar()?.second?.events.orEmpty(),
                today,
            ).firstOrNull()
            val openTodos = openUserTodosForWidget(cache.loadTodos())
            val todayLabel = context.getString(R.string.gerin_calendar_today)
            val allDayLabel = context.getString(R.string.gerin_calendar_all_day)

            ids.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_gerin_dashboard)
                views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, 7301))
                views.setOnClickPendingIntent(R.id.widget_open_chat, openChatIntent(context, 7302))
                views.setOnClickPendingIntent(
                    R.id.widget_refresh,
                    refreshIntent(context, GerinDashboardWidgetProvider::class.java, 7303),
                )
                views.setTextViewText(R.id.dash_today, todayCompact)
                views.setTextViewText(R.id.dash_todo_count, openTodos.size.toString())

                if (nextEvent != null) {
                    views.setViewVisibility(R.id.dash_next_event_box, View.VISIBLE)
                    views.setTextViewText(
                        R.id.dash_event_when,
                        formatWidgetEventWhen(nextEvent, today, todayLabel, allDayLabel, locale),
                    )
                    views.setTextViewText(R.id.dash_event_title, nextEvent.title)
                } else {
                    views.setViewVisibility(R.id.dash_next_event_box, View.GONE)
                }

                for (i in todoRowIds.indices) {
                    val item = openTodos.getOrNull(i)
                    if (item != null) {
                        views.setViewVisibility(todoRowIds[i], View.VISIBLE)
                        views.setTextViewText(
                            todoTextIds[i],
                            item.text.ifBlank { context.getString(R.string.gerin_todos_untitled) },
                        )
                        val due = formatWidgetDueDate(item.due, today, todayLabel, locale)
                        if (due != null) {
                            views.setViewVisibility(todoDueIds[i], View.VISIBLE)
                            views.setTextViewText(todoDueIds[i], due)
                        } else {
                            views.setViewVisibility(todoDueIds[i], View.GONE)
                        }
                    } else {
                        views.setViewVisibility(todoRowIds[i], View.GONE)
                    }
                }
                views.setViewVisibility(
                    R.id.widget_empty,
                    if (openTodos.isEmpty()) View.VISIBLE else View.GONE,
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
