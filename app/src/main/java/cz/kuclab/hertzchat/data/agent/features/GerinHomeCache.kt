package cz.kuclab.hertzchat.data.agent.features

import android.content.Context
import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEventPage
import cz.kuclab.hertzchat.network.agent.account.AccountTodos
import cz.kuclab.hertzchat.widget.GerinWidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class CachedCalendarMonth(
    val from: String,
    val to: String,
    val page: AccountCalendarEventPage,
)

/**
 * Persists the latest home calendar month and todo lists locally so the home
 * screen displays cached data immediately on launch and when returning from
 * chat, updating silently as fresh data arrives. Cleared on logout/reset.
 */
@Singleton
class GerinHomeCache @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun loadCalendar(): Pair<Pair<String, String>, AccountCalendarEventPage>? {
        val raw = prefs.getString(KEY_CALENDAR, null) ?: return null
        return runCatching {
            val cached = json.decodeFromString(CachedCalendarMonth.serializer(), raw)
            (cached.from to cached.to) to cached.page
        }.getOrNull()
    }

    fun saveCalendar(from: String, to: String, page: AccountCalendarEventPage) {
        runCatching {
            val encoded = json.encodeToString(
                CachedCalendarMonth.serializer(),
                CachedCalendarMonth(from, to, page),
            )
            prefs.edit().putString(KEY_CALENDAR, encoded).apply()
            GerinWidgetUpdater.updateAll(context)
        }
    }

    fun loadTodos(): AccountTodos? {
        val raw = prefs.getString(KEY_TODOS, null) ?: return null
        return runCatching { json.decodeFromString(AccountTodos.serializer(), raw) }.getOrNull()
    }

    fun saveTodos(todos: AccountTodos) {
        runCatching {
            val encoded = json.encodeToString(AccountTodos.serializer(), todos)
            prefs.edit().putString(KEY_TODOS, encoded).apply()
            GerinWidgetUpdater.updateAll(context)
        }
    }

    fun clear() {
        prefs.edit().clear().apply()
        GerinWidgetUpdater.updateAll(context)
    }

    private companion object {
        const val PREFS_NAME = "gerin_home_cache"
        const val KEY_CALENDAR = "calendar_v2"
        const val KEY_TODOS = "todos_v1"
    }
}
