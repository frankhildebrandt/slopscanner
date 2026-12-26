package io.hildebrandt.slopscanner.page

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GrayImageTest {
    private fun rowOf(vararg levels: Int) = Pixels(levels.size, 1, IntArray(levels.size) { opaqueColor(levels[it], levels[it], levels[it]) })

    private fun Pixels.levels() = colors.map { it.channel(RED) }

    @Test
    fun `an enlarged image stays upright and has smooth transitions`() {
        val enlarged = rowOf(0, 90).toGrayImage().enlarged(3).toPixels()
        assertEquals(6 to 3, enlarged.width to enlarged.height)
        assertEquals(listOf(0, 0, 30, 60, 90, 90), enlarged.levels().take(6).map { (it + 1) / 10 * 10 })
        assertEquals(enlarged.levels().take(6), enlarged.levels().takeLast(6))
    }

    @Test
    fun `a sharpened dot stands out more while plain paper stays as it is`() {
        val levels = IntArray(30) { if (it == 15) 150 else 200 }
        val sharp = rowOf(*levels).toGrayImage().sharpened().toPixels().levels()
        assertTrue(sharp[15] < 10 && sharp[14] > 200, "$sharp")
        assertTrue(sharp[2] in 199..200, "$sharp")
    }
}
