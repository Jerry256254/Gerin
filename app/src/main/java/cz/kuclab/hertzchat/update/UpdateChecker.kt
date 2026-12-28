package cz.kuclab.hertzchat.update

import android.content.Context
import cz.kuclab.hertzchat.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class UpdateInfo(val latestVersion: String, val releaseUrl: String, val apkUrl: String?)

@Serializable
private data class GithubAsset(val name: String, val browser_download_url: String)

@Serializable
private data class GithubRelease(
    val tag_name: String,
    val html_url: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GithubAsset> = emptyList(),
)

internal const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/Jerry256254/Gerin/releases/latest"

private val updateJson = Json { ignoreUnknownKeys = true }

/** Dotted-version compare shared by the settings check and the cold-start check. */
internal fun isNewerVersion(remote: String, local: String): Boolean {
    val remoteParts = remote.trim().trimStart('v', 'V').split(".").map { it.toIntOrNull() ?: 0 }
    val localParts = local.trim().trimStart('v', 'V').split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(remoteParts.size, localParts.size)) {
        val r = remoteParts.getOrElse(i) { 0 }
        val l = localParts.getOrElse(i) { 0 }
        if (r != l) return r > l
    }
    return false
}

/** Parses a GitHub Releases API payload into [UpdateInfo], enforcing HTTPS download links. */
internal fun parseLatestReleaseJson(body: String): UpdateInfo {
    val release = updateJson.decodeFromString(GithubRelease.serializer(), body)
    val version = release.tag_name.trim().trimStart('v', 'V')
    require(version.isNotEmpty()) { "Missing release version tag" }
    val releaseUrl = release.html_url.trim().takeIf { it.startsWith("https://") }
        ?: "https://github.com/Jerry256254/Gerin/releases/latest"
    val apkAssets = release.assets.filter { asset ->
        asset.name.endsWith(".apk", ignoreCase = true) &&
            asset.browser_download_url.startsWith("https://")
    }
    val preferredApk = apkAssets.firstOrNull { it.name.equals("Gerin.apk", ignoreCase = true) }
        ?: apkAssets.firstOrNull()
    return UpdateInfo(
        latestVersion = version,
        releaseUrl = releaseUrl,
        apkUrl = preferredApk?.browser_download_url,
    )
}

/**
 * Checks GitHub Releases for Jerry256254/Gerin. Uses the public GitHub API with
 * no authentication required.
 */
@Singleton
class UpdateChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun checkLatestVersion(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = true
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Gerin-Android")
            try {
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    error(context.getString(R.string.update_http_error, code))
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parseLatestReleaseJson(body)
            } finally {
                connection.disconnect()
            }
        }
    }
}
