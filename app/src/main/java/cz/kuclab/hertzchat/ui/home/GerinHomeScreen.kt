package cz.kuclab.hertzchat.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEvent
import cz.kuclab.hertzchat.network.agent.account.AccountTodoItem
import cz.kuclab.hertzchat.network.agent.account.AccountTodos
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarEditorTarget
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarEventEditorDialog
import cz.kuclab.hertzchat.ui.assistant.agent.CalendarMonthGrid
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeature
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeaturesViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.buildCalendarMonth
import cz.kuclab.hertzchat.ui.assistant.agent.defaultCalendarSelectedDate
import cz.kuclab.hertzchat.ui.assistant.agent.gerinActivePhase
import cz.kuclab.hertzchat.ui.assistant.agent.gerinActivityLabel
import cz.kuclab.hertzchat.ui.assistant.agent.gerinMascotState
import cz.kuclab.hertzchat.data.agent.currentStopJob
import cz.kuclab.hertzchat.ui.assistant.agent.parseCalendarEventSpan
import cz.kuclab.hertzchat.ui.assistant.agent.selectedTodoList
import cz.kuclab.hertzchat.ui.assistant.agent.toInput
import cz.kuclab.hertzchat.ui.assistant.agent.visibleTodoLists
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.GlassCircleButton
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private const val HOME_AUTO_REFRESH_MS = 20_000L

