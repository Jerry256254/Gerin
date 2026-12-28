package cz.kuclab.hertzchat.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Dotted-version compare and GitHub Releases parsing behind both update prompts
 * (settings check and cold-start automatic check).
 */
class VersionCompareTest {

    @Test
    fun `newer remote wins`() {
        assertTrue(isNewerVersion("0.39.0", "0.38.0"))
        assertTrue(isNewerVersion("0.38.1", "0.38.0"))
        assertTrue(isNewerVersion("1.0.0", "0.99.9"))
        assertTrue(isNewerVersion("v0.1.9", "0.1.8"))
    }

    @Test
    fun `equal or older stays quiet`() {
        assertFalse(isNewerVersion("0.38.0", "0.38.0"))
        assertFalse(isNewerVersion("0.37.9", "0.38.0"))
        assertFalse(isNewerVersion("garbage", "0.38.0"))
    }

    @Test
    fun `parses Gerin GitHub release payload and prefers Gerin apk`() {
        val payload = """
            {
              "tag_name": "v0.1.9",
              "html_url": "https://github.com/Jerry256254/Gerin/releases/tag/v0.1.9",
              "assets": [
                {"name": "checksums.txt", "browser_download_url": "https://github.com/Jerry256254/Gerin/releases/download/v0.1.9/checksums.txt"},
                {"name": "Gerin.apk", "browser_download_url": "https://github.com/Jerry256254/Gerin/releases/download/v0.1.9/Gerin.apk"}
              ]
            }
        """.trimIndent()
        val info = parseLatestReleaseJson(payload)
        assertEquals("0.1.9", info.latestVersion)
        assertEquals("https://github.com/Jerry256254/Gerin/releases/tag/v0.1.9", info.releaseUrl)
        assertEquals("https://github.com/Jerry256254/Gerin/releases/download/v0.1.9/Gerin.apk", info.apkUrl)
    }

    @Test
    fun `ignores non-https apk download urls`() {
        val payload = """
            {
              "tag_name": "v0.1.9",
              "html_url": "https://github.com/Jerry256254/Gerin/releases/tag/v0.1.9",
              "assets": [
                {"name": "Gerin.apk", "browser_download_url": "http://insecure.example/Gerin.apk"}
              ]
            }
        """.trimIndent()
        val info = parseLatestReleaseJson(payload)
        assertNull(info.apkUrl)
    }
}
