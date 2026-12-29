package cz.kuclab.hertzchat.asr

import cz.kuclab.hertzchat.locale.normalizeAccountLanguage

/**
 * Public TinyASR model pack catalog shared with the Gerin web client.
 *
 * Pack mapping matches `https://heygerin.com/app/tinyasr/`:
 * - `cs` -> `pl-cs-sk.tzf`
 * - `en`, `ru`, `uk` -> `en-ru-uk.tzf`
 * - `de`, `fr` -> `fr-de.tzf`
 * - `es` -> `en-es-it-pt.tzf`
 * - shared Silero VAD -> `silero_vad.onnx`
 */
object TinyAsrPackCatalog {
    const val BASE_URL = "https://heygerin.com/app/tinyasr/"
    const val VAD_FILE = "silero_vad.onnx"
    const val SAMPLE_RATE_HZ = 16_000
    const val CHUNK_SAMPLES = 1_600 // 100 ms @ 16 kHz mono

    fun packFileForLanguage(languageCode: String?): String =
        when (normalizeAccountLanguage(languageCode)) {
            "cs" -> "pl-cs-sk.tzf"
            "de", "fr" -> "fr-de.tzf"
            "es" -> "en-es-it-pt.tzf"
            "en", "ru", "uk", null -> "en-ru-uk.tzf"
            else -> "en-ru-uk.tzf"
        }

    fun canonicalLanguageCode(languageCode: String?): String =
        normalizeAccountLanguage(languageCode) ?: "en"

    fun urlForFile(fileName: String): String = "$BASE_URL$fileName"

    fun specForLanguage(languageCode: String?): TinyAsrPackSpec {
        val canonical = canonicalLanguageCode(languageCode)
        val packFile = packFileForLanguage(canonical)
        return TinyAsrPackSpec(
            languageCode = canonical,
            packFile = packFile,
            packUrl = urlForFile(packFile),
            vadFile = VAD_FILE,
            vadUrl = urlForFile(VAD_FILE),
        )
    }
}

data class TinyAsrPackSpec(
    val languageCode: String,
    val packFile: String,
    val packUrl: String,
    val vadFile: String,
    val vadUrl: String,
)
