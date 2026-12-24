package io.hildebrandt.slopscanner.page

import kotlin.math.abs
import kotlin.math.pow

private const val ROUNDS = 6
private const val DAMPING = 1e-4
private const val MIN_STRAIGHT_SHARE = 0.6

/** A point on a line that should be straight: its place [along] the line and [across] it, in pixels. */
data class LinePoint(val along: Double, val across: Double)

/**
 * How far lines that should be straight wander off, everywhere on a page. The deviation is a polynomial
 * of the place along the lines, whose factors change with the place across them.
 */
class Bend private constructor(
    private val scale: Double,
    private val degree: Int,
    private val changes: Int,
    private val factors: DoubleArray,
    private val along: ClosedRange<Double>,
    private val across: ClosedRange<Double>,
) {
    /** The deviation in pixels. Outside of the known lines it stays the same as at their end. */
    fun at(along: Double, across: Double): Double {
        val terms = terms(along.coerceIn(this.along) / scale, across.coerceIn(this.across) / scale, degree, changes)
        return terms.indices.sumOf { terms[it] * factors[it] } * scale
    }

    /** The largest deviation at the corners of the known lines and between them. */
    val size: Double
        get() = listOf(along.start, (along.start + along.endInclusive) / 2, along.endInclusive).maxOf { x ->
            maxOf(abs(at(x, across.start)), abs(at(x, across.endInclusive)))
        }

    companion object {
        /**
         * Finds the bend that makes all [lines] as straight as possible. Points that are further off than
         * the [tolerance], like an indented line in a column, hardly count. Returns null if there are so
         * many of them that the lines cannot be trusted.
         */
        fun fit(lines: List<List<LinePoint>>, length: Int, degree: Int, changes: Int, tolerance: Double): Bend? {
            val points = lines.flatten()
            val along = points.minOf { it.along }..points.maxOf { it.along }
            val across = points.minOf { it.across }..points.maxOf { it.across }
            val scale = length.toDouble()
            val start = Bend(scale, degree, changes, DoubleArray(degree * (changes + 1)), along, across)
            return (0 until ROUNDS).fold(start) { bend, _ -> bend.improve(lines, tolerance) }
                .takeIf { it.straightShare(lines, tolerance) >= MIN_STRAIGHT_SHARE }
        }

        private fun Bend.straightShare(lines: List<List<LinePoint>>, tolerance: Double): Double {
            val differences = lines.flatMap { line ->
                val straightened = line.map { it.across - at(it.along, it.across) }
                val middle = straightened.median()
                straightened.map { abs(it - middle) }
            }
            return differences.count { it < tolerance }.toDouble() / differences.size
        }

        private fun Bend.improve(lines: List<List<LinePoint>>, tolerance: Double): Bend {
            val equations = LinearEquations(factors.size)
            for (line in lines) {
                val straightened = line.map { it.across - at(it.along, it.across) }
                val middle = straightened.median()
                val weights = straightened.map { 1 / (1 + ((it - middle) / tolerance).pow(2)) }
                val terms = line.map { terms(it.along / scale, it.across / scale, degree, changes) }
                val meanTerms = DoubleArray(factors.size) { index -> terms.map { it[index] }.weightedMean(weights) }
                val meanAcross = line.map { it.across / scale }.weightedMean(weights)
                line.forEachIndexed { index, point ->
                    val difference = DoubleArray(factors.size) { terms[index][it] - meanTerms[it] }
                    equations.add(difference, point.across / scale - meanAcross, weights[index])
                }
            }
            return Bend(scale, degree, changes, equations.solve(DAMPING), along, across)
        }

        private fun terms(along: Double, across: Double, degree: Int, changes: Int) =
            DoubleArray(degree * (changes + 1)) { index ->
                along.pow(index / (changes + 1) + 1) * across.pow(index % (changes + 1))
            }

        private fun List<Double>.weightedMean(weights: List<Double>): Double =
            indices.sumOf { this[it] * weights[it] } / weights.sum()
    }
}
