package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEvent
import cz.kuclab.hertzchat.network.agent.account.AccountCalendarEventInput
import cz.kuclab.hertzchat.network.agent.account.isValidCalendarEventInput
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.GlassCircleButton
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.GlassSwitch
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzTextField
import cz.kuclab.hertzchat.ui.common.softScrollFade
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun CalendarAgendaFeature(
    viewModel: GerinFeaturesViewModel,
    onBack: () -> Unit,
) {
    val noticeCode by viewModel.noticeCode.collectAsState()
    CalendarAgendaFeature(
        viewModel = viewModel,
        noticeCode = noticeCode,
        onBack = onBack,
    )
}

@Composable
internal fun CalendarAgendaFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountCalendarEvents.collectAsState()
    val month by viewModel.agendaMonth.collectAsState()
    val locale = Locale.getDefault()
    val today = LocalDate.now()
    var selectedDateState by remember { mutableStateOf<LocalDate?>(null) }
    var editorTarget by remember { mutableStateOf<CalendarEditorTarget?>(null) }
    var pendingDelete by remember { mutableStateOf<AccountCalendarEvent?>(null) }
    val events = state.data?.events.orEmpty()
    val selectedDate = selectedDateState?.takeIf { date -> YearMonth.from(date) == month }
        ?: defaultCalendarSelectedDate(month, today)
    val eventsWithSpans = remember(events) {
        events.map { event -> event to parseCalendarEventSpan(event.date, event.endDate) }
    }
    val eventSpans = remember(eventsWithSpans) { eventsWithSpans.mapNotNull { it.second } }
    val monthModel = remember(month, locale, today, selectedDate, eventSpans) {
        buildCalendarMonth(
            month = month,
            locale = locale,
            today = today,
            selectedDate = selectedDate,
            eventSpans = eventSpans,
        )
    }
    val selectedEvents = remember(eventsWithSpans, selectedDate) {
        eventsWithSpans
            .filter { (_, span) -> span?.includes(selectedDate) == true }
            .map { it.first }
    }
    val errorCode = state.errorCode

    FeaturePage(
        title = stringResource(R.string.gerin_profile_open_calendar),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && state.data == null,
        errorCode = errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "calendar_card") {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HertzDimensions.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    CalendarMonthControls(
                        month = month,
                        locale = locale,
                        busy = state.busy,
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
                    )
                    CalendarMonthGrid(
                        model = monthModel,
                        locale = locale,
                        busy = state.busy,
                        onDateClick = { date ->
                            selectedDateState = date
                            val target = YearMonth.from(date)
                            if (target != month) viewModel.changeAgendaMonth(target)
                        },
                    )
                }
            }
        }
        item(key = "selected_events_card") {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HertzDimensions.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Text(
                        text = selectedDate.format(
                            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
                        ).replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.contentOnGlass(),
                    )
                    if (selectedEvents.isEmpty() && !state.busy) {
                        Text(
                            text = stringResource(R.string.gerin_feature_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            selectedEvents.forEachIndexed { index, event ->
                                if (index > 0) GlassDivider()
                                CalendarEventRow(
                                    event = event,
                                    busy = state.busy,
                                    onEdit = {
                                        if (!event.readOnly) {
                                            editorTarget = CalendarEditorTarget(event, event.date)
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
                        }
                    }
                    GlassPillButton(
                        text = stringResource(R.string.gerin_calendar_add_event),
                        icon = HertzIcons.Plus,
                        onClick = {
                            editorTarget = CalendarEditorTarget(event = null, date = selectedDate.toString())
                        },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    val target = editorTarget
    if (target != null) {
        CalendarEventEditorDialog(
            target = target,
            busy = state.busy,
            onDismiss = { editorTarget = null },
            onCreate = { input ->
                viewModel.createCalendarEvent(input) { saved ->
                    if (saved) editorTarget = null
                }
            },
            onUpdate = { event, input ->
                viewModel.updateCalendarEvent(event, input) { saved ->
                    if (saved || viewModel.noticeCode.value in setOf("CALENDAR_CONFLICT", "CALENDAR_READ_ONLY")) {
                        // Never retry an editor holding a stale or read-only event.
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
                            }
                        }
                    },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
internal fun CalendarMonthControls(
    month: YearMonth,
    locale: Locale,
    busy: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
        ) {
            GlassCircleButton(
                icon = HertzIcons.ChevronLeft,
                contentDescription = stringResource(R.string.gerin_calendar_previous_month),
                onClick = onPrevious,
                enabled = !busy,
                visualSize = HertzDimensions.ControlVisualSize,
            )
            val monthLabel = remember(month, locale) {
                month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
                    .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
            }
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HertzGlass.contentOnGlass(),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            GlassCircleButton(
                icon = HertzIcons.ChevronRight,
                contentDescription = stringResource(R.string.gerin_calendar_next_month),
                onClick = onNext,
                enabled = !busy,
                visualSize = HertzDimensions.ControlVisualSize,
            )
        }
        if (!compact) {
            GlassTextButton(
                text = stringResource(R.string.gerin_calendar_today),
                onClick = onToday,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.Grid),
            )
        }
    }
}

@Composable
internal fun CalendarMonthGrid(
    model: CalendarMonthModel,
    locale: Locale,
    busy: Boolean,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val cellMin = if (compact) HertzDimensions.HomeCalendarDayCell else HertzDimensions.CalendarDayCellMinHeight
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
    ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compact) HertzDimensions.IconSizeSmall else HertzDimensions.CalendarWeekdayMinHeight),
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                model.weekdays.forEach { day ->
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            model.cells.chunked(CALENDAR_DAYS_PER_WEEK).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                ) {
                    week.forEach { cell ->
                        CalendarDayCell(
                            cell = cell,
                            locale = locale,
                            busy = busy,
                            onClick = { onDateClick(cell.date) },
                            compact = compact,
                            cellMin = cellMin,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
    }
}

@Composable
private fun CalendarDayCell(
    cell: CalendarDayCell,
    locale: Locale,
    busy: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false,
    cellMin: androidx.compose.ui.unit.Dp = HertzDimensions.CalendarDayCellMinHeight,
    modifier: Modifier = Modifier,
) {
    val selected = cell.isSelected
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        cell.isToday -> HertzGlass.accentText()
        !cell.isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        else -> HertzGlass.contentOnGlass()
    }
    val dotColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        !cell.isCurrentMonth -> contentColor
        else -> MaterialTheme.colorScheme.primary
    }
    val dateDescription = remember(cell.date, locale) {
        cell.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    }
    val todayRing = if (!selected && cell.isToday) {
        Modifier.border(
            width = HertzDimensions.Hairline,
            color = MaterialTheme.colorScheme.primary,
            shape = HertzShapes.Small,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .heightIn(min = cellMin)
            .clip(HertzShapes.Small)
            .background(
                when {
                    selected -> MaterialTheme.colorScheme.primary
                    else -> Color.Transparent
                },
            )
            .then(todayRing)
            .semantics { contentDescription = dateDescription }
            .clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(vertical = if (compact) HertzDimensions.NoSpace else HertzDimensions.Grid),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected || cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
            )
            if (compact) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.dp)
                        .clip(HertzShapes.Pill)
                        .background(if (cell.eventCount > 0) dotColor else Color.Transparent),
                )
            } else {
                Row(
                    modifier = Modifier
                        .padding(top = HertzDimensions.Grid)
                        .height(HertzDimensions.CalendarEventDotAreaHeight),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.CalendarEventDotGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(minOf(cell.eventCount, HertzDimensions.CalendarMaxEventDots)) {
                        Box(
                            Modifier
                                .size(HertzDimensions.CalendarEventDotSize)
                                .clip(HertzShapes.Pill)
                                .background(dotColor),
                        )
                    }
                }
            }
        }
    }
}

