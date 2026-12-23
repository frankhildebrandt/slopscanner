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

    /** Solves by elimination. The [damping] keeps factors small that the observations say little about. */
    fun solve(damping: Double): DoubleArray {
        for (index in 0 until size) rows[index][index] += damping
        for (index in 0 until size) {
            val pivot = (index until size).maxBy { abs(rows[it][index]) }
            rows[index] = rows[pivot].also { rows[pivot] = rows[index] }
            for (other in 0 until size) if (other != index) eliminate(index, other)
        }
        return DoubleArray(size) { rows[it][size] / rows[it][it] }
    }

    private fun eliminate(pivot: Int, row: Int) {
        val factor = rows[row][pivot] / rows[pivot][pivot]
        for (column in pivot..size) rows[row][column] -= factor * rows[pivot][column]
    }
}
