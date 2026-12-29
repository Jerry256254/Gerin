package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import cz.kuclab.hertzchat.network.agent.account.AccountBrainEdge
import cz.kuclab.hertzchat.network.agent.account.AccountBrainList
import cz.kuclab.hertzchat.network.agent.account.AccountBrainNode
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** World-space position of a single node in the Obsidian-style Brain Map. */
internal data class BrainNodePos(
    val x: Float,
    val y: Float,
)

/** Precomputed deterministic graph layout and adjacency structures for fast rendering and hit-testing. */
internal data class BrainGraphLayout(
    val nodes: List<AccountBrainNode>,
    val edges: List<AccountBrainEdge>,
    val positions: Map<String, BrainNodePos>,
    val degrees: Map<String, Int>,
    val neighbors: Map<String, Set<String>>,
    val maxExtent: Float,
)

/**
 * Deterministic force-directed layout for [AccountBrainList], designed to run off
 * the main thread (`Dispatchers.Default`). Nodes are grouped around an initial
 * circle by type so related concepts (`soul`, `memory`, `dream`, `skill`) form
 * readable organic constellations, then relaxed with spring-electric forces.
 */
internal fun computeBrainGraphLayout(
    brain: AccountBrainList,
    iterations: Int = 220,
): BrainGraphLayout {
    val nodes = brain.nodes
    if (nodes.isEmpty()) {
        return BrainGraphLayout(
            nodes = emptyList(),
            edges = emptyList(),
            positions = emptyMap(),
            degrees = emptyMap(),
            neighbors = emptyMap(),
            maxExtent = 160f,
        )
    }

    val nodeIds = nodes.mapTo(HashSet(nodes.size)) { it.id }
    val validEdges = brain.edges.filter { it.from != it.to && it.from in nodeIds && it.to in nodeIds }

    val neighbors = HashMap<String, MutableSet<String>>(nodes.size)
    nodes.forEach { neighbors[it.id] = LinkedHashSet() }
    validEdges.forEach { edge ->
        neighbors.getValue(edge.from).add(edge.to)
        neighbors.getValue(edge.to).add(edge.from)
    }
    val degrees = neighbors.mapValues { (_, set) -> set.size }

    if (nodes.size == 1) {
        val only = nodes.single()
        return BrainGraphLayout(
            nodes = nodes,
            edges = emptyList(),
            positions = mapOf(only.id to BrainNodePos(0f, 0f)),
            degrees = degrees,
            neighbors = neighbors,
            maxExtent = 160f,
        )
    }

    // Deterministic ordering grouped by type so constellations stay stable across opens.
    val ordered = nodes.sortedWith(
        compareBy<AccountBrainNode>({ brainTypeOrder(it.type) }, { it.id }),
    )
    val n = ordered.size
    val x = FloatArray(n)
    val y = FloatArray(n)
    val indexById = HashMap<String, Int>(n)
    val initialRadius = (160f + sqrt(n.toFloat()) * 42f).coerceAtMost(420f)

    ordered.forEachIndexed { i, node ->
        indexById[node.id] = i
        val angle = (2.0 * Math.PI * i / n).toFloat()
        // Tiny deterministic radial jitter prevents symmetric deadlocks.
        val hashNorm = (((node.id.hashCode() and 0x7FFF) / 32767f) - 0.5f) * 32f
        val r = if (brainTypeOrder(node.type) == 0) initialRadius * 0.25f else initialRadius + hashNorm
        x[i] = cos(angle) * r
        y[i] = sin(angle) * r
    }

    val edgeFrom = IntArray(validEdges.size)
    val edgeTo = IntArray(validEdges.size)
    validEdges.forEachIndexed { idx, edge ->
        edgeFrom[idx] = indexById.getValue(edge.from)
        edgeTo[idx] = indexById.getValue(edge.to)
    }

    // Cap iterations smoothly on very large graphs so layout stays < 20ms.
    val effectiveIterations = when {
        n > 200 -> min(iterations, 90)
        n > 100 -> min(iterations, 140)
        else -> iterations
    }

    val fx = FloatArray(n)
    val fy = FloatArray(n)
    val idealDist = 115f
    val repulsionK = idealDist * idealDist * 0.65f
    val springK = 0.032f
    var maxStep = 64f

    repeat(effectiveIterations) {
        fx.fill(0f)
        fy.fill(0f)

        // Pairwise electric repulsion
        for (i in 0 until n) {
            val xi = x[i]
            val yi = y[i]
            for (j in i + 1 until n) {
                var dx = xi - x[j]
                var dy = yi - y[j]
                var d2 = dx * dx + dy * dy
                if (d2 < 16f) {
                    dx = if ((i + j) % 2 == 0) 4f else -4f
                    dy = 4f
                    d2 = 32f
                }
                val invDist = 1f / sqrt(d2)
                val force = repulsionK / d2
                val pushX = dx * invDist * force
                val pushY = dy * invDist * force
                fx[i] += pushX
                fy[i] += pushY
                fx[j] -= pushX
                fy[j] -= pushY
            }
        }

        // Hooke springs along resolved wiki/structural edges
        for (e in edgeFrom.indices) {
            val u = edgeFrom[e]
            val v = edgeTo[e]
            val dx = x[v] - x[u]
            val dy = y[v] - y[u]
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val pull = (dist - idealDist) * springK
            val pullX = (dx / dist) * pull
            val pullY = (dy / dist) * pull
            fx[u] += pullX
            fy[u] += pullY
            fx[v] -= pullX
            fy[v] -= pullY
        }

        // Gentle center gravity (slightly stronger for core hubs so Soul/Memory anchor center)
        for (i in 0 until n) {
            val gravity = if (brainTypeOrder(ordered[i].type) <= 1) 0.018f else 0.008f
            fx[i] -= x[i] * gravity
            fy[i] -= y[i] * gravity
        }

        for (i in 0 until n) {
            val len = hypot(fx[i], fy[i]).coerceAtLeast(0.0001f)
            val step = min(maxStep, len)
            x[i] += (fx[i] / len) * step
            y[i] += (fy[i] / len) * step
        }
        maxStep *= 0.982f
    }

    // Center around centroid so the graph fits symmetrically in the viewport.
    var sumX = 0f
    var sumY = 0f
    for (i in 0 until n) {
        sumX += x[i]
        sumY += y[i]
    }
    val meanX = sumX / n
    val meanY = sumY / n

    var maxExtent = 120f
    val positions = HashMap<String, BrainNodePos>(n)
    for (i in 0 until n) {
        val cx = x[i] - meanX
        val cy = y[i] - meanY
        val extent = maxOf(kotlin.math.abs(cx), kotlin.math.abs(cy))
        if (extent > maxExtent) maxExtent = extent
        positions[ordered[i].id] = BrainNodePos(cx, cy)
    }

    return BrainGraphLayout(
        nodes = nodes,
        edges = validEdges,
        positions = positions,
        degrees = degrees,
        neighbors = neighbors,
        maxExtent = maxExtent,
    )
}

