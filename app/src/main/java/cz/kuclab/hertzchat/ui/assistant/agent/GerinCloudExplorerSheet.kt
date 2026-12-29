package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.features.AgentCloudRef
import cz.kuclab.hertzchat.network.agent.features.AgentExplorerEntry
import cz.kuclab.hertzchat.network.agent.features.explorerBreadcrumbs
import cz.kuclab.hertzchat.network.agent.features.explorerChildPath
import cz.kuclab.hertzchat.network.agent.features.explorerParentPath
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import java.util.Locale

internal enum class ExplorerErrorKind {
    NETWORK,
    AUTH_EXPIRED,
    SCOPE_MISSING,
    INVALID_PATH,
    GENERIC,
}

internal data class GerinCloudExplorerState(
    val currentPath: String = "",
    val entries: List<AgentExplorerEntry> = emptyList(),
    val loading: Boolean = false,
    val errorKind: ExplorerErrorKind? = null,
    val errorCode: String? = null,
)

internal fun mapExplorerErrorKind(code: String): ExplorerErrorKind = when (code) {
    "NOT_PAIRED",
    "E_UNAUTHENTICATED",
    "E_TOKEN_EXPIRED",
    "E_LINK_REVOKED",
    "invalid_grant",
    -> ExplorerErrorKind.AUTH_EXPIRED
    "E_SCOPE_DENIED",
    "E_FORBIDDEN_SCOPE",
    -> ExplorerErrorKind.SCOPE_MISSING
    "E_INVALID_REQUEST",
    "HTTP_400",
    -> ExplorerErrorKind.INVALID_PATH
    "FILES_NETWORK_ERROR",
    "E_UNAVAILABLE",
    -> ExplorerErrorKind.NETWORK
    else -> ExplorerErrorKind.GENERIC
}

internal fun formatCloudFileSize(bytes: Long, locale: Locale = Locale.getDefault()): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> String.format(locale, "%.1f KB", safe / 1024.0)
        safe < 1024L * 1024L * 1024L -> String.format(locale, "%.1f MB", safe / (1024.0 * 1024.0))
        else -> String.format(locale, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    }
}

/**
 * Read-only OLED + crimson frosted-glass Gerin Cloud file browser sheet.
 * Supports root/folder navigation, clickable breadcrumbs, hardware Back up-navigation,
 * and multi-select of both files and folders across folders.
 */
