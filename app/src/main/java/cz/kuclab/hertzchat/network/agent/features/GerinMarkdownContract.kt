package cz.kuclab.hertzchat.network.agent.features

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Display-side cleanup and widget extraction for Gerin Markdown.
 *
 * The web renderer is the contract source of truth: `gerin-widget` fences become
 * cards, invalid widgets stay ordinary code, incomplete drafts are hidden, and
 * internal markers never appear in the bubble.
 */
private val GERIN_CONTEXT = Regex(
    """\[gerin-context]([\s\S]*?)\[/gerin-context]""",
    RegexOption.IGNORE_CASE,
)
private val CONTEXT_JSON = Json { ignoreUnknownKeys = true }
private val INTERNAL_ERROR_CODE = Regex("""\bE_[A-Z0-9_]{2,64}\b""")
private val WIDGET_FENCE = Regex(
    """^```(?:gerin-widget[^\S\r\n]*\r?\n|[^\S\r\n]*\r?\ngerin-widget[^\S\r\n]*\r?\n)([\s\S]*?)^```[^\S\r\n]*$""",
    setOf(RegexOption.MULTILINE),
)
private val INCOMPLETE_WIDGET_FENCE = Regex(
    """```(?:gerin-widget\b|[^\n]*\n[ \t]*gerin-widget\b)[\s\S]*$""",
)

/**
 * Formats Gerin Cloud file/folder references into the exact web context block:
 * `[gerin-context]{"tools":[{"type":"file","id":"...","name":"...","path":"..."}]}[/gerin-context]`.
 */
fun formatGerinCloudContextBlock(refs: List<AgentCloudRef>): String {
    val unique = mergeUniqueCloudRefs(emptyList(), refs)
    if (unique.isEmpty()) return ""
    val payload = buildJsonObject {
        put(
            "tools",
            buildJsonArray {
                unique.forEach { ref ->
                    add(
                        buildJsonObject {
                            put("type", if (ref.directory) "folder" else "file")
                            put("id", ref.path)
                            put("name", ref.name)
                            put("path", ref.path)
                        },
                    )
                }
            },
        )
    }.toString()
    return "[gerin-context]$payload[/gerin-context]"
}

/** Appends a `[gerin-context]` cloud-file block after a blank line when [refs] is non-empty. */
fun appendGerinCloudContext(text: String, refs: List<AgentCloudRef>): String {
    val cleanText = text.trim()
    val block = formatGerinCloudContextBlock(refs)
    if (block.isEmpty()) return cleanText
    return if (cleanText.isEmpty()) block else "$cleanText\n\n$block"
}

/** Removes `[gerin-context]...[/gerin-context]` blocks for clean display on user bubbles. */
fun stripGerinContextBlocks(source: String): String =
    GERIN_CONTEXT.replace(source, "").trim()

/** Extracts validated Gerin Cloud file/folder references from `[gerin-context]` blocks in message text. */
fun extractGerinCloudRefs(source: String): List<AgentCloudRef> {
    if (!source.contains("[gerin-context]", ignoreCase = true)) return emptyList()
    val refs = mutableListOf<AgentCloudRef>()
    GERIN_CONTEXT.findAll(source).forEach { match ->
        val raw = match.groupValues.getOrNull(1)?.trim() ?: return@forEach
        val obj = runCatching { CONTEXT_JSON.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return@forEach
        val tools = obj["tools"] as? JsonArray ?: return@forEach
        tools.forEach { element ->
            val tool = element as? JsonObject ?: return@forEach
            val type = (tool["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.lowercase()
            if (type != "file" && type != "folder") return@forEach
            val pathRaw = (tool["path"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
                ?: (tool["id"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
                ?: return@forEach
            val path = normalizeExplorerPath(pathRaw)
            if (path.isEmpty() || !isValidExplorerPath(path)) return@forEach
            val name = (tool["name"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: path.substringAfterLast('/')
            refs += AgentCloudRef(path = path, name = name, directory = type == "folder")
        }
    }
    return mergeUniqueCloudRefs(emptyList(), refs)
}

/** Removes internal markers and incomplete widget drafts from visible text. */
fun sanitizeGerinDisplayText(source: String): String {
    var text = GERIN_CONTEXT.replace(source, "")
    text = INTERNAL_ERROR_CODE.replace(text, "")
    val incomplete = INCOMPLETE_WIDGET_FENCE.find(text)
    if (incomplete != null && WIDGET_FENCE.find(text, incomplete.range.first) == null) {
        text = text.substring(0, incomplete.range.first)
    }
    return text.trimEnd()
}

/**
 * Builds structured content from raw Markdown when the server omitted `content`.
 * Returns null when the text has no widget fence, so the caller can keep the
 * ordinary Markdown path.
 */
fun gerinContentFromMarkdown(source: String): AgentStructuredContent? {
    val text = sanitizeGerinDisplayText(source)
    if (!text.contains("gerin-widget")) return null
    val blocks = mutableListOf<AgentContentBlock>()
    var cursor = 0
    var foundWidget = false
    WIDGET_FENCE.findAll(text).forEach { match ->
        if (match.range.first > cursor) {
            val prose = text.substring(cursor, match.range.first).trim('\n')
            if (prose.isNotBlank()) blocks += AgentContentBlock.Markdown(prose, html = null)
        }
        val rawJson = match.groupValues[1].trim()
        val widget = if (rawJson.length <= GerinStructuredContentContract.MAX_WIDGET_JSON_CHARS) {
            GerinStructuredContentJson.parseElement(rawJson)?.let {
                GerinStructuredContentJson.parseWidgetElement(it)
            }
        } else {
            null
        }
        if (widget != null) {
            blocks += AgentContentBlock.Widget(widget)
            foundWidget = true
        } else {
            blocks += AgentContentBlock.Markdown(match.value, html = null)
        }
        cursor = match.range.last + 1
    }
    if (!foundWidget) return null
    if (cursor < text.length) {
        val tail = text.substring(cursor).trim('\n')
        if (tail.isNotBlank()) blocks += AgentContentBlock.Markdown(tail, html = null)
    }
    if (blocks.isEmpty()) return null
    return AgentStructuredContent(
        format = GerinStructuredContentContract.FORMAT_GFM,
        blocks = blocks.take(GerinStructuredContentContract.MAX_BLOCKS),
    )
}