@Composable
fun GerinHomeScreen(
    onOpenSettings: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenFeature: (GerinFeature) -> Unit = {},
    agentViewModel: GerinAgentViewModel = hiltViewModel(),
    featureViewModel: GerinFeaturesViewModel = hiltViewModel(),
) {
    val state by agentViewModel.state.collectAsState()
    val currentProgress by agentViewModel.progress.collectAsState()
    val serverActivityLabel by agentViewModel.activityLabel.collectAsState()
    val serverActivityStep by agentViewModel.activityStep.collectAsState()
    val activityTools by agentViewModel.activityTools.collectAsState()
    val calendarState by featureViewModel.accountCalendarEvents.collectAsState()
    val todosState by featureViewModel.accountTodos.collectAsState()
    val month by featureViewModel.agendaMonth.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    // Stay signed in regardless of whether the Chat SSE stream is currently open.
    val signedIn = state.hasLink &&
        state.status != GerinAgentStatus.NOT_PAIRED &&
        state.status != GerinAgentStatus.REVOKED &&
        state.status != GerinAgentStatus.PAIRING
    val stopUnconfirmed = state.activeJobs.currentStopJob()?.stopUnconfirmed == true
    val effectiveActivityPhase = currentProgress?.phase
        ?: if (activityTools.any { it.value }) "using_tools" else null
    val activityPhase = gerinActivePhase(
        connected = state.networkOnline && state.status == GerinAgentStatus.CONNECTED,
        hasLink = state.hasLink,
        phase = effectiveActivityPhase,
        errorCode = state.errorCode,
        stopped = stopUnconfirmed,
    )
    val mascotState = gerinMascotState(
        connected = state.networkOnline && state.status == GerinAgentStatus.CONNECTED,
        hasLink = state.hasLink,
        phase = effectiveActivityPhase,
        errorCode = state.errorCode,
        stopped = stopUnconfirmed,
        doneMessageVisible = false,
    )
    val serverLabel = gerinActivityLabel(serverActivityLabel, currentProgress?.phase)
    val liveActivityLabel = when {
        serverLabel != null -> serverLabel
        activityPhase != null && !serverActivityStep.isNullOrBlank() -> serverActivityStep
        activityPhase == "thinking" -> stringResource(R.string.gerin_agent_activity_thinking)
        activityPhase == "using_tools" -> stringResource(R.string.gerin_agent_activity_using_tools)
        activityPhase == "done" -> stringResource(R.string.gerin_agent_activity_done)
        else -> null
    }
    val barTitle = if (liveActivityLabel == null) {
        stringResource(R.string.app_name)
    } else {
        stringResource(R.string.gerin_agent_activity_format, liveActivityLabel)
    }

    // Quiet continuous background refresh while Home is visible: cached data stays
    // permanently visible and silently updates whenever server state changes.
    LaunchedEffect(lifecycleOwner, signedIn) {
        if (!signedIn) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                featureViewModel.loadHomeWidgets(silentErrorIfCached = true)
                delay(HOME_AUTO_REFRESH_MS)
            }
        }
    }

    val hazeState = remember { HazeState() }
    Scaffold { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(hazeState, HertzGlass.hazeStyle()),
            ) {
                GlassAmbientBackground()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = HertzDimensions.ScreenPadding)
                        .padding(
                            top = HertzDimensions.BarContentTop + HertzDimensions.Grid,
                            bottom = HertzDimensions.ScreenPadding,
                        ),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                ) {
                    val showConnectionError = signedIn &&
                        (state.status == GerinAgentStatus.OFFLINE || state.status == GerinAgentStatus.SYNC_ERROR) &&
                        (!state.networkOnline || !state.errorCode.isNullOrBlank())
                    AnimatedVisibility(
                        visible = showConnectionError,
                        enter = expandVertically(HertzMotion.containerSpec()),
                        exit = shrinkVertically(HertzMotion.overlayExitSpec()),
                    ) {
                        HomeConnectionErrorBanner(
                            busy = state.busy,
                            detail = state.errorDetail?.takeIf { it.isNotBlank() }
                                ?: state.errorCode?.takeIf { it.isNotBlank() },
                            onRetry = {
                                agentViewModel.retrySync()
                                featureViewModel.loadHomeWidgets(silentErrorIfCached = true)
                            },
                        )
                    }

                    HomeCalendarWidget(
                        signedIn = signedIn,
                        viewModel = featureViewModel,
                        busy = calendarState.busy,
                        errorCode = calendarState.errorCode,
                        events = calendarState.data?.events.orEmpty(),
                        month = month,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    HomeTodoWidget(
                        signedIn = signedIn,
                        busy = todosState.busy,
                        errorCode = todosState.errorCode,
                        todos = todosState.data,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )

                    GlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        fill = MaterialTheme.colorScheme.primary,
                        showEdge = false,
                        onClick = onOpenChat,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.gerin_home_open_chat),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = HertzDimensions.GridXXLarge),
                        )
                    }
                }
            }

            // Unified 3-slot Home top bar: live animated Gerin mascot + live activity title
            // (both open Chat on tap) and Settings button on the right.
            GlassBar(
                title = barTitle,
                hazeState = hazeState,
                onTitleClick = onOpenChat,
                leading = {
                    GlassSurface(
                        shape = HertzShapes.Pill,
                        hazeState = hazeState,
                        onClick = onOpenChat,
                        modifier = Modifier.size(HertzDimensions.TouchTarget),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            GerinContactAvatar(
                                size = HertzDimensions.AvatarSizeSmall,
                                contentDescription = stringResource(R.string.gerin_home_open_chat),
                                state = mascotState,
                            )
                        }
                    }
                },
                actions = {
                    GlassCircleButton(
                        icon = HertzIcons.Settings,
                        contentDescription = stringResource(R.string.settings_profile_title),
                        onClick = onOpenSettings,
                        hazeState = hazeState,
                    )
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun HomeConnectionErrorBanner(
    busy: Boolean,
    detail: String?,
    onRetry: () -> Unit,
) {
    GlassSurface(
        shape = HertzShapes.CardInner,
        fill = HertzGlass.fill(),
        accentEdge = true,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.GridMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Icon(
                imageVector = HertzIcons.ErrorOutline,
                contentDescription = null,
                tint = HertzGlass.accentText(),
                modifier = Modifier.size(HertzDimensions.IconSizeSmall),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gerin_connection_error_banner),
                    style = MaterialTheme.typography.bodySmall,
                    color = HertzGlass.contentOnGlass(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (detail != null) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            GlassTextButton(
                text = stringResource(R.string.common_retry),
                onClick = onRetry,
                enabled = !busy,
            )
        }
    }
}

@Composable
private fun HomeCalendarWidget(
    signedIn: Boolean,
    viewModel: GerinFeaturesViewModel,
    busy: Boolean,
    errorCode: String?,
    events: List<AccountCalendarEvent>,
    month: YearMonth,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val today = LocalDate.now()
    var selectedDateState by remember { mutableStateOf<LocalDate?>(null) }
    var expandedEventId by remember { mutableStateOf<String?>(null) }
    var showAllEventsForDay by remember { mutableStateOf(false) }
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
    val monthTitle = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
            .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
    }
    val showTodayJump = month != YearMonth.from(today) || selectedDate != today

    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .padding(
                    start = HertzDimensions.CardPadding,
                    end = HertzDimensions.CardPadding,
                    top = HertzDimensions.GridLarge,
                    bottom = HertzDimensions.GridLarge,
                )
                .animateContentSize(HertzMotion.containerSpec()),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            if (!signedIn) {
                Text(
                    text = stringResource(R.string.gerin_home_widget_needs_account),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (errorCode != null && events.isEmpty()) {
                    Text(
                        text = stringResource(R.string.gerin_feature_error),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(HertzDimensions.IconSizeLarge),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = HertzDimensions.Grid),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = HertzGlass.contentOnGlass(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (showTodayJump) {
                        Box(
                            modifier = Modifier
                                .height(HertzDimensions.IconSizeLarge)
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillAccentTint())
                                .clickable(enabled = !busy) {
                                    selectedDateState = today
                                    expandedEventId = null
                                    viewModel.changeAgendaMonth(YearMonth.from(today))
                                }
                                .padding(horizontal = HertzDimensions.GridLarge),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.gerin_calendar_today),
                                style = MaterialTheme.typography.labelMedium,
                                color = HertzGlass.accentText(),
                                maxLines = 1,
                            )
                        }
                    }
                    CompactCalendarAction(
                        icon = HertzIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.gerin_calendar_previous_month),
                        enabled = !busy,
                        onClick = {
                            val target = month.minusMonths(1)
                            selectedDateState = defaultCalendarSelectedDate(target, today)
                            expandedEventId = null
                            viewModel.changeAgendaMonth(target)
                        },
                    )
                    CompactCalendarAction(
                        icon = HertzIcons.ChevronRight,
                        contentDescription = stringResource(R.string.gerin_calendar_next_month),
                        enabled = !busy,
                        onClick = {
                            val target = month.plusMonths(1)
                            selectedDateState = defaultCalendarSelectedDate(target, today)
                            expandedEventId = null
                            viewModel.changeAgendaMonth(target)
                        },
                    )
                    CompactCalendarAction(
                        icon = HertzIcons.Plus,
                        contentDescription = stringResource(R.string.gerin_calendar_add_event),
                        enabled = !busy,
                        onClick = {
                            editorTarget = CalendarEditorTarget(event = null, date = selectedDate.toString())
                        },
                    )
                }

                CalendarMonthGrid(
                    model = monthModel,
                    locale = locale,
                    busy = busy,
                    compact = true,
                    onDateClick = { date ->
                        selectedDateState = date
                        expandedEventId = null
                        showAllEventsForDay = false
                        val target = YearMonth.from(date)
                        if (target != month) viewModel.changeAgendaMonth(target)
                    },
                )

                GlassDivider()

                val dateLabel = remember(selectedDate, locale) {
                    selectedDate.format(DateTimeFormatter.ofPattern("d. MMM", locale))
                }
                if (selectedEvents.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HertzShapes.Small)
                            .clickable(enabled = !busy) {
                                editorTarget = CalendarEditorTarget(event = null, date = selectedDate.toString())
                            }
                            .padding(vertical = HertzDimensions.NoSpace),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = if (busy) {
                                stringResource(R.string.gerin_feature_loading)
                            } else {
                                stringResource(R.string.gerin_feature_empty)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    val visibleEvents = if (showAllEventsForDay) selectedEvents else selectedEvents.take(3)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        visibleEvents.forEachIndexed { index, event ->
                            if (index > 0) GlassDivider()
                            val expanded = expandedEventId == event.id
                            HomeExpandableCalendarEvent(
                                event = event,
                                dateLabel = if (index == 0) dateLabel else null,
                                expanded = expanded,
                                busy = busy,
                                onToggleExpand = {
                                    expandedEventId = if (expanded) null else event.id
                                },
                                onEdit = {
                                    if (!event.readOnly) {
                                        editorTarget = CalendarEditorTarget(event = event, date = event.date)
                                    }
                                },
                                onToggleDone = {
                                    if (!event.readOnly) {
                                        viewModel.updateCalendarEvent(event, event.toInput(done = !event.done))
                                    }
                                },
                                onDelete = {
                                    if (!event.readOnly) pendingDelete = event
                                },
                            )
                        }
                        if (selectedEvents.size > 3) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HertzShapes.Small)
                                    .clickable { showAllEventsForDay = !showAllEventsForDay }
                                    .padding(top = HertzDimensions.Grid),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (showAllEventsForDay) {
                                        stringResource(R.string.gerin_todos_collapse_note)
                                    } else {
                                        "+${selectedEvents.size - 3}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HertzGlass.accentText(),
                                )
                                Icon(
                                    imageVector = HertzIcons.ScrollDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(HertzDimensions.IconSizeSmall)
                                        .rotate(if (showAllEventsForDay) 180f else 0f),
                                )
                            }
                        }
                    }
                }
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
                    if (saved || viewModel.noticeCode.value in setOf("CALENDAR_CONFLICT", "CALENDAR_READ_ONLY")) {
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
                            if (deleted || viewModel.noticeCode.value in setOf("CALENDAR_CONFLICT", "CALENDAR_READ_ONLY")) {
                                pendingDelete = null
                                if (expandedEventId == delete.id) expandedEventId = null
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
private fun HomeExpandableCalendarEvent(
    event: AccountCalendarEvent,
    dateLabel: String?,
    expanded: Boolean,
    busy: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "homeEventExpand",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HertzShapes.Small)
                .clickable(onClick = onToggleExpand)
                .padding(vertical = HertzDimensions.Grid),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            if (dateLabel != null) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (!event.time.isNullOrBlank()) {
                Text(
                    text = event.time,
                    style = MaterialTheme.typography.labelMedium,
                    color = HertzGlass.accentText(),
                    maxLines = 1,
                )
            }
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (event.done) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    HertzGlass.contentOnGlass()
                },
                maxLines = if (expanded) 3 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = HertzIcons.ScrollDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(HertzDimensions.IconSizeSmall).rotate(rotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(HertzMotion.containerSpec()),
            exit = shrinkVertically(HertzMotion.overlayExitSpec()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.Grid),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
            ) {
                Text(
                    text = buildString {
                        append(event.date)
                        if (event.endDate != null && event.endDate != event.date) append(" – ${event.endDate}")
                        if (event.time != null) {
                            append(" · ${event.time}")
                            if (event.endTime != null) append("–${event.endTime}")
                        } else {
                            append(" · ").append(stringResource(R.string.gerin_calendar_all_day))
                        }
                        if (event.isFromTodo) {
                            append(" · ").append(stringResource(R.string.gerin_calendar_from_todo))
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = HertzGlass.accentText(),
                )
                val notes = (event.notes ?: event.description)?.trim().orEmpty()
                if (notes.isNotEmpty()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (event.readOnly) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HertzDimensions.Grid),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Icon(
                            imageVector = HertzIcons.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.gerin_calendar_read_only),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.Grid),
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        GlassPillButton(
                            text = stringResource(R.string.gerin_feature_edit),
                            onClick = onEdit,
                            enabled = !busy,
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                        GlassTextButton(
                            text = stringResource(
                                if (event.done) R.string.gerin_calendar_reopen else R.string.gerin_calendar_mark_done,
                            ),
                            onClick = onToggleDone,
                            enabled = !busy,
                        )
                        GlassTextButton(
                            text = stringResource(R.string.common_delete),
                            onClick = onDelete,
                            enabled = !busy,
                            destructive = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCalendarAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(HertzDimensions.IconSizeLarge)
            .clip(HertzShapes.Pill)
            .background(HertzGlass.fillRaised())
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) HertzGlass.contentOnGlass() else HertzGlass.contentOnGlass().copy(alpha = 0.38f),
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
    }
}

@Composable
private fun HomeTodoWidget(
    signedIn: Boolean,
    busy: Boolean,
    errorCode: String?,
    todos: AccountTodos?,
    modifier: Modifier = Modifier,
) {
    var selectedList by rememberSaveable { mutableStateOf("user") }
    var expandedTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    val currentList = todos?.let { selectedTodoList(it, selectedList) }

    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(HertzDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(HertzDimensions.IconSizeLarge),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Text(
                        text = stringResource(R.string.gerin_todos_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = HertzGlass.contentOnGlass(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (currentList != null) {
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillRaised())
                                .padding(horizontal = HertzDimensions.GridMedium),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = currentList.openCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (signedIn && todos != null) {
                    HomeTodoCompactSwitch(
                        selected = selectedList,
                        yoursLabel = stringResource(R.string.gerin_todos_yours),
                        gerinLabel = stringResource(R.string.gerin_todos_gerin),
                        onSelect = {
                            selectedList = it
                            expandedTaskId = null
                            showCompleted = false
                        },
                    )
                }
            }

            GlassDivider()

            if (!signedIn) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(R.string.gerin_home_widget_needs_account),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                if (errorCode != null && todos == null) {
                    Text(
                        text = stringResource(R.string.gerin_feature_error),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (todos == null && busy) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        AtomSpinner(
                            color = MaterialTheme.colorScheme.primary,
                            size = HertzDimensions.IconSizeSmall,
                        )
                        Text(
                            text = stringResource(R.string.gerin_feature_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (currentList != null) {
                    val visible = visibleTodoLists(currentList)
                    if (visible.open.isEmpty() && visible.done.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(R.string.gerin_todos_empty_list),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            if (visible.open.isEmpty()) {
                                item(key = "open-empty") {
                                    Text(
                                        text = stringResource(R.string.gerin_todos_empty_open),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = HertzDimensions.GridMedium),
                                    )
                                }
                            } else {
                                itemsIndexed(
                                    items = visible.open,
                                    key = { _, item -> "open-${currentList.id}-${item.id}" },
                                ) { index, item ->
                                    if (index > 0) GlassDivider()
                                    val expanded = expandedTaskId == item.id
                                    HomeExpandableTodoRow(
                                        item = item,
                                        completed = false,
                                        expanded = expanded,
                                        onToggle = {
                                            expandedTaskId = if (expanded) null else item.id
                                        },
                                    )
                                }
                            }
                            if (visible.done.isNotEmpty()) {
                                item(key = "done-toggle") {
                                    GlassDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(HertzShapes.Small)
                                            .clickable { showCompleted = !showCompleted }
                                            .padding(vertical = HertzDimensions.GridMedium),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (showCompleted) R.string.gerin_todos_hide_done
                                                else R.string.gerin_todos_show_done,
                                                visible.done.size,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        val chevronRotation by animateFloatAsState(
                                            targetValue = if (showCompleted) 180f else 0f,
                                            animationSpec = HertzMotion.microSpec(),
                                            label = "homeDoneToggle",
                                        )
                                        Icon(
                                            imageVector = HertzIcons.ScrollDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(HertzDimensions.IconSizeSmall)
                                                .rotate(chevronRotation),
                                        )
                                    }
                                }
                                if (showCompleted) {
                                    itemsIndexed(
                                        items = visible.done,
                                        key = { _, item -> "done-${currentList.id}-${item.id}" },
                                    ) { _, item ->
                                        GlassDivider()
                                        val expanded = expandedTaskId == item.id
                                        HomeExpandableTodoRow(
                                            item = item,
                                            completed = true,
                                            expanded = expanded,
                                            onToggle = {
                                                expandedTaskId = if (expanded) null else item.id
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTodoCompactSwitch(
    selected: String,
    yoursLabel: String,
    gerinLabel: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .height(HertzDimensions.IconSizeLarge)
            .clip(HertzShapes.Pill)
            .background(HertzGlass.fillRaised())
            .padding(HertzDimensions.Grid),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
    ) {
        HomeTodoSwitchSegment(
            label = yoursLabel,
            selected = selected != "agent",
            onClick = { onSelect("user") },
        )
        HomeTodoSwitchSegment(
            label = gerinLabel,
            selected = selected == "agent",
            onClick = { onSelect("agent") },
        )
    }
}

@Composable
private fun HomeTodoSwitchSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = HertzMotion.microSpec(),
        label = "homeTodoSwitchBg",
    )
    Box(
        modifier = Modifier
            .height(HertzDimensions.IconSizeMedium)
            .clip(HertzShapes.Pill)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = HertzDimensions.GridLarge),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeExpandableTodoRow(
    item: AccountTodoItem,
    completed: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val note = item.note?.trim().orEmpty()
    val hasDetails = note.isNotEmpty() || !item.due.isNullOrBlank() || item.text.length > 42
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "homeTodoExpand",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onToggle)
            .animateContentSize(HertzMotion.containerSpec())
            .padding(vertical = HertzDimensions.GridMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Text(
                text = item.text.ifBlank { stringResource(R.string.gerin_todos_untitled) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (completed) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    HertzGlass.contentOnGlass()
                },
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!expanded && !item.due.isNullOrBlank()) {
                Text(
                    text = item.due,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (hasDetails) {
                Icon(
                    imageVector = HertzIcons.ScrollDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(HertzDimensions.IconSizeSmall).rotate(rotation),
                )
            }
        }
        AnimatedVisibility(
            visible = expanded && (note.isNotEmpty() || !item.due.isNullOrBlank()),
            enter = expandVertically(HertzMotion.containerSpec()),
            exit = shrinkVertically(HertzMotion.overlayExitSpec()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.GridMedium),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
            ) {
                if (!item.due.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.gerin_todos_due, item.due),
                        style = MaterialTheme.typography.labelMedium,
                        color = HertzGlass.accentText(),
                    )
                }
                if (note.isNotEmpty()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
