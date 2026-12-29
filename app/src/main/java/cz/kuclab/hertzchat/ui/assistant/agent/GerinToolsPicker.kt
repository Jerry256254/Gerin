package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.AgentTool
import cz.kuclab.hertzchat.network.agent.GerinAgentContract
import cz.kuclab.hertzchat.network.agent.features.AgentCloudRef
import cz.kuclab.hertzchat.network.agent.features.AgentSpace
import cz.kuclab.hertzchat.network.agent.isValidOutgoingAgentTool
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassMenuItem
import cz.kuclab.hertzchat.ui.common.HertzCompactPill
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Web-like attachment/tool menu pages. Photos and Files remain attachments. */
enum class GerinToolMenuPage { ROOT, SPACES, OFFICE, TODO }

/** Popup Back/outside dismissal returns from a subpage before closing ROOT. */
internal fun agentToolMenuShouldCloseOnDismiss(page: GerinToolMenuPage): Boolean =
    page == GerinToolMenuPage.ROOT

internal const val NEW_SPACE_TOOL_NAME = "New Space"

internal fun newSpaceAgentTool(): AgentTool = AgentTool(type = "space", name = NEW_SPACE_TOOL_NAME)
internal fun agentSpaceTool(space: AgentSpace): AgentTool =
    AgentTool(type = "space", name = space.name, id = space.id)

internal fun todoForMeAgentTool(): AgentTool =
    AgentTool(type = GerinAgentContract.TODO_TOOL_TYPE, name = GerinAgentContract.TODO_FOR_ME_NAME)

internal fun todoForGerinAgentTool(): AgentTool =
    AgentTool(type = GerinAgentContract.TODO_TOOL_TYPE, name = GerinAgentContract.TODO_FOR_GERIN_NAME)

/** Menu rows never silently add duplicates, invalid payloads or a ninth tool. */
internal fun agentToolRowEnabled(selected: List<AgentTool>, candidate: AgentTool): Boolean {
    if (selected.contains(candidate) || !isValidOutgoingAgentTool(candidate)) return false
    val replacesExistingTodo = candidate.type == GerinAgentContract.TODO_TOOL_TYPE &&
        selected.any { it.type == GerinAgentContract.TODO_TOOL_TYPE }
    return replacesExistingTodo || selected.size < GerinAgentContract.MAX_TOOLS
}

internal fun toolTileSubtitle(
    selected: List<AgentTool>,
    tool: AgentTool,
    fallback: String?,
    addedLabel: String,
    unavailableLabel: String,
): String? = when {
    selected.contains(tool) -> addedLabel
    !isValidOutgoingAgentTool(tool) -> unavailableLabel
    else -> fallback
}

/**
 * Informative secondary line for an existing Space inside the composer picker:
 * prefers its real description or alternate title, then falls back to its last
 * update date instead of repeating a generic "Space" word.
 */
internal fun spacePickerSubtitle(space: AgentSpace, locale: Locale = Locale.getDefault()): String? {
    space.description?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
    space.title?.trim()?.takeIf { it.isNotBlank() && !it.equals(space.name, ignoreCase = true) }?.let { return it }
    val ts = space.updatedAtEpochMs.takeIf { it > 0L } ?: space.createdAtEpochMs.takeIf { it > 0L }
    if (ts != null) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(ts))
    }
    return null
}

/**
 * Compact vertical frosted attachment & tools menu aligned with the input bar's left edge.
 * Subpages (Spaces, Office) never exceed the ROOT page's measured height and scroll
 * smoothly when they hold more items, while shrinking naturally when smaller.
 */
