package cz.kuclab.hertzchat.ui.assistant.agent

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kuclab.hertzchat.asr.GerinDictationEngine
import cz.kuclab.hertzchat.asr.GerinDictationState
import cz.kuclab.hertzchat.data.agent.GerinAgentNotice
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.data.agent.GerinAgentState
import cz.kuclab.hertzchat.locale.LocalePrefs
import cz.kuclab.hertzchat.locale.resolveEffectiveAccountLanguage
import cz.kuclab.hertzchat.network.agent.AgentProgress
import cz.kuclab.hertzchat.data.agent.OAuthCallback
import cz.kuclab.hertzchat.data.agent.parseGerinOAuthCallback
import cz.kuclab.hertzchat.data.agent.features.ActiveRoomChat
import cz.kuclab.hertzchat.data.agent.features.GerinAccountSectionState
import cz.kuclab.hertzchat.data.agent.features.GerinFilesRepository
import cz.kuclab.hertzchat.data.agent.features.GerinPreviewRepository
import cz.kuclab.hertzchat.data.agent.features.GerinRoomsRepository
import cz.kuclab.hertzchat.data.agent.features.filesErrorCode
import cz.kuclab.hertzchat.network.agent.AgentAttachment
import cz.kuclab.hertzchat.network.agent.AgentAttachmentKind
import cz.kuclab.hertzchat.network.agent.AgentJobDraft
import cz.kuclab.hertzchat.network.agent.AgentMessage
import cz.kuclab.hertzchat.network.agent.AgentOutgoingAttachment
import cz.kuclab.hertzchat.network.agent.AgentTool
import cz.kuclab.hertzchat.network.agent.GerinAgentContract
import cz.kuclab.hertzchat.network.agent.account.AccountRoom
import cz.kuclab.hertzchat.network.agent.account.AccountRoomChat
import cz.kuclab.hertzchat.network.agent.agentAttachmentKind
import cz.kuclab.hertzchat.network.agent.features.AgentCloudRef
import cz.kuclab.hertzchat.network.agent.features.AgentFilePreviewMeta
import cz.kuclab.hertzchat.network.agent.features.appendGerinCloudContext
import cz.kuclab.hertzchat.network.agent.features.mergeUniqueCloudRefs
import cz.kuclab.hertzchat.network.agent.features.normalizeExplorerPath
import cz.kuclab.hertzchat.network.agent.canSendAgentMessage
import cz.kuclab.hertzchat.network.agent.isValidOutgoingAgentTool
import cz.kuclab.hertzchat.media.MediaStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GerinAgentDownload(
    val file: File,
    val mimeType: String,
    val fileName: String,
    val openWhenReady: Boolean,
)

