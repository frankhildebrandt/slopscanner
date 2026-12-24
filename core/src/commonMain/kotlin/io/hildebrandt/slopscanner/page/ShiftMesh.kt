package io.hildebrandt.slopscanner.page

import kotlin.math.abs
import kotlin.math.pow

private const val CELLS = 16
private const val NODES = CELLS + 1
private const val ROUNDS = 8

/** How much the mesh resists being bent along the lines, stretched along them, and changed from one line to the next. */
private const val BENDING = 0.03
private const val STRETCHING = 0.001
private const val CHANGING = 0.03
private const val DAMPING = 1e-6

private const val MIN_STRAIGHT_SHARE = 0.6

/**
 * How far lines that should be straight wander off, everywhere on a page. Unlike a [Bend] it can have any shape, because
 * it is known at the nodes of a mesh. Where there are no lines it changes as little as possible.
 */
class ShiftMesh private constructor(private val length: Double, private val depth: Double, private val shifts: DoubleArray) : Shift {
    /** More than what may show of the table is never moved into the page, not even if that leaves a line bent. */
    private val limit = MAX_TABLE_DEPTH * depth

    override fun at(along: Double, across: Double): Double {
        val place = MeshPlace(along / length, across / depth)
        return place.nodes.indices.sumOf { shifts[place.nodes[it]] * place.shares[it] }.coerceIn(-limit, limit)
    }

    override val size: Double get() = shifts.maxOf(::abs).coerceAtMost(limit)

    companion object {
        /**
         * Finds the mesh that makes all [lines] straight on a page of this [length] along and [depth] across them. Points
         * that are further off than the [tolerance] hardly count in the end, but at first even strongly bent lines have to
         * count. Returns null if there are too many such points.
         */
        fun fit(lines: List<List<LinePoint>>, length: Int, depth: Int, tolerance: Double): ShiftMesh? {
            val known = lines.map { KnownLine(it, length.toDouble(), depth.toDouble()) }
            val start = ShiftMesh(length.toDouble(), depth.toDouble(), DoubleArray(NODES * NODES))
            val mesh = (ROUNDS - 1 downTo 0).fold(start) { mesh, round -> mesh.improve(known, tolerance * 2.0.pow(round)) }
            val remainders = known.flatMap { mesh.remainders(it) }
            return mesh.takeIf { remainders.count { abs(it) < tolerance } >= MIN_STRAIGHT_SHARE * remainders.size }
        }

        /** The height of each line is another unknown, next to the shift of each node. */
        private fun ShiftMesh.improve(lines: List<KnownLine>, tolerance: Double): ShiftMesh {
            val equations = LinearEquations(NODES * NODES + lines.size)
            equations.addStiffness()
            lines.forEachIndexed { index, line ->
                val remainders = remainders(line)
                line.places.forEachIndexed { point, place ->
                    val weight = 1 / (1 + (remainders[point] / tolerance).pow(2))
                    equations.add(place.nodes + (NODES * NODES + index), place.shares + 1.0, line.offsets[point], weight)
                }
            }
            return ShiftMesh(length, depth, equations.solve(DAMPING).copyOf(NODES * NODES))
        }

        private fun ShiftMesh.remainders(line: KnownLine): List<Double> {
            val straightened = line.places.mapIndexed { point, place ->
                line.offsets[point] - place.nodes.indices.sumOf { shifts[place.nodes[it]] * place.shares[it] }
            }
            val middle = straightened.median()
            return straightened.map { it - middle }
        }

        private fun LinearEquations.addStiffness() {
            for (row in 0 until NODES) for (column in 0 until NODES) {
                val node = row * NODES + column
                if (column in 1 until CELLS) add(intArrayOf(node - 1, node, node + 1), doubleArrayOf(1.0, -2.0, 1.0), 0.0, BENDING)
                if (column > 0) add(intArrayOf(node - 1, node), doubleArrayOf(1.0, -1.0), 0.0, STRETCHING)
                if (row > 0) add(intArrayOf(node - NODES, node), doubleArrayOf(1.0, -1.0), 0.0, CHANGING)
            }
        }
    }

    /** The points of a line on a flat page, where they are all at the same height, and how far off they are in the photo. */
    private class KnownLine(points: List<LinePoint>, length: Double, depth: Double) {
        private val height = points.map { it.across }.median()
        val places = points.map { MeshPlace(it.along / length, height / depth) }
        val offsets = points.map { it.across - height }
    }
}

/** The four nodes around a place and how much each of them counts there. */
private class MeshPlace(along: Double, across: Double) {
    private val x = along.coerceIn(0.0, 1.0) * CELLS
    private val y = across.coerceIn(0.0, 1.0) * CELLS
    private val column = x.toInt().coerceAtMost(CELLS - 1)
    private val row = y.toInt().coerceAtMost(CELLS - 1)

    val nodes = (row * NODES + column).let { intArrayOf(it, it + 1, it + NODES, it + NODES + 1) }
    val shares = doubleArrayOf(
        (column + 1 - x) * (row + 1 - y), (x - column) * (row + 1 - y), (column + 1 - x) * (y - row), (x - column) * (y - row),
    )
}
