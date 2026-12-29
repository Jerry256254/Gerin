package cz.kuclab.hertzchat.asr

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GerinDictationPhase {
    IDLE,
    DOWNLOADING,
    LOADING_MODEL,
    LISTENING,
    FINALIZING,
}

data class GerinDictationState(
    val phase: GerinDictationPhase = GerinDictationPhase.IDLE,
    val languageCode: String = "cs",
    val downloadProgress: Float = 0f,
    val level: Float = 0f,
    val committedText: String = "",
    val partialText: String = "",
    val errorCode: String? = null,
) {
    val active: Boolean
        get() = phase != GerinDictationPhase.IDLE
}

/**
 * Native 16 kHz mono live dictation engine powered by `tinyasr` + Silero VAD.
 *
 * All JNI calls execute on a single dedicated thread pinned to the device's
 * big CPU cluster when available, keeping the loaded model cached across turns
 * for instant start while matching the shared Gerin account language.
 */
@Singleton
class GerinDictationEngine @Inject constructor(
    private val modelManager: TinyAsrModelManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val nativeDispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "gerin-tinyasr").apply { priority = Thread.NORM_PRIORITY + 1 }
    }.asCoroutineDispatcher()

    private val _state = MutableStateFlow(GerinDictationState())
    val state: StateFlow<GerinDictationState> = _state.asStateFlow()

    private val recordingActive = AtomicBoolean(false)
    private var pinnedCores: Int = -1
    private var loadedPackFile: String? = null
    private var modelsPtr: Long = 0L

    private var activeJob: Job? = null
    private var activeInitialDraft: String = ""
    private var activeOnDraftUpdated: ((String) -> Unit)? = null

    fun start(
        languageCode: String?,
        initialDraft: String,
        onDraftUpdated: (String) -> Unit,
        onError: (String) -> Unit = {},
    ) {
        if (_state.value.active) return
        val canonicalLang = TinyAsrPackCatalog.canonicalLanguageCode(languageCode)
        activeInitialDraft = initialDraft
        activeOnDraftUpdated = onDraftUpdated
        recordingActive.set(true)

        activeJob = scope.launch {
            var sessionPtr = 0L
            try {
                val alreadyReady = modelManager.isPackReady(canonicalLang)
                val localModels = if (alreadyReady) {
                    modelManager.ensureModels(canonicalLang)
                } else {
                    _state.value = GerinDictationState(
                        phase = GerinDictationPhase.DOWNLOADING,
                        languageCode = canonicalLang,
                        downloadProgress = 0f,
                    )
                    modelManager.ensureModels(canonicalLang) { progress ->
                        _state.update { current ->
                            if (current.phase == GerinDictationPhase.DOWNLOADING) {
                                current.copy(downloadProgress = progress)
                            } else {
                                current
                            }
                        }
                    }
                }

                if (!recordingActive.get()) {
                    resetToIdle()
                    return@launch
                }

                _state.value = GerinDictationState(
                    phase = GerinDictationPhase.LOADING_MODEL,
                    languageCode = canonicalLang,
                )
                val loadedModelsPtr = loadOrReuseModels(localModels, allowRedownload = alreadyReady)

                if (!recordingActive.get()) {
                    resetToIdle()
                    return@launch
                }

                sessionPtr = withContext(nativeDispatcher) {
                    TinyAsrNative.sessionNew(
                        modelsPtr = loadedModelsPtr,
                        lang = canonicalLang,
                        beam = 0,
                        lowCpu = false,
                    )
                }

                val recorder = createAudioRecord()
                    ?: throw IllegalStateException("AudioRecord initialization failed")

                val audioChannel = Channel<FloatArray>(capacity = AUDIO_QUEUE_CHUNKS)
                var transcriptState = TinyAsrTranscriptState()

                _state.value = GerinDictationState(
                    phase = GerinDictationPhase.LISTENING,
                    languageCode = canonicalLang,
                )

                val captureJob = launch(Dispatchers.IO) {
                    val pcm16 = ShortArray(TinyAsrPackCatalog.CHUNK_SAMPLES)
                    try {
                        recorder.startRecording()
                        while (recordingActive.get()) {
                            val read = recorder.read(pcm16, 0, pcm16.size)
                            if (read <= 0) {
                                if (read == AudioRecord.ERROR_INVALID_OPERATION ||
                                    read == AudioRecord.ERROR_BAD_VALUE
                                ) {
                                    break
                                }
                                continue
                            }
                            val floats = FloatArray(read)
                            var sumSq = 0.0
                            for (i in 0 until read) {
                                val sample = pcm16[i] / 32768f
                                floats[i] = sample
                                sumSq += (sample * sample).toDouble()
                            }
                            val rms = sqrt(sumSq / read).toFloat()
                            val normalizedLevel = (rms * 4.2f).coerceIn(0f, 1f)
                            _state.update { current ->
                                if (current.phase == GerinDictationPhase.LISTENING) {
                                    current.copy(level = normalizedLevel)
                                } else {
                                    current
                                }
                            }
                            if (audioChannel.trySend(floats).isFailure) {
                                // Backpressure guard: drop oldest chunk if inference ever lags behind.
                                audioChannel.tryReceive()
                                audioChannel.trySend(floats)
                            }
                        }
                    } finally {
                        runCatching { recorder.stop() }
                        runCatching { recorder.release() }
                        audioChannel.close()
                    }
                }

                for (chunk in audioChannel) {
                    val eventsJson = withContext(nativeDispatcher) {
                        TinyAsrNative.sessionPush(sessionPtr, chunk, chunk.size)
                    }
                    val events = parseTinyAsrEvents(eventsJson)
                    if (events.isNotEmpty()) {
                        transcriptState = reduceTinyAsrTranscript(transcriptState, events)
                        val full = transcriptState.fullText()
                        _state.update { current ->
                            current.copy(
                                committedText = transcriptState.committedText(),
                                partialText = transcriptState.partialText(),
                            )
                        }
                        onDraftUpdated(composeDictatedDraft(initialDraft, full))
                    }
                }

                captureJob.join()

                _state.update { it.copy(phase = GerinDictationPhase.FINALIZING, level = 0f) }
                val finalJson = withContext(nativeDispatcher) {
                    TinyAsrNative.sessionFinish(sessionPtr)
                }
                val finalEvents = parseTinyAsrEvents(finalJson)
                if (finalEvents.isNotEmpty()) {
                    transcriptState = reduceTinyAsrTranscript(transcriptState, finalEvents)
                }
                val finalText = transcriptState.committedText().ifBlank { transcriptState.fullText() }
                onDraftUpdated(composeDictatedDraft(initialDraft, finalText))
                resetToIdle()
            } catch (error: CancellationException) {
                resetToIdle()
                throw error
            } catch (error: Throwable) {
                val code = if (_state.value.phase == GerinDictationPhase.DOWNLOADING) {
                    ERROR_DOWNLOAD_FAILED
                } else {
                    ERROR_ENGINE_FAILED
                }
                resetToIdle(errorCode = code)
                onError(code)
            } finally {
                recordingActive.set(false)
                if (sessionPtr != 0L) {
                    val ptr = sessionPtr
                    withContext(nativeDispatcher) {
                        TinyAsrNative.sessionFree(ptr)
                    }
                }
            }
        }
    }

    /**
     * Stops microphone capture and lets `tinyasr_session_finish` finalize the
     * last utterance cleanly into the composer draft.
     */
    fun stop() {
        val current = _state.value
        if (!current.active) return
        if (current.phase == GerinDictationPhase.DOWNLOADING ||
            current.phase == GerinDictationPhase.LOADING_MODEL
        ) {
            cancel()
            return
        }
        recordingActive.set(false)
    }

    /**
     * Immediately cancels dictation or model download and restores the draft
     * text that existed before dictation started.
     */
    fun cancel(restoreDraft: Boolean = true) {
        val wasActive = _state.value.active
        val restore = activeInitialDraft
        val callback = activeOnDraftUpdated
        recordingActive.set(false)
        activeJob?.cancel()
        activeJob = null
        resetToIdle()
        if (wasActive && restoreDraft && callback != null) {
            callback(restore)
        }
    }

    private suspend fun loadOrReuseModels(
        localModels: TinyAsrLocalModels,
        allowRedownload: Boolean,
    ): Long {
        val targetPack = localModels.spec.packFile
        return try {
            loadNativeModelsOnThread(localModels)
        } catch (firstError: Throwable) {
            if (!allowRedownload) throw firstError
            // A locally cached pack failed native validation; wipe and re-download once.
            modelManager.invalidateAll(localModels.spec.languageCode)
            _state.value = GerinDictationState(
                phase = GerinDictationPhase.DOWNLOADING,
                languageCode = localModels.spec.languageCode,
                downloadProgress = 0f,
            )
            val refreshed = modelManager.ensureModels(localModels.spec.languageCode) { progress ->
                _state.update { current ->
                    if (current.phase == GerinDictationPhase.DOWNLOADING) {
                        current.copy(downloadProgress = progress)
                    } else {
                        current
                    }
                }
            }
            _state.value = GerinDictationState(
                phase = GerinDictationPhase.LOADING_MODEL,
                languageCode = refreshed.spec.languageCode,
            )
            loadNativeModelsOnThread(refreshed).also {
                check(loadedPackFile == targetPack)
            }
        }
    }

    private suspend fun loadNativeModelsOnThread(localModels: TinyAsrLocalModels): Long =
        withContext(nativeDispatcher) {
            if (pinnedCores < 0) {
                pinnedCores = runCatching { TinyAsrNative.pinToBigCores() }.getOrDefault(0)
            }
            val packFile = localModels.spec.packFile
            if (modelsPtr != 0L && loadedPackFile == packFile) {
                return@withContext modelsPtr
            }
            if (modelsPtr != 0L) {
                TinyAsrNative.freeModels(modelsPtr)
                modelsPtr = 0L
                loadedPackFile = null
            }
            val threads = if (pinnedCores > 0) pinnedCores.coerceIn(1, 4) else 1
            val ptr = TinyAsrNative.loadModels(
                asrPath = localModels.asrFile.absolutePath,
                vadPath = localModels.vadFile.absolutePath,
                threads = threads,
            )
            modelsPtr = ptr
            loadedPackFile = packFile
            ptr
        }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(): AudioRecord? {
        val minBuf = AudioRecord.getMinBufferSize(
            TinyAsrPackCatalog.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) return null
        val bufferBytes = maxOf(minBuf * 2, TinyAsrPackCatalog.CHUNK_SAMPLES * 2 * 4)
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (source in sources) {
            val candidate = runCatching {
                AudioRecord(
                    source,
                    TinyAsrPackCatalog.SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes,
                )
            }.getOrNull() ?: continue
            if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            runCatching { candidate.release() }
        }
        return null
    }

    private fun resetToIdle(errorCode: String? = null) {
        _state.value = GerinDictationState(
            phase = GerinDictationPhase.IDLE,
            languageCode = _state.value.languageCode,
            errorCode = errorCode,
        )
    }

    companion object {
        private const val AUDIO_QUEUE_CHUNKS = 48
        const val ERROR_DOWNLOAD_FAILED = "DICTATION_DOWNLOAD_FAILED"
        const val ERROR_ENGINE_FAILED = "DICTATION_FAILED"
    }
}
