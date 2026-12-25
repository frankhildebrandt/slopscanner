package io.hildebrandt.slopscanner.capture

import kotlin.test.Test
import kotlin.test.assertEquals

class LightValueTest {
    @Test
    fun `sunlight and twice the time in the shade`() {
        assertEquals(15.0, lightValue(aperture = 16.0, seconds = 1 / 128.0, iso = 100.0), 0.01)
        assertEquals(14.0, lightValue(aperture = 16.0, seconds = 1 / 64.0, iso = 100.0), 0.01)
    }

    @Test
    fun `a high sensitivity means that there is little light`() =
        assertEquals(5.0, lightValue(aperture = 2.0, seconds = 1 / 64.0, iso = 800.0), 0.01)
}
