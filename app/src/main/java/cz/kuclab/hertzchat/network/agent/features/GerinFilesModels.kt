package cz.kuclab.hertzchat.network.agent.features

import cz.kuclab.hertzchat.network.agent.GerinAgentContract
import java.io.File

/** Live contract constants for the tenant Files section (channel-v1 /files). */
object GerinFilesContract {
    /** Base path of the Files endpoints under the channel-v1 contract base. */
    const val FILES_PATH = GerinAgentContract.CHANNEL_BASE_PATH + "/files"

    /** Read-only Gerin Cloud file/folder explorer for composer references. */
    const val FILES_EXPLORER_PATH = "$FILES_PATH/explorer"
    const val MAX_EXPLORER_PATH_CHARS = 1024
    val EXPLORER_ROOTS = setOf("workspace", "uploads", "dreams", "spaces")

    const val DEFAULT_LIMIT = 50
    const val MAX_LIMIT = 100

    /** Local safety cap mirroring the server-side 50MB per-file maximum. */
    const val MAX_FILE_BYTES = 50L * 1024L * 1024L

    /** Stable error codes of the Files contract (server-authoritative). */
    val ERROR_CODES = setOf(
        "E_INVALID_FILE",
        "E_UNSUPPORTED_MEDIA",
        "E_FILE_TOO_LARGE",
        "E_STORAGE_FULL",
        "E_SUBSCRIPTION",
        "E_FILE_NOT_FOUND",
        "E_UNAVAILABLE",
    )

    /** Scope required before list/meta/download. */
    const val SCOPE_READ = "gerin.agent.read"

    /** Scope required before upload/delete. */
    const val SCOPE_WRITE = "gerin.agent.write"

    /** Local stable UI code when the paired session lacks the required scope. */
    const val ERROR_SCOPE_DENIED = "E_SCOPE_DENIED"

    /**
     * Local pre-transport codes. E_INVALID_FILE/E_FILE_TOO_LARGE intentionally
     * match the server codes so the UI shows one message for both origins.
     */
    val LOCAL_ERROR_CODES = setOf("E_INVALID_FILE", "E_FILE_TOO_LARGE", ERROR_SCOPE_DENIED)
}

/** One tenant file as returned by list/meta/upload. [checksum] is lowercase sha256 hex when present. */
data class AgentFileMeta(
    val id: String,
    val filename: String,
    val mime: String,
    val sizeBytes: Long,
    val checksum: String? = null,
    val createdAtEpochMs: Long,
)

/** One GET /files page, including the tenant quota counters. */
data class AgentFilePage(
    val files: List<AgentFileMeta>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val hasMore: Boolean,
    val usedBytes: Long,
    val quotaBytes: Long,
)

/** A downloaded binary in private app storage plus its server metadata. */
data class AgentFileDownload(
    val file: File,
    val meta: AgentFileMeta,
)

/** One entry returned by GET /files/explorer?path=... */
data class AgentExplorerEntry(
    val name: String,
    val sizeBytes: Long,
    val directory: Boolean,
)

/** One directory listing from GET /files/explorer?path=... */
data class AgentExplorerDirectory(
    val path: String,
    val entries: List<AgentExplorerEntry>,
)

/** One selected Gerin Cloud file or folder reference attached to a composer draft. */
data class AgentCloudRef(
    val path: String,
    val name: String,
    val directory: Boolean,
) {
    val type: String get() = if (directory) "folder" else "file"
}

/** Normalizes a cloud explorer path without leading/trailing slashes. */
fun normalizeExplorerPath(value: String): String = value.trim().trim('/')

/**
 * Valid Gerin Cloud explorer path: empty string (root) or a relative path whose
 * first segment is one of workspace/uploads/dreams/spaces, with no traversal or
 * control characters.
 */
fun isValidExplorerPath(value: String): Boolean {
    if (value.isEmpty()) return true
    if (value.length > GerinFilesContract.MAX_EXPLORER_PATH_CHARS) return false
    if (value.startsWith('/') || value.endsWith('/') || value.contains('\\') || value.contains("//")) return false
    if (value.any { it.isISOControl() }) return false
    val segments = value.split('/')
    if (segments.firstOrNull() !in GerinFilesContract.EXPLORER_ROOTS) return false
    return segments.all { seg -> seg.isNotEmpty() && seg != "." && seg != ".." }
}

/** Entry name returned by explorer: single path segment, non-blank, control-free. */
fun isValidExplorerEntryName(value: String): Boolean =
    value.isNotBlank() &&
        value.length <= 255 &&
        value != "." &&
        value != ".." &&
        !value.contains('/') &&
        !value.contains('\\') &&
        value.none { it.isISOControl() }

fun explorerChildPath(parentPath: String, entryName: String): String {
    val cleanParent = normalizeExplorerPath(parentPath)
    val cleanName = entryName.trim().trim('/')
    return if (cleanParent.isEmpty()) cleanName else "$cleanParent/$cleanName"
}

fun explorerParentPath(path: String): String {
    val clean = normalizeExplorerPath(path)
    if (clean.isEmpty() || !clean.contains('/')) return ""
    return clean.substringBeforeLast('/')
}

/** Returns (label, fullPath) pairs for every segment of [path]; empty at root. */
fun explorerBreadcrumbs(path: String): List<Pair<String, String>> {
    val clean = normalizeExplorerPath(path)
    if (clean.isEmpty()) return emptyList()
    val segments = clean.split('/').filter { it.isNotEmpty() }
    val result = ArrayList<Pair<String, String>>(segments.size)
    var acc = ""
    for (segment in segments) {
        acc = if (acc.isEmpty()) segment else "$acc/$segment"
        result += segment to acc
    }
    return result
}

/** Merges newly picked cloud references without duplicating existing paths. */
fun mergeUniqueCloudRefs(
    existing: List<AgentCloudRef>,
    incoming: List<AgentCloudRef>,
): List<AgentCloudRef> {
    if (incoming.isEmpty()) return existing
    val seen = existing.mapTo(HashSet()) { it.path }
    val fresh = incoming.filter { ref ->
        isValidExplorerPath(ref.path) && ref.path.isNotEmpty() && seen.add(ref.path)
    }
    return if (fresh.isEmpty()) existing else existing + fresh
}

/**
 * Path-safe file ID rule. IDs travel in the URL path (never the query), so
 * anything outside this token alphabet is rejected before any network call.
 */
fun isValidAgentFileId(value: String): Boolean =
    value.matches(Regex("[A-Za-z0-9._-]{1,128}")) && value != "." && value != ".."

/**
 * Local pre-transport rejection carrying a stable Files UI code
 * (E_INVALID_FILE for empty uploads, E_FILE_TOO_LARGE for the 50MB cap).
 */
class GerinFilesLocalException(val code: String, message: String) : Exception(message)

/** Local scope-guard failure: the paired session lacks the required read/write scope. */
class GerinFilesScopeException(val requiredScope: String) :
    Exception("Missing required scope: $requiredScope")
