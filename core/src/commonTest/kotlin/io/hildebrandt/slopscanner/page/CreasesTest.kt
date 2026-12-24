package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val WIDTH = 1700
private const val HEIGHT = 2400
private const val TOLERANCE = 7.0
private val SMOOTH = BendShape(degree = 1, changes = 1)

class CreasesTest {
    private val folds = listOf(0.0 to 0.0, 800.0 to 0.04, 1600.0 to -0.03, 2400.0 to 0.0)
    private val noEdges = PaperSides(emptyList(), emptyList(), WIDTH, HEIGHT)

    @Test
    fun `flattens a letter that stands up at its thirds`() {
        val margins = margins { x, y -> x + (x - WIDTH / 2) * folds.heightAt(y) }
        val bend = assertNotNull(findCreasedBend(margins, noEdges, SMOOTH, TOLERANCE))
        for (margin in margins) {
            val straightened = margin.map { it.across - bend.at(it.along, it.across) }
            assertEquals(straightened.min(), straightened.max(), TOLERANCE)
        }
    }

    @Test
    fun `does not move the paper to the side if only one margin is known`() {
        val margin = margins { x, y -> x + (x - WIDTH / 2) * folds.heightAt(y) }.first()
        val bend = assertNotNull(findCreasedBend(listOf(margin), noEdges, SMOOTH, TOLERANCE))
        assertEquals(0.0, bend.at(HEIGHT.toDouble(), 0.0), TOLERANCE)
        assertEquals(0.0, bend.at(HEIGHT.toDouble(), WIDTH.toDouble()), TOLERANCE)
    }

    @Test
    fun `a page that was photographed at an angle has no creases`() =
        assertNull(findCreasedBend(margins { x, y -> x + (x - WIDTH / 2) * 0.05 * y / HEIGHT }, noEdges, SMOOTH, TOLERANCE))

    @Test
    fun `scattered lines are not creases`() =
        assertNull(findCreasedBend(margins { x, y -> x + y * 7919.0 % 90 }, noEdges, SMOOTH, TOLERANCE))

    @Test
    fun `follows a margin that zigzags past an indented line`() {
        val lines = (0 until 40).map { index ->
            val zigzag = 2 * abs(index % 20 - 10)
            val indent = if (index == 15) 80 else 0
            line(left = 100 + zigzag + indent, right = 500 + index * 173 % 700, y = 100 + index * 50)
        }
        assertEquals(39, findMargins(lines, TOLERANCE).maxOf { it.size })
    }

    private fun margins(place: (x: Double, y: Double) -> Double): List<List<LinePoint>> =
        listOf(200.0, 900.0, 1500.0).map { x -> (100..2300 step 50).map { LinePoint(it.toDouble(), place(x, it.toDouble())) } }

    /** How much larger the paper looks, which changes evenly from one fold to the next. */
    private fun List<Pair<Double, Double>>.heightAt(y: Double): Double {
        val (start, end) = zipWithNext().first { (_, end) -> y <= end.first }
        return start.second + (end.second - start.second) * (y - start.first) / (end.first - start.first)
    }

    private fun line(left: Int, right: Int, y: Int) = TextLine(listOf(Word("words", Box(left, y - 10, right, y + 10))), y, 20)
}
