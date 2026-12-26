package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.brightness
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.toPixels
import io.hildebrandt.slopscanner.page.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

private const val PAPER = 0xFFF0EAD6.toInt()
private const val INK = 0xFF202020.toInt()
private const val SMALLEST_READABLE = 60

/** Photos can only be made on iOS here, because the tests for Android run without its graphics. */
class CodeSearchTest {
    @Test
    fun `a code that is too small for the whole photo is found once and where it is`() = runTest {
        val code = SquareLocator.locateAll(photoOf(Box(700, 640, 740, 680)))?.single()
        val box = checkNotNull(code).box
        assertTrue(abs(box.left - 700) <= 1 && abs(box.top - 640) <= 1 && abs(box.right - 740) <= 1 && abs(box.bottom - 680) <= 1, "$box")
    }

    @Test
    fun `a large code is not reported again for every part`() = runTest {
        assertEquals(1, SquareLocator.locateAll(photoOf(Box(100, 100, 200, 200)))?.size)
    }

    @Test
    fun `a photo without codes has none`() = runTest {
        assertEquals(0, SquareLocator.locateAll(photoOf(Box(0, 0, 0, 0)))?.size)
    }

    @Test
    fun `a search that fails in a part says nothing about the photo`() = runTest {
        val photo = photoOf(Box(0, 0, 0, 0))
        val locator = object : CodeLocator {
            override suspend fun locate(photo: Photo) = emptyList<PlacedCode>().takeIf { photo.width == 1500 }
        }
        assertNull(locator.locateAll(photo))
    }

    private fun photoOf(square: Box): Photo {
        val (width, height) = 1500 to 1000
        val colors = IntArray(width * height) {
            val isInside = it % width in square.left until square.right && it / width in square.top until square.bottom
            if (isInside) INK else PAPER
        }
        return Pixels(width, height, colors).toPhoto()
    }
}

/** Takes a dark square for a code if it is large enough. */
private object SquareLocator : CodeLocator {
    override suspend fun locate(photo: Photo): List<PlacedCode> {
        val colors = photo.toPixels().colors
        val dark = colors.indices.filter { colors[it].brightness() < 128 }
        if (dark.isEmpty()) return emptyList()
        val (columns, rows) = dark.map { it % photo.width } to dark.map { it / photo.width }
        val box = Box(columns.min(), rows.min(), columns.max() + 1, rows.max() + 1)
        return if (box.width < SMALLEST_READABLE) emptyList() else listOf(PlacedCode("code", box))
    }
}
