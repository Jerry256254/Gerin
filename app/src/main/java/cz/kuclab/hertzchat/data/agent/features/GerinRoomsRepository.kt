package cz.kuclab.hertzchat.data.agent.features

import android.content.Context
import cz.kuclab.hertzchat.data.agent.ActiveAgentJob
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.data.agent.applyReceiptJob
import cz.kuclab.hertzchat.data.agent.currentStopJob
import cz.kuclab.hertzchat.network.agent.AgentApiException
import cz.kuclab.hertzchat.network.agent.AgentAttachment
import cz.kuclab.hertzchat.network.agent.AgentChannelEvent
import cz.kuclab.hertzchat.network.agent.AgentDeletedEvent
import cz.kuclab.hertzchat.network.agent.AgentDeliveryState
import cz.kuclab.hertzchat.network.agent.AgentErrorEvent
import cz.kuclab.hertzchat.network.agent.AgentJobActivityEvent
import cz.kuclab.hertzchat.network.agent.AgentJobDraft
import cz.kuclab.hertzchat.network.agent.AgentJobDraftsEvent
import cz.kuclab.hertzchat.network.agent.AgentJobStateEvent
import cz.kuclab.hertzchat.network.agent.AgentJobStepEvent
import cz.kuclab.hertzchat.network.agent.AgentJobTypingEvent
import cz.kuclab.hertzchat.network.agent.AgentMessage
import cz.kuclab.hertzchat.network.agent.AgentMessageEvent
import cz.kuclab.hertzchat.network.agent.AgentOutgoingAttachment
import cz.kuclab.hertzchat.network.agent.AgentProgress
import cz.kuclab.hertzchat.network.agent.AgentProgressEvent
import cz.kuclab.hertzchat.network.agent.AgentSession
import cz.kuclab.hertzchat.network.agent.AgentStoppedEvent
import cz.kuclab.hertzchat.network.agent.AgentTool
import cz.kuclab.hertzchat.network.agent.GerinAgentApi
import cz.kuclab.hertzchat.network.agent.GerinAgentContract
import cz.kuclab.hertzchat.network.agent.account.AccountRoom
import cz.kuclab.hertzchat.network.agent.account.AccountRoomChat
import cz.kuclab.hertzchat.network.agent.account.GerinAccountApi
import cz.kuclab.hertzchat.network.agent.account.GerinAccountContract
import cz.kuclab.hertzchat.network.agent.account.isValidConversationId
import cz.kuclab.hertzchat.network.agent.account.isValidRoomId
import cz.kuclab.hertzchat.network.agent.account.isValidRoomName
import cz.kuclab.hertzchat.network.agent.account.normalizeRoomName
import cz.kuclab.hertzchat.network.agent.agentMessageOriginAllowed
import cz.kuclab.hertzchat.network.agent.emptyActivityTools
import cz.kuclab.hertzchat.network.agent.features.AgentScopeException
import cz.kuclab.hertzchat.network.agent.features.GerinHistoryApi
import cz.kuclab.hertzchat.network.agent.features.GerinHistoryContract
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Identifies the currently open Room chat; null means the main chat is open. */
data class ActiveRoomChat(
    val roomId: String,
    val roomName: String,
    val chatId: String,
    val chatName: String,
)

/** Live state for the currently selected Room chat, isolated from the main chat DB & cursor. */
data class RoomChatSessionState(
    val messages: List<AgentMessage> = emptyList(),
    val busy: Boolean = false,
    val historyBusy: Boolean = false,
    val historyHasMore: Boolean = false,
    val historyErrorCode: String? = null,
    val activeJobs: List<ActiveAgentJob> = emptyList(),
    val stopInProgress: Boolean = false,
    val progress: AgentProgress? = null,
    val jobTyping: Boolean = false,
    val agentDrafts: List<AgentJobDraft> = emptyList(),
    val activityLabel: String? = null,
    val activityStep: String? = null,
    val activityTools: Map<String, Boolean> = emptyMap(),
    val errorCode: String? = null,
    val errorDetail: String? = null,
)

/**
 * Manages Rooms (projects) and multi-conversation Room chats over the live
 * channel v1 contract (`/account/rooms` + `conversationId` selection).
 *
 * Each Room chat maintains its own `after` cursor (never reusing the main
 * chat's cursor) and its own SSE + job stream lifecycle.
 */
