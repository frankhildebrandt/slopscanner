package io.hildebrandt.slopscanner.page

import kotlin.math.hypot
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

private const val WIDTH = 600
private const val HEIGHT = 850
private const val PAPER = 230

class PrintedPhotosTest {
    @Test
    fun `a rectangular photo is found up to its edges although its sky is as white as paper`() {
        val photos = photosOn { x, y ->
            if (x !in 103 until 497 || y !in 207 until 503) PAPER else if (y < 225 && x > 420) PAPER - 2 else landscape(x, y)
        }
        for ((x, y) in listOf(104 to 208, 104 to 501, 495 to 208, 495 to 501, 300 to 350)) assertTrue(photos.contains(x, y), "$x, $y")
        for ((x, y) in listOf(100 to 300, 500 to 300, 300 to 204, 300 to 506)) assertFalse(photos.contains(x, y), "$x, $y")
    }

    @Test
    fun `a round photo has no corners`() {
        val photos = photosOn { x, y -> if (hypot(x - 300.0, y - 400.0) < 100) landscape(x, y) else PAPER }
        for ((x, y) in listOf(300 to 306, 300 to 494, 206 to 400, 394 to 400, 235 to 335)) assertTrue(photos.contains(x, y), "$x, $y")
        for ((x, y) in listOf(215 to 315, 385 to 485)) assertFalse(photos.contains(x, y), "$x, $y")
    }

    @Test
    fun `photos that overlap leave the paper between them free`() {
        val photos = photosOn { x, y ->
            if (x in 50..300 && y in 100..350 || x in 250..550 && y in 300..600) landscape(x, y) else PAPER
        }
        assertEquals(listOf(true, true, false, false), listOf(52 to 102, 548 to 598, 450 to 200, 150 to 450).map { (x, y) -> photos.contains(x, y) })
    }

    @Test
    fun `a gray map with black writing is not a photo`() {
        val photos = photosOn { x, y ->
            if (x !in 50..550 || y !in 100..500) PAPER else if (y % 40 < 4 && x % 90 < 60) 20 else 120 + (x + y) % 80
        }
        assertFalse(photos.contains(300, 300))
    }

    /** Has dark woods and a pale gray everywhere else. */
    private fun landscape(x: Int, y: Int) = if (y % 120 > 50) 30 + x % 9 else 130 + (x * y) % 40

    private fun photosOn(brightness: (x: Int, y: Int) -> Int): PrintedPhotos {
        val page = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            brightness(index % WIDTH, index / WIDTH).let { opaqueColor(it, it, it) }
        })
        val light = checkNotNull(PaperLight.measureWhite(page))
        return light.findPhotos(page.toPaperShares(light))
    }
}
