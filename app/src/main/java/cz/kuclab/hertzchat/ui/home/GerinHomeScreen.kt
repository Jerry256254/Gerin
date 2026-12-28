package cz.kuclab.hertzchat.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEvent
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarEditorTarget
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarEventEditorDialog
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarEventRow
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarMonthControls
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarMonthGrid
import cz.kuclab.hertzchat.ui.assistant.agent.CompletedToggle
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeaturesViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.TodoListSwitch
import cz.kuclab.hertzchat.ui.assistant.agent.TodoTaskRow
import cz.kuclab.hertzchat.ui.assistant.agent.buildCalendarMonth
import cz.kuclab.hertzchat.ui.assistant.agent.defaultCalendarSelectedDate
import cz.kuclab.hertzchat.ui.assistant.agent.gerinMascotState
import cz.kuclab.hertzchat.ui.assistant.agent.parseCalendarEventSpan
import cz.kuclab.hertzchat.ui.assistant.agent.selectedTodoList
import cz.kuclab.hertzchat.ui.assistant.agent.toInput
import cz.kuclab.hertzchat.ui.assistant.agent.visibleTodoLists
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassCircleButton
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.softScrollFade
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun GerinHomeScreen(
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChat: () -> Unit,
    onReady: () -> Unit = {},
    agentViewModel: GerinAgentViewModel = hiltViewModel(),
    featureViewModel: GerinFeaturesViewModel = hiltViewModel(),
) {
    val state by agentViewModel.state.collectAsState()
    val calendarState by featureViewModel.accountCalendarEvents.collectAsState()
    val todosState by featureViewModel.accountTodos.collectAsState()
    val month by featureViewModel.agendaMonth.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val connected = state.hasLink && state.status == GerinAgentStatus.CONNECTED

    LaunchedEffect(lifecycleOwner, connected) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (connected) featureViewModel.loadHomeWidgets()
        }
    }
    LaunchedEffect(Unit) { onReady() }

    val hazeState = remember { HazeState() }
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GlassAmbientBackground()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HertzDimensions.ScreenPadding)
                        .padding(top = HertzDimensions.Grid),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassCircleButton(
                        icon = HertzIcons.Account,
                        contentDescription = stringResource(R.string.gerin_home_account),
                        onClick = onOpenAccount,
                        hazeState = hazeState,
                    )
                    GlassCircleButton(
                        icon = HertzIcons.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        onClick = onOpenSettings,
                        hazeState = hazeState,
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(hazeState, HertzGlass.hazeStyle())
                        .softScrollFade(),
                    contentPadding = PaddingValues(
                        start = HertzDimensions.ScreenPadding,
                        end = HertzDimensions.ScreenPadding,
                        top = HertzDimensions.GridLarge,
                        bottom = HertzDimensions.HomeListBottomSpace,
                    ),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item(key = "intro") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            GerinContactAvatar(
                                size = HertzDimensions.DetailsAvatarSize,
                                contentDescription = null,
                                state = gerinMascotState(
                                    connected = state.networkOnline && state.status == GerinAgentStatus.CONNECTED,
                                    hasLink = state.hasLink,
                                    phase = null,
                                    errorCode = state.errorCode,
                                    stopped = false,
                                    doneMessageVisible = false,
                                ),
                            )
                            Text(
                                "Gerin",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = HertzDimensions.GridLarge),
                            )
                            Text(
                                text = state.accountLabel?.takeIf { it.isNotBlank() }
                                    ?: stringResource(
                                        if (connected) R.string.gerin_home_connected
                                        else R.string.gerin_home_connect_hint,
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = HertzDimensions.Grid),
                            )
                        }
                    }
                    item(key = "calendar") {
                        HomeCalendarWidget(
                            connected = connected,
                            viewModel = featureViewModel,
                            busy = calendarState.busy,
                            errorCode = calendarState.errorCode,
                            events = calendarState.data?.events.orEmpty(),
                            month = month,
                        )
                    }
                    item(key = "todos") {
                        HomeTodoWidget(
                            connected = connected,
                            busy = todosState.busy,
                            errorCode = todosState.errorCode,
                            todos = todosState.data,
                            onRefresh = featureViewModel::refreshTodos,
                        )
                    }
                }

                GlassPillButton(
                    text = stringResource(R.string.gerin_home_open_chat),
                    onClick = onOpenChat,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = HertzDimensions.ScreenPadding)
                        .padding(bottom = HertzDimensions.ScreenPadding),
                )
                }
            }
        }
    }
}

