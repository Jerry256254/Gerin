package cz.kuclab.hertzchat.asr

import androidx.annotation.Keep

/**
 * JNI bridge into native `libtinyasr_jni.so` (built from dkaraush/tinyasr with
 * built-in Silero VAD and ARM64/ARMv7/x86_64 SIMD kernels).
 *
 * Per tinyasr's C ABI contract, a session object is NOT thread-safe and must be
 * driven from a single dedicated thread. Model objects must outlive all sessions
 * created from them.
 */
@Keep
object TinyAsrNative {
    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var loadFailure: Throwable? = null

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            loadFailure?.let { throw IllegalStateException("tinyasr native library unavailable", it) }
            try {
                System.loadLibrary("tinyasr_jni")
                loaded = true
            } catch (error: Throwable) {
                loadFailure = error
                throw IllegalStateException("Failed to load libtinyasr_jni.so", error)
            }
        }
    }

    fun pinToBigCores(): Int {
        ensureLoaded()
        return nativePinToBigCores()
    }

    fun version(): Int {
        ensureLoaded()
        return nativeVersion()
    }

    fun loadModels(asrPath: String, vadPath: String, threads: Int = 1): Long {
        ensureLoaded()
        return nativeLoadModels(asrPath, vadPath, threads)
    }

    fun freeModels(modelsPtr: Long) {
        if (modelsPtr == 0L || !loaded) return
        nativeFreeModels(modelsPtr)
    }

    fun sessionNew(
        modelsPtr: Long,
        lang: String,
        beam: Int = 0,
        lowCpu: Boolean = false,
    ): Long {
        ensureLoaded()
        return nativeSessionNew(modelsPtr, lang, beam, lowCpu)
    }

    fun sessionPush(sessionPtr: Long, pcm: FloatArray, count: Int = pcm.size): String {
        ensureLoaded()
        val bytes = nativeSessionPush(sessionPtr, pcm, count)
        return bytes.decodeToString()
    }

    fun sessionFinish(sessionPtr: Long): String {
        ensureLoaded()
        val bytes = nativeSessionFinish(sessionPtr)
        return bytes.decodeToString()
    }

    fun sessionFree(sessionPtr: Long) {
        if (sessionPtr == 0L || !loaded) return
        nativeSessionFree(sessionPtr)
    }

    @JvmStatic
    private external fun nativePinToBigCores(): Int

    @JvmStatic
    private external fun nativeVersion(): Int

    @JvmStatic
    private external fun nativeLoadModels(asrPath: String, vadPath: String, threads: Int): Long

    @JvmStatic
    private external fun nativeFreeModels(modelsPtr: Long)

    @JvmStatic
    private external fun nativeSessionNew(
        modelsPtr: Long,
        lang: String,
        beam: Int,
        lowCpu: Boolean,
    ): Long

    @JvmStatic
    private external fun nativeSessionPush(sessionPtr: Long, pcm: FloatArray, count: Int): ByteArray

    @JvmStatic
    private external fun nativeSessionFinish(sessionPtr: Long): ByteArray

    @JvmStatic
    private external fun nativeSessionFree(sessionPtr: Long)
}