internal data class CalendarEditorTarget(
    val event: AccountCalendarEvent?,
    val date: String,
)

@Composable
internal fun CalendarEventRow(
    event: AccountCalendarEvent,
    busy: Boolean,
    onEdit: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember(event.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "calendarEventExpand",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HertzShapes.Small)
                .clickable { expanded = !expanded }
                .padding(vertical = HertzDimensions.GridLarge),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (expanded) 4 else 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (event.done) MaterialTheme.colorScheme.onSurfaceVariant else HertzGlass.contentOnGlass(),
                )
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
                    style = MaterialTheme.typography.bodySmall,
                    color = HertzGlass.accentText(),
                    modifier = Modifier.padding(top = HertzDimensions.Grid),
                )
            }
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
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = HertzDimensions.GridMedium)) {
                val notes = event.notes ?: event.description
                if (!notes.isNullOrBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = HertzDimensions.GridMedium),
                    )
                }
                if (event.readOnly) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                        verticalAlignment = Alignment.CenterVertically,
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
internal fun CalendarEventEditorDialog(
    target: CalendarEditorTarget,
    busy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (AccountCalendarEventInput) -> Unit,
    onUpdate: (AccountCalendarEvent, AccountCalendarEventInput) -> Unit,
) {
    val event = target.event
    if (event?.readOnly == true) {
        LaunchedEffect(event.id) { onDismiss() }
        return
    }
    val locale = Locale.getDefault()
    val today = remember { LocalDate.now() }
    val initialStart = remember(target) {
        parseIsoCalendarDateOrNull(event?.date ?: target.date) ?: today
    }
    val initialEnd = remember(target, initialStart) {
        parseIsoCalendarDateOrNull(event?.endDate)?.takeIf { it.isAfter(initialStart) }
    }
    var title by remember(target) { mutableStateOf(event?.title.orEmpty()) }
    var notes by remember(target) { mutableStateOf((event?.notes ?: event?.description).orEmpty()) }
    var dateRange by remember(target) {
        mutableStateOf(CalendarDateRangeSelection(start = initialStart, end = initialEnd))
    }
    var visibleMonth by remember(target) { mutableStateOf(YearMonth.from(initialStart)) }
    var allDay by remember(target) { mutableStateOf(event?.time.isNullOrBlank()) }
    var startTime by remember(target) { mutableStateOf(event?.time?.takeIf { it.isNotBlank() } ?: "09:00") }
    var endTime by remember(target) { mutableStateOf(event?.endTime?.takeIf { it.isNotBlank() } ?: "10:00") }
    var pickingTimeField by remember(target) { mutableStateOf<CalendarTimeField?>(null) }
    val timeZone = remember(target) { event?.timeZone ?: ZoneId.systemDefault().id }

    val effectiveTime = if (allDay) null else startTime
    val effectiveEndTime = if (allDay) null else endTime.ifBlank { null }
    val input = AccountCalendarEventInput(
        title = title.trim(),
        date = dateRange.start.toString(),
        endDate = dateRange.end?.toString(),
        time = effectiveTime,
        endTime = effectiveEndTime,
        timeZone = timeZone,
        notes = notes.trim().ifBlank { null },
        done = event?.done == true,
    )
    val valid = isValidCalendarEventInput(input)

    HertzAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (event == null) R.string.gerin_calendar_add_event else R.string.gerin_calendar_edit_event,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = HertzDimensions.CalendarEditorMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .softScrollFade(),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
            ) {
                HertzTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.gerin_calendar_event_title)) },
                    singleLine = true,
                    enabled = !busy,
                )
                HertzTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.gerin_calendar_event_description)) },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    enabled = !busy,
                )

                // Interactive single-day or start–end range calendar picker
                CalendarRangePickerCard(
                    month = visibleMonth,
                    selection = dateRange,
                    today = today,
                    locale = locale,
                    enabled = !busy,
                    onPreviousMonth = { visibleMonth = visibleMonth.minusMonths(1) },
                    onNextMonth = { visibleMonth = visibleMonth.plusMonths(1) },
                    onDateTap = { tapped ->
                        dateRange = selectCalendarDateRange(dateRange, tapped)
                        val tappedMonth = YearMonth.from(tapped)
                        if (tappedMonth != visibleMonth) visibleMonth = tappedMonth
                    },
                )

                // All-day toggle + Od/Do time pickers (no "Hotovo" field in editor)
                GlassSurface(
                    shape = HertzShapes.CardInner,
                    fill = HertzGlass.fill(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HertzDimensions.GridLarge),
                        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.gerin_calendar_all_day_label),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = HertzGlass.contentOnGlass(),
                                modifier = Modifier.weight(1f),
                            )
                            GlassSwitch(
                                checked = allDay,
                                onCheckedChange = { checked ->
                                    allDay = checked
                                    if (!checked) {
                                        if (parseCalendarTimeMinutes(startTime) == null) startTime = "09:00"
                                        if (parseCalendarTimeMinutes(endTime) == null) endTime = "10:00"
                                    }
                                },
                                enabled = !busy,
                                contentDescription = stringResource(R.string.gerin_calendar_all_day_label),
                            )
                        }
                        AnimatedVisibility(
                            visible = !allDay,
                            enter = expandVertically(HertzMotion.containerSpec()),
                            exit = shrinkVertically(HertzMotion.overlayExitSpec()),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                            ) {
                                CalendarTimeChip(
                                    label = stringResource(R.string.gerin_calendar_time_from),
                                    value = startTime,
                                    enabled = !busy,
                                    onClick = { pickingTimeField = CalendarTimeField.START },
                                    modifier = Modifier.weight(1f),
                                )
                                CalendarTimeChip(
                                    label = stringResource(R.string.gerin_calendar_time_to),
                                    value = endTime,
                                    enabled = !busy,
                                    onClick = { pickingTimeField = CalendarTimeField.END },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (!valid && title.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.gerin_calendar_invalid),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            GlassTextButton(stringResource(R.string.common_cancel), onClick = onDismiss, enabled = !busy)
        },
        confirmButton = {
            GlassPillButton(
                text = stringResource(R.string.common_save),
                onClick = {
                    if (event == null) onCreate(input) else onUpdate(event, input)
                },
                enabled = !busy && valid,
            )
        },
    )

    val timeField = pickingTimeField
    if (timeField != null) {
        val currentMinutes = parseCalendarTimeMinutes(
            if (timeField == CalendarTimeField.START) startTime else endTime,
        ) ?: (9 * 60)
        CalendarTimePickerDialog(
            title = stringResource(
                if (timeField == CalendarTimeField.START) {
                    R.string.gerin_calendar_time_from
                } else {
                    R.string.gerin_calendar_time_to
                },
            ),
            initialMinutes = currentMinutes,
            onDismiss = { pickingTimeField = null },
            onConfirm = { pickedMinutes ->
                val formatted = formatCalendarTimeMinutes(pickedMinutes)
                if (timeField == CalendarTimeField.START) {
                    startTime = formatted
                    val endMin = parseCalendarTimeMinutes(endTime)
                    if (dateRange.end == null && (endMin == null || endMin <= pickedMinutes)) {
                        endTime = formatCalendarTimeMinutes((pickedMinutes + 60).coerceAtMost(23 * 60 + 59))
                    }
                } else {
                    endTime = formatted
                }
                pickingTimeField = null
            },
        )
    }
}

