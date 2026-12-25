package io.hildebrandt.slopscanner.page

/** Just enough to get a solution if the cells lie on a line. */
private const val DAMPING = 1e-6

/** Surfaces over a [grid] that have no edges: polynomials of a low [degree]. */
class SmoothSurface(private val grid: CellGrid, degree: Int) {
    private val terms = grid.indices.map { index ->
        val x = (index % grid.columns).toDouble() / grid.columns - 0.5
        val y = (index / grid.columns).toDouble() / grid.rows - 0.5
        powers(x, degree).flatMapIndexed { power, share -> powers(y, degree - power).map { share * it } }.toDoubleArray()
    }

    /** How far each of the [values] is above the surface that lies closest to them. The [weights] tell how much each counts. */
    fun deviations(values: DoubleArray, weights: DoubleArray): DoubleArray {
        val equations = LinearEquations(terms.first().size)
        for (index in grid.indices) equations.add(terms[index], values[index], weights[index])
        val factors = equations.solve(DAMPING)
        return DoubleArray(values.size) { index -> values[index] - factors.indices.sumOf { factors[it] * terms[index][it] } }
    }

    private fun powers(value: Double, degree: Int): List<Double> = generateSequence(1.0) { it * value }.take(degree + 1).toList()
}
