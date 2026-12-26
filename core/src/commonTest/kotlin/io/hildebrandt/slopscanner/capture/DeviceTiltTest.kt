package io.hildebrandt.slopscanner.capture

import kotlin.test.Test
import kotlin.test.assertEquals

private const val G = 9.81

class DeviceTiltTest {
    @Test
    fun `a photo of a wall is turned the way the device is held`() {
        assertEquals(0, quartersToUpright(right = 0.0, top = G, out = 0.0))
        assertEquals(3, quartersToUpright(right = G, top = 0.0, out = 0.0))
        assertEquals(1, quartersToUpright(right = -G, top = 0.0, out = 0.0))
        assertEquals(2, quartersToUpright(right = 0.0, top = -G, out = 0.0))
    }

    @Test
    fun `the device does not have to be held exactly`() =
        assertEquals(3, quartersToUpright(right = 8.5, top = 2.5, out = 4.0))

    @Test
    fun `a photo of a table stays as it is`() {
        assertEquals(0, quartersToUpright(right = 0.0, top = 0.0, out = G))
        assertEquals(0, quartersToUpright(right = 5.0, top = 0.0, out = 8.4))
        assertEquals(0, quartersToUpright(right = 0.0, top = 0.0, out = 0.0))
    }
}