@Composable
private fun HomeCalendarWidget(
    connected: Boolean,
    viewModel: GerinFeaturesViewModel,
    busy: Boolean,
    errorCode: String?,
    events: List<AccountCalendarEvent>,
    month: YearMonth,
) {
    val locale = Locale.getDefault()
    val today = LocalDate.now()
    var selectedDateState by remember { mutableStateOf<LocalDate?>(null) }
    var editorTarget by remember { mutableStateOf<CalendarEditorTarget?>(null) }
    var pendingDelete by remember { mutableStateOf<AccountCalendarEvent?>(null) }
    val selectedDate = selectedDateState?.takeIf { YearMonth.from(it) == month }
        ?: defaultCalendarSelectedDate(month, today)
    val eventsWithSpans = remember(events) {
        events.map { event -> event to parseCalendarEventSpan(event.date, event.endDate) }
    }
    val monthModel = remember(month, locale, today, selectedDate, eventsWithSpans) {
        buildCalendarMonth(
            month = month,
            locale = locale,
            today = today,
            selectedDate = selectedDate,
            eventSpans = eventsWithSpans.mapNotNull { it.second },
        )
    }
    val selectedEvents = remember(eventsWithSpans, selectedDate) {
        eventsWithSpans.filter { (_, span) -> span?.includes(selectedDate) == true }.map { it.first }
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
            Text(
                text = stringResource(R.string.gerin_profile_open_calendar),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (!connected) {
                Text(
                    text = stringResource(R.string.gerin_home_widget_needs_account),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                )
            } else {
                if (errorCode != null) {
                    Text(
                        text = stringResource(R.string.gerin_feature_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                }
                CalendarMonthControls(
                    month = month,
                    locale = locale,
                    busy = busy,
                    onPrevious = {
                        val target = month.minusMonths(1)
                        selectedDateState = defaultCalendarSelectedDate(target, today)
                        viewModel.changeAgendaMonth(target)
                    },
                    onNext = {
                        val target = month.plusMonths(1)
                        selectedDateState = defaultCalendarSelectedDate(target, today)
                        viewModel.changeAgendaMonth(target)
                    },
                    onToday = {
                        selectedDateState = today
                        viewModel.changeAgendaMonth(YearMonth.from(today))
                    },
                    modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                )
                CalendarMonthGrid(
                    model = monthModel,
                    locale = locale,
                    busy = busy,
                    onDateClick = { date ->
                        selectedDateState = date
                        val target = YearMonth.from(date)
                        if (target != month) viewModel.changeAgendaMonth(target)
                    },
                    modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                )
                Text(
                    text = selectedDate.format(
                        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = HertzDimensions.GridLarge),
                )
                if (selectedEvents.isEmpty() && !busy) {
                    Text(
                        text = stringResource(R.string.gerin_feature_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                } else {
                    selectedEvents.forEach { event ->
                        CalendarEventRow(
                            event = event,
                            busy = busy,
                            onEdit = { editorTarget = CalendarEditorTarget(event, event.date) },
                            onToggleDone = {
                                viewModel.updateCalendarEvent(event, event.toInput(done = !event.done))
                            },
                            onDelete = { pendingDelete = event },
                        )
                    }
                }
                GlassPillButton(
                    text = stringResource(R.string.gerin_calendar_add_event),
                    icon = HertzIcons.Plus,
                    onClick = {
                        editorTarget = CalendarEditorTarget(event = null, date = selectedDate.toString())
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
                )
            }
        }
    }

    val target = editorTarget
    if (target != null) {
        CalendarEventEditorDialog(
            target = target,
            busy = busy,
            onDismiss = { editorTarget = null },
            onCreate = { input ->
                viewModel.createCalendarEvent(input) { saved ->
                    if (saved) editorTarget = null
                }
            },
            onUpdate = { event, input ->
                viewModel.updateCalendarEvent(event, input) { saved ->
                    if (saved || viewModel.noticeCode.value == "CALENDAR_CONFLICT") {
                        editorTarget = null
                    }
                }
            },
        )
    }
    val delete = pendingDelete
    if (delete != null) {
        HertzAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.gerin_calendar_delete_title)) },
            text = { Text(stringResource(R.string.gerin_calendar_delete_body, delete.title)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { pendingDelete = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = {
                        viewModel.deleteCalendarEvent(delete) { deleted ->
                            if (deleted || viewModel.noticeCode.value == "CALENDAR_CONFLICT") {
                                pendingDelete = null
                            }
                        }
                    },
                    enabled = !busy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun HomeTodoWidget(
    connected: Boolean,
    busy: Boolean,
    errorCode: String?,
    todos: cz.kuclab.hertzchat.network.agent.account.AccountTodos?,
    onRefresh: () -> Unit,
) {
    var selectedList by rememberSaveable { mutableStateOf("user") }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(HertzDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Text(
                text = stringResource(R.string.gerin_todos_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (!connected) {
                Text(
                    text = stringResource(R.string.gerin_home_widget_needs_account),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(R.string.gerin_todos_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GlassTextButton(
                    text = stringResource(R.string.gerin_todos_refresh),
                    onClick = onRefresh,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorCode != null) {
                    Text(
                        text = stringResource(R.string.gerin_feature_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (todos == null && busy) {
                    Text(
                        text = stringResource(R.string.gerin_feature_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (todos != null) {
                    TodoListSwitch(
                        selected = selectedList,
                        yoursLabel = stringResource(R.string.gerin_todos_yours),
                        gerinLabel = stringResource(R.string.gerin_todos_gerin),
                        onSelect = {
                            selectedList = it
                            completedExpanded = false
                        },
                    )
                    val list = selectedTodoList(todos, selectedList)
                    val visible = visibleTodoLists(list)
                    Text(
                        text = stringResource(R.string.gerin_todos_counts, list.openCount, list.doneCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (visible.open.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (list.items.isEmpty()) R.string.gerin_todos_empty_list
                                else R.string.gerin_todos_empty_open,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        visible.open.forEach { item -> TodoTaskRow(item = item, completed = false) }
                    }
                    if (visible.done.isNotEmpty()) {
                        CompletedToggle(
                            count = visible.done.size,
                            expanded = completedExpanded,
                            onToggle = { completedExpanded = !completedExpanded },
                        )
                        if (completedExpanded) {
                            visible.done.forEach { item -> TodoTaskRow(item = item, completed = true) }
                        }
                    }
                }
            }
        }
    }
}