private enum class CalendarTimeField { START, END }

@Composable
private fun CalendarTimeChip(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        shape = HertzShapes.Small,
        fill = HertzGlass.fillRaised(),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.GridMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = HertzGlass.accentText(),
            )
        }
    }
}

@Composable
private fun CalendarRangePickerCard(
    month: YearMonth,
    selection: CalendarDateRangeSelection,
    today: LocalDate,
    locale: Locale,
    enabled: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDateTap: (LocalDate) -> Unit,
) {
    val monthModel = remember(month, locale, today) {
        buildCalendarMonth(month = month, locale = locale, today = today)
    }
    val monthLabel = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
            .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
    }
    val rangeSummary = remember(selection, locale) {
        val shortFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        if (selection.end == null) {
            selection.start.format(shortFmt)
        } else {
            "${selection.start.format(shortFmt)} – ${selection.end.format(shortFmt)}"
        }
    }

    GlassSurface(
        shape = HertzShapes.CardInner,
        fill = HertzGlass.fill(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.GridLarge),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
            ) {
                Box(
                    modifier = Modifier
                        .size(HertzDimensions.IconSizeLarge)
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillRaised())
                        .clickable(enabled = enabled, onClick = onPreviousMonth),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HertzIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.gerin_calendar_previous_month),
                        tint = HertzGlass.contentOnGlass(),
                        modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                    )
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = HertzGlass.contentOnGlass(),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(HertzDimensions.IconSizeLarge)
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillRaised())
                        .clickable(enabled = enabled, onClick = onNextMonth),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HertzIcons.ChevronRight,
                        contentDescription = stringResource(R.string.gerin_calendar_next_month),
                        tint = HertzGlass.contentOnGlass(),
                        modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                    )
                }
            }

            // Selected date / range summary pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HertzShapes.Small)
                    .background(HertzGlass.fillAccentTint())
                    .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.Grid),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = rangeSummary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HertzGlass.contentOnGlass(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = stringResource(R.string.gerin_calendar_select_dates_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Weekday header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
            ) {
                monthModel.weekdays.forEach { day ->
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Interactive 6-week grid supporting single-day and range highlighting
            monthModel.cells.chunked(CALENDAR_DAYS_PER_WEEK).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                ) {
                    week.forEach { cell ->
                        val isEndpoint = selection.isEndpoint(cell.date)
                        val isInRange = selection.isInBetween(cell.date)
                        val cellBg = when {
                            isEndpoint -> MaterialTheme.colorScheme.primary
                            isInRange -> HertzGlass.fillAccentTint()
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            isEndpoint -> MaterialTheme.colorScheme.onPrimary
                            isInRange -> HertzGlass.contentOnGlass()
                            cell.isToday -> HertzGlass.accentText()
                            !cell.isCurrentMonth -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            else -> HertzGlass.contentOnGlass()
                        }
                        val todayRing = if (!isEndpoint && cell.isToday) {
                            Modifier.border(
                                width = HertzDimensions.Hairline,
                                color = MaterialTheme.colorScheme.primary,
                                shape = HertzShapes.Small,
                            )
                        } else {
                            Modifier
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(HertzShapes.Small)
                                .background(cellBg)
                                .then(todayRing)
                                .clickable(enabled = enabled) { onDateTap(cell.date) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cell.date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isEndpoint || cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
                                color = textColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var hour by remember(initialMinutes) { mutableStateOf((initialMinutes / 60).coerceIn(0, 23)) }
    var minute by remember(initialMinutes) { mutableStateOf((initialMinutes % 60).coerceIn(0, 59)) }

    HertzAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$title · ${stringResource(R.string.gerin_calendar_pick_time_title)}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
            ) {
                // Live readout + fine ±1 min buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HertzShapes.CardInner)
                        .background(HertzGlass.fillRaised())
                        .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.GridMedium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(HertzDimensions.IconSizeLarge)
                            .clip(HertzShapes.Pill)
                            .background(HertzGlass.fill())
                            .clickable {
                                val next = (hour * 60 + minute - 1 + 1440) % 1440
                                hour = next / 60
                                minute = next % 60
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("−", style = MaterialTheme.typography.titleMedium, color = HertzGlass.contentOnGlass())
                    }
                    Text(
                        text = formatCalendarTimeMinutes(hour * 60 + minute),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.accentText(),
                    )
                    Box(
                        modifier = Modifier
                            .size(HertzDimensions.IconSizeLarge)
                            .clip(HertzShapes.Pill)
                            .background(HertzGlass.fill())
                            .clickable {
                                val next = (hour * 60 + minute + 1) % 1440
                                hour = next / 60
                                minute = next % 60
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+", style = MaterialTheme.typography.titleMedium, color = HertzGlass.contentOnGlass())
                    }
                }

                // Hours 00..23 (6 x 4)
                Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid)) {
                    (0..23).chunked(6).forEach { rowHours ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                        ) {
                            rowHours.forEach { h ->
                                val selected = h == hour
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(HertzShapes.Small)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else HertzGlass.fill(),
                                        )
                                        .clickable { hour = h },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "%02d".format(Locale.US, h),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            HertzGlass.contentOnGlass()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                GlassDivider()

                // Minutes 00..55 step 5 (6 x 2)
                Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid)) {
                    (0..55 step 5).chunked(6).forEach { rowMinutes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                        ) {
                            rowMinutes.forEach { m ->
                                val selected = m == minute
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(HertzShapes.Small)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else HertzGlass.fill(),
                                        )
                                        .clickable { minute = m },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = ":%02d".format(Locale.US, m),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            HertzGlass.contentOnGlass()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            GlassTextButton(stringResource(R.string.common_cancel), onClick = onDismiss)
        },
        confirmButton = {
            GlassPillButton(
                text = stringResource(R.string.common_save),
                onClick = { onConfirm(hour * 60 + minute) },
            )
        },
    )
}

internal fun AccountCalendarEvent.toInput(done: Boolean = this.done): AccountCalendarEventInput =
    AccountCalendarEventInput(
        title = title,
        date = date,
        endDate = endDate,
        time = time,
        endTime = endTime,
        timeZone = timeZone,
        notes = notes ?: description,
        done = done,
    )
