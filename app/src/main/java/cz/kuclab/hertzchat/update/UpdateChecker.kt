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
private data class GithubRelease(val tag_name: String, val html_url: String, val assets: List<GithubAsset> = emptyList())

private const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/Jerry256254/GerinChat/releases/latest"

/** Dotted-version compare shared by the settings check and the cold-start check. */
internal fun isNewerVersion(remote: String, local: String): Boolean {
    val remoteParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
    val localParts = local.split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(remoteParts.size, localParts.size)) {
        val r = remoteParts.getOrElse(i) { 0 }
        val l = localParts.getOrElse(i) { 0 }
        if (r != l) return r > l
    }
    return false
}

/**
 * Checks GitHub Releases for the newest published version. There's no update
 * server of our own - GitHub's public API is just read, same as a browser
 * would, with no account/token needed.
 */
@Singleton
class UpdateChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestVersion(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        // Gerin must not read or install Gerin Chat releases.
        Result.failure(IllegalStateException(context.getString(R.string.settings_update_check_failed)))
    }
}
