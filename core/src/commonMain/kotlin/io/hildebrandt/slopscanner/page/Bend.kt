package io.hildebrandt.slopscanner.page

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

private const val ROUNDS = 6
private const val DAMPING = 1e-4
private const val MIN_STRAIGHT_SHARE = 0.6

/** A point on a line that should be straight: its place [along] the line and [across] it, in pixels. */
data class LinePoint(val along: Double, val across: Double)

/**
 * What a bend can look like: a polynomial of the [degree] along the lines, which goes on in another direction after
 * each of the [creases]. Those are given as shares of the length of the lines. The factors of all that change with
 * the place across the lines, as a polynomial of the degree [changes].
 */
data class BendShape(val degree: Int, val changes: Int, val creases: List<Double> = emptyList()) {
    val termCount: Int get() = (degree + creases.size) * (changes + 1)

    /** What the factors of the bend are multiplied with at a place, which is given as shares of the length of the lines. */
    fun terms(along: Double, across: Double): DoubleArray {
        val directions = (1..degree).map { along.pow(it) } + creases.map { (along - it).coerceAtLeast(0.0) }
        return DoubleArray(termCount) { directions[it / (changes + 1)] * across.pow(it % (changes + 1)) }
    }
}

/** How far lines that should be straight wander off, everywhere on a page. */
class Bend private constructor(
    private val scale: Double,
    private val shape: BendShape,
    private val factors: DoubleArray,
    private val along: ClosedRange<Double>,
    private val across: ClosedRange<Double>,
) : Shift {
    /** The deviation in pixels. Outside of the known lines it stays the same as at their end. */
    override fun at(along: Double, across: Double): Double {
        val terms = shape.terms(along.coerceIn(this.along) / scale, across.coerceIn(this.across) / scale)
        return terms.indices.sumOf { terms[it] * factors[it] } * scale
    }

    /** The largest deviation at the corners of the known lines, between them and at the creases. */
    override val size: Double
        get() = (listOf(along.start, (along.start + along.endInclusive) / 2, along.endInclusive) + shape.creases.map { it * scale })
            .maxOf { x -> maxOf(abs(at(x, across.start)), abs(at(x, across.endInclusive))) }

    /** How far the [lines] are from being straight without this bend: 0 if they are, and hardly more for single points far off. */
    fun misfit(lines: List<List<LinePoint>>, tolerance: Double): Double =
        lines.flatMap(::remainders).map { ln(1 + (it / tolerance).pow(2)) }.average()

    /** How far the points of a [line] are from its middle once it has been straightened. */
    private fun remainders(line: List<LinePoint>): List<Double> {
        val straightened = line.map { it.across - at(it.along, it.across) }
        val middle = straightened.median()
        return straightened.map { it - middle }
    }

    companion object {
        /**
         * Finds the bend that makes all [lines] as straight as possible. Points that are further off than
         * the [tolerance], like an indented line in a column, hardly count. Returns null if there are so
         * many of them that the lines cannot be trusted.
         */
        fun fit(lines: List<List<LinePoint>>, length: Int, shape: BendShape, tolerance: Double): Bend? =
            closest(lines, length, shape, tolerance).takeIf { it.straightShare(lines, tolerance) >= MIN_STRAIGHT_SHARE }

        /** Finds the best bend of this [shape], no matter how good that is. */
        fun closest(lines: List<List<LinePoint>>, length: Int, shape: BendShape, tolerance: Double): Bend {
            val points = lines.flatten()
            val along = points.minOf { it.along }..points.maxOf { it.along }
            val across = points.minOf { it.across }..points.maxOf { it.across }
            val start = Bend(length.toDouble(), shape, DoubleArray(shape.termCount), along, across)
            return (0 until ROUNDS).fold(start) { bend, _ -> bend.improve(lines, tolerance) }
        }

        private fun Bend.straightShare(lines: List<List<LinePoint>>, tolerance: Double): Double {
            val differences = lines.flatMap(::remainders).map(::abs)
            return differences.count { it < tolerance }.toDouble() / differences.size
        }

        private fun Bend.improve(lines: List<List<LinePoint>>, tolerance: Double): Bend {
            val equations = LinearEquations(factors.size)
            for (line in lines) {
                val weights = remainders(line).map { 1 / (1 + (it / tolerance).pow(2)) }
                val terms = line.map { shape.terms(it.along / scale, it.across / scale) }
                val meanTerms = DoubleArray(factors.size) { index -> terms.map { it[index] }.weightedMean(weights) }
                val meanAcross = line.map { it.across / scale }.weightedMean(weights)
                line.forEachIndexed { index, point ->
                    val difference = DoubleArray(factors.size) { terms[index][it] - meanTerms[it] }
                    equations.add(difference, point.across / scale - meanAcross, weights[index])
                }
            }
            return Bend(scale, shape, equations.solve(DAMPING), along, across)
        }

        private fun List<Double>.weightedMean(weights: List<Double>): Double =
            indices.sumOf { this[it] * weights[it] } / weights.sum()
    }
}