@Singleton
class GerinRoomsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val agentRepository: GerinAgentRepository,
    private val accountApi: GerinAccountApi,
    private val agentApi: GerinAgentApi,
    private val historyApi: GerinHistoryApi,
) {
    private val sessionAccess: GerinFeatureSessionAccess = agentRepository.asFeatureSessionAccess()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cursorPrefs = context.getSharedPreferences(CURSOR_PREFS_NAME, Context.MODE_PRIVATE)

    private val _rooms = MutableStateFlow<GerinAccountSectionState<List<AccountRoom>>>(GerinAccountSectionState())
    val rooms: StateFlow<GerinAccountSectionState<List<AccountRoom>>> = _rooms.asStateFlow()

    private val _activeChat = MutableStateFlow<ActiveRoomChat?>(null)
    val activeChat: StateFlow<ActiveRoomChat?> = _activeChat.asStateFlow()

    private val _chatState = MutableStateFlow(RoomChatSessionState())
    val chatState: StateFlow<RoomChatSessionState> = _chatState.asStateFlow()

    private val cachedMessages = ConcurrentHashMap<String, List<AgentMessage>>()
    private val nextBeforeByChat = ConcurrentHashMap<String, String>()
    private val historyLoadedChats = ConcurrentHashMap.newKeySet<String>()

    @Volatile private var foreground = false
    private var streamJob: Job? = null
    private var pollJob: Job? = null
    private var activeJobStream: Job? = null
    private var activeJobStreamId: String? = null

    // ---------- Rooms CRUD ----------

    suspend fun loadRooms(silentIfCached: Boolean = false) {
        val hadData = _rooms.value.data != null
        if (!silentIfCached || !hadData) {
            _rooms.update { it.copy(busy = true, errorCode = null, errorDetail = null) }
        }
        try {
            val loaded = sessionAccess.withValidSession(GerinAccountContract.SCOPE_READ) { session ->
                accountApi.getRooms(session.accessToken)
            }
            _rooms.value = GerinAccountSectionState(data = loaded, busy = false)
            syncActiveChatMetadata(loaded)
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            if (silentIfCached && hadData) {
                _rooms.update { it.copy(busy = false) }
            } else {
                _rooms.update { it.copy(busy = false, errorCode = mapRoomError(error), errorDetail = error.message) }
            }
        }
    }

    suspend fun createRoom(name: String): AccountRoom? {
        val normalized = normalizeRoomName(name)
        if (!isValidRoomName(normalized)) return null
        _rooms.update { it.copy(busy = true, errorCode = null) }
        return try {
            val created = sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                accountApi.createRoom(session.accessToken, normalized)
            }
            _rooms.update { current ->
                val updated = current.data.orEmpty().filterNot { it.id == created.id } + created
                current.copy(data = updated, busy = false, errorCode = null)
            }
            created
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _rooms.update { it.copy(busy = false, errorCode = mapRoomError(error)) }
            null
        }
    }

    suspend fun renameRoom(roomId: String, name: String): AccountRoom? {
        val normalized = normalizeRoomName(name)
        if (!isValidRoomId(roomId) || !isValidRoomName(normalized)) return null
        _rooms.update { it.copy(busy = true, errorCode = null) }
        return try {
            val renamed = sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                accountApi.renameRoom(session.accessToken, roomId, normalized)
            }
            _rooms.update { current ->
                val updated = current.data.orEmpty().map { if (it.id == roomId) renamed else it }
                current.copy(data = updated, busy = false, errorCode = null)
            }
            _activeChat.update { active ->
                if (active?.roomId == roomId) active.copy(roomName = renamed.name) else active
            }
            renamed
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _rooms.update { it.copy(busy = false, errorCode = mapRoomError(error)) }
            null
        }
    }

    suspend fun deleteRoom(roomId: String): Boolean {
        if (!isValidRoomId(roomId)) return false
        _rooms.update { it.copy(busy = true, errorCode = null) }
        return try {
            sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                accountApi.deleteRoom(session.accessToken, roomId)
            }
            val removedRoom = _rooms.value.data.orEmpty().firstOrNull { it.id == roomId }
            removedRoom?.chats?.forEach { chat ->
                cachedMessages.remove(chat.id)
                nextBeforeByChat.remove(chat.id)
                historyLoadedChats.remove(chat.id)
            }
            if (_activeChat.value?.roomId == roomId) {
                selectMainChat()
            }
            _rooms.update { current ->
                current.copy(
                    data = current.data.orEmpty().filterNot { it.id == roomId },
                    busy = false,
                    errorCode = null,
                )
            }
            true
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _rooms.update { it.copy(busy = false, errorCode = mapRoomError(error)) }
            false
        }
    }

    suspend fun createChatAndOpen(roomId: String): AccountRoomChat? {
        if (!isValidRoomId(roomId)) return null
        _rooms.update { it.copy(busy = true, errorCode = null) }
        return try {
            val result = sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                accountApi.createRoomChat(session.accessToken, roomId)
            }
            var targetRoom: AccountRoom? = null
            _rooms.update { current ->
                val updated = current.data.orEmpty().map { room ->
                    if (room.id == roomId) {
                        val nextRoom = room.copy(
                            chats = listOf(result.chat) + room.chats.filterNot { it.id == result.chat.id },
                        )
                        targetRoom = nextRoom
                        nextRoom
                    } else {
                        room
                    }
                }
                current.copy(data = updated, busy = false, errorCode = null)
            }
            val room = targetRoom ?: _rooms.value.data.orEmpty().firstOrNull { it.id == roomId }
            if (room != null) {
                selectRoomChat(room, result.chat)
            }
            result.chat
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _rooms.update { it.copy(busy = false, errorCode = mapRoomError(error)) }
            null
        }
    }

    suspend fun deleteChat(chatId: String): Boolean {
        if (!isValidConversationId(chatId)) return false
        _rooms.update { it.copy(busy = true, errorCode = null) }
        return try {
            sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                accountApi.deleteRoomChat(session.accessToken, chatId)
            }
            cachedMessages.remove(chatId)
            nextBeforeByChat.remove(chatId)
            historyLoadedChats.remove(chatId)
            if (_activeChat.value?.chatId == chatId) {
                selectMainChat()
            }
            _rooms.update { current ->
                val updated = current.data.orEmpty().map { room ->
                    room.copy(chats = room.chats.filterNot { it.id == chatId })
                }
                current.copy(data = updated, busy = false, errorCode = null)
            }
            true
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _rooms.update { it.copy(busy = false, errorCode = mapRoomError(error)) }
            false
        }
    }

    suspend fun moveRoom(roomId: String, up: Boolean): Boolean {
        val current = _rooms.value.data.orEmpty()
        val index = current.indexOfFirst { it.id == roomId }
        if (index < 0) return false
        val target = if (up) index - 1 else index + 1
        if (target !in current.indices) return false
        val reordered = current.toMutableList().apply {
            val item = removeAt(index)
            add(target, item)
        }
        val orderedIds = reordered.map { it.id }
        _rooms.update { it.copy(data = reordered.mapIndexed { i, r -> r.copy(order = i) }) }
        return try {
            sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                accountApi.reorderRooms(session.accessToken, orderedIds)
            }
            true
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _rooms.update { it.copy(data = current, errorCode = mapRoomError(error)) }
            false
        }
    }

    // ---------- Active conversation switching ----------

    fun selectMainChat() {
        stopRoomStreams()
        _activeChat.value = null
        _chatState.value = RoomChatSessionState()
    }

    fun selectRoomChat(room: AccountRoom, chat: AccountRoomChat) {
        val alreadyOpen = _activeChat.value?.chatId == chat.id
        _activeChat.value = ActiveRoomChat(
            roomId = room.id,
            roomName = room.name,
            chatId = chat.id,
            chatName = chat.name,
        )
        if (alreadyOpen) return
        stopRoomStreams()
        val cached = cachedMessages[chat.id].orEmpty()
        _chatState.value = RoomChatSessionState(
            messages = cached,
            busy = cached.isEmpty(),
            historyHasMore = nextBeforeByChat.containsKey(chat.id),
        )
        scope.launch {
            syncSelectedChat(chat.id, loadInitialHistory = chat.id !in historyLoadedChats)
            if (foreground && _activeChat.value?.chatId == chat.id) {
                startRoomStreams(chat.id)
            }
        }
    }

    fun startForeground() {
        foreground = true
        val open = _activeChat.value ?: return
        scope.launch {
            syncSelectedChat(open.chatId, loadInitialHistory = open.chatId !in historyLoadedChats)
            if (foreground && _activeChat.value?.chatId == open.chatId) {
                startRoomStreams(open.chatId)
            }
        }
    }

    fun stopForeground() {
        foreground = false
        stopRoomStreams()
    }

    fun clear() {
        stopRoomStreams()
        _activeChat.value = null
        _rooms.value = GerinAccountSectionState()
        _chatState.value = RoomChatSessionState()
        cachedMessages.clear()
        nextBeforeByChat.clear()
        historyLoadedChats.clear()
        runCatching { cursorPrefs.edit().clear().apply() }
    }

    // ---------- Room chat messaging, history, events & jobs ----------

    fun sendMessage(
        text: String,
        attachments: List<AgentOutgoingAttachment>,
        tools: List<AgentTool>,
        onAccepted: () -> Unit,
        onRejected: () -> Unit,
    ) {
        val open = _activeChat.value ?: run {
            onRejected()
            return
        }
        val chatId = open.chatId
        val cleanText = text.trim()
        val clientMessageId = "android-" + UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        onAccepted()

        scope.launch {
            val optimistic = AgentMessage(
                linkId = "room",
                messageId = clientMessageId,
                clientMessageId = clientMessageId,
                seq = 0L,
                fromMe = true,
                text = cleanText,
                createdAtEpochMs = now,
                deliveryState = AgentDeliveryState.SENDING,
                attachments = attachments.map {
                    AgentAttachment(
                        attachmentId = it.attachmentId ?: it.clientUploadId,
                        fileName = it.fileName,
                        mimeType = it.mimeType,
                        sizeBytes = it.sizeBytes,
                        localPath = it.path,
                    )
                },
                tools = tools,
            )
            mergeMessages(chatId, listOf(optimistic))
            if (_activeChat.value?.chatId == chatId) {
                _chatState.update { it.copy(progress = AgentProgress("thinking"), errorCode = null, errorDetail = null) }
            }
            try {
                val receipt = sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                    val uploadedIds = mutableListOf<String>()
                    attachments.forEach { attachment ->
                        val existingId = attachment.attachmentId
                        if (existingId != null) {
                            uploadedIds += existingId
                        } else {
                            val file = File(attachment.path)
                            val upload = agentApi.upload(
                                accessToken = session.accessToken,
                                clientUploadId = attachment.clientUploadId,
                                file = file,
                                mimeType = attachment.mimeType,
                                displayName = attachment.fileName,
                            )
                            uploadedIds += upload.attachmentId
                        }
                    }
                    agentApi.sendMessage(
                        accessToken = session.accessToken,
                        clientMessageId = clientMessageId,
                        text = cleanText,
                        attachmentIds = uploadedIds,
                        tools = tools,
                        conversationId = chatId,
                    )
                }
                val confirmed = optimistic.copy(
                    messageId = receipt.messageId,
                    seq = receipt.seq,
                    createdAtEpochMs = receipt.createdAtEpochMs,
                    deliveryState = AgentDeliveryState.SENT,
                    attachments = receipt.attachments.ifEmpty { optimistic.attachments },
                    tools = receipt.tools.ifEmpty { tools },
                )
                replaceOptimisticMessage(chatId, clientMessageId, confirmed)
                receipt.conversationName?.takeIf { it.isNotBlank() }?.let { newName ->
                    updateConversationName(chatId, newName)
                }
                if (_activeChat.value?.chatId == chatId) {
                    val receiptJob = ActiveAgentJob(
                        linkId = "room",
                        jobId = receipt.jobId,
                        messageId = receipt.messageId,
                        messageSeq = receipt.seq,
                        state = receipt.state,
                    )
                    _chatState.update { state ->
                        state.copy(activeJobs = state.activeJobs.applyReceiptJob(receiptJob))
                    }
                    if (receipt.state in GerinAgentContract.ACTIVE_JOB_STATES) {
                        ensureJobStream(chatId, receipt.jobId)
                    }
                }
                syncRoomEvents(chatId)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                markOptimisticFailed(chatId, clientMessageId)
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update {
                        it.copy(
                            progress = null,
                            jobTyping = false,
                            errorCode = mapRoomError(error),
                            errorDetail = formatRoomErrorDetail(error),
                        )
                    }
                }
            }
        }
    }

    fun stopWork(jobId: String) {
        val chatId = _activeChat.value?.chatId ?: return
        scope.launch {
            _chatState.update { it.copy(stopInProgress = true) }
            try {
                val snapshot = sessionAccess.withValidSession(GerinAccountContract.SCOPE_WRITE) { session ->
                    agentApi.stopJob(session.accessToken, jobId, conversationId = chatId)
                }
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update { state ->
                        val nextJobs = if (snapshot.terminal) {
                            state.activeJobs.filterNot { it.jobId == jobId }
                        } else {
                            state.activeJobs.map {
                                if (it.jobId == jobId) it.copy(state = snapshot.state, stopUnconfirmed = true) else it
                            }
                        }
                        state.copy(
                            activeJobs = nextJobs,
                            stopInProgress = false,
                            progress = if (nextJobs.isEmpty()) null else state.progress,
                            jobTyping = if (nextJobs.isEmpty()) false else state.jobTyping,
                            agentDrafts = if (nextJobs.isEmpty()) emptyList() else state.agentDrafts,
                        )
                    }
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update { it.copy(stopInProgress = false) }
                }
            }
        }
    }

    fun loadOlderHistory() {
        val chatId = _activeChat.value?.chatId ?: return
        val before = nextBeforeByChat[chatId] ?: return
        scope.launch {
            if (_activeChat.value?.chatId == chatId) {
                _chatState.update { it.copy(historyBusy = true, historyErrorCode = null) }
            }
            try {
                val page = sessionAccess.withValidSession(GerinHistoryContract.SCOPE_READ) { session ->
                    historyApi.history(
                        accessToken = session.accessToken,
                        limit = GerinHistoryContract.DEFAULT_LIMIT,
                        before = before,
                        conversationId = chatId,
                    )
                }
                applyHistoryPage(chatId, page)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update { it.copy(historyBusy = false, historyErrorCode = mapRoomError(error)) }
                }
            }
        }
    }

    fun retrySync() {
        val chatId = _activeChat.value?.chatId ?: return
        scope.launch {
            syncSelectedChat(chatId, loadInitialHistory = chatId !in historyLoadedChats)
        }
    }

    private suspend fun syncSelectedChat(chatId: String, loadInitialHistory: Boolean) {
        try {
            if (loadInitialHistory) {
                val page = sessionAccess.withValidSession(GerinHistoryContract.SCOPE_READ) { session ->
                    historyApi.history(
                        accessToken = session.accessToken,
                        limit = GerinHistoryContract.DEFAULT_LIMIT,
                        before = null,
                        conversationId = chatId,
                    )
                }
                historyLoadedChats.add(chatId)
                applyHistoryPage(chatId, page)
            }
            syncRoomEvents(chatId)
            syncRoomJobs(chatId)
            if (_activeChat.value?.chatId == chatId) {
                _chatState.update { it.copy(errorCode = null, errorDetail = null) }
            }
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            if (_activeChat.value?.chatId == chatId) {
                _chatState.update {
                    it.copy(
                        errorCode = mapRoomError(error),
                        errorDetail = formatRoomErrorDetail(error),
                    )
                }
            }
        } finally {
            if (_activeChat.value?.chatId == chatId) {
                _chatState.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun syncRoomEvents(chatId: String) {
        val sessionResult = runCatching {
            sessionAccess.withValidSession(GerinAccountContract.SCOPE_READ) { session ->
                var after = loadCursor(session.linkId, chatId)
                var pages = 0
                while (pages < 10) {
                    val page = agentApi.events(
                        accessToken = session.accessToken,
                        linkId = session.linkId,
                        after = after,
                        limit = 200,
                        conversationId = chatId,
                    )
                    page.conversationName?.takeIf { it.isNotBlank() }?.let { name ->
                        updateConversationName(chatId, name)
                    }
                    page.events.forEach { event ->
                        applyChannelEvent(chatId, event)
                    }
                    val nextCursor = maxOf(after, page.nextSeq)
                    saveCursor(session.linkId, chatId, nextCursor)
                    after = nextCursor
                    pages += 1
                    if (!page.hasMore) break
                }
            }
        }
        if (sessionResult.exceptionOrNull() is CancellationException) {
            throw sessionResult.exceptionOrNull()!!
        }
    }

    private suspend fun syncRoomJobs(chatId: String) {
        val jobs = runCatching {
            sessionAccess.withValidSession(GerinAccountContract.SCOPE_READ) { session ->
                agentApi.jobs(session.accessToken, conversationId = chatId)
            }
        }.getOrNull() ?: return
        if (_activeChat.value?.chatId != chatId) return
        val active = jobs.filter { it.active }.map { snap ->
            ActiveAgentJob(
                linkId = "room",
                jobId = snap.jobId,
                messageId = snap.messageId,
                messageSeq = 0L,
                state = snap.state,
                code = snap.code,
            )
        }
        _chatState.update { state ->
            state.copy(
                activeJobs = active,
                progress = if (active.isEmpty()) null else state.progress ?: AgentProgress("thinking"),
                jobTyping = if (active.isEmpty()) false else state.jobTyping,
                agentDrafts = if (active.isEmpty()) emptyList() else state.agentDrafts,
            )
        }
        active.currentStopJob()?.let { ensureJobStream(chatId, it.jobId) }
    }

    private fun startRoomStreams(chatId: String) {
        stopRoomStreams()
        streamJob = scope.launch {
            var backoffMs = 2_000L
            while (foreground && _activeChat.value?.chatId == chatId) {
                try {
                    sessionAccess.withValidSession(GerinAccountContract.SCOPE_READ) { session ->
                        val after = loadCursor(session.linkId, chatId)
                        agentApi.stream(
                            accessToken = session.accessToken,
                            linkId = session.linkId,
                            after = after,
                            conversationId = chatId,
                        ).collect { event ->
                            backoffMs = 2_000L
                            applyChannelEvent(chatId, event)
                            if (event.seq > 0L) {
                                saveCursor(session.linkId, chatId, event.seq)
                            }
                        }
                    }
                    delay(1_500L)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2L).coerceAtMost(30_000L)
                }
            }
        }
        pollJob = scope.launch {
            while (foreground && _activeChat.value?.chatId == chatId) {
                delay(8_000L)
                if (!foreground || _activeChat.value?.chatId != chatId) break
                runCatching { syncRoomEvents(chatId) }
                if (_chatState.value.activeJobs.isNotEmpty()) {
                    runCatching { syncRoomJobs(chatId) }
                }
            }
        }
    }

    private fun ensureJobStream(chatId: String, jobId: String) {
        if (activeJobStream?.isActive == true && activeJobStreamId == jobId) return
        activeJobStream?.cancel()
        activeJobStreamId = jobId
        activeJobStream = scope.launch {
            try {
                sessionAccess.withValidSession(GerinAccountContract.SCOPE_READ) { session ->
                    agentApi.jobStream(
                        accessToken = session.accessToken,
                        jobId = jobId,
                        conversationId = chatId,
                    ).collect { event ->
                        if (_activeChat.value?.chatId != chatId) return@collect
                        when (event) {
                            is AgentJobTypingEvent -> _chatState.update { it.copy(jobTyping = event.typing) }
                            is AgentJobStepEvent -> _chatState.update { it.copy(activityStep = event.text) }
                            is AgentJobActivityEvent -> _chatState.update { it.copy(activityTools = event.tools) }
                            is AgentJobDraftsEvent -> _chatState.update { it.copy(agentDrafts = event.drafts) }
                            is AgentJobStateEvent -> {
                                if (event.state in GerinAgentContract.TERMINAL_JOB_STATES) {
                                    _chatState.update { state ->
                                        val remaining = state.activeJobs.filterNot { it.jobId == jobId }
                                        state.copy(
                                            activeJobs = remaining,
                                            jobTyping = false,
                                            progress = if (remaining.isEmpty()) null else state.progress,
                                            activityLabel = null,
                                            activityStep = null,
                                            activityTools = emptyActivityTools(),
                                            agentDrafts = emptyList(),
                                        )
                                    }
                                    syncRoomEvents(chatId)
                                }
                            }
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                // Events poll handles completion if job SSE closes early.
            }
        }
    }

    private fun stopRoomStreams() {
        streamJob?.cancel()
        streamJob = null
        pollJob?.cancel()
        pollJob = null
        activeJobStream?.cancel()
        activeJobStream = null
        activeJobStreamId = null
    }

    private fun applyHistoryPage(
        chatId: String,
        page: cz.kuclab.hertzchat.network.agent.features.AgentHistoryPage,
    ) {
        page.conversationName?.takeIf { it.isNotBlank() }?.let { name ->
            updateConversationName(chatId, name)
        }
        val mapped = page.messages.map { item ->
            val decodedTools = decodeHistoryToolsForBackfill(item)
            agentHistoryMessageToLocal(item, linkId = "room").copy(
                tools = decodedTools.tools,
                contentJson = item.content?.toString(),
                spacesJson = item.spaces?.toString() ?: "[]",
                handoverJson = item.handoverJson,
            )
        }
        if (page.hasMore && page.nextBefore != null) {
            nextBeforeByChat[chatId] = page.nextBefore
        } else {
            nextBeforeByChat.remove(chatId)
        }
        mergeMessages(chatId, mapped)
        if (_activeChat.value?.chatId == chatId) {
            _chatState.update {
                it.copy(
                    busy = false,
                    historyBusy = false,
                    historyHasMore = page.hasMore && page.nextBefore != null,
                    historyErrorCode = null,
                )
            }
        }
    }

    private fun applyChannelEvent(chatId: String, event: AgentChannelEvent) {
        when (event) {
            is AgentMessageEvent -> {
                if (event.conversationId != null && event.conversationId != chatId) return
                event.conversationName?.takeIf { it.isNotBlank() }?.let { name ->
                    updateConversationName(chatId, name)
                }
                if (!agentMessageOriginAllowed(event)) return
                val message = event.message.copy(isFinal = event.message.fromMe || event.final)
                mergeMessages(chatId, listOf(message))
                if (!message.fromMe && message.isFinal && _activeChat.value?.chatId == chatId) {
                    _chatState.update { state ->
                        val remaining = event.jobId?.let { jid ->
                            state.activeJobs.filterNot { it.jobId == jid }
                        } ?: emptyList()
                        state.copy(
                            activeJobs = remaining,
                            progress = if (remaining.isEmpty()) null else state.progress,
                            jobTyping = false,
                            activityLabel = null,
                            activityStep = null,
                            activityTools = emptyActivityTools(),
                            agentDrafts = emptyList(),
                        )
                    }
                }
            }
            is AgentProgressEvent -> {
                if (event.conversationId != null && event.conversationId != chatId) return
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update {
                        it.copy(
                            progress = event.progress,
                            activityLabel = event.progress.label,
                        )
                    }
                    event.jobId?.let { ensureJobStream(chatId, it) }
                }
            }
            is AgentStoppedEvent -> {
                if (event.conversationId != chatId) return
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update { state ->
                        val remaining = state.activeJobs.filterNot { it.jobId == event.jobId }
                        state.copy(
                            activeJobs = remaining,
                            progress = if (remaining.isEmpty()) null else state.progress,
                            jobTyping = false,
                            agentDrafts = emptyList(),
                        )
                    }
                }
            }
            is AgentDeletedEvent -> {
                if (event.conversationId != null && event.conversationId != chatId) return
                val updated = cachedMessages[chatId].orEmpty().map { msg ->
                    if (msg.messageId == event.messageId) {
                        msg.copy(deleted = true, text = "", attachments = emptyList(), tools = emptyList())
                    } else {
                        msg
                    }
                }
                cachedMessages[chatId] = updated
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update { it.copy(messages = updated.filter { m -> m.isFinal }) }
                }
            }
            is AgentErrorEvent -> {
                if (event.conversationId != null && event.conversationId != chatId) return
                if (_activeChat.value?.chatId == chatId) {
                    _chatState.update { state ->
                        val remaining = event.jobId?.let { jid ->
                            state.activeJobs.filterNot { it.jobId == jid }
                        } ?: state.activeJobs
                        state.copy(
                            activeJobs = remaining,
                            progress = if (remaining.isEmpty()) null else state.progress,
                            jobTyping = false,
                        )
                    }
                }
            }
            else -> Unit
        }
    }

    private fun mergeMessages(chatId: String, incoming: List<AgentMessage>) {
        if (incoming.isEmpty()) return
        val existing = cachedMessages[chatId].orEmpty().toMutableList()
        incoming.forEach { candidate ->
            val byId = existing.indexOfFirst { it.messageId == candidate.messageId }
            val byClient = if (byId < 0 && candidate.fromMe && !candidate.clientMessageId.isNullOrBlank()) {
                existing.indexOfFirst {
                    it.fromMe && it.clientMessageId == candidate.clientMessageId
                }
            } else {
                -1
            }
            val idx = if (byId >= 0) byId else byClient
            if (idx >= 0) {
                val old = existing[idx]
                // Never let a history sentinel (seq < 0) overwrite a real canonical event (seq > 0).
                if (old.seq > 0L && candidate.seq < 0L) return@forEach
                existing[idx] = candidate.copy(
                    tools = candidate.tools.ifEmpty { old.tools },
                    attachments = if (candidate.attachments.isEmpty()) old.attachments else candidate.attachments,
                )
            } else {
                existing += candidate
            }
        }
        val sorted = existing.sortedWith(
            compareBy<AgentMessage> { it.createdAtEpochMs }
                .thenBy { it.seq }
                .thenBy { it.messageId },
        )
        cachedMessages[chatId] = sorted
        if (_activeChat.value?.chatId == chatId) {
            _chatState.update { it.copy(messages = sorted.filter { m -> m.isFinal }) }
        }
    }

    private fun replaceOptimisticMessage(chatId: String, clientMessageId: String, confirmed: AgentMessage) {
        val current = cachedMessages[chatId].orEmpty().filterNot {
            it.messageId == clientMessageId && confirmed.messageId != clientMessageId
        }
        cachedMessages[chatId] = current
        mergeMessages(chatId, listOf(confirmed))
    }

    private fun markOptimisticFailed(chatId: String, clientMessageId: String) {
        val updated = cachedMessages[chatId].orEmpty().map { msg ->
            if (msg.messageId == clientMessageId || msg.clientMessageId == clientMessageId) {
                msg.copy(deliveryState = AgentDeliveryState.FAILED)
            } else {
                msg
            }
        }
        cachedMessages[chatId] = updated
        if (_activeChat.value?.chatId == chatId) {
            _chatState.update { it.copy(messages = updated.filter { m -> m.isFinal }) }
        }
    }

    private fun updateConversationName(chatId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        _activeChat.update { active ->
            if (active?.chatId == chatId && active.chatName != clean) {
                active.copy(chatName = clean)
            } else {
                active
            }
        }
        _rooms.update { state ->
            val list = state.data ?: return@update state
            var changed = false
            val next = list.map { room ->
                val updatedChats = room.chats.map { chat ->
                    if (chat.id == chatId && chat.name != clean) {
                        changed = true
                        chat.copy(name = clean)
                    } else {
                        chat
                    }
                }
                if (updatedChats !== room.chats) room.copy(chats = updatedChats) else room
            }
            if (changed) state.copy(data = next) else state
        }
    }

    private fun syncActiveChatMetadata(rooms: List<AccountRoom>) {
        val active = _activeChat.value ?: return
        val room = rooms.firstOrNull { it.id == active.roomId }
        val chat = room?.chats?.firstOrNull { it.id == active.chatId }
        if (room == null || chat == null) {
            selectMainChat()
        } else if (room.name != active.roomName || chat.name != active.chatName) {
            _activeChat.value = active.copy(roomName = room.name, chatName = chat.name)
        }
    }

    private fun cursorKey(linkId: String, chatId: String): String = "$linkId:$chatId"

    private fun loadCursor(linkId: String, chatId: String): Long =
        cursorPrefs.getLong(cursorKey(linkId, chatId), 0L).coerceAtLeast(0L)

    private fun saveCursor(linkId: String, chatId: String, seq: Long) {
        val current = loadCursor(linkId, chatId)
        if (seq > current) {
            cursorPrefs.edit().putLong(cursorKey(linkId, chatId), seq).apply()
        }
    }

    private suspend fun <T> GerinFeatureSessionAccess.withValidSession(
        requiredScope: String,
        block: suspend (AgentSession) -> T,
    ): T = withFreshSession { session ->
        if (requiredScope !in session.scopes) {
            throw AgentScopeException(requiredScope)
        }
        block(session)
    }

    private fun mapRoomError(error: Throwable): String = when (error) {
        is AgentApiException -> error.code
        else -> error.featureErrorCode()
    }

    private fun formatRoomErrorDetail(error: Throwable): String = when (error) {
        is AgentApiException -> "HTTP ${error.httpStatus} · ${error.code}".take(96)
        else -> {
            val type = error.javaClass.simpleName.ifBlank { "Error" }
            val msg = error.message?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (msg.isNotEmpty()) "$type: $msg".take(96) else type
        }
    }

    private companion object {
        const val CURSOR_PREFS_NAME = "gerin_room_cursors"
    }
}