@Composable
fun GerinToolsPicker(
    page: GerinToolMenuPage,
    onPageChange: (GerinToolMenuPage) -> Unit,
    selected: List<AgentTool>,
    spaces: List<AgentSpace>,
    spacesBusy: Boolean,
    spacesError: String?,
    onToggle: (AgentTool) -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onPickGerinFiles: () -> Unit = {},
    onLoadSpaces: () -> Unit,
    onDismiss: () -> Unit,
    onFocusComposer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var rootHeightPx by remember { mutableIntStateOf(0) }
    val rootMaxHeight = remember(rootHeightPx, density) {
        if (rootHeightPx > 0) with(density) { rootHeightPx.toDp() } else 260.dp
    }

    when (page) {
        GerinToolMenuPage.ROOT -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (size.height > 0) rootHeightPx = size.height
                    },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (selected.size >= GerinAgentContract.MAX_TOOLS) {
                    ToolStatusText(stringResource(R.string.gerin_tools_limit_reached))
                }
                val videoTool = AgentTool(type = "video", name = GerinAgentContract.VIDEO_TOOL_NAME)
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_photos),
                    secondaryText = stringResource(R.string.gerin_tools_photos_desc),
                    icon = HertzIcons.Photos,
                    compact = true,
                    onClick = { onPickPhotos(); onDismiss() },
                )
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_files),
                    secondaryText = stringResource(R.string.gerin_tools_files_desc),
                    icon = HertzIcons.Files,
                    compact = true,
                    onClick = { onPickFiles(); onDismiss() },
                )
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_gerin_files),
                    secondaryText = stringResource(R.string.gerin_tools_gerin_files_desc),
                    icon = HertzIcons.Cloud,
                    trailingIcon = HertzIcons.ChevronRight,
                    compact = true,
                    onClick = { onDismiss(); onPickGerinFiles() },
                )
                GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp))
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_todo),
                    secondaryText = stringResource(R.string.gerin_tools_todo_desc),
                    icon = HertzIcons.Checklist,
                    trailingIcon = HertzIcons.ChevronRight,
                    compact = true,
                    onClick = { onPageChange(GerinToolMenuPage.TODO) },
                )
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_spaces),
                    secondaryText = stringResource(R.string.gerin_tools_spaces_desc),
                    icon = HertzIcons.Spaces,
                    trailingIcon = HertzIcons.ChevronRight,
                    compact = true,
                    onClick = { onPageChange(GerinToolMenuPage.SPACES); onLoadSpaces() },
                )
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_office),
                    secondaryText = stringResource(R.string.gerin_tools_office_desc),
                    icon = HertzIcons.Office,
                    trailingIcon = HertzIcons.ChevronRight,
                    compact = true,
                    onClick = { onPageChange(GerinToolMenuPage.OFFICE) },
                )
                GlassMenuItem(
                    text = stringResource(R.string.gerin_tools_video),
                    secondaryText = when {
                        selected.contains(videoTool) -> stringResource(R.string.gerin_tools_added)
                        else -> stringResource(R.string.gerin_tools_video_desc)
                    },
                    icon = HertzIcons.Video,
                    enabled = agentToolRowEnabled(selected, videoTool),
                    compact = true,
                    onClick = { onToggle(videoTool); onDismiss() },
                )
            }
        }
        GerinToolMenuPage.SPACES -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = rootMaxHeight),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ToolMenuHeader(
                    title = stringResource(R.string.gerin_tools_choose_space),
                    onBack = { onPageChange(GerinToolMenuPage.ROOT) },
                )
                GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.GridMedium))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (spacesBusy) ToolStatusText(stringResource(R.string.gerin_tools_loading))
                    if (spacesError != null) {
                        ToolStatusText(stringResource(R.string.gerin_tools_spaces_error))
                        GlassMenuItem(
                            text = stringResource(R.string.common_retry),
                            icon = HertzIcons.Update,
                            compact = true,
                            onClick = onLoadSpaces,
                        )
                    }
                    val createTool = newSpaceAgentTool()
                    val addedLabel = stringResource(R.string.gerin_tools_added)
                    val unavailableLabel = stringResource(R.string.gerin_tools_unavailable)
                    GlassMenuItem(
                        text = stringResource(R.string.gerin_tools_create_space),
                        secondaryText = toolTileSubtitle(
                            selected = selected,
                            tool = createTool,
                            fallback = stringResource(R.string.gerin_tools_create_space_desc),
                            addedLabel = addedLabel,
                            unavailableLabel = unavailableLabel,
                        ),
                        icon = HertzIcons.Plus,
                        enabled = agentToolRowEnabled(selected, createTool),
                        compact = true,
                        onClick = { onToggle(createTool); onDismiss() },
                    )
                    if (!spacesBusy && spacesError == null && spaces.isEmpty()) {
                        ToolStatusText(stringResource(R.string.gerin_tools_no_spaces))
                    }
                    if (spaces.isNotEmpty()) {
                        GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp))
                    }
                    spaces.forEach { space ->
                        val tool = agentSpaceTool(space)
                        GlassMenuItem(
                            text = space.name,
                            secondaryText = toolTileSubtitle(
                                selected = selected,
                                tool = tool,
                                fallback = spacePickerSubtitle(space),
                                addedLabel = addedLabel,
                                unavailableLabel = unavailableLabel,
                            ),
                            icon = null,
                            enabled = agentToolRowEnabled(selected, tool),
                            compact = true,
                            onClick = { onToggle(tool); onDismiss() },
                        )
                    }
                }
            }
        }
        GerinToolMenuPage.OFFICE -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = rootMaxHeight),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ToolMenuHeader(
                    title = stringResource(R.string.gerin_tools_office),
                    onBack = { onPageChange(GerinToolMenuPage.ROOT) },
                )
                GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.GridMedium))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    OfficeToolRow(
                        name = "Word",
                        subtitle = stringResource(R.string.gerin_tools_word_desc),
                        icon = HertzIcons.OfficeWord,
                        selected = selected,
                        onToggle = onToggle,
                        onDismiss = onDismiss,
                    )
                    OfficeToolRow(
                        name = "Excel",
                        subtitle = stringResource(R.string.gerin_tools_excel_desc),
                        icon = HertzIcons.OfficeExcel,
                        selected = selected,
                        onToggle = onToggle,
                        onDismiss = onDismiss,
                    )
                    OfficeToolRow(
                        name = "PowerPoint",
                        subtitle = stringResource(R.string.gerin_tools_powerpoint_desc),
                        icon = HertzIcons.OfficePowerPoint,
                        selected = selected,
                        onToggle = onToggle,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
        GerinToolMenuPage.TODO -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = rootMaxHeight),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ToolMenuHeader(
                    title = stringResource(R.string.gerin_tools_todo),
                    onBack = { onPageChange(GerinToolMenuPage.ROOT) },
                )
                GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.GridMedium))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TodoToolRow(
                        tool = todoForMeAgentTool(),
                        title = stringResource(R.string.gerin_tools_todo_for_me),
                        subtitle = stringResource(R.string.gerin_tools_todo_for_me_desc),
                        icon = HertzIcons.Account,
                        selected = selected,
                        onToggle = onToggle,
                        onDismiss = onDismiss,
                        onFocusComposer = onFocusComposer,
                    )
                    TodoToolRow(
                        tool = todoForGerinAgentTool(),
                        title = stringResource(R.string.gerin_tools_todo_for_gerin),
                        subtitle = stringResource(R.string.gerin_tools_todo_for_gerin_desc),
                        icon = HertzIcons.Agent,
                        selected = selected,
                        onToggle = onToggle,
                        onDismiss = onDismiss,
                        onFocusComposer = onFocusComposer,
                    )
                }
            }
        }
    }
}

