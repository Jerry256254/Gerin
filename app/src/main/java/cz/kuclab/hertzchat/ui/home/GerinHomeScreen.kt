package cz.kuclab.hertzchat.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import cz.kuclab.hertzchat.ui.assistant.agent.gerinMascotState
import cz.kuclab.hertzchat.ui.assistant.agent.parseCalendarEventSpan
import cz.kuclab.hertzchat.ui.assistant.agent.selectedTodoList
import cz.kuclab.hertzchat.ui.assistant.agent.visibleTodoLists
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GerinMascotState
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassCircleButton
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.theme.GerinPalette
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HomeTodoRowHeight = 40.dp
private val HomeTodoFooterReserve = 24.dp

@Composable
fun GerinHomeScreen(
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenFeature: (GerinFeature) -> Unit = {},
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
    val mascotState = gerinMascotState(
        connected = state.networkOnline && connected,
        hasLink = state.hasLink,
        phase = null,
        errorCode = state.errorCode,
        stopped = false,
        doneMessageVisible = false,
    )

    LaunchedEffect(lifecycleOwner, connected) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (connected) featureViewModel.loadHomeWidgets()
        }
    }
    LaunchedEffect(Unit) { onReady() }

    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GlassAmbientBackground()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = HertzDimensions.ScreenPadding)
                    .padding(top = HertzDimensions.GridMedium, bottom = HertzDimensions.GridLarge),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
            ) {
                HomeTopHeader(
                    mascotState = mascotState,
                    onOpenSettings = onOpenSettings,
                    onOpenAccount = onOpenAccount,
                )

                HomeCalendarWidget(
                    connected = connected,
                    viewModel = featureViewModel,
                    busy = calendarState.busy,
                    errorCode = calendarState.errorCode,
                    events = calendarState.data?.events.orEmpty(),
                    month = month,
                    onOpenAgenda = { onOpenFeature(GerinFeature.AGENDA) },
                    modifier = Modifier.fillMaxWidth(),
                )

                HomeTodoWidget(
                    connected = connected,
                    busy = todosState.busy,
                    errorCode = todosState.errorCode,
                    todos = todosState.data,
                    onOpenTodos = { onOpenFeature(GerinFeature.TODOS) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )

                GlassPillButton(
                    text = stringResource(R.string.gerin_home_open_chat),
                    onClick = onOpenChat,
                    modifier = Modifier.fillMaxWidth().height(HertzDimensions.ControlHeight),
                )
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    mascotState: GerinMascotState,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(HertzDimensions.BarHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            GerinContactAvatar(
                size = HertzDimensions.HomeGerinAvatarSize,
                contentDescription = null,
                state = mascotState,
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = HertzGlass.contentOnGlass(),
                maxLines = 1,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            GlassCircleButton(
                icon = HertzIcons.Settings,
                contentDescription = stringResource(R.string.settings_title),
                onClick = onOpenSettings,
                size = HertzDimensions.ControlVisualSize,
                visualSize = HertzDimensions.ControlVisualSize,
                iconSize = HertzDimensions.IconSize,
            )
            GlassCircleButton(
                icon = HertzIcons.Account,
                contentDescription = stringResource(R.string.gerin_home_account),
                onClick = onOpenAccount,
                size = HertzDimensions.ControlVisualSize,
                visualSize = HertzDimensions.ControlVisualSize,
                iconSize = HertzDimensions.IconSize,
            )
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
    onOpenAgenda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val today = LocalDate.now()
    var selectedDateState by remember { mutableStateOf<LocalDate?>(null) }
    var editorTarget by remember { mutableStateOf<CalendarEditorTarget?>(null) }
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
            modifier = Modifier.padding(HertzDimensions.GridLarge),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            if (!connected) {
                Text(
                    text = stringResource(R.string.gerin_home_widget_needs_account),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (errorCode != null) {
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
                            .clip(HertzShapes.Small)
                            .clickable(onClick = onOpenAgenda)
                            .padding(vertical = HertzDimensions.Grid),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = HertzGlass.contentOnGlass(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            imageVector = HertzIcons.ChevronRight,
                            contentDescription = stringResource(R.string.gerin_profile_open_calendar),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                        )
                    }
                    if (showTodayJump) {
                        Box(
                            modifier = Modifier
                                .height(HertzDimensions.IconSizeLarge)
                                .clip(HertzShapes.Small)
                                .clickable(enabled = !busy) {
                                    selectedDateState = today
                                    viewModel.changeAgendaMonth(YearMonth.from(today))
                                }
                                .padding(horizontal = HertzDimensions.GridMedium),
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
                        val target = YearMonth.from(date)
                        if (target != month) viewModel.changeAgendaMonth(target)
                    },
                )

                GlassDivider()

                val firstEvent = selectedEvents.firstOrNull()
                val dateLabel = remember(selectedDate, locale) {
                    selectedDate.format(DateTimeFormatter.ofPattern("d. MMM", locale))
                }
                val summary = when {
                    firstEvent != null -> buildString {
                        if (!firstEvent.time.isNullOrBlank()) {
                            append(firstEvent.time).append("  ")
                        }
                        append(firstEvent.title)
                    }
                    busy -> stringResource(R.string.gerin_feature_loading)
                    else -> stringResource(R.string.gerin_feature_empty)
                }
                val stripClickable = !busy && (firstEvent == null || !firstEvent.readOnly)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HertzShapes.Small)
                        .clickable(enabled = stripClickable) {
                            editorTarget = if (firstEvent != null && !firstEvent.readOnly) {
                                CalendarEditorTarget(event = firstEvent, date = firstEvent.date)
                            } else {
                                CalendarEditorTarget(event = null, date = selectedDate.toString())
                            }
                        }
                        .padding(vertical = HertzDimensions.Grid),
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
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (firstEvent != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (firstEvent != null) {
                            HertzGlass.contentOnGlass()
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedEvents.size > 1) {
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillRaised())
                                .padding(horizontal = HertzDimensions.GridMedium),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+${selectedEvents.size - 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HertzGlass.contentOnGlass(),
                                maxLines = 1,
                            )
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
                    if (saved || viewModel.noticeCode.value == "CALENDAR_CONFLICT") {
                        editorTarget = null
                    }
                }
            },
        )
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
            .clip(HertzShapes.Small)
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
    connected: Boolean,
    busy: Boolean,
    errorCode: String?,
    todos: AccountTodos?,
    onOpenTodos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedList by rememberSaveable { mutableStateOf("user") }
    val currentList = todos?.let { selectedTodoList(it, selectedList) }

    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(HertzDimensions.GridLarge),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(HertzDimensions.IconSizeLarge),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(HertzShapes.Small)
                        .clickable(enabled = connected, onClick = onOpenTodos)
                        .padding(vertical = HertzDimensions.Grid),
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
                    if (connected) {
                        Icon(
                            imageVector = HertzIcons.ChevronRight,
                            contentDescription = stringResource(R.string.gerin_profile_open_todos),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                        )
                    }
                }
                if (connected && todos != null) {
                    HomeTodoCompactSwitch(
                        selected = selectedList,
                        yoursLabel = stringResource(R.string.gerin_todos_yours),
                        gerinLabel = stringResource(R.string.gerin_todos_gerin),
                        onSelect = { selectedList = it },
                    )
                }
            }

            GlassDivider()

            if (!connected) {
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
                if (errorCode != null) {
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
                    if (visible.open.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(
                                    if (currentList.items.isEmpty()) R.string.gerin_todos_empty_list
                                    else R.string.gerin_todos_empty_open,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val slotHeight = HomeTodoRowHeight + HertzDimensions.Hairline
                            val fitAll = (maxHeight / slotHeight).toInt().coerceAtLeast(1)
                            val needsFooter = visible.open.size > fitAll
                            val maxRows = if (needsFooter) {
                                ((maxHeight - HomeTodoFooterReserve) / slotHeight)
                                    .toInt()
                                    .coerceAtLeast(1)
                            } else {
                                fitAll
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                visible.open.take(maxRows).forEachIndexed { index, item ->
                                    if (index > 0) GlassDivider()
                                    HomeTodoLine(item = item)
                                }
                                if (visible.open.size > maxRows) {
                                    GlassDivider()
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(HomeTodoFooterReserve),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.gerin_todos_counts,
                                                currentList.openCount,
                                                currentList.doneCount,
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
            .clip(HertzShapes.Small)
            .background(Color(GerinPalette.SurfaceLow))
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
            .clip(HertzShapes.Small)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = HertzDimensions.GridMedium),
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
private fun HomeTodoLine(item: AccountTodoItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HomeTodoRowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
    ) {
        Text(
            text = item.text.ifBlank { stringResource(R.string.gerin_todos_untitled) },
            style = MaterialTheme.typography.bodyMedium,
            color = HertzGlass.contentOnGlass(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!item.due.isNullOrBlank()) {
            Text(
                text = item.due,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
