package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.TextLocator
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class BoardPreparerTest {
    private val preparer = PagePreparer(PhotoReader(object : TextLocator {
        override suspend fun locate(photo: Photo) = PageReading(Box(0, 0, photo.width, photo.height), emptyList(), confidence = 0f)
    }))

    @Test
    fun `a blackboard is cut out and stays dark until its look is chosen`() = runBlocking {
        val photo = PaintedBoard(GREEN_BOARD, listOf(CHALK), dust = 0.1).photograph(1000, 750).toPhoto()
        val board = preparer.prepare(photo, isCropped = false, Splitting.Automatic, followsLines = false) {}.single().photo
        assertTrue(board.width in 740..860 && board.width > board.height)
        val pixels = board.toPixels()
        assertTrue(pixels.rim().count { it.brightness() < 110 } > 0.97 * pixels.rim().size)
        pixels.applyLook(PageLook.COLOR)
        assertTrue(pixels.rim().count { it.channel(GREEN) > 235 } > 0.97 * pixels.rim().size)
    }

    /** The colors along the edges, where something of the frame could be left. */
    private fun Pixels.rim(): List<Int> =
        colors.filterIndexed { index, _ -> index / width in listOf(1, height - 2) || index % width in listOf(1, width - 2) }
}
