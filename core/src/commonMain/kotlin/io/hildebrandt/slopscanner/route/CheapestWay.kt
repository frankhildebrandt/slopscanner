package io.hildebrandt.slopscanner.route

/**
 * Finds the cheapest way through a net of so many [nodes] with the algorithm of Dijkstra. The [visitNeighbours] function
 * tells for a node where it leads to and what that costs. Returns an empty list if there is no way.
 */
internal fun cheapestWay(nodes: Int, start: Int, goal: Int, visitNeighbours: (node: Int, visit: (Int, Float) -> Unit) -> Unit): List<Int> {
    val costs = FloatArray(nodes) { Float.POSITIVE_INFINITY }
    val previous = IntArray(nodes) { -1 }
    val queue = CostQueue()
    costs[start] = 0f
    queue.add(start, 0f)
    while (queue.isNotEmpty()) {
        val cost = queue.lowestCost
        val node = queue.removeCheapest()
        if (node == goal) return generateSequence(goal) { previous[it].takeIf { before -> before >= 0 } }.toList().asReversed()
        if (cost > costs[node]) continue
        visitNeighbours(node) { next, price ->
            if (cost + price < costs[next]) {
                costs[next] = cost + price
                previous[next] = node
                queue.add(next, cost + price)
            }
        }
    }
    return emptyList()
}

/** A binary heap of nodes. Plain arrays keep it fast and small, because there can be millions of them. */
private class CostQueue {
    private var nodes = IntArray(1024)
    private var costs = FloatArray(1024)
    private var size = 0

    val lowestCost: Float get() = costs[0]

    fun isNotEmpty() = size > 0

    fun add(node: Int, cost: Float) {
        if (size == nodes.size) {
            nodes = nodes.copyOf(size * 2)
            costs = costs.copyOf(size * 2)
        }
        var place = size++
        while (place > 0 && costs[(place - 1) / 2] > cost) {
            move(from = (place - 1) / 2, to = place)
            place = (place - 1) / 2
        }
        nodes[place] = node
        costs[place] = cost
    }

    fun removeCheapest(): Int {
        val cheapest = nodes[0]
        size--
        val cost = costs[size]
        var place = 0
        while (2 * place + 1 < size) {
            val left = 2 * place + 1
            val child = if (left + 1 < size && costs[left + 1] < costs[left]) left + 1 else left
            if (costs[child] >= cost) break
            move(from = child, to = place)
            place = child
        }
        move(from = size, to = place)
        return cheapest
    }

    private fun move(from: Int, to: Int) {
        nodes[to] = nodes[from]
        costs[to] = costs[from]
    }
}
