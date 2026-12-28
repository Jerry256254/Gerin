package cz.kuclab.hertzchat.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeaturesViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.buildCalendarMonth
import cz.kuclab.hertzchat.ui.assistant.agent.defaultCalendarSelectedDate
import cz.kuclab.hertzchat.ui.assistant.agent.gerinMascotState
import cz.kuclab.hertzchat.ui.assistant.agent.parseCalendarEventSpan
import cz.kuclab.hertzchat.ui.assistant.agent.selectedTodoList
import cz.kuclab.hertzchat.ui.assistant.agent.visibleTodoLists
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GerinMascotState
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassCircleButton
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.theme.GerinPalette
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

private val HomeOuterHorizontal = 14.dp
private val HomeBlockSpacing = 10.dp
private val HomeCardHorizontal = 12.dp
private val HomeCardVertical = 10.dp
private val HomeTodoRowHeight = 36.dp
private val HomeTodoRowGap = 6.dp
private val HomeTodoFooterReserve = 20.dp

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
    val liveOnline = state.networkOnline && connected
    val mascotState = gerinMascotState(
        connected = liveOnline,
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

    val hazeState = remember { HazeState() }
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Haze source sits cleanly behind every floating glass pane so live
            // frosted blur refracts the obsidian-and-crimson optical field.
            GlassAmbientBackground(
                modifier = Modifier.haze(hazeState, HertzGlass.hazeStyle()),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = HomeOuterHorizontal)
                    .padding(top = HertzDimensions.Grid, bottom = HomeBlockSpacing),
                verticalArrangement = Arrangement.spacedBy(HomeBlockSpacing),
            ) {
                HomeTopStrip(
                    mascotState = mascotState,
                    online = liveOnline,
                    hazeState = hazeState,
                    onOpenSettings = onOpenSettings,
                    onOpenAccount = onOpenAccount,
                    onOpenChat = onOpenChat,
                )

                HomeCalendarWidget(
                    connected = connected,
                    viewModel = featureViewModel,
                    busy = calendarState.busy,
                    errorCode = calendarState.errorCode,
                    events = calendarState.data?.events.orEmpty(),
                    month = month,
                    hazeState = hazeState,
                    modifier = Modifier.fillMaxWidth(),
                )

                HomeTodoWidget(
                    connected = connected,
                    busy = todosState.busy,
                    errorCode = todosState.errorCode,
                    todos = todosState.data,
                    hazeState = hazeState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )

                GlassPillButton(
                    text = stringResource(R.string.gerin_home_open_chat),
                    icon = HertzIcons.Agent,
                    onClick = onOpenChat,
                    hazeState = hazeState,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeTopStrip(
    mascotState: GerinMascotState,
    online: Boolean,
    hazeState: HazeState,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenChat: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        GlassCircleButton(
            icon = HertzIcons.Settings,
            contentDescription = stringResource(R.string.settings_title),
            onClick = onOpenSettings,
            hazeState = hazeState,
            size = HertzDimensions.TouchTarget,
            visualSize = 42.dp,
            iconSize = HertzDimensions.IconSize,
        )

        GlassSurface(
            shape = HertzShapes.Pill,
            hazeState = hazeState,
            shadowElevation = HertzDimensions.FloatingElevation,
            onClick = onOpenChat,
            modifier = Modifier.height(42.dp),
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = 6.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GerinContactAvatar(
                    size = 30.dp,
                    contentDescription = null,
                    state = mascotState,
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HertzGlass.contentOnGlass(),
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            if (online) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            else Color.Transparent,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (online) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            ),
                    )
                }
            }
        }

        GlassCircleButton(
            icon = HertzIcons.Account,
            contentDescription = stringResource(R.string.gerin_home_account),
            onClick = onOpenAccount,
            hazeState = hazeState,
            size = HertzDimensions.TouchTarget,
            visualSize = 42.dp,
            iconSize = HertzDimensions.IconSize,
        )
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
    hazeState: HazeState,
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

    AppCard(
        modifier = modifier,
        hazeState = hazeState,
        shadowElevation = HertzDimensions.FloatingElevation,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = HomeCardHorizontal, vertical = HomeCardVertical),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.contentOnGlass(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (showTodayJump) {
                        GlassSurface(
                            shape = HertzShapes.Pill,
                            fill = HertzGlass.fillAccentTint(),
                            accentEdge = true,
                            shadowElevation = HertzDimensions.NoElevation,
                            onClick = {
                                selectedDateState = today
                                viewModel.changeAgendaMonth(YearMonth.from(today))
                            },
                            enabled = !busy,
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.gerin_calendar_today),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HertzGlass.accentText(),
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 10.dp),
                            )
                        }
                    }
                    CompactCalendarIconButton(
                        icon = HertzIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.gerin_calendar_previous_month),
                        enabled = !busy,
                        onClick = {
                            val target = month.minusMonths(1)
                            selectedDateState = defaultCalendarSelectedDate(target, today)
                            viewModel.changeAgendaMonth(target)
                        },
                    )
                    CompactCalendarIconButton(
                        icon = HertzIcons.ChevronRight,
                        contentDescription = stringResource(R.string.gerin_calendar_next_month),
                        enabled = !busy,
                        onClick = {
                            val target = month.plusMonths(1)
                            selectedDateState = defaultCalendarSelectedDate(target, today)
                            viewModel.changeAgendaMonth(target)
                        },
                    )
                    CompactCalendarIconButton(
                        icon = HertzIcons.Plus,
                        contentDescription = stringResource(R.string.gerin_calendar_add_event),
                        enabled = !busy,
                        accent = true,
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

                val firstEvent = selectedEvents.firstOrNull()
                val dateBadge = remember(selectedDate, locale) {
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
                GlassSurface(
                    shape = HertzShapes.CardInner,
                    fill = HertzGlass.fillRaised().copy(alpha = 0.70f),
                    shadowElevation = HertzDimensions.NoElevation,
                    onClick = if (stripClickable) {
                        {
                            editorTarget = if (firstEvent != null && !firstEvent.readOnly) {
                                CalendarEditorTarget(event = firstEvent, date = firstEvent.date)
                            } else {
                                CalendarEditorTarget(event = null, date = selectedDate.toString())
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth().height(34.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillAccentTint())
                                .border(
                                    HertzDimensions.Hairline,
                                    Color(GerinPalette.BorderAccent),
                                    HertzShapes.Pill,
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = dateBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HertzGlass.accentText(),
                                maxLines = 1,
                            )
                        }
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
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "+${selectedEvents.size - 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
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
                    if (saved || viewModel.noticeCode.value == "CALENDAR_CONFLICT") {
                        editorTarget = null
                    }
                }
            },
        )
    }
}