/** Full-width clickable back header so tapping anywhere on the header row returns to ROOT. */
@Composable
private fun ToolMenuHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(HertzShapes.CardInner)
            .clickable(onClick = onBack)
            .padding(horizontal = HertzDimensions.GridMedium, vertical = HertzDimensions.Grid),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(HertzShapes.Pill)
                .background(HertzGlass.fillRaised()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = HertzIcons.Back,
                contentDescription = stringResource(R.string.common_back),
                tint = HertzGlass.contentOnGlass(),
                modifier = Modifier.size(HertzDimensions.IconSizeSmall),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = HertzGlass.contentOnGlass(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToolStatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = HertzGlass.contentOnGlass().copy(alpha = 0.68f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = HertzDimensions.GridMedium,
                vertical = HertzDimensions.Grid,
            ),
    )
}

@Composable
private fun OfficeToolRow(
    name: String,
    subtitle: String,
    icon: ImageVector,
    selected: List<AgentTool>,
    onToggle: (AgentTool) -> Unit,
    onDismiss: () -> Unit,
) {
    ToolRow(
        tool = AgentTool(type = "office", name = name),
        title = name,
        subtitle = subtitle,
        icon = icon,
        selected = selected,
        onToggle = onToggle,
        onDismiss = onDismiss,
    )
}

@Composable
private fun TodoToolRow(
    tool: AgentTool,
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: List<AgentTool>,
    onToggle: (AgentTool) -> Unit,
    onDismiss: () -> Unit,
    onFocusComposer: () -> Unit,
) {
    GlassMenuItem(
        text = title,
        secondaryText = toolTileSubtitle(
            selected = selected,
            tool = tool,
            fallback = subtitle,
            addedLabel = stringResource(R.string.gerin_tools_added),
            unavailableLabel = stringResource(R.string.gerin_tools_unavailable),
        ),
        icon = icon,
        enabled = agentToolRowEnabled(selected, tool),
        compact = true,
        onClick = {
            onToggle(tool)
            onDismiss()
            onFocusComposer()
        },
    )
}

