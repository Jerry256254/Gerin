package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.features.ActiveRoomChat
import cz.kuclab.hertzchat.data.agent.features.GerinAccountSectionState
import cz.kuclab.hertzchat.network.agent.account.AccountRoom
import cz.kuclab.hertzchat.network.agent.account.AccountRoomChat
import cz.kuclab.hertzchat.network.agent.account.isValidRoomName
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzTextField
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes

/**
 * Compact OLED + crimson frosted-glass Rooms (projects) bottom sheet.
 * Lets the user switch between the Main Chat and any Room chat, create/rename/
 * reorder/delete Rooms, and create/delete chats inside Rooms.
 */
@Composable
internal fun GerinRoomsSheet(
    state: GerinAccountSectionState<List<AccountRoom>>,
    activeChat: ActiveRoomChat?,
    onSelectMainChat: () -> Unit,
    onSelectRoomChat: (AccountRoom, AccountRoomChat) -> Unit,
    onCreateRoom: (String) -> Unit,
    onRenameRoom: (String, String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onCreateChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onMoveRoom: (String, Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    val rooms = state.data.orEmpty()
    var createDialogOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<AccountRoom?>(null) }
    var deleteRoomTarget by remember { mutableStateOf<AccountRoom?>(null) }
    var deleteChatTarget by remember { mutableStateOf<AccountRoomChat?>(null) }
    var expandedRoomId by remember(activeChat?.roomId) { mutableStateOf(activeChat?.roomId) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 580.dp)
            .padding(horizontal = HertzDimensions.ScreenPadding)
            .padding(bottom = HertzDimensions.CardPadding),
        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        // Header row: title + create Room primary pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(HertzShapes.Pill)
                    .background(HertzGlass.fillAccentTint()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HertzIcons.Rooms,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                )
            }
            Text(
                text = stringResource(R.string.gerin_rooms_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HertzGlass.contentOnGlass(),
                modifier = Modifier.weight(1f),
            )
            GlassPillButton(
                text = stringResource(R.string.gerin_rooms_create),
                icon = HertzIcons.Plus,
                onClick = { createDialogOpen = true },
                enabled = !state.busy,
            )
        }

        // Main Chat quick entry
        val inMainChat = activeChat == null
        GlassSurface(
            shape = HertzShapes.CardInner,
            fill = if (inMainChat) HertzGlass.fillAccentTint() else HertzGlass.fill(),
            accentEdge = inMainChat,
            shadowElevation = HertzDimensions.NoElevation,
            onClick = onSelectMainChat,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridLarge),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Icon(
                    imageVector = HertzIcons.Agent,
                    contentDescription = null,
                    tint = if (inMainChat) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                    modifier = Modifier.size(HertzDimensions.IconSize),
                )
                Text(
                    text = stringResource(R.string.gerin_rooms_main_chat),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (inMainChat) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                    modifier = Modifier.weight(1f),
                )
                if (inMainChat) {
                    Icon(
                        imageVector = HertzIcons.Check,
                        contentDescription = null,
                        tint = HertzGlass.accentText(),
                        modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                    )
                }
            }
        }

        if (state.errorCode != null) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridMedium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Text(
                        text = featureErrorText(state.errorCode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    GlassTextButton(
                        text = stringResource(R.string.common_retry),
                        onClick = onRetry,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            when {
                state.busy && rooms.isEmpty() -> {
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
                                text = stringResource(R.string.gerin_feature_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                rooms.isEmpty() -> {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.gerin_rooms_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(HertzDimensions.CardPadding),
                        )
                    }
                }
                else -> {
                    rooms.forEachIndexed { index, room ->
                        val expanded = expandedRoomId == room.id || rooms.size == 1
                        RoomProjectCard(
                            room = room,
                            expanded = expanded,
                            activeChatId = activeChat?.chatId,
                            canMoveUp = index > 0,
                            canMoveDown = index < rooms.lastIndex,
                            busy = state.busy,
                            onToggleExpand = {
                                expandedRoomId = if (expanded && rooms.size > 1) null else room.id
                            },
                            onSelectChat = { chat -> onSelectRoomChat(room, chat) },
                            onNewChat = { onCreateChat(room.id) },
                            onRename = { renameTarget = room },
                            onDeleteRoom = { deleteRoomTarget = room },
                            onDeleteChat = { chat -> deleteChatTarget = chat },
                            onMoveUp = { onMoveRoom(room.id, true) },
                            onMoveDown = { onMoveRoom(room.id, false) },
                        )
                    }
                }
            }
        }
    }

    if (createDialogOpen) {
        RoomNameDialog(
            title = stringResource(R.string.gerin_rooms_create),
            initial = "",
            busy = state.busy,
            onDismiss = { createDialogOpen = false },
            onConfirm = { name ->
                createDialogOpen = false
                onCreateRoom(name)
            },
        )
    }

    renameTarget?.let { target ->
        RoomNameDialog(
            title = stringResource(R.string.gerin_rooms_rename),
            initial = target.name,
            busy = state.busy,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                renameTarget = null
                onRenameRoom(target.id, name)
            },
        )
    }

    deleteRoomTarget?.let { target ->
        HertzAlertDialog(
            onDismissRequest = { deleteRoomTarget = null },
            title = { Text(stringResource(R.string.gerin_rooms_delete_title)) },
            text = { Text(stringResource(R.string.gerin_rooms_delete_body, target.name)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { deleteRoomTarget = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = {
                        val id = target.id
                        deleteRoomTarget = null
                        onDeleteRoom(id)
                    },
                    destructive = true,
                )
            },
        )
    }

    deleteChatTarget?.let { target ->
        HertzAlertDialog(
            onDismissRequest = { deleteChatTarget = null },
            title = { Text(stringResource(R.string.gerin_rooms_delete_chat_title)) },
            text = { Text(stringResource(R.string.gerin_rooms_delete_chat_body, target.name)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { deleteChatTarget = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = {
                        val id = target.id
                        deleteChatTarget = null
                        onDeleteChat(id)
                    },
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun RoomProjectCard(
    room: AccountRoom,
    expanded: Boolean,
    activeChatId: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    busy: Boolean,
    onToggleExpand: () -> Unit,
    onSelectChat: (AccountRoomChat) -> Unit,
    onNewChat: () -> Unit,
    onRename: () -> Unit,
    onDeleteRoom: () -> Unit,
    onDeleteChat: (AccountRoomChat) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "roomExpand",
    )
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridMedium)
                .animateContentSize(HertzMotion.containerSpec()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HertzShapes.Small)
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = HertzDimensions.Grid),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Text(
                            text = room.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = HertzGlass.contentOnGlass(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillRaised())
                                .padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp),
                        ) {
                            Text(
                                text = room.chats.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!room.folder.isNullOrBlank()) {
                        Text(
                            text = room.folder,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillAccentTint())
                        .clickable(enabled = !busy, onClick = onNewChat),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HertzIcons.Plus,
                        contentDescription = stringResource(R.string.gerin_rooms_new_chat),
                        tint = HertzGlass.accentText(),
                        modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                    )
                }
                Icon(
                    imageVector = HertzIcons.ScrollDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(HertzDimensions.IconSizeSmall)
                        .rotate(rotation),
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
                    GlassDivider()
                    if (room.chats.isEmpty()) {
                        Text(
                            text = stringResource(R.string.gerin_rooms_no_chats),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = HertzDimensions.Grid),
                        )
                    } else {
                        room.chats.forEach { chat ->
                            val isSelected = chat.id == activeChatId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HertzShapes.Small)
                                    .background(
                                        if (isSelected) HertzGlass.fillAccentTint() else HertzGlass.fillRaised().copy(alpha = 0.45f),
                                    )
                                    .clickable { onSelectChat(chat) }
                                    .padding(
                                        start = HertzDimensions.GridLarge,
                                        end = HertzDimensions.Grid,
                                        top = HertzDimensions.GridMedium,
                                        bottom = HertzDimensions.GridMedium,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                            ) {
                                Text(
                                    text = chat.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(HertzShapes.Pill)
                                        .clickable(enabled = !busy) { onDeleteChat(chat) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = HertzIcons.Delete,
                                        contentDescription = stringResource(R.string.common_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HertzDimensions.Grid),
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassTextButton(
                            text = stringResource(R.string.gerin_rooms_new_chat),
                            onClick = onNewChat,
                            enabled = !busy,
                        )
                        GlassTextButton(
                            text = stringResource(R.string.gerin_feature_edit),
                            onClick = onRename,
                            enabled = !busy,
                        )
                        if (canMoveUp) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(HertzShapes.Pill)
                                    .background(HertzGlass.fillRaised())
                                    .clickable(enabled = !busy, onClick = onMoveUp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = HertzIcons.ScrollDown,
                                    contentDescription = null,
                                    tint = HertzGlass.contentOnGlass(),
                                    modifier = Modifier
                                        .size(14.dp)
                                        .rotate(180f),
                                )
                            }
                        }
                        if (canMoveDown) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(HertzShapes.Pill)
                                    .background(HertzGlass.fillRaised())
                                    .clickable(enabled = !busy, onClick = onMoveDown),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = HertzIcons.ScrollDown,
                                    contentDescription = null,
                                    tint = HertzGlass.contentOnGlass(),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f))
                        GlassTextButton(
                            text = stringResource(R.string.common_delete),
                            onClick = onDeleteRoom,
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
private fun RoomNameDialog(
    title: String,
    initial: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial) }
    val valid = isValidRoomName(name)
    HertzAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            HertzTextField(
                value = name,
                onValueChange = { name = it.take(120) },
                label = { Text(stringResource(R.string.gerin_feature_name_label)) },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            GlassTextButton(stringResource(R.string.common_cancel), onClick = onDismiss)
        },
        confirmButton = {
            GlassPillButton(
                text = stringResource(R.string.common_save),
                onClick = { onConfirm(name) },
                enabled = !busy && valid,
            )
        },
    )
}
