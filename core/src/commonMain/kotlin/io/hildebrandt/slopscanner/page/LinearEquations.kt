package io.hildebrandt.slopscanner.page

import kotlin.math.abs

/** Collects weighted observations and finds the factors that explain them best (least squares). */
class LinearEquations(private val size: Int) {
    private val rows = Array(size) { DoubleArray(size + 1) }

    fun add(terms: DoubleArray, value: Double, weight: Double) {
        for (row in 0 until size) {
            for (column in 0 until size) rows[row][column] += weight * terms[row] * terms[column]
            rows[row][size] += weight * terms[row] * value
        }
    }

    /** For an observation that depends on just a few factors: the [terms] belong to those with these [indices]. */
    fun add(indices: IntArray, terms: DoubleArray, value: Double, weight: Double) {
        for ((place, row) in indices.withIndex()) {
            for ((other, column) in indices.withIndex()) rows[row][column] += weight * terms[place] * terms[other]
            rows[row][size] += weight * terms[place] * value
        }
    }

    /** The [damping] keeps factors small that the observations say little about. */
    fun solve(damping: Double): DoubleArray {
        for (index in 0 until size) rows[index][index] += damping
        return solveByElimination(rows)
    }
}

/** Finds the factors for as many equations. Each row has its terms and then its value. The [rows] are used up. */
fun solveByElimination(rows: Array<DoubleArray>): DoubleArray {
    for (index in rows.indices) {
        val pivot = (index until rows.size).maxBy { abs(rows[it][index]) }
        rows[index] = rows[pivot].also { rows[pivot] = rows[index] }
        for (other in index + 1 until rows.size) rows.eliminate(index, other)
    }
    val factors = DoubleArray(rows.size)
    for (index in rows.indices.reversed()) {
        val known = (index + 1 until rows.size).sumOf { rows[index][it] * factors[it] }
        factors[index] = (rows[index][rows.size] - known) / rows[index][index]
    }
    return factors
}

/** There is nothing to do for the many zeros in a large system in which few factors depend on each other. */
private fun Array<DoubleArray>.eliminate(pivot: Int, row: Int) {
    if (this[row][pivot] == 0.0) return
    val factor = this[row][pivot] / this[pivot][pivot]
    for (column in pivot..size) this[row][column] -= factor * this[pivot][column]
}
