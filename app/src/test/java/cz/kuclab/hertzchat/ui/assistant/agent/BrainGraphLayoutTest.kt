package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import cz.kuclab.hertzchat.network.agent.account.AccountBrainEdge
import cz.kuclab.hertzchat.network.agent.account.AccountBrainList
import cz.kuclab.hertzchat.network.agent.account.AccountBrainNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrainGraphLayoutTest {

    private fun sampleBrain(): AccountBrainList = AccountBrainList(
        nodes = listOf(
            AccountBrainNode(id = "hermes/SOUL.md", title = "SOUL", type = "soul", words = 290, links = listOf("hermes/MEMORY.md"), linkCount = 2),
            AccountBrainNode(id = "hermes/MEMORY.md", title = "MEMORY", type = "memory", words = 410, links = listOf("dreams/INDEX.md", "skills/demo/SKILL.md"), linkCount = 3),
            AccountBrainNode(id = "dreams/INDEX.md", title = "Dreams Index", type = "dream", words = 120, links = listOf("dreams/2026-12-22.md"), linkCount = 2),
            AccountBrainNode(id = "dreams/2026-12-22.md", title = "2026-12-22", type = "dream", words = 340, links = null, linkCount = 1),
            AccountBrainNode(id = "skills/demo/SKILL.md", title = "Demo Skill", type = "skill", words = 180, links = null, linkCount = 1),
        ),
        edges = listOf(
            AccountBrainEdge(from = "hermes/SOUL.md", to = "hermes/MEMORY.md"),
            AccountBrainEdge(from = "hermes/MEMORY.md", to = "dreams/INDEX.md"),
            AccountBrainEdge(from = "dreams/INDEX.md", to = "dreams/2026-12-22.md"),
            AccountBrainEdge(from = "hermes/MEMORY.md", to = "skills/demo/SKILL.md"),
            // Edge referencing a missing node should be ignored cleanly without crashing
            AccountBrainEdge(from = "hermes/SOUL.md", to = "missing/node.md"),
            // Self-loop should be ignored
            AccountBrainEdge(from = "hermes/SOUL.md", to = "hermes/SOUL.md"),
        ),
        brokenLinks = listOf("missing/node.md"),
    )

    @Test
    fun `empty and single node graphs produce valid finite layouts`() {
        val empty = computeBrainGraphLayout(AccountBrainList(emptyList(), emptyList(), emptyList()))
        assertTrue(empty.positions.isEmpty())
        assertTrue(empty.edges.isEmpty())

        val singleNode = AccountBrainNode(id = "hermes/SOUL.md", title = "SOUL", type = "soul", words = 100, links = null)
        val single = computeBrainGraphLayout(AccountBrainList(listOf(singleNode), emptyList(), emptyList()))
        assertEquals(1, single.positions.size)
        val pos = single.positions.getValue("hermes/SOUL.md")
        assertEquals(0f, pos.x, 0.001f)
        assertEquals(0f, pos.y, 0.001f)
    }

    @Test
    fun `force layout is deterministic, finite, and filters invalid edges`() {
        val brain = sampleBrain()
        val first = computeBrainGraphLayout(brain)
        val second = computeBrainGraphLayout(brain)

        assertEquals(5, first.positions.size)
        assertEquals(4, first.edges.size)
        assertEquals(first.positions, second.positions)

        first.positions.values.forEach { pos ->
            assertTrue(pos.x.isFinite())
            assertTrue(pos.y.isFinite())
        }
        assertTrue(first.maxExtent > 0f && first.maxExtent.isFinite())
        assertEquals(3, first.degrees["hermes/MEMORY.md"])
        assertTrue(first.neighbors.getValue("hermes/SOUL.md").contains("hermes/MEMORY.md"))
    }

    @Test
    fun `hit test picks tapped node in screen coordinates and returns null far away`() {
        val layout = computeBrainGraphLayout(sampleBrain())
        val canvas = Size(1000f, 1200f)
        val target = layout.nodes.first()
        val targetScreen = brainWorldToScreen(
            pos = layout.positions.getValue(target.id),
            canvasSize = canvas,
            maxExtent = layout.maxExtent,
            zoom = 1.4f,
            pan = Offset(30f, -20f),
        )

        val hit = hitTestBrainGraphNode(
            tap = targetScreen + Offset(4f, -3f),
            canvasSize = canvas,
            layout = layout,
            zoom = 1.4f,
            pan = Offset(30f, -20f),
            hitRadiusPx = 42f,
        )
        assertNotNull(hit)
        assertEquals(target.id, hit!!.id)

        val miss = hitTestBrainGraphNode(
            tap = Offset(-5000f, -5000f),
            canvasSize = canvas,
            layout = layout,
            zoom = 1.4f,
            pan = Offset(30f, -20f),
            hitRadiusPx = 42f,
        )
        assertNull(miss)
    }
}
