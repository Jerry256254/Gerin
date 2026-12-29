package cz.kuclab.hertzchat.ui.assistant.agent

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.features.AgentDeviceLink
import cz.kuclab.hertzchat.network.agent.features.AgentFileMeta
import cz.kuclab.hertzchat.network.agent.features.AgentGallerySpace
import cz.kuclab.hertzchat.network.agent.features.AgentSpace
import cz.kuclab.hertzchat.network.agent.features.GerinMemorySoulContract
import cz.kuclab.hertzchat.network.agent.features.GerinSpacesGalleryContract
import cz.kuclab.hertzchat.network.agent.features.VaultCredentialMetadata
import cz.kuclab.hertzchat.network.agent.features.heygerinSpaceActionUrlOrNull
import cz.kuclab.hertzchat.network.agent.features.isValidVaultOrigin
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzListHost
import cz.kuclab.hertzchat.ui.common.HertzListRow
import cz.kuclab.hertzchat.ui.common.HertzLinearProgressIndicator
import cz.kuclab.hertzchat.ui.common.HertzTextField
import cz.kuclab.hertzchat.ui.common.softScrollFade
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

@Composable
fun GerinFeatureContent(
    feature: GerinFeature,
    viewModel: GerinFeaturesViewModel,
    onBack: () -> Unit,
) {
    val noticeCode by viewModel.noticeCode.collectAsState()
    when (feature) {
        GerinFeature.MEMORY -> MemoryFeature(viewModel, noticeCode, onBack)
        GerinFeature.SOUL -> SoulFeature(viewModel, noticeCode, onBack)
        GerinFeature.SPACES -> SpacesFeature(viewModel, noticeCode, onBack)
        GerinFeature.FILES -> FilesFeature(viewModel, noticeCode, onBack)
        GerinFeature.GALLERY -> GalleryFeature(viewModel, noticeCode, onBack)
        GerinFeature.DEVICES -> DevicesFeature(viewModel, noticeCode, onBack)
        GerinFeature.VAULT -> VaultFeature(viewModel, noticeCode, onBack)
        GerinFeature.USAGE -> AccountUsageFeature(viewModel, noticeCode, onBack)
        GerinFeature.CONNECTORS -> AccountConnectorsFeature(viewModel, noticeCode, onBack)
        GerinFeature.CALENDAR -> AccountCalendarFeature(viewModel, noticeCode, onBack)
        GerinFeature.AGENDA -> CalendarAgendaFeature(viewModel, noticeCode, onBack)
        GerinFeature.GMAIL -> AccountGmailFeature(viewModel, noticeCode, onBack)
        GerinFeature.SCHEDULES -> AccountSchedulesFeature(viewModel, noticeCode, onBack)
        GerinFeature.BRAIN -> AccountBrainFeature(viewModel, noticeCode, onBack)
        GerinFeature.SKILLS -> AccountSkillsFeature(viewModel, noticeCode, onBack)
        GerinFeature.BEHAVIOR -> AccountBehaviorFeature(viewModel, noticeCode, onBack)
        GerinFeature.DREAMS -> AccountDreamsFeature(viewModel, noticeCode, onBack)
        GerinFeature.TIMEZONE -> AccountTimeZoneFeature(viewModel, noticeCode, onBack)
        GerinFeature.TODOS -> TodosFeature(viewModel, noticeCode, onBack)
    }
}

