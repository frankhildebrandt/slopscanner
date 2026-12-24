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
        for (other in rows.indices) if (other != index) rows.eliminate(index, other)
    }
    return DoubleArray(rows.size) { rows[it][rows.size] / rows[it][it] }
}

private fun Array<DoubleArray>.eliminate(pivot: Int, row: Int) {
    val factor = this[row][pivot] / this[pivot][pivot]
    for (column in pivot..size) this[row][column] -= factor * this[pivot][column]
}