internal fun brainBaseFitScale(canvasSize: Size, maxExtent: Float): Float {
    val minDim = min(canvasSize.width, canvasSize.height)
    if (minDim <= 0f || maxExtent <= 0f) return 1f
    return (minDim * 0.40f) / maxExtent
}

internal fun brainWorldToScreen(
    pos: BrainNodePos,
    canvasSize: Size,
    maxExtent: Float,
    zoom: Float,
    pan: Offset,
): Offset {
    val s = brainBaseFitScale(canvasSize, maxExtent) * zoom
    return Offset(
        x = canvasSize.width * 0.5f + pan.x + pos.x * s,
        y = canvasSize.height * 0.5f + pan.y + pos.y * s,
    )
}

/** Picks the closest node within [hitRadiusPx] of [tap] in screen coordinates. */
internal fun hitTestBrainGraphNode(
    tap: Offset,
    canvasSize: Size,
    layout: BrainGraphLayout,
    zoom: Float,
    pan: Offset,
    hitRadiusPx: Float,
): AccountBrainNode? {
    var bestNode: AccountBrainNode? = null
    var bestDist = hitRadiusPx
    layout.nodes.forEach { node ->
        val pos = layout.positions[node.id] ?: return@forEach
        val screen = brainWorldToScreen(pos, canvasSize, layout.maxExtent, zoom, pan)
        val dist = hypot(tap.x - screen.x, tap.y - screen.y)
        if (dist <= bestDist) {
            bestDist = dist
            bestNode = node
        }
    }
    return bestNode
}

internal fun brainTypeOrder(type: String?): Int = when (type?.lowercase()) {
    "soul" -> 0
    "memory" -> 1
    "dream", "dreams" -> 2
    "skill", "skills" -> 3
    else -> 4
}
