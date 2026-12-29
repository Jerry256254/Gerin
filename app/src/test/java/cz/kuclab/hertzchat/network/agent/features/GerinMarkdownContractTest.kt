package cz.kuclab.hertzchat.network.agent.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GerinMarkdownContractTest {
    @Test
    fun `valid gerin-widget fence becomes a card and surrounding markdown stays`() {
        val source = """
            Intro

            ```gerin-widget
            {"version":1,"type":"card","title":"Test","facts":[{"label":"Stav","value":"OK"}]}
            ```

            Outro
        """.trimIndent()
        val content = gerinContentFromMarkdown(source)
        assertNotNull(content)
        assertEquals(3, content!!.blocks.size)
        assertTrue(content.blocks[1] is AgentContentBlock.Widget)
        assertEquals("Test", (content.blocks[1] as AgentContentBlock.Widget).widget.title)
    }

    @Test
    fun `invalid widget json stays an ordinary markdown fence`() {
        val source = "```gerin-widget\n{not json\n```"
        assertNull(gerinContentFromMarkdown(source))
    }

    @Test
    fun `internal markers and incomplete drafts are stripped`() {
        val cleaned = sanitizeGerinDisplayText(
            "Hello [gerin-context]secret[/gerin-context] E_AGENT_FAIL\n```gerin-widget\n{",
        )
        assertEquals("Hello", cleaned.trim())
    }

    @Test
    fun `cloud file context block matches Durry wire format and round-trips cleanly`() {
        val refs = listOf(
            AgentCloudRef(path = "workspace/foo/bar.txt", name = "bar.txt", directory = false),
            AgentCloudRef(path = "workspace/foo", name = "foo", directory = true),
            // Duplicate path must be deduplicated
            AgentCloudRef(path = "workspace/foo/bar.txt", name = "bar.txt", directory = false),
        )
        val expectedBlock =
            """[gerin-context]{"tools":[{"type":"file","id":"workspace/foo/bar.txt","name":"bar.txt","path":"workspace/foo/bar.txt"},{"type":"folder","id":"workspace/foo","name":"foo","path":"workspace/foo"}]}[/gerin-context]"""
        assertEquals(expectedBlock, formatGerinCloudContextBlock(refs))

        val appended = appendGerinCloudContext("Please check these", refs)
        assertEquals("Please check these\n\n$expectedBlock", appended)
        assertEquals("Please check these", stripGerinContextBlocks(appended))

        val extracted = extractGerinCloudRefs(appended)
        assertEquals(refs.take(2), extracted)

        // Cloud-ref-only send without user prose
        assertEquals(expectedBlock, appendGerinCloudContext("   ", refs))
        assertEquals("", stripGerinContextBlocks(expectedBlock))
    }

    @Test
    fun `explorer path helpers validate roots breadcrumbs and deduplication`() {
        assertTrue(isValidExplorerPath(""))
        assertTrue(isValidExplorerPath("workspace"))
        assertTrue(isValidExplorerPath("uploads/2026/report.pdf"))
        assertTrue(isValidExplorerPath("dreams/2026-12-29.md"))
        assertTrue(isValidExplorerPath("spaces/demo"))
        assertEquals("workspace/foo", explorerParentPath("workspace/foo/bar.txt"))
        assertEquals("", explorerParentPath("workspace"))
        assertEquals(
            listOf("workspace" to "workspace", "foo" to "workspace/foo", "bar" to "workspace/foo/bar"),
            explorerBreadcrumbs("workspace/foo/bar"),
        )
        val merged = mergeUniqueCloudRefs(
            listOf(AgentCloudRef("workspace/a.txt", "a.txt", false)),
            listOf(
                AgentCloudRef("workspace/a.txt", "a.txt", false),
                AgentCloudRef("workspace/sub", "sub", true),
            ),
        )
        assertEquals(2, merged.size)
        assertEquals(listOf("workspace/a.txt", "workspace/sub"), merged.map { it.path })
    }
}
