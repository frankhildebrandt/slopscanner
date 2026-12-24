package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

class OrientationTest {
    @Test
    fun `slightly tilted text is upright`() {
        assertEquals(0, quarterTurns(0f))
        assertEquals(0, quarterTurns(-20f))
    }

    @Test
    fun `turned text is told by its nearest quarter`() {
        assertEquals(1, quarterTurns(87f))
        assertEquals(3, quarterTurns(-92f))
        assertEquals(2, quarterTurns(178f))
        assertEquals(2, quarterTurns(-178f))
    }
}