@Composable
private fun CompactCalendarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    accent: Boolean = false,
) {
    GlassSurface(
        shape = HertzShapes.Pill,
        fill = if (accent) HertzGlass.fillAccentTint() else HertzGlass.fillRaised().copy(alpha = 0.72f),
        accentEdge = accent && enabled,
        shadowElevation = HertzDimensions.NoElevation,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(30.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> HertzGlass.contentOnGlass().copy(alpha = 0.35f)
                accent -> HertzGlass.accentText()
                else -> HertzGlass.contentOnGlass()
            },
            modifier = Modifier.align(Alignment.Center).size(16.dp),
        )
    }
}

@Composable
private fun HomeTodoWidget(
    connected: Boolean,
    busy: Boolean,
    errorCode: String?,
    todos: AccountTodos?,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    var selectedList by rememberSaveable { mutableStateOf("user") }
    val currentList = todos?.let { selectedTodoList(it, selectedList) }

    AppCard(
        modifier = modifier,
        hazeState = hazeState,
        shadowElevation = HertzDimensions.FloatingElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = HomeCardHorizontal, vertical = HomeCardVertical),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(30.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.gerin_todos_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.contentOnGlass(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (currentList != null) {
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillAccentTint())
                                .border(
                                    HertzDimensions.Hairline,
                                    Color(GerinPalette.BorderAccent),
                                    HertzShapes.Pill,
                                )
                                .padding(horizontal = 7.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = currentList.openCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HertzGlass.accentText(),
                                maxLines = 1,
                            )
                        }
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
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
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
                        // Measure remaining height dynamically so tasks fill the card
                        // cleanly without scrolling or clipping on any phone size.
                        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val slotHeight = HomeTodoRowHeight + HomeTodoRowGap
                            val fitAll = ((maxHeight + HomeTodoRowGap) / slotHeight).toInt().coerceAtLeast(1)
                            val needsFooter = visible.open.size > fitAll
                            val maxRows = if (needsFooter) {
                                ((maxHeight - HomeTodoFooterReserve + HomeTodoRowGap) / slotHeight)
                                    .toInt()
                                    .coerceAtLeast(1)
                            } else {
                                fitAll
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(HomeTodoRowGap),
                            ) {
                                visible.open.take(maxRows).forEach { item ->
                                    HomeCompactTodoPill(item = item)
                                }
                                if (visible.open.size > maxRows) {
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
                                        modifier = Modifier.padding(horizontal = 4.dp),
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

@Composable
private fun HomeTodoCompactSwitch(
    selected: String,
    yoursLabel: String,
    gerinLabel: String,
    onSelect: (String) -> Unit,
) {
    GlassSurface(
        shape = HertzShapes.Pill,
        fill = Color(GerinPalette.SurfaceLow).copy(alpha = 0.80f),
        shadowElevation = HertzDimensions.NoElevation,
        modifier = Modifier.height(30.dp),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            HomeTodoSwitchPill(
                label = yoursLabel,
                selected = selected != "agent",
                onClick = { onSelect("user") },
            )
            HomeTodoSwitchPill(
                label = gerinLabel,
                selected = selected == "agent",
                onClick = { onSelect("agent") },
            )
        }
    }
}

@Composable
private fun HomeTodoSwitchPill(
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
            .height(26.dp)
            .clip(HertzShapes.Pill)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
private fun HomeCompactTodoPill(item: AccountTodoItem) {
    GlassSurface(
        shape = HertzShapes.CardInner,
        fill = HertzGlass.fillRaised().copy(alpha = 0.68f),
        shadowElevation = HertzDimensions.NoElevation,
        modifier = Modifier.fillMaxWidth().height(HomeTodoRowHeight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = item.text.ifBlank { stringResource(R.string.gerin_todos_untitled) },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = HertzGlass.contentOnGlass(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!item.due.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(HertzShapes.Pill)
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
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
    }
}