@Composable
internal fun FeaturePage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    busy: Boolean,
    errorCode: String?,
    noticeCode: String?,
    content: LazyListScope.() -> Unit,
) {
    val domainConflictHandled =
        (errorCode == "E_VERSION_CONFLICT" && (noticeCode == "BEHAVIOR_CONFLICT" || noticeCode == "CALENDAR_CONFLICT")) ||
            (errorCode == "E_READ_ONLY" && noticeCode == "CALENDAR_READ_ONLY")
    val hazeState = remember { HazeState() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
    ) {
        Box(modifier = Modifier.fillMaxSize().haze(hazeState, HertzGlass.hazeStyle())) {
            HertzListHost {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = HertzDimensions.ScreenPadding,
                        end = HertzDimensions.ScreenPadding,
                        top = HertzDimensions.BarContentTop,
                        bottom = HertzDimensions.SectionSpaceLarge,
                    ),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    if (subtitle.isNotBlank()) {
                        item(key = "header") {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (busy) {
                        item(key = "busy") {
                            Text(
                                text = stringResource(R.string.gerin_feature_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = HertzGlass.accentText(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (noticeCode != null) {
                        item(key = "notice") {
                            FeatureMessage(text = featureNoticeText(noticeCode), error = false)
                        }
                    }
                    if (errorCode != null && !domainConflictHandled) {
                        item(key = "error") {
                            FeatureMessage(text = featureErrorText(errorCode), error = true)
                        }
                    }
                    content()
                }
            }
        }
        GlassBar(
            title = title,
            hazeState = hazeState,
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
internal fun FeatureMessage(text: String, error: Boolean, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (error) MaterialTheme.colorScheme.error else HertzGlass.contentOnGlass(),
            modifier = Modifier.padding(HertzDimensions.CardPadding),
        )
    }
}

@Composable
internal fun FeatureEmpty(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = HertzDimensions.SectionSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            HertzIcons.MiniApps,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = HertzDimensions.GridLarge),
        )
    }
}

@Composable
private fun MemoryFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.memoryState.collectAsState()
    var editor by remember { mutableStateOf<MemoryEditor?>(null) }
    var deleteIndex by remember { mutableStateOf<Int?>(null) }
    var expandedIndex by remember { mutableStateOf<Int?>(null) }
    FeaturePage(
        title = stringResource(R.string.gerin_agent_memory),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && !state.ready,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "add") {
            GlassPillButton(
                text = stringResource(R.string.common_add),
                icon = HertzIcons.Plus,
                onClick = { editor = MemoryEditor(null, "") },
                enabled = state.ready && !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.ready && !state.busy) {
            item(key = "not-ready") { FeatureEmpty(stringResource(R.string.gerin_memory_not_ready)) }
        }
        if (state.ready && state.entries.isEmpty()) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_memory_empty)) }
        }
        if (state.entries.isNotEmpty()) {
            item(key = "memory-list") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid)
                            .animateContentSize(HertzMotion.containerSpec()),
                    ) {
                        state.entries.forEachIndexed { index, entry ->
                            if (index > 0) GlassDivider()
                            val expanded = expandedIndex == index
                            val rotation by animateFloatAsState(
                                targetValue = if (expanded) 180f else 0f,
                                animationSpec = HertzMotion.microSpec(),
                                label = "memoryExpand",
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HertzShapes.Small)
                                    .clickable { expandedIndex = if (expanded) null else index }
                                    .padding(vertical = HertzDimensions.GridLarge),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                ) {
                                    Text(
                                        text = entry,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HertzGlass.contentOnGlass(),
                                        maxLines = if (expanded) Int.MAX_VALUE else 2,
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
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = HertzDimensions.GridMedium),
                                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    ) {
                                        GlassPillButton(
                                            text = stringResource(R.string.gerin_feature_edit),
                                            onClick = { editor = MemoryEditor(index, entry) },
                                            enabled = state.ready && !state.busy,
                                            filled = false,
                                            modifier = Modifier.weight(1f),
                                        )
                                        GlassPillButton(
                                            text = stringResource(R.string.common_delete),
                                            onClick = { deleteIndex = index },
                                            enabled = state.ready && !state.busy,
                                            filled = false,
                                            destructive = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "limits") {
            Text(
                text = stringResource(R.string.gerin_memory_limits),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = HertzDimensions.Grid),
            )
        }
    }
    val currentEditor = editor
    if (currentEditor != null) {
        var text by remember(currentEditor) { mutableStateOf(currentEditor.initial) }
        HertzAlertDialog(
            onDismissRequest = { editor = null },
            title = {
                Text(
                    stringResource(
                        if (currentEditor.index == null) R.string.gerin_memory_add_title
                        else R.string.gerin_memory_edit_title,
                    ),
                )
            },
            text = {
                HertzTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.gerin_memory_entry_label)) },
                    placeholder = { Text(stringResource(R.string.gerin_memory_entry_placeholder)) },
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    enabled = !state.busy,
                    isError = text.trim().length > GerinMemorySoulContract.MAX_ENTRY_CHARS,
                )
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { editor = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_save),
                    onClick = {
                        val updated = state.entries.toMutableList()
                        val index = currentEditor.index
                        if (index == null) updated.add(text.trim()) else updated[index] = text.trim()
                        viewModel.saveMemory(updated, "SAVED") { editor = null }
                    },
                    enabled = !state.busy && text.isNotBlank() &&
                        text.trim().length <= GerinMemorySoulContract.MAX_ENTRY_CHARS,
                )
            },
        )
    }
    val pendingDelete = deleteIndex
    if (pendingDelete != null) {
        HertzAlertDialog(
            onDismissRequest = { deleteIndex = null },
            title = { Text(stringResource(R.string.gerin_memory_delete_title)) },
            text = { Text(stringResource(R.string.gerin_memory_delete_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { deleteIndex = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = {
                        val updated = state.entries.filterIndexed { index, _ -> index != pendingDelete }
                        viewModel.saveMemory(updated, "DELETED") { deleteIndex = null }
                    },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

private data class MemoryEditor(val index: Int?, val initial: String)

@Composable
private fun SoulFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.soulState.collectAsState()
    FeaturePage(
        title = stringResource(R.string.gerin_agent_soul),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && !state.ready,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (!state.ready && !state.busy) {
            item(key = "not-ready") { FeatureEmpty(stringResource(R.string.gerin_soul_not_ready)) }
        }
        if (state.ready && state.text.isBlank()) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_soul_empty)) }
        }
        if (state.text.isNotBlank()) {
            item(key = "soul-text") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        Text(
                            text = state.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(HertzDimensions.CardPadding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpacesFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val gallery by viewModel.gallery.collectAsState()
    val galleryBusy by viewModel.galleryBusy.collectAsState()
    val galleryError by viewModel.galleryError.collectAsState()
    val galleryPagination by viewModel.galleryPagination.collectAsState()
    val spaces by viewModel.spaces.collectAsState()
    val spacesBusy by viewModel.spacesBusy.collectAsState()
    val spacesError by viewModel.spacesError.collectAsState()
    val spacesPagination by viewModel.spacesPagination.collectAsState()
    // Gallery is the primary first view inside Spaces; user's own Spaces sit right beside it.
    var activeTab by rememberSaveable { mutableStateOf("gallery") }
    var galleryQuery by remember { mutableStateOf("") }
    var editor by remember { mutableStateOf<SpaceEditor?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val showingGallery = activeTab == "gallery"
    FeaturePage(
        title = stringResource(R.string.gerin_agent_spaces),
        subtitle = "",
        onBack = onBack,
        busy = if (showingGallery) galleryBusy && gallery.isEmpty() else spacesBusy && spaces.isEmpty(),
        errorCode = if (showingGallery) galleryError else spacesError,
        noticeCode = noticeCode,
    ) {
        item(key = "spaces-tabs") {
            SpacesTabSwitch(
                activeTab = activeTab,
                galleryLabel = stringResource(R.string.gerin_gallery_title),
                mineLabel = stringResource(R.string.gerin_spaces_mine),
                onSelect = {
                    activeTab = it
                    expandedId = null
                },
            )
        }
        if (showingGallery) {
            item(key = "gallery-search") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HertzTextField(
                        value = galleryQuery,
                        onValueChange = { galleryQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.gerin_gallery_search_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(HertzIcons.Search, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { if (!galleryBusy) viewModel.searchGallery(galleryQuery) },
                        ),
                        enabled = !galleryBusy,
                        modifier = Modifier.weight(1f),
                    )
                    GlassPillButton(
                        text = stringResource(R.string.gerin_gallery_search_label),
                        onClick = { viewModel.searchGallery(galleryQuery) },
                        enabled = !galleryBusy,
                        filled = false,
                    )
                }
            }
            if (gallery.isEmpty() && !galleryBusy) {
                item(key = "gallery-empty") {
                    FeatureEmpty(stringResource(R.string.gerin_gallery_empty))
                }
            }
            if (gallery.isNotEmpty()) {
                item(key = "gallery-card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid)
                                .animateContentSize(HertzMotion.containerSpec()),
                        ) {
                            gallery.forEachIndexed { index, space ->
                                if (index > 0) GlassDivider()
                                CompactGalleryRow(
                                    space = space,
                                    expanded = expandedId == "gal-${space.id}",
                                    onToggle = {
                                        val key = "gal-${space.id}"
                                        expandedId = if (expandedId == key) null else key
                                    },
                                    onOpenExternal = {
                                        if (!openPublicSpaceLink(context, space.url)) viewModel.showNotice("OPEN_FAILED")
                                    },
                                    onCopy = {
                                        val copied = copyPublicSpaceLink(clipboard, space.url)
                                        viewModel.showNotice(if (copied) "LINK_COPIED" else "COPY_FAILED")
                                    },
                                )
                            }
                        }
                    }
                }
            }
            if (galleryPagination.hasMore) {
                item(key = "gallery-more") {
                    GlassTextButton(
                        text = stringResource(R.string.gerin_feature_load_more),
                        onClick = viewModel::loadMoreGallery,
                        enabled = !galleryBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            item(key = "create") {
                GlassPillButton(
                    text = stringResource(R.string.gerin_spaces_create_title),
                    onClick = { editor = SpaceEditor(null, "") },
                    enabled = !spacesBusy && spacesPagination.total < GerinSpacesGalleryContract.MAX_SPACES_PER_ACCOUNT,
                    icon = HertzIcons.Plus,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (spaces.isEmpty() && !spacesBusy) {
                item(key = "empty") {
                    FeatureEmpty(stringResource(R.string.gerin_spaces_empty))
                }
            }
            if (spaces.isNotEmpty()) {
                item(key = "own-spaces-card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid)
                                .animateContentSize(HertzMotion.containerSpec()),
                        ) {
                            spaces.forEachIndexed { index, space ->
                                if (index > 0) GlassDivider()
                                CompactSpaceRow(
                                    space = space,
                                    busy = spacesBusy,
                                    expanded = expandedId == "own-${space.id}",
                                    onToggle = {
                                        val key = "own-${space.id}"
                                        expandedId = if (expandedId == key) null else key
                                    },
                                    onOpenExternal = {
                                        if (!openPublicSpaceLink(context, space.url)) viewModel.showNotice("OPEN_FAILED")
                                    },
                                    onCopy = {
                                        val copied = copyPublicSpaceLink(clipboard, space.url)
                                        viewModel.showNotice(if (copied) "LINK_COPIED" else "COPY_FAILED")
                                    },
                                    onRename = { editor = SpaceEditor(space.id, space.name) },
                                    onDelete = { deleteId = space.id },
                                )
                            }
                        }
                    }
                }
            }
            if (spacesPagination.hasMore) {
                item(key = "more") {
                    GlassTextButton(
                        text = stringResource(R.string.gerin_feature_load_more),
                        onClick = viewModel::loadMoreSpaces,
                        enabled = !spacesBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    val currentEditor = editor
    if (currentEditor != null) {
        var name by remember(currentEditor) { mutableStateOf(currentEditor.initial) }
        HertzAlertDialog(
            onDismissRequest = { editor = null },
            title = {
                Text(
                    stringResource(
                        if (currentEditor.id == null) R.string.gerin_spaces_create_title
                        else R.string.gerin_spaces_rename_title,
                    ),
                )
            },
            text = {
                HertzTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.gerin_feature_name_label)) },
                    singleLine = true,
                    enabled = !spacesBusy,
                )
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { editor = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_save),
                    onClick = {
                        val id = currentEditor.id
                        if (id == null) {
                            viewModel.createSpace(name) { editor = null }
                        } else {
                            viewModel.renameSpace(id, name) { editor = null }
                        }
                    },
                    enabled = !spacesBusy && (currentEditor.id == null || name.isNotBlank()),
                )
            },
        )
    }
    val pendingDelete = deleteId
    if (pendingDelete != null) {
        HertzAlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text(stringResource(R.string.gerin_spaces_delete_title)) },
            text = { Text(stringResource(R.string.gerin_spaces_delete_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { deleteId = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = { viewModel.deleteSpace(pendingDelete) { deleteId = null } },
                    enabled = !spacesBusy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun CompactGalleryRow(
    space: AgentGallerySpace,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
) {
    val actionUrl = heygerinSpaceActionUrlOrNull(space.url)
    val displayTitle = space.title?.takeIf { it.isNotBlank() } ?: space.name
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "galleryRowExpand",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onToggle)
            .padding(vertical = HertzDimensions.GridLarge),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (expanded) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!space.description.isNullOrBlank()) {
                    Text(
                        text = space.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 5 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.GridMedium),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                if (actionUrl != null) {
                    Text(
                        text = actionUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = HertzGlass.accentText(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OpenCopyActions(onOpen = onOpenExternal, onCopy = onCopy)
            }
        }
    }
}

@Composable
private fun CompactSpaceRow(
    space: AgentSpace,
    busy: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val actionUrl = heygerinSpaceActionUrlOrNull(space.url)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "spaceRowExpand",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onToggle)
            .padding(vertical = HertzDimensions.GridLarge),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Text(
                        text = space.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (space.isPublic) PublicBadge()
                }
                val summary = space.description?.takeIf { it.isNotBlank() }
                    ?: space.title?.takeIf { it.isNotBlank() && it != space.name }
                if (summary != null) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 4 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.GridMedium),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                if (actionUrl != null) {
                    Text(
                        text = actionUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = HertzGlass.accentText(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OpenCopyActions(onOpen = onOpenExternal, onCopy = onCopy)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    GlassPillButton(
                        text = stringResource(R.string.gerin_feature_edit),
                        onClick = onRename,
                        enabled = !busy,
                        filled = false,
                        modifier = Modifier.weight(1f),
                    )
                    GlassPillButton(
                        text = stringResource(R.string.common_delete),
                        onClick = onDelete,
                        enabled = !busy,
                        filled = false,
                        destructive = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpacesTabSwitch(
    activeTab: String,
    galleryLabel: String,
    mineLabel: String,
    onSelect: (String) -> Unit,
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = HertzShapes.Control,
        fill = HertzGlass.fill(),
        shadowElevation = HertzDimensions.NoElevation,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.Grid),
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
        ) {
            listOf("gallery" to galleryLabel, "mine" to mineLabel).forEach { (id, label) ->
                val selected = activeTab == id
                val fill by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = HertzMotion.microSpec(),
                    label = "spacesTabFill",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(HertzShapes.Pill)
                        .background(fill)
                        .clickable(role = Role.Tab) { onSelect(id) }
                        .padding(vertical = HertzDimensions.GridMedium, horizontal = HertzDimensions.GridLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private data class SpaceEditor(val id: String?, val initial: String)

@Composable
private fun SpaceCard(
    space: AgentSpace,
    busy: Boolean,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val actionUrl = heygerinSpaceActionUrlOrNull(space.url)
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Text(
                    text = space.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (space.isPublic) PublicBadge()
            }
            if (!space.title.isNullOrBlank() && space.title != space.name) {
                Text(
                    text = space.title,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = HertzDimensions.Grid),
                )
            }
            if (!space.description.isNullOrBlank()) {
                Text(
                    text = space.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HertzDimensions.Grid),
                )
            }
            OpenCopyActions(onOpen = onOpenExternal, onCopy = onCopy)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                GlassPillButton(
                    text = stringResource(R.string.gerin_feature_edit),
                    onClick = onRename,
                    enabled = !busy,
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = onDelete,
                    enabled = !busy,
                    filled = false,
                    destructive = true,
                    modifier = Modifier.weight(1f),
                )
            }
            if (actionUrl != null) {
                GlassDivider(
                    modifier = Modifier.padding(
                        top = HertzDimensions.GridMedium,
                        bottom = HertzDimensions.GridMedium,
                    ),
                )
                Text(
                    text = actionUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PublicBadge() {
    GlassSurface(
        shape = HertzShapes.Pill,
        fill = MaterialTheme.colorScheme.primaryContainer,
        showEdge = false,
        shadowElevation = HertzDimensions.NoElevation,
    ) {
        Text(
            text = stringResource(R.string.gerin_feature_public),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(
                horizontal = HertzDimensions.GridMedium,
                vertical = HertzDimensions.Grid,
            ),
        )
    }
}

@Composable
private fun OpenCopyActions(onOpen: () -> Unit, onCopy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        GlassPillButton(
            text = stringResource(R.string.gerin_feature_open),
            onClick = onOpen,
            filled = false,
            modifier = Modifier.weight(1f),
        )
        GlassPillButton(
            text = stringResource(R.string.gerin_feature_copy_link),
            onClick = onCopy,
            filled = false,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SpaceDetailDialog(
    name: String,
    title: String?,
    description: String?,
    url: String?,
    createdAtEpochMs: Long,
    updatedAtEpochMs: Long,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
) {
    val actionUrl = heygerinSpaceActionUrlOrNull(url)
    HertzAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title?.takeIf { it.isNotBlank() } ?: name) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = HertzDimensions.DialogContentMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .softScrollFade(),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                if (!title.isNullOrBlank() && title != name) {
                    Text(text = name, style = MaterialTheme.typography.labelSmall, color = HertzGlass.accentText())
                }
                if (!description.isNullOrBlank()) {
                    Text(text = description, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = stringResource(R.string.gerin_feature_public),
                    style = MaterialTheme.typography.labelSmall,
                    color = HertzGlass.accentText(),
                )
                if (actionUrl != null) {
                    SelectionContainer {
                        Text(text = actionUrl, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    text = stringResource(
                        R.string.gerin_feature_created_at,
                        formatTimestamp(createdAtEpochMs),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.gerin_feature_updated_at,
                        formatTimestamp(updatedAtEpochMs),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            GlassTextButton(stringResource(R.string.common_close), onClick = onDismiss)
        },
        confirmButton = {
            GlassPillButton(
                text = stringResource(R.string.gerin_feature_open),
                onClick = {
                    onOpen()
                    onDismiss()
                },
            )
        },
    )
}

private fun copyPublicSpaceLink(clipboard: ClipboardManager, url: String?): Boolean {
    val actionUrl = heygerinSpaceActionUrlOrNull(url) ?: return false
    clipboard.setText(AnnotatedString(actionUrl))
    return true
}

internal fun openPublicSpaceLink(context: Context, url: String?): Boolean {
    val actionUrl = heygerinSpaceActionUrlOrNull(url) ?: return false
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(actionUrl)))
    }.isSuccess
}

@Composable
private fun GalleryFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val spaces by viewModel.gallery.collectAsState()
    val busy by viewModel.galleryBusy.collectAsState()
    val errorCode by viewModel.galleryError.collectAsState()
    val pagination by viewModel.galleryPagination.collectAsState()
    var query by remember { mutableStateOf("") }
    var detailSpace by remember { mutableStateOf<AgentGallerySpace?>(null) }
    FeaturePage(
        title = stringResource(R.string.gerin_gallery_title),
        subtitle = stringResource(R.string.gerin_gallery_subtitle),
        onBack = onBack,
        busy = busy,
        errorCode = errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "search") {
            Column {
                HertzTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.gerin_gallery_search_label)) },
                    placeholder = { Text(stringResource(R.string.gerin_gallery_search_placeholder)) },
                    singleLine = true,
                    enabled = !busy,
                )
                GlassPillButton(
                    text = stringResource(R.string.gerin_gallery_search_label),
                    onClick = { viewModel.searchGallery(query) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
                )
            }
        }
        if (spaces.isEmpty() && !busy) item(key = "empty") {
            FeatureEmpty(stringResource(R.string.gerin_gallery_empty))
        }
        items(spaces, key = { it.id }) { space ->
            HertzListRow {
            GalleryCard(
                space = space,
                onOpen = { detailSpace = space },
                onOpenExternal = {
                    if (!openPublicSpaceLink(context, space.url)) viewModel.showNotice("OPEN_FAILED")
                },
                onCopy = {
                    val copied = copyPublicSpaceLink(clipboard, space.url)
                    viewModel.showNotice(if (copied) "LINK_COPIED" else "COPY_FAILED")
                },
            )
            }
        }
        if (pagination.hasMore) {
            item(key = "more") {
                GlassTextButton(
                    text = stringResource(R.string.gerin_feature_load_more),
                    onClick = viewModel::loadMoreGallery,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "public-note") {
            Text(
                text = stringResource(R.string.gerin_gallery_public_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val currentDetail = detailSpace
    if (currentDetail != null) {
        SpaceDetailDialog(
            name = currentDetail.name,
            title = currentDetail.title,
            description = currentDetail.description,
            url = currentDetail.url,
            createdAtEpochMs = currentDetail.createdAtEpochMs,
            updatedAtEpochMs = currentDetail.updatedAtEpochMs,
            onDismiss = { detailSpace = null },
            onOpen = {
                if (!openPublicSpaceLink(context, currentDetail.url)) viewModel.showNotice("OPEN_FAILED")
            },
        )
    }
}

@Composable
private fun GalleryCard(
    space: AgentGallerySpace,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit,
    onCopy: () -> Unit,
) {
    val actionUrl = heygerinSpaceActionUrlOrNull(space.url)
    val displayTitle = space.title?.takeIf { it.isNotBlank() } ?: space.name
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PublicBadge()
            }
            if (displayTitle != space.name) {
                Text(
                    text = space.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = HertzGlass.accentText(),
                    modifier = Modifier.padding(top = HertzDimensions.Grid),
                )
            }
            if (!space.description.isNullOrBlank()) {
                Text(
                    text = space.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HertzDimensions.Grid),
                )
            }
            OpenCopyActions(onOpen = onOpenExternal, onCopy = onCopy)
            if (actionUrl != null) {
                GlassDivider(
                    modifier = Modifier.padding(
                        top = HertzDimensions.GridMedium,
                        bottom = HertzDimensions.GridMedium,
                    ),
                )
                Text(
                    text = actionUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FilesFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val files by viewModel.files.collectAsState()
    val busy by viewModel.filesBusy.collectAsState()
    val errorCode by viewModel.filesError.collectAsState()
    val hasMore by viewModel.filesHasMore.collectAsState()
    val usedBytes by viewModel.filesUsedBytes.collectAsState()
    val quotaBytes by viewModel.filesQuotaBytes.collectAsState()
    var deleteId by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.uploadFile(uri)
    }
    FeaturePage(
        title = stringResource(R.string.gerin_files_title),
        subtitle = "",
        onBack = onBack,
        busy = busy && files.isEmpty(),
        errorCode = errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "header-card") {
            val fraction = storageQuotaFraction(usedBytes, quotaBytes)
            val percent = NumberFormat.getPercentInstance().format(fraction)
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HertzDimensions.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.gerin_files_quota_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${formatBytes(usedBytes)} / ${formatBytes(quotaBytes)} ($percent)",
                            style = MaterialTheme.typography.labelSmall,
                            color = HertzGlass.contentOnGlass(),
                        )
                    }
                    HertzLinearProgressIndicator(
                        progress = fraction,
                        trackColor = HertzGlass.stroke(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    GlassPillButton(
                        text = stringResource(R.string.gerin_files_upload),
                        icon = HertzIcons.Plus,
                        onClick = { picker.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HertzDimensions.Grid),
                    )
                }
            }
        }
        if (files.isEmpty() && !busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_files_empty)) }
        }
        if (files.isNotEmpty()) {
            item(key = "files-card") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid)
                            .animateContentSize(HertzMotion.containerSpec()),
                    ) {
                        files.forEachIndexed { index, file ->
                            if (index > 0) GlassDivider()
                            CompactFileRow(
                                file = file,
                                busy = busy,
                                expanded = expandedId == file.id,
                                onToggle = {
                                    expandedId = if (expandedId == file.id) null else file.id
                                },
                                onDownload = { viewModel.downloadFile(file) },
                                onDelete = { deleteId = file.id },
                            )
                        }
                    }
                }
            }
        }
        if (hasMore) {
            item(key = "more") {
                GlassTextButton(
                    text = stringResource(R.string.gerin_feature_load_more),
                    onClick = viewModel::loadMoreFiles,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    val pendingDelete = deleteId
    if (pendingDelete != null) {
        HertzAlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text(stringResource(R.string.gerin_files_delete_title)) },
            text = { Text(stringResource(R.string.gerin_files_delete_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { deleteId = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = { viewModel.deleteFile(pendingDelete) { deleteId = null } },
                    enabled = !busy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun CompactFileRow(
    file: AgentFileMeta,
    busy: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "fileExpand",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onToggle)
            .padding(vertical = HertzDimensions.GridLarge),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.filename,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = if (expanded) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatBytes(file.sizeBytes)} · ${formatTimestamp(file.createdAtEpochMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(HertzShapes.Pill)
                    .background(HertzGlass.fillRaised())
                    .clickable(enabled = !busy, onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HertzIcons.Download,
                    contentDescription = stringResource(R.string.gerin_files_download),
                    tint = HertzGlass.contentOnGlass(),
                    modifier = Modifier.size(HertzDimensions.IconSizeSmall),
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.GridMedium),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                if (file.mime.isNotBlank()) {
                    Text(
                        text = file.mime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    GlassPillButton(
                        text = stringResource(R.string.gerin_files_download),
                        onClick = onDownload,
                        enabled = !busy,
                        filled = false,
                        modifier = Modifier.weight(1f),
                    )
                    GlassPillButton(
                        text = stringResource(R.string.common_delete),
                        onClick = onDelete,
                        enabled = !busy,
                        filled = false,
                        destructive = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DevicesFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.devicesState.collectAsState()
    var pendingRevoke by remember { mutableStateOf<AgentDeviceLink?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    FeaturePage(
        title = stringResource(R.string.gerin_devices_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && state.links.isEmpty(),
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (!state.busy && state.links.isEmpty() && state.errorCode == null) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_devices_empty)) }
        }
        if (state.links.isNotEmpty()) {
            item(key = "devices-list") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridMedium)
                            .animateContentSize(HertzMotion.containerSpec()),
                    ) {
                        state.links.forEachIndexed { index, link ->
                            if (index > 0) GlassDivider()
                            val expanded = expandedId == link.linkId
                            val rotation by animateFloatAsState(
                                targetValue = if (expanded) 180f else 0f,
                                animationSpec = HertzMotion.microSpec(),
                                label = "deviceExpand",
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HertzShapes.Small)
                                    .clickable { expandedId = if (expanded) null else link.linkId }
                                    .padding(vertical = HertzDimensions.GridLarge),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                        ) {
                                            Text(
                                                text = link.deviceName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (link.current) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(HertzShapes.Pill)
                                                        .background(HertzGlass.fillAccentTint())
                                                        .padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.gerin_devices_current),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = HertzGlass.accentText(),
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${link.appVersion} · ${formatTimestamp(link.lastSeenAtEpochMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = HertzDimensions.GridMedium),
                                        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    ) {
                                        if (link.scopes.isNotEmpty()) {
                                            Text(
                                                text = link.scopes.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        GlassPillButton(
                                            text = stringResource(R.string.gerin_devices_revoke),
                                            onClick = { pendingRevoke = link },
                                            enabled = !state.busy,
                                            filled = false,
                                            destructive = true,
                                            modifier = Modifier.fillMaxWidth(),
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
    val pending = pendingRevoke
    if (pending != null) {
        HertzAlertDialog(
            onDismissRequest = { pendingRevoke = null },
            title = { Text(stringResource(R.string.gerin_devices_revoke_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = HertzDimensions.DialogContentMaxHeight)
                        .verticalScroll(rememberScrollState())
                        .softScrollFade(),
                ) {
                    Text(stringResource(R.string.gerin_devices_revoke_body))
                }
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { pendingRevoke = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_devices_revoke),
                    onClick = {
                        viewModel.revokeDevice(pending.linkId) { pendingRevoke = null }
                    },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun VaultFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val credentials by viewModel.vaultCredentials.collectAsState()
    val scopeRequired by viewModel.vaultScopeRequired.collectAsState()
    val busy by viewModel.vaultBusy.collectAsState()
    val errorCode by viewModel.vaultError.collectAsState()
    var consentOpen by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var credentialAction by remember { mutableStateOf<CredentialAction?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    FeaturePage(
        title = stringResource(R.string.gerin_agent_password_manager),
        subtitle = "",
        onBack = onBack,
        busy = busy && credentials.isEmpty(),
        errorCode = errorCode,
        noticeCode = noticeCode,
    ) {
        if (scopeRequired) {
            item(key = "pairing-required") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(HertzDimensions.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Text(
                            text = stringResource(R.string.gerin_vault_pairing_required),
                            style = MaterialTheme.typography.titleSmall,
                            color = HertzGlass.accentText(),
                        )
                        Text(
                            text = stringResource(R.string.gerin_vault_scope_missing_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        GlassPillButton(
                            text = stringResource(R.string.gerin_vault_consent_title),
                            onClick = { consentOpen = true },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else if (errorCode == "VAULT_NOT_PAIRED") {
            item(key = "not-paired") { FeatureEmpty(stringResource(R.string.gerin_feature_not_paired)) }
        } else {
            item(key = "add") {
                GlassPillButton(
                    text = stringResource(R.string.gerin_vault_add_title),
                    icon = HertzIcons.Plus,
                    onClick = { addOpen = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (credentials.isEmpty() && !busy) {
                item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_vault_empty)) }
            }
            if (credentials.isNotEmpty()) {
                item(key = "vault-list") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridMedium)
                                .animateContentSize(HertzMotion.containerSpec()),
                        ) {
                            credentials.forEachIndexed { index, credential ->
                                if (index > 0) GlassDivider()
                                VaultCredentialRow(
                                    credential = credential,
                                    expanded = expandedId == credential.id,
                                    busy = busy,
                                    onToggle = {
                                        expandedId = if (expandedId == credential.id) null else credential.id
                                    },
                                    onDelete = { credentialAction = CredentialAction(credential.id, false) },
                                    onRevoke = { credentialAction = CredentialAction(credential.id, true) },
                                )
                            }
                        }
                    }
                }
            }
            item(key = "security-note") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                    ) {
                        Icon(
                            imageVector = HertzIcons.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                        )
                        Text(
                            text = stringResource(R.string.gerin_vault_password_never_returned),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
    if (consentOpen) {
        HertzAlertDialog(
            onDismissRequest = { consentOpen = false },
            title = { Text(stringResource(R.string.gerin_vault_consent_title)) },
            text = { Text(stringResource(R.string.gerin_vault_consent_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { consentOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_vault_consent_confirm),
                    onClick = {
                        consentOpen = false
                        viewModel.pairVault()
                    },
                )
            },
        )
    }
    if (addOpen) {
        var origin by remember(addOpen) { mutableStateOf("") }
        var label by remember(addOpen) { mutableStateOf("") }
        var username by remember(addOpen) { mutableStateOf("") }
        var newPassword by remember(addOpen) { mutableStateOf("") }
        val originValid = isValidVaultOrigin(origin)
        HertzAlertDialog(
            onDismissRequest = { addOpen = false },
            title = { Text(stringResource(R.string.gerin_vault_add_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .softScrollFade(),
                ) {
                    HertzTextField(
                        value = origin,
                        onValueChange = { origin = it },
                        label = { Text(stringResource(R.string.gerin_vault_origin_label)) },
                        placeholder = { Text(stringResource(R.string.gerin_vault_origin_placeholder)) },
                        singleLine = true,
                        enabled = !busy,
                        isError = origin.isNotBlank() && !originValid,
                        supportingText = if (origin.isNotBlank() && !originValid) {
                            { Text(stringResource(R.string.gerin_vault_origin_invalid)) }
                        } else {
                            null
                        },
                    )
                    HertzTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(R.string.gerin_vault_label_label)) },
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                    HertzTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(stringResource(R.string.gerin_vault_username_label)) },
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                    HertzTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(stringResource(R.string.gerin_vault_new_password_label)) },
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                }
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { addOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_save),
                    onClick = {
                        viewModel.saveVaultCredential(origin, label, username, newPassword) { success ->
                            newPassword = ""
                            if (success) addOpen = false
                        }
                    },
                    enabled = !busy && originValid && label.isNotBlank() &&
                        username.isNotBlank() && newPassword.isNotEmpty(),
                )
            },
        )
    }
    val pendingAction = credentialAction
    if (pendingAction != null) {
        HertzAlertDialog(
            onDismissRequest = { credentialAction = null },
            title = {
                Text(
                    stringResource(
                        if (pendingAction.revoke) R.string.gerin_vault_revoke_title
                        else R.string.gerin_vault_delete_title,
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        if (pendingAction.revoke) R.string.gerin_vault_revoke_body
                        else R.string.gerin_vault_delete_body,
                    ),
                )
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { credentialAction = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(
                        if (pendingAction.revoke) R.string.gerin_vault_revoke else R.string.common_delete,
                    ),
                    onClick = {
                        if (pendingAction.revoke) {
                            viewModel.revokeVaultCredential(pendingAction.id) { credentialAction = null }
                        } else {
                            viewModel.deleteVaultCredential(pendingAction.id) { credentialAction = null }
                        }
                    },
                    enabled = !busy,
                    destructive = !pendingAction.revoke,
                )
            },
        )
    }
}

private data class CredentialAction(val id: String, val revoke: Boolean)

@Composable
private fun VaultCredentialRow(
    credential: VaultCredentialMetadata,
    expanded: Boolean,
    busy: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onRevoke: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "vaultExpand",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onToggle)
            .padding(vertical = HertzDimensions.GridLarge),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = credential.label?.takeIf { it.isNotBlank() } ?: credential.origin,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val summary = listOfNotNull(
                    credential.username?.takeIf { it.isNotBlank() },
                    credential.origin.takeIf { it != credential.label },
                ).joinToString(" · ")
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = HertzDimensions.Grid),
                    )
                }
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.GridMedium),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
            ) {
                Text(
                    text = credential.origin,
                    style = MaterialTheme.typography.labelSmall,
                    color = HertzGlass.accentText(),
                )
                if (credential.always) {
                    Text(
                        text = stringResource(R.string.gerin_vault_always),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (credential.automaticPaused) {
                    Text(
                        text = stringResource(R.string.gerin_vault_automatic_paused),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HertzDimensions.Grid),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    if (credential.always) {
                        GlassPillButton(
                            text = stringResource(R.string.gerin_vault_revoke),
                            onClick = onRevoke,
                            enabled = !busy,
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    GlassPillButton(
                        text = stringResource(R.string.common_delete),
                        onClick = onDelete,
                        enabled = !busy,
                        filled = false,
                        destructive = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun featureErrorText(code: String): String = stringResource(
    when (code) {
        "NOT_PAIRED", "VAULT_NOT_PAIRED" -> R.string.gerin_feature_not_paired
        "E_SCOPE_MISSING", "E_SCOPE_DENIED", "E_FORBIDDEN_SCOPE", "VAULT_REPAIR_REQUIRED" ->
            R.string.gerin_feature_scope_missing
        "E_VERSION_CONFLICT" -> R.string.gerin_memory_version_conflict
        "E_MEMORY_FULL" -> R.string.gerin_memory_limits
        "E_AGENT_PREPARING" -> R.string.gerin_memory_not_ready
        "E_TOTP_REQUIRED" -> R.string.gerin_vault_totp_required
        "E_TOTP_INVALID", "E_REAUTH_FAILED" -> R.string.gerin_vault_unlock_failed
        "E_VAULT_LOCKED" -> R.string.gerin_vault_locked
        "VAULT_INVALID_ORIGIN" -> R.string.gerin_vault_origin_invalid
        "E_FILE_TOO_LARGE" -> R.string.gerin_files_too_large
        "E_INVALID_FILE" -> R.string.gerin_files_pick_failed
        "E_UNAUTHENTICATED", "E_TOKEN_EXPIRED", "E_LINK_REVOKED" ->
            R.string.gerin_account_error_session
        "E_INVALID_REQUEST" -> R.string.gerin_account_error_invalid_request
        "E_NOT_FOUND", "E_ROOM_NOT_FOUND", "E_CONVERSATION_NOT_FOUND" -> R.string.gerin_account_error_not_found
        "E_NOT_CONNECTED" -> R.string.gerin_account_error_not_connected
        "E_SUBSCRIPTION" -> R.string.gerin_account_error_subscription
        "E_GMAIL_REJECTED" -> R.string.gerin_account_error_gmail_rejected
        "E_CALENDAR_SYNC_FAILED" -> R.string.gerin_account_error_calendar_sync
        "E_PAST_ONCE" -> R.string.gerin_account_error_past_once
        "E_READ_ONLY" -> R.string.gerin_calendar_read_only
        "E_UNAVAILABLE" -> R.string.gerin_account_error_unavailable
        "CONTRACT_OR_NETWORK_ERROR", "VAULT_NETWORK_ERROR", "VAULT_CONTRACT_ERROR",
        "VAULT_SESSION_ERROR", "VAULT_REQUEST_FAILED" -> R.string.gerin_feature_error
        else -> R.string.gerin_feature_error
    },
)

@Composable
internal fun featureNoticeText(code: String): String = stringResource(
    when (code) {
        "SAVED" -> R.string.gerin_feature_saved
        "DELETED" -> R.string.gerin_feature_deleted
        "SPACE_CREATED" -> R.string.gerin_spaces_created
        "FILE_UPLOADED" -> R.string.gerin_files_uploaded
        "FILE_DOWNLOADED" -> R.string.gerin_files_downloaded
        "VAULT_SAVED" -> R.string.gerin_vault_saved
        "VAULT_REVOKED" -> R.string.gerin_vault_revoked
        "DEVICE_REVOKED" -> R.string.gerin_devices_revoked
        "MEMORY_CONFLICT" -> R.string.gerin_memory_version_conflict
        "ACCOUNT_CONNECTED" -> R.string.gerin_account_connected
        "ACCOUNT_DISCONNECTED" -> R.string.gerin_account_disconnected
        "ACCOUNT_SYNC_STARTED" -> R.string.gerin_account_sync_started
        "ACCOUNT_SCHEDULE_UPDATED" -> R.string.gerin_account_schedule_updated
        "BEHAVIOR_PROFILE_INCOMPLETE" -> R.string.gerin_account_behavior_incomplete
        "BEHAVIOR_CONFLICT" -> R.string.gerin_account_behavior_conflict
        "CALENDAR_CONFLICT" -> R.string.gerin_calendar_conflict
        "CALENDAR_READ_ONLY" -> R.string.gerin_calendar_read_only
        "LINK_COPIED" -> R.string.gerin_feature_link_copied
        "COPY_FAILED" -> R.string.gerin_feature_copy_failed
        "OPEN_FAILED" -> R.string.gerin_feature_open_failed
        else -> R.string.gerin_feature_action_failed
    },
)

internal fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
        .format(Date(epochMs))
}

internal fun formatBytes(value: Long): String {
    if (value <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var amount = value.toDouble()
    var unit = 0
    while (amount >= 1024.0 && unit < units.lastIndex) {
        amount /= 1024.0
        unit += 1
    }
    return if (unit == 0) {
        "$value ${units[unit]}"
    } else {
        String.format(Locale.getDefault(), "%.1f %s", amount, units[unit])
    }
}
