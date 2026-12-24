package io.hildebrandt.slopscanner.page

import kotlin.test.Test
import kotlin.test.assertEquals

class PageBendTest {
    @Test
    fun `the grid tells where the margins and lines of a page really are`() {
        val margin = (0..20).map { LinePoint(along = it * 100.0, across = 500 + it * 2.0) }
        val leaning = checkNotNull(Bend.fit(listOf(margin), length = 2000, BendShape(degree = 1, changes = 0), tolerance = 10.0))
        val grid = PageBend(horizontal = leaning, vertical = null).toGrid(width = 1000, height = 2000)
        assertEquals(2 * (grid.columns + 1) * (grid.rows + 1), grid.shifts.size)
        assertEquals(0f, grid.shifts.first(), 0.001f)
        val (right, down) = grid.shifts.takeLast(2)
        assertEquals(0.04f, right, 0.001f)
        assertEquals(0f, down)
    }
}
