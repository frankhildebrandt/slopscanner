package io.hildebrandt.slopscanner.page

import kotlin.math.exp
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

private const val LENGTH = 2000

class BendTest {
    @Test
    fun `finds the curve of an open book`() {
        fun curve(x: Double) = -40 * exp(-x / 400)
        val places = (100..1900 step 100).map { it.toDouble() }
        val lines = (1..20).map { line -> places.map { LinePoint(it, line * 100 + curve(it)) } }
        val bend = checkNotNull(Bend.fit(lines, LENGTH, BendShape(degree = 4, changes = 2), tolerance = 10.0))
        for (x in listOf(200.0, 1000.0, 1800.0)) {
            val expected = curve(x) - curve(1000.0)
            assertEquals(expected, bend.at(x, 1000.0) - bend.at(1000.0, 1000.0), 2.0)
        }
    }

    @Test
    fun `an indented line does not tilt the column`() {
        val column = (0..20).map { LinePoint(it * 100.0, 300 + it * 1.0 + if (it % 7 == 0) 60 else 0) }
        val bend = checkNotNull(Bend.fit(listOf(column), LENGTH, BendShape(degree = 1, changes = 0), tolerance = 10.0))
        assertEquals(20.0, bend.at(2000.0, 300.0), 1.0)
    }

    @Test
    fun `scattered points are not a line`() {
        val points = (0..20).map { LinePoint(it * 100.0, it * 7919.0 % 500) }
        assertNull(Bend.fit(listOf(points), LENGTH, BendShape(degree = 1, changes = 0), tolerance = 10.0))
    }
}