@Composable
internal fun GerinCloudExplorerSheet(
    state: GerinCloudExplorerState,
    alreadyAttachedPaths: Set<String>,
    onNavigate: (String) -> Unit,
    onRetry: () -> Unit,
    onAddSelected: (List<AgentCloudRef>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedByPath by remember { mutableStateOf<Map<String, AgentCloudRef>>(emptyMap()) }
    val breadcrumbs = remember(state.currentPath) { explorerBreadcrumbs(state.currentPath) }

    BackHandler(enabled = state.currentPath.isNotEmpty()) {
        onNavigate(explorerParentPath(state.currentPath))
    }

    val toggleSelection: (AgentCloudRef) -> Unit = { ref ->
        if (ref.path !in alreadyAttachedPaths) {
            selectedByPath = if (ref.path in selectedByPath) {
                selectedByPath - ref.path
            } else {
                selectedByPath + (ref.path to ref)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 580.dp)
            .padding(horizontal = HertzDimensions.ScreenPadding)
            .padding(bottom = HertzDimensions.CardPadding),
        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
    ) {
        // Header row: back/cloud icon + title + selected count badge + close button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            if (state.currentPath.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillRaised())
                        .clickable(role = Role.Button) {
                            onNavigate(explorerParentPath(state.currentPath))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HertzIcons.Back,
                        contentDescription = stringResource(R.string.common_back),
                        tint = HertzGlass.contentOnGlass(),
                        modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillAccentTint()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HertzIcons.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gerin_tools_gerin_files),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HertzGlass.contentOnGlass(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.currentPath.ifEmpty { stringResource(R.string.gerin_cloud_explorer_root) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectedByPath.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillAccentTint())
                        .padding(horizontal = HertzDimensions.GridMedium, vertical = HertzDimensions.Grid),
                ) {
                    Text(
                        text = selectedByPath.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.accentText(),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(HertzShapes.Pill)
                    .background(HertzGlass.fillRaised())
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HertzIcons.Close,
                    contentDescription = stringResource(R.string.common_close),
                    tint = HertzGlass.contentOnGlass(),
                    modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                )
            }
        }

        // Clickable breadcrumb trail (Root > workspace > foo)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
        ) {
            BreadcrumbPill(
                label = stringResource(R.string.gerin_cloud_explorer_root),
                active = state.currentPath.isEmpty(),
                onClick = { if (state.currentPath.isNotEmpty()) onNavigate("") },
            )
            breadcrumbs.forEachIndexed { index, (label, fullPath) ->
                Icon(
                    imageVector = HertzIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                val isLast = index == breadcrumbs.lastIndex
                BreadcrumbPill(
                    label = label,
                    active = isLast,
                    onClick = { if (!isLast) onNavigate(fullPath) },
                )
            }
        }

        // Scrollable body with loading, error, empty-folder, and directory list states
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            when {
                state.loading -> {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HertzDimensions.CardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                        ) {
                            AtomSpinner(
                                color = MaterialTheme.colorScheme.primary,
                                size = HertzDimensions.IconSize,
                            )
                            Text(
                                text = stringResource(R.string.gerin_tools_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                state.errorKind != null -> {
                    ExplorerErrorCard(
                        kind = state.errorKind,
                        inSubfolder = state.currentPath.isNotEmpty(),
                        onRetry = onRetry,
                        onBackToRoot = { onNavigate("") },
                    )
                }
                state.entries.isEmpty() -> {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HertzDimensions.CardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                        ) {
                            Icon(
                                imageVector = HertzIcons.Files,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(HertzDimensions.IconSize),
                            )
                            Text(
                                text = stringResource(R.string.gerin_cloud_explorer_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                else -> {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.Grid),
                        ) {
                            state.entries.forEachIndexed { index, entry ->
                                if (index > 0) GlassDivider()
                                val childPath = explorerChildPath(state.currentPath, entry.name)
                                val ref = AgentCloudRef(
                                    path = childPath,
                                    name = entry.name,
                                    directory = entry.directory,
                                )
                                ExplorerEntryRow(
                                    entry = entry,
                                    selected = childPath in selectedByPath,
                                    alreadyAttached = childPath in alreadyAttachedPaths,
                                    onRowClick = {
                                        if (entry.directory) {
                                            onNavigate(childPath)
                                        } else {
                                            toggleSelection(ref)
                                        }
                                    },
                                    onToggleSelect = { toggleSelection(ref) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            GlassTextButton(
                text = stringResource(R.string.common_cancel),
                onClick = onDismiss,
            )
            val count = selectedByPath.size
            GlassPillButton(
                text = if (count > 0) {
                    stringResource(R.string.gerin_cloud_explorer_add_selected_count, count)
                } else {
                    stringResource(R.string.gerin_cloud_explorer_add_selected)
                },
                onClick = {
                    onAddSelected(selectedByPath.values.toList())
                    onDismiss()
                },
                enabled = count > 0,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BreadcrumbPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(HertzShapes.Pill)
            .background(if (active) HertzGlass.fillAccentTint() else HertzGlass.fillRaised())
            .clickable(enabled = !active, role = Role.Button, onClick = onClick)
            .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.Grid),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExplorerErrorCard(
    kind: ExplorerErrorKind,
    inSubfolder: Boolean,
    onRetry: () -> Unit,
    onBackToRoot: () -> Unit,
) {
    val messageRes = when (kind) {
        ExplorerErrorKind.AUTH_EXPIRED -> R.string.gerin_cloud_explorer_error_auth
        ExplorerErrorKind.SCOPE_MISSING -> R.string.gerin_feature_scope_missing
        ExplorerErrorKind.INVALID_PATH -> R.string.gerin_cloud_explorer_error_invalid_path
        ExplorerErrorKind.NETWORK -> R.string.gerin_cloud_explorer_error_network
        ExplorerErrorKind.GENERIC -> R.string.gerin_feature_error
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Icon(
                    imageVector = HertzIcons.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(HertzDimensions.IconSize),
                )
                Text(
                    text = stringResource(messageRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HertzGlass.contentOnGlass(),
                    modifier = Modifier.weight(1f),
                )
            }
            if (kind == ExplorerErrorKind.INVALID_PATH && inSubfolder) {
                GlassPillButton(
                    text = stringResource(R.string.gerin_cloud_explorer_back_to_root),
                    onClick = onBackToRoot,
                    filled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (kind != ExplorerErrorKind.SCOPE_MISSING) {
                GlassPillButton(
                    text = stringResource(R.string.common_retry),
                    onClick = onRetry,
                    filled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ExplorerEntryRow(
    entry: AgentExplorerEntry,
    selected: Boolean,
    alreadyAttached: Boolean,
    onRowClick: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val checked = selected || alreadyAttached
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(HertzShapes.CardInner)
            .clickable(onClick = onRowClick)
            .padding(horizontal = HertzDimensions.Grid, vertical = HertzDimensions.GridMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(HertzShapes.Pill)
                .background(if (checked) HertzGlass.fillAccentTint() else HertzGlass.fillRaised()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (entry.directory) HertzIcons.Files else HertzIcons.File,
                contentDescription = null,
                tint = if (checked) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                modifier = Modifier.size(HertzDimensions.IconSizeSmall),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = HertzGlass.contentOnGlass(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = when {
                alreadyAttached -> stringResource(R.string.gerin_tools_added)
                entry.directory -> stringResource(R.string.gerin_cloud_explorer_folder)
                else -> formatCloudFileSize(entry.sizeBytes)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (alreadyAttached) HertzGlass.accentText() else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (entry.directory) {
            Icon(
                imageVector = HertzIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(HertzDimensions.IconSizeSmall),
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(HertzShapes.Pill)
                .clickable(enabled = !alreadyAttached, role = Role.Checkbox, onClick = onToggleSelect),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(HertzShapes.Pill)
                    .then(
                        when {
                            alreadyAttached -> Modifier.background(HertzGlass.fillAccentTint())
                            selected -> Modifier.background(MaterialTheme.colorScheme.primary)
                            else -> Modifier
                                .background(Color.Transparent)
                                .border(1.5.dp, HertzGlass.stroke(), HertzShapes.Pill)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        imageVector = HertzIcons.Check,
                        contentDescription = null,
                        tint = if (alreadyAttached) HertzGlass.accentText() else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
