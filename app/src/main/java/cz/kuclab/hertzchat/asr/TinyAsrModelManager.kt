package cz.kuclab.hertzchat.asr

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class TinyAsrLocalModels(
    val spec: TinyAsrPackSpec,
    val asrFile: File,
    val vadFile: File,
)

/**
 * On-demand downloader and local cache for TinyASR `.tzf` language packs and
 * `silero_vad.onnx` hosted at `https://heygerin.com/app/tinyasr/`.
 *
 * Files are written to `<name>.part` and atomically renamed only after full
 * completion so interrupted downloads never leave corrupt model files behind.
 */
@Singleton
class TinyAsrModelManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val downloadMutex = Mutex()
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .followRedirects(true)
            .build()
    }

    private fun modelsDir(): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    private fun modelFile(fileName: String): File = File(modelsDir(), fileName)

    fun isPackReady(languageCode: String?): Boolean {
        val spec = TinyAsrPackCatalog.specForLanguage(languageCode)
        return isValidLocalFile(modelFile(spec.vadFile)) && isValidLocalFile(modelFile(spec.packFile))
    }

    suspend fun ensureModels(
        languageCode: String?,
        onProgress: (Float) -> Unit = {},
    ): TinyAsrLocalModels = downloadMutex.withLock {
        withContext(Dispatchers.IO) {
            val spec = TinyAsrPackCatalog.specForLanguage(languageCode)
            val vadFile = modelFile(spec.vadFile)
            val asrFile = modelFile(spec.packFile)

            val needVad = !isValidLocalFile(vadFile)
            val needAsr = !isValidLocalFile(asrFile)
            if (!needVad && !needAsr) {
                onProgress(1f)
                return@withContext TinyAsrLocalModels(spec, asrFile, vadFile)
            }

            // VAD is ~2.2 MB, recognizer packs are ~32-40 MB. Weight progress
            // proportionally so the progress bar moves smoothly across both files.
            val vadWeight = if (needVad && needAsr) 0.06f else if (needVad) 1f else 0f
            val asrWeight = 1f - vadWeight

            if (needVad) {
                downloadFileAtomically(spec.vadUrl, vadFile) { fraction ->
                    onProgress((fraction * vadWeight).coerceIn(0f, 1f))
                }
            }
            if (needAsr) {
                downloadFileAtomically(spec.packUrl, asrFile) { fraction ->
                    onProgress((vadWeight + fraction * asrWeight).coerceIn(0f, 1f))
                }
            }
            onProgress(1f)
            TinyAsrLocalModels(spec, asrFile, vadFile)
        }
    }

    fun invalidatePack(languageCode: String?) {
        val spec = TinyAsrPackCatalog.specForLanguage(languageCode)
        runCatching { modelFile(spec.packFile).delete() }
    }

    fun invalidateAll(languageCode: String?) {
        val spec = TinyAsrPackCatalog.specForLanguage(languageCode)
        runCatching { modelFile(spec.packFile).delete() }
        runCatching { modelFile(spec.vadFile).delete() }
    }

    private suspend fun downloadFileAtomically(
        url: String,
        target: File,
        onProgress: (Float) -> Unit,
    ) {
        val partFile = File(target.parentFile, "${target.name}.part")
        if (partFile.exists()) runCatching { partFile.delete() }

        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        val call = httpClient.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} downloading ${target.name}")
                }
                val body = response.body ?: throw IOException("Empty response for ${target.name}")
                val totalBytes = body.contentLength()
                var downloaded = 0L
                val buffer = ByteArray(64 * 1024)
                var lastReported = -1f

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (read == 0) continue
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val fraction = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                if (fraction - lastReported >= 0.01f || fraction >= 1f) {
                                    lastReported = fraction
                                    onProgress(fraction)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                if (totalBytes > 0L && downloaded < totalBytes) {
                    throw IOException("Truncated download for ${target.name}: $downloaded/$totalBytes")
                }
                if (downloaded <= MIN_MODEL_BYTES) {
                    throw IOException("Downloaded model ${target.name} is unexpectedly small ($downloaded B)")
                }
            }
            if (target.exists() && !target.delete()) {
                throw IOException("Could not replace existing ${target.name}")
            }
            if (!partFile.renameTo(target)) {
                throw IOException("Could not finalize ${target.name}")
            }
        } catch (error: CancellationException) {
            call.cancel()
            runCatching { partFile.delete() }
            throw error
        } catch (error: Throwable) {
            call.cancel()
            runCatching { partFile.delete() }
            throw error
        }
    }

    private fun isValidLocalFile(file: File): Boolean =
        file.isFile && file.length() > MIN_MODEL_BYTES

    private companion object {
        const val DIR_NAME = "tinyasr"
        const val MIN_MODEL_BYTES = 1024L
    }
}