@HiltViewModel
class GerinAgentViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: GerinAgentRepository,
    private val roomsRepository: GerinRoomsRepository,
    private val filesRepository: GerinFilesRepository,
    private val mediaStorage: MediaStorage,
    private val previewRepository: GerinPreviewRepository,
    private val dictationEngine: GerinDictationEngine,
) : ViewModel() {
    val roomsState: StateFlow<GerinAccountSectionState<List<AccountRoom>>> = roomsRepository.rooms
    val activeRoomChat: StateFlow<ActiveRoomChat?> = roomsRepository.activeChat
    val dictationState: StateFlow<GerinDictationState> = dictationEngine.state

    /**
     * Screen chrome state with high-frequency job-stream fields stripped, so a
     * draft token or typing tick does not recompose the whole Gerin transcript.
     */
    val state: StateFlow<GerinAgentState> = combine(
        repository.state,
        roomsRepository.activeChat,
        roomsRepository.chatState,
    ) { current, roomChat, roomState ->
        val base = current.copy(
            progress = null,
            jobTyping = false,
            jobTypingUntilEpochMs = 0L,
            agentDrafts = emptyList(),
            activityLabel = null,
            activityStep = null,
            activityTools = emptyMap(),
        )
        if (roomChat == null) {
            base
        } else {
            val roomOffline = !roomState.errorCode.isNullOrBlank()
            base.copy(
                status = if (roomOffline) cz.kuclab.hertzchat.data.agent.GerinAgentStatus.OFFLINE else base.status,
                busy = roomState.busy,
                activeJobs = roomState.activeJobs,
                stopInProgress = roomState.stopInProgress,
                historyBusy = roomState.historyBusy,
                historyHasMore = roomState.historyHasMore,
                historyErrorCode = roomState.historyErrorCode,
                errorCode = roomState.errorCode ?: base.errorCode,
                errorDetail = roomState.errorDetail ?: base.errorDetail,
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        repository.state.value.copy(
            progress = null,
            jobTyping = false,
            jobTypingUntilEpochMs = 0L,
            agentDrafts = emptyList(),
            activityLabel = null,
            activityStep = null,
            activityTools = emptyMap(),
        ),
    )

    val progress: StateFlow<AgentProgress?> = combine(
        repository.state.map { it.progress },
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.progress },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.state.value.progress)

    val messages: StateFlow<List<AgentMessage>> = combine(
        repository.messages,
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.messages },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.messages.value)

    val sessionLoaded: StateFlow<Boolean> = repository.sessionLoaded
    val authorizationUrl = repository.authorizationUrl

    private val _draft = MutableStateFlow("")
    private val draftVersion = AtomicLong(0L)
    private val sendClickGate = AgentSendClickGate()
    val draft: StateFlow<String> = _draft.asStateFlow()
    private val _pending = MutableStateFlow<List<AgentOutgoingAttachment>>(emptyList())
    val pending: StateFlow<List<AgentOutgoingAttachment>> = _pending.asStateFlow()

    /** Structured tools selected for the next send; validated and capped at 8. */
    private val _pendingTools = MutableStateFlow<List<AgentTool>>(emptyList())
    val pendingTools: StateFlow<List<AgentTool>> = _pendingTools.asStateFlow()

    /** Gerin Cloud file/folder references attached to the draft; never uploaded locally. */
    private val _pendingCloudRefs = MutableStateFlow<List<AgentCloudRef>>(emptyList())
    val pendingCloudRefs: StateFlow<List<AgentCloudRef>> = _pendingCloudRefs.asStateFlow()

    private val _cloudExplorer = MutableStateFlow(GerinCloudExplorerState())
    internal val cloudExplorer: StateFlow<GerinCloudExplorerState> = _cloudExplorer.asStateFlow()
    private var explorerJob: Job? = null

    // Live job-stream state, exposed as immutable flows for the Screen.
    val jobTyping: StateFlow<Boolean> = combine(
        repository.state.map { it.jobTyping },
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.jobTyping },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Ephemeral partial ASSISTANT answer text for a draft bubble; never persisted. */
    val agentDrafts: StateFlow<List<AgentJobDraft>> = combine(
        repository.state.map { it.agentDrafts },
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.agentDrafts },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Server-provided short activity label; null means localized UI fallback. */
    val activityLabel: StateFlow<String?> = combine(
        repository.state.map { it.activityLabel },
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.activityLabel },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activityStep: StateFlow<String?> = combine(
        repository.state.map { it.activityStep },
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.activityStep },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activityTools: StateFlow<Map<String, Boolean>> = combine(
        repository.state.map { it.activityTools },
        roomsRepository.activeChat,
        roomsRepository.chatState.map { it.activityTools },
    ) { main, roomChat, room -> if (roomChat == null) main else room }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    private val _noticeCodes = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val noticeCodes: SharedFlow<String> = _noticeCodes.asSharedFlow()
    private val _downloads = MutableSharedFlow<GerinAgentDownload>(extraBufferCapacity = 4)
    val downloads: SharedFlow<GerinAgentDownload> = _downloads.asSharedFlow()

    init {
        repository.restore()
        viewModelScope.launch {
            repository.notices.collect { notice: GerinAgentNotice -> _noticeCodes.emit(notice.code) }
        }
        viewModelScope.launch(Dispatchers.Default) {
            repository.messages.collect { messages ->
                warmGerinAgentMessageRows(messages)
            }
        }
    }

    fun onDraftChange(value: String) {
        draftVersion.incrementAndGet()
        _draft.value = value
    }

    fun startDictation() {
        val languageCode = resolveEffectiveAccountLanguage(LocalePrefs.getLanguageCode(appContext))
        dictationEngine.start(
            languageCode = languageCode,
            initialDraft = _draft.value,
            onDraftUpdated = { updated ->
                draftVersion.incrementAndGet()
                _draft.value = updated
            },
            onError = { code ->
                viewModelScope.launch { _noticeCodes.emit(code) }
            },
        )
    }

    fun stopDictation() {
        dictationEngine.stop()
    }

    fun cancelDictation(restoreDraft: Boolean = true) {
        dictationEngine.cancel(restoreDraft = restoreDraft)
    }

    fun notifyMicPermissionRequired() {
        viewModelScope.launch { _noticeCodes.emit("DICTATION_MIC_PERMISSION") }
    }

    fun beginPairing() {
        viewModelScope.launch { repository.beginPairing() }
    }

    fun authorizationLaunched() = repository.authorizationLaunched()

    fun cancelPairing() = repository.cancelPairing()

    fun handleCallback(uri: Uri) {
        viewModelScope.launch {
            val callback = try {
                parseGerinOAuthCallback(uri)
            } catch (error: Throwable) {
                repository.completePairing(OAuthCallback.Error("invalid_callback"))
                _noticeCodes.emit("PAIRING_FAILED")
                return@launch
            }
            repository.completePairing(callback)
        }
    }

    fun stageAttachments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            uris.forEach { uri ->
                try {
                    val attachment = repository.stageAttachment(uri)
                    val maximum = state.value.limits.maxAttachments
                    _pending.update { current ->
                        if (current.size >= maximum) current else current + attachment
                    }
                    if (_pending.value.none { it.path == attachment.path }) {
                        repository.removeStagedAttachment(attachment)
                        _noticeCodes.emit("TOO_MANY_ATTACHMENTS")
                    }
                } catch (error: Throwable) {
                    _noticeCodes.emit("ATTACHMENT_REJECTED")
                }
            }
        }
    }

    fun removePending(attachment: AgentOutgoingAttachment) {
        _pending.update { current -> current.filterNot { it.path == attachment.path } }
        repository.removeStagedAttachment(attachment)
    }

    /**
     * Toggles one structured tool; invalid tools and selections over 8 are ignored.
     * Selecting a Todo mode replaces any previously attached Todo mode so a
     * message targets either "For me" or "For Gerin" cleanly.
     */
    fun togglePendingTool(tool: AgentTool) {
        _pendingTools.update { current ->
            when {
                current.contains(tool) -> current.filterNot { it == tool }
                !isValidOutgoingAgentTool(tool) -> current
                tool.type == GerinAgentContract.TODO_TOOL_TYPE -> {
                    val withoutTodo = current.filterNot { it.type == GerinAgentContract.TODO_TOOL_TYPE }
                    if (withoutTodo.size >= GerinAgentContract.MAX_TOOLS) current else withoutTodo + tool
                }
                current.size >= GerinAgentContract.MAX_TOOLS -> current
                else -> current + tool
            }
        }
    }

    fun removePendingTool(tool: AgentTool) {
        _pendingTools.update { current -> current.filterNot { it == tool } }
    }

    fun clearPendingTools() {
        _pendingTools.value = emptyList()
    }

    fun openCloudExplorer(path: String = "") {
        navigateCloudExplorer(path)
    }

    fun navigateCloudExplorer(path: String) {
        val target = normalizeExplorerPath(path)
        explorerJob?.cancel()
        _cloudExplorer.value = GerinCloudExplorerState(
            currentPath = target,
            entries = emptyList(),
            loading = true,
            errorKind = null,
            errorCode = null,
        )
        explorerJob = viewModelScope.launch {
            try {
                val directory = filesRepository.explore(target)
                _cloudExplorer.value = GerinCloudExplorerState(
                    currentPath = directory.path,
                    entries = directory.entries,
                    loading = false,
                    errorKind = null,
                    errorCode = null,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                val code = filesErrorCode(error)
                _cloudExplorer.value = GerinCloudExplorerState(
                    currentPath = target,
                    entries = emptyList(),
                    loading = false,
                    errorKind = mapExplorerErrorKind(code),
                    errorCode = code,
                )
            }
        }
    }

    fun retryCloudExplorer() {
        navigateCloudExplorer(_cloudExplorer.value.currentPath)
    }

    fun addPendingCloudRefs(refs: List<AgentCloudRef>) {
        if (refs.isEmpty()) return
        _pendingCloudRefs.update { current -> mergeUniqueCloudRefs(current, refs) }
    }

    fun removePendingCloudRef(path: String) {
        _pendingCloudRefs.update { current -> current.filterNot { it.path == path } }
    }

    fun send() {
        if (dictationEngine.state.value.active) {
            dictationEngine.cancel(restoreDraft = false)
        }
        val text = _draft.value
        val version = draftVersion.get()
        val attachments = _pending.value
        val tools = _pendingTools.value
        val cloudRefs = _pendingCloudRefs.value
        if (!canSendAgentMessage(text, attachments.isNotEmpty(), tools, cloudRefs.isNotEmpty())) return
        // This CAS runs synchronously on the UI thread. Repeated taps cannot
        // queue duplicate coroutines while the first send waits for Room/network.
        if (!sendClickGate.tryBegin()) return
        val wireText = appendGerinCloudContext(text, cloudRefs)
        val sentPaths = attachments.mapTo(hashSetOf()) { it.path }
        val sentCloudPaths = cloudRefs.mapTo(hashSetOf()) { it.path }
        if (draftVersion.get() == version) _draft.value = ""
        try {
            val accept = {
                try {
                    _pending.update { current -> current.filterNot { it.path in sentPaths } }
                    _pendingTools.value = emptyList()
                    _pendingCloudRefs.update { current -> current.filterNot { it.path in sentCloudPaths } }
                } finally {
                    sendClickGate.finish()
                }
            }
            val reject = {
                if (draftVersion.get() == version && _draft.value.isEmpty()) _draft.value = text
                sendClickGate.finish()
            }
            if (roomsRepository.activeChat.value != null) {
                roomsRepository.sendMessage(
                    text = wireText,
                    attachments = attachments,
                    tools = tools,
                    onAccepted = accept,
                    onRejected = reject,
                )
            } else {
                repository.sendMessage(
                    text = wireText,
                    attachments = attachments,
                    tools = tools,
                    onAccepted = accept,
                    onRejected = reject,
                )
            }
        } catch (error: Throwable) {
            sendClickGate.finish()
            throw error
        }
    }

    fun retrySync() {
        if (roomsRepository.activeChat.value != null) {
            roomsRepository.retrySync()
        } else {
            repository.syncNow()
        }
    }

    fun backfillHistory() {
        if (roomsRepository.activeChat.value != null) {
            roomsRepository.loadOlderHistory()
        } else {
            repository.backfillHistory()
        }
    }

    suspend fun previewMeta(fileId: String): AgentFilePreviewMeta =
        previewRepository.meta(fileId)

    suspend fun previewPage(fileId: String, page: Int): ByteArray =
        previewRepository.page(fileId, page)

    fun stopWork(jobId: String) {
        if (roomsRepository.activeChat.value != null) {
            roomsRepository.stopWork(jobId)
        } else {
            repository.stopWork(jobId)
        }
    }

    fun retryOutbox() = repository.retryOutbox()

    fun startForeground() {
        repository.startForeground()
        roomsRepository.startForeground()
    }

    fun stopForeground() {
        repository.stopForeground()
        roomsRepository.stopForeground()
    }

    fun resyncConfirmed() = repository.resyncConfirmed()

    fun revoke() {
        roomsRepository.clear()
        repository.revoke()
    }

    fun setNotifyEnabled(enabled: Boolean) = repository.setNotifyEnabled(enabled)

    fun ensureBackgroundServiceActive() = repository.ensureBackgroundServiceActive()

    // ---------- Rooms ----------

    fun loadRooms(silentIfCached: Boolean = false) {
        viewModelScope.launch { roomsRepository.loadRooms(silentIfCached = silentIfCached) }
    }

    fun selectMainChat() {
        roomsRepository.selectMainChat()
    }

    fun selectRoomChat(room: AccountRoom, chat: AccountRoomChat) {
        roomsRepository.selectRoomChat(room, chat)
    }

    fun createRoom(name: String) {
        viewModelScope.launch { roomsRepository.createRoom(name) }
    }

    fun renameRoom(roomId: String, name: String) {
        viewModelScope.launch { roomsRepository.renameRoom(roomId, name) }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch { roomsRepository.deleteRoom(roomId) }
    }

    fun createRoomChat(roomId: String, onCreated: () -> Unit = {}) {
        viewModelScope.launch {
            if (roomsRepository.createChatAndOpen(roomId) != null) onCreated()
        }
    }

    fun deleteRoomChat(chatId: String) {
        viewModelScope.launch { roomsRepository.deleteChat(chatId) }
    }

    fun moveRoom(roomId: String, up: Boolean) {
        viewModelScope.launch { roomsRepository.moveRoom(roomId, up) }
    }

    fun notifyAttachmentOpenFailed() {
        viewModelScope.launch { _noticeCodes.emit("DOWNLOAD_FAILED") }
    }

    fun download(message: AgentMessage, attachment: AgentAttachment, openWhenReady: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // A file already on disk opens immediately. The checksum pass in
                // downloadAttachment still runs afterwards and repairs a bad cache.
                val cached = if (openWhenReady) repository.cachedLocalAttachment(attachment) else null
                if (cached != null &&
                    agentAttachmentKind(attachment.fileName, attachment.mimeType) == AgentAttachmentKind.FILE
                ) {
                    _downloads.emit(
                        GerinAgentDownload(
                            cached,
                            attachment.mimeType,
                            attachment.fileName,
                            true,
                        ),
                    )
                    runCatching { repository.downloadAttachment(message, attachment) }
                    return@launch
                }
                val download = repository.downloadAttachment(message, attachment)
                val previewKind = agentAttachmentKind(attachment.fileName, download.mimeType)
                if (openWhenReady && previewKind == AgentAttachmentKind.FILE) {
                    _downloads.emit(
                        GerinAgentDownload(download.file, download.mimeType, download.fileName, true),
                    )
                } else if (!openWhenReady) {
                    val saved = mediaStorage.saveToPublic(
                        download.file,
                        download.mimeType,
                        download.fileName,
                    )
                    _noticeCodes.emit(if (saved.isSuccess) "DOWNLOAD_SAVED" else "DOWNLOAD_FAILED")
                }
                // Image/video open downloads into the existing native bubble viewer;
                // the updated localPath replaces the file row without an external intent.
            } catch (error: Throwable) {
                _noticeCodes.emit("DOWNLOAD_FAILED")
            }
        }
    }

    fun saveDownload(download: GerinAgentDownload) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = mediaStorage.saveToPublic(download.file, download.mimeType, download.fileName)
            _noticeCodes.emit(if (saved.isSuccess) "DOWNLOAD_SAVED" else "DOWNLOAD_FAILED")
        }
    }

    override fun onCleared() {
        dictationEngine.cancel(restoreDraft = false)
        super.onCleared()
    }
}
