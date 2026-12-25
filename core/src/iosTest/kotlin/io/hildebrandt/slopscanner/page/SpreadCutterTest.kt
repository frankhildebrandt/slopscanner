package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WIDTH = 800
private const val HEIGHT = 600
private const val LEAN = 0.05

class SpreadCutterTest {
    /** An open book that fills the photo. */
    private val spread = blankPhoto(WIDTH, HEIGHT, opaqueColor(220, 215, 200))

    @Test
    fun `a page ends where the photo did after a leaning fold has been turned upright`() {
        val shift = (LEAN * HEIGHT / WIDTH / 2).toFloat()
        val (left, right) = spread.cutAt(Fold(0.5f + shift, 0.5f - shift)).map { it.toPixels() }
        assertEquals(-LEAN, left.leanOfTop(Binding.RIGHT), 0.02)
        assertEquals(-LEAN, right.leanOfTop(Binding.LEFT), 0.02)
    }

    private fun Pixels.leanOfTop(binding: Binding): Double {
        val text = Box(80, 100, width - 80, height - 100)
        val (topLeft, topRight) = findBookPage(this, listOf(text), TextLean(emptyList(), 1.0), binding, isCropped = true).corners
        return (topRight.y - topLeft.y) / (topRight.x - topLeft.x)
    }
}
