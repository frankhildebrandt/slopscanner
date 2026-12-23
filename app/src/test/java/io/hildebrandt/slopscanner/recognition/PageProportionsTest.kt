package io.hildebrandt.slopscanner.recognition

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Test

private const val WIDTH = 2400
private const val HEIGHT = 3200
private const val FOCAL_LENGTH = 26 / 43.267 * 4000
private const val DISTANCE = 350

class PageProportionsTest {
    @Test
    fun `a tilted A4 page still has the shape of A4`() {
        for (tilt in listOf(-0.35, 0.1, 0.35)) {
            assertEquals(297 / 210.0, photograph(210.0, 297.0, tilt).heightToWidth(WIDTH, HEIGHT), 0.001)
        }
    }

    /** Projects the corners of a page that is turned a little and then tilted away from the camera. */
    private fun photograph(width: Double, height: Double, tilt: Double) = PageCorners(
        listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1).map { (right, down) ->
            val x = right * width / 2 * cos(tilt / 2)
            val turnedZ = right * width / 2 * sin(tilt / 2)
            val y = down * height / 2 * cos(tilt) - turnedZ * sin(tilt)
            val z = down * height / 2 * sin(tilt) + turnedZ * cos(tilt) + DISTANCE
            Corner(x / z * FOCAL_LENGTH + WIDTH / 2, y / z * FOCAL_LENGTH + HEIGHT / 2)
        },
    )
}