@Composable
private fun ToolRow(
    tool: AgentTool,
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: List<AgentTool>,
    onToggle: (AgentTool) -> Unit,
    onDismiss: () -> Unit,
) {
    GlassMenuItem(
        text = title,
        secondaryText = toolTileSubtitle(
            selected = selected,
            tool = tool,
            fallback = subtitle,
            addedLabel = stringResource(R.string.gerin_tools_added),
            unavailableLabel = stringResource(R.string.gerin_tools_unavailable),
        ),
        icon = icon,
        enabled = agentToolRowEnabled(selected, tool),
        compact = true,
        onClick = { onToggle(tool); onDismiss() },
    )
}

/** Selected-tool and Gerin Cloud file/folder chips rendered above the composer on the user's side. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GerinSelectedToolChips(
    tools: List<AgentTool>,
    onRemove: (AgentTool) -> Unit,
    modifier: Modifier = Modifier,
    cloudRefs: List<AgentCloudRef> = emptyList(),
    onRemoveCloudRef: (String) -> Unit = {},
) {
    if (tools.isEmpty() && cloudRefs.isEmpty()) return
    val duplicateNames = remember(cloudRefs) {
        cloudRefs.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.ControlGap, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(HertzDimensions.ControlGap),
    ) {
        tools.forEach { tool -> SelectedToolChip(tool = tool, onRemove = onRemove) }
        cloudRefs.forEach { ref ->
            SelectedCloudRefChip(
                ref = ref,
                label = cloudRefChipLabel(ref, disambiguate = ref.name in duplicateNames),
                onRemove = { onRemoveCloudRef(ref.path) },
            )
        }
    }
}

internal fun cloudRefChipLabel(ref: AgentCloudRef, disambiguate: Boolean): String {
    if (!disambiguate) return ref.name
    val parent = ref.path.substringBeforeLast('/', "")
    val parentSegment = parent.substringAfterLast('/', "")
    return if (parentSegment.isNotEmpty()) "$parentSegment/${ref.name}" else ref.path
}

@Composable
private fun SelectedCloudRefChip(
    ref: AgentCloudRef,
    label: String,
    onRemove: () -> Unit,
) {
    HertzCompactPill(
        text = label,
        leadingIcon = if (ref.directory) HertzIcons.Files else HertzIcons.File,
        trailingIcon = HertzIcons.Close,
        trailingDescription = stringResource(R.string.gerin_tools_remove),
        onTrailingClick = onRemove,
        onClick = onRemove,
        fill = HertzGlass.bubbleMine(),
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}

@Composable
private fun SelectedToolChip(tool: AgentTool, onRemove: (AgentTool) -> Unit) {
    // Pinned Spaces in the composer stay text-only (no Space SVG icon).
    // Match the user's outgoing red bubble tone so attached tools/Spaces clearly belong to the user.
    HertzCompactPill(
        text = agentToolDisplayLabel(tool),
        leadingIcon = if (tool.type == "space") null else agentToolIcon(tool),
        trailingIcon = HertzIcons.Close,
        trailingDescription = stringResource(R.string.gerin_tools_remove),
        onTrailingClick = { onRemove(tool) },
        onClick = { onRemove(tool) },
        fill = HertzGlass.bubbleMine(),
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}

/** Localizes known canonical wire names (e.g. Todo "For me"/"For Gerin") for display only. */
@Composable
internal fun agentToolDisplayLabel(tool: AgentTool): String = when {
    tool.type == GerinAgentContract.TODO_TOOL_TYPE && tool.name == GerinAgentContract.TODO_FOR_ME_NAME ->
        stringResource(R.string.gerin_tools_todo_for_me)
    tool.type == GerinAgentContract.TODO_TOOL_TYPE && tool.name == GerinAgentContract.TODO_FOR_GERIN_NAME ->
        stringResource(R.string.gerin_tools_todo_for_gerin)
    else -> tool.name
}

internal fun agentToolIcon(tool: AgentTool): ImageVector = when (tool.type) {
    "space" -> HertzIcons.Spaces
    "office" -> when (tool.name.lowercase()) {
        "word" -> HertzIcons.OfficeWord
        "excel" -> HertzIcons.OfficeExcel
        "powerpoint" -> HertzIcons.OfficePowerPoint
        else -> HertzIcons.Office
    }
    "video" -> HertzIcons.Video
    GerinAgentContract.TODO_TOOL_TYPE -> HertzIcons.Checklist
    else -> HertzIcons.MiniApps
}
