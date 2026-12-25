package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import okio.FileSystem
import okio.SYSTEM

private const val PAPER = 0xFFF0EAD6.toInt()
private const val INK = 0xFF202020.toInt()

class PhotoTest {
    /** A photo of 3 x 2 pixels, whose top left one is dark. */
    private val photo = Pixels(3, 2, IntArray(6) { if (it == 0) INK else PAPER }).toPhoto()

    @Test
    fun `a turn to the right moves the top left corner to the top right`() {
        val turned = photo.turned(1)
        assertEquals(2 to 3, turned.width to turned.height)
        assertEquals(INK, turned.colorsIn(Box(1, 0, 2, 1)).single())
        assertContentEquals(photo.toPixels().colors, turned.turned(3).toPixels().colors)
    }

    @Test
    fun `a photo is drawn to where its corners belong`() {
        val target = blankPhoto(6, 4, TRANSPARENT)
        target.draw(photo, from = corners(3.0, 2.0), to = corners(6.0, 4.0))
        assertEquals(INK, target.colorsIn(Box(0, 0, 1, 1)).single())
        assertEquals(PAPER, target.colorsIn(Box(5, 3, 6, 4)).single())
    }

    @Test
    fun `a saved photo looks the same`() {
        val file = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "photo-${Random.nextLong().toULong()}.jpg"
        blankPhoto(40, 30, PAPER).saveTo(file)
        val opened = openPhoto(file)
        FileSystem.SYSTEM.delete(file)
        assertEquals(40 to 30, opened.width to opened.height)
        assertTrue(opened.toPixels().colors.all { color -> CHANNELS.all { color.channel(it) - PAPER.channel(it) in -3..3 } })
    }

    @Test
    fun `without compression every pixel stays the same`() {
        val colors = IntArray(40 * 30) { opaqueColor(it % 256, it / 40 * 8, it * 7 % 256) }
        val file = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "photo-${Random.nextLong().toULong()}.jpg"
        Pixels(40, 30, colors.copyOf()).toPhoto().saveTo(file, isCompressed = false)
        val saved = openPhoto(file).toPixels().colors
        FileSystem.SYSTEM.delete(file)
        assertContentEquals(colors, saved)
    }

    private fun corners(width: Double, height: Double) =
        listOf(Corner(0.0, 0.0), Corner(width, 0.0), Corner(width, height), Corner(0.0, height))
}
