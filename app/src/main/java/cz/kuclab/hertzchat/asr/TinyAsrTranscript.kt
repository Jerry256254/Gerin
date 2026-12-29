package cz.kuclab.hertzchat.asr

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull

data class TinyAsrWord(
    val text: String,
    val start: Float = 0f,
    val end: Float = 0f,
    val join: Boolean = false,
)

sealed interface TinyAsrEvent {
    data class Commit(val words: List<TinyAsrWord>) : TinyAsrEvent
    data class Replace(val words: List<TinyAsrWord>) : TinyAsrEvent
    data class Partial(
        val open: List<TinyAsrWord>,
        val tail: List<TinyAsrWord>,
    ) : TinyAsrEvent

    data class Eou(
        val at: Float,
        val probability: Float,
    ) : TinyAsrEvent
}

data class TinyAsrTranscriptState(
    val committed: List<TinyAsrWord> = emptyList(),
    val partial: List<TinyAsrWord> = emptyList(),
) {
    fun committedText(): String = formatTinyAsrWords(committed)

    fun partialText(): String = formatTinyAsrWords(partial)

    fun fullText(): String = formatTinyAsrWords(committed + partial)
}

private val tinyAsrJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

/**
 * Parses the UTF-8 JSON array emitted by `tinyasr_session_push` and
 * `tinyasr_session_finish`. Unknown event types or malformed items are ignored
 * rather than throwing during live speech recognition.
 */
fun parseTinyAsrEvents(json: String): List<TinyAsrEvent> {
    if (json.isBlank()) return emptyList()
    val root = runCatching { tinyAsrJson.parseToJsonElement(json) }.getOrNull() as? JsonArray
        ?: return emptyList()
    return root.mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        when (obj.stringOrNull("type")) {
            "commit" -> TinyAsrEvent.Commit(obj.wordList("words"))
            "replace" -> TinyAsrEvent.Replace(obj.wordList("words"))
            "partial" -> TinyAsrEvent.Partial(
                open = obj.wordList("open"),
                tail = obj.wordList("tail"),
            )
            "eou" -> TinyAsrEvent.Eou(
                at = obj.floatOrZero("at"),
                probability = obj.floatOrZero("p"),
            )
            else -> null
        }
    }
}

/**
 * Applies streaming `commit`, `replace`, and `partial` events exactly like the
 * reference TinyASR client:
 * - `commit` appends finalized words and clears the superseded partial hypothesis.
 * - `replace` replaces all committed words (full-context pass on finish) and clears partial.
 * - `partial` replaces the live non-final words with `open + tail`.
 * - `eou` does not alter transcript text.
 */
fun reduceTinyAsrTranscript(
    state: TinyAsrTranscriptState,
    events: List<TinyAsrEvent>,
): TinyAsrTranscriptState {
    var current = state
    for (event in events) {
        current = when (event) {
            is TinyAsrEvent.Commit -> current.copy(
                committed = current.committed + event.words,
                partial = emptyList(),
            )
            is TinyAsrEvent.Replace -> current.copy(
                committed = event.words,
                partial = emptyList(),
            )
            is TinyAsrEvent.Partial -> current.copy(
                partial = event.open + event.tail,
            )
            is TinyAsrEvent.Eou -> current
        }
    }
    return current
}

/**
 * Joins TinyASR words with spaces while honoring `join = true` (punctuation,
 * CJK/Khmer tokens, or paragraph breaks) and explicit newline tokens.
 */
fun formatTinyAsrWords(words: List<TinyAsrWord>): String {
    if (words.isEmpty()) return ""
    val sb = StringBuilder(words.size * 6)
    for (word in words) {
        if (word.text.isEmpty()) continue
        if (sb.isNotEmpty() && !word.join && !sb.endsWith('\n') && !word.text.startsWith('\n')) {
            sb.append(' ')
        }
        sb.append(word.text)
    }
    return sb.toString()
}

/**
 * Appends live dictated text onto an existing composer draft prefix cleanly
 * without double spaces or mutating the prefix when the transcript is empty.
 */
fun composeDictatedDraft(prefix: String, transcript: String): String {
    val cleanTranscript = transcript.trim()
    if (cleanTranscript.isEmpty()) return prefix
    if (prefix.isEmpty()) return cleanTranscript
    return if (prefix.last().isWhitespace()) {
        prefix + cleanTranscript
    } else {
        "$prefix $cleanTranscript"
    }
}

private fun JsonObject.stringOrNull(key: String): String? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    return if (primitive.isString) primitive.content else null
}

private fun JsonObject.floatOrZero(key: String): Float =
    (this[key] as? JsonPrimitive)?.floatOrNull ?: 0f

private fun JsonObject.wordList(key: String): List<TinyAsrWord> {
    val arr = this[key] as? JsonArray ?: return emptyList()
    return arr.mapNotNull(::parseWord)
}

private fun parseWord(element: JsonElement): TinyAsrWord? {
    val obj = element as? JsonObject ?: return null
    val text = obj.stringOrNull("text") ?: return null
    val start = obj.floatOrZero("start")
    val end = obj.floatOrZero("end")
    val join = (obj["join"] as? JsonPrimitive)?.booleanOrNull ?: false
    return TinyAsrWord(text = text, start = start, end = end, join = join)
}
