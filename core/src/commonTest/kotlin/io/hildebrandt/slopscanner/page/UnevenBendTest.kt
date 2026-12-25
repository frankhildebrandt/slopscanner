package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val WIDTH = 1700
private const val HEIGHT = 2400
private const val TOLERANCE = 7.0
private const val MAX_SIZE = 85.0
private val TILTED = BendShape(degree = 1, changes = 1)

class UnevenBendTest {
    private val folds = listOf(0.0 to 0.0, 800.0 to 0.04, 1600.0 to -0.03, 2400.0 to 0.0)
    private val noEdges = PaperSides(emptyList(), emptyList(), WIDTH, HEIGHT)

    @Test
    fun `flattens a letter that stands up at its thirds`() {
        val margins = margins { x, y -> x + (x - WIDTH / 2) * folds.heightAt(y) }
        val bend = assertNotNull(findBend(margins))
        for (margin in margins) {
            val straightened = margin.map { it.across - bend.at(it.along, it.across) }
            assertEquals(straightened.min(), straightened.max(), TOLERANCE)
        }
    }

    @Test
    fun `does not move the paper to the side if only one margin is known`() {
        val margin = margins { x, y -> x + (x - WIDTH / 2) * folds.heightAt(y) }.first()
        val bend = assertNotNull(findBend(listOf(margin)))
        assertEquals(0.0, bend.at(HEIGHT.toDouble(), 0.0), TOLERANCE)
        assertEquals(0.0, bend.at(HEIGHT.toDouble(), WIDTH.toDouble()), TOLERANCE)
    }

    @Test
    fun `a page that was photographed at an angle has no creases`() =
        assertNull(findBend(margins { x, y -> x + (x - WIDTH / 2) * 0.05 * y / HEIGHT }))

    @Test
    fun `flattens a page whose outer side curls and leaves it alone at the fold`() {
        fun curled(x: Double, y: Double) = x - (1 - x / WIDTH) * 60 * sin(PI * y / HEIGHT)
        fun line(x: Double) = (0..HEIGHT step 40).map { LinePoint(it.toDouble(), curled(x, it.toDouble())) }
        val edges = PaperSides(line(0.0), emptyList(), WIDTH, HEIGHT, cut = line(WIDTH.toDouble()))
        val bend = assertNotNull(findBend(listOf(line(150.0)), edges))
        for (x in listOf(0.0, 150.0, 900.0, WIDTH.toDouble())) {
            val straightened = line(x).map { it.across - bend.at(it.along, it.across) }
            assertEquals(straightened.min(), straightened.max(), TOLERANCE, "at $x")
        }
    }

    @Test
    fun `boxes in the flat part of a page do not hide that its side curls`() {
        fun curled(x: Double, y: Double) = x - (1 - x / 400).coerceAtLeast(0.0) * 40 * sin(PI * y / HEIGHT)
        fun line(x: Double) = (0..HEIGHT step 40).map { LinePoint(it.toDouble(), curled(x, it.toDouble())) }
        val edges = PaperSides(line(0.0), emptyList(), WIDTH, HEIGHT)
        assertNotNull(findBend(listOf(line(150.0)), edges, areas = (500..1500 step 100).map { line(it.toDouble()) }))
    }

    @Test
    fun `scattered lines are not creases`() =
        assertNull(findBend(margins { x, y -> x + y * 7919.0 % 90 }))

    @Test
    fun `follows a margin that zigzags past an indented line`() {
        val lines = (0 until 40).map { index ->
            val zigzag = 2 * abs(index % 20 - 10)
            val indent = if (index == 15) 80 else 0
            line(left = 100 + zigzag + indent, right = 500 + index * 173 % 700, y = 100 + index * 50)
        }
        assertEquals(39, findMargins(lines, TOLERANCE).maxOf { it.size })
    }

    private fun findBend(margins: List<List<LinePoint>>, edges: PaperSides = noEdges, areas: List<List<LinePoint>> = emptyList()): Bend? =
        findUnevenBend(margins, areas, edges, TILTED, TOLERANCE, MAX_SIZE)

    private fun margins(place: (x: Double, y: Double) -> Double): List<List<LinePoint>> =
        listOf(200.0, 900.0, 1500.0).map { x -> (100..2300 step 50).map { LinePoint(it.toDouble(), place(x, it.toDouble())) } }

    /** How much larger the paper looks, which changes evenly from one fold to the next. */
    private fun List<Pair<Double, Double>>.heightAt(y: Double): Double {
        val (start, end) = zipWithNext().first { (_, end) -> y <= end.first }
        return start.second + (end.second - start.second) * (y - start.first) / (end.first - start.first)
    }

    private fun line(left: Int, right: Int, y: Int) = TextLine(listOf(Word("words", Box(left, y - 10, right, y + 10))), y, 20)
}
