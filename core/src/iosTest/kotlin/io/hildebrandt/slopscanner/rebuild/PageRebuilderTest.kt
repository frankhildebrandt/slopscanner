package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

private const val WIDTH = 600
private const val HEIGHT = 800

class PageRebuilderTest {
    private val hotel = Word("Hotel", Box(200, 200, 300, 230))
    private val iban = Word("IBAN", Box(200, 400, 300, 430))

    @Test
    fun `everything stays without a change`() = assertRebuilt("Hotel\n\nIBAN", texts = listOf("Hotel", "IBAN"), pictures = 0)

    @Test
    fun `a deleted word leaves nothing behind`() = assertRebuilt("Hotel", texts = listOf("Hotel"), pictures = 0)

    @Test
    fun `a word that cannot be printed stays a picture until it is deleted`() {
        assertRebuilt("Hotel\n\nIBAN", texts = emptyList(), pictures = 2, fonts = WrongFonts)
        assertRebuilt("Hotel", texts = emptyList(), pictures = 1, fonts = WrongFonts)
    }

    private fun assertRebuilt(markdown: String, texts: List<String>, pictures: Int, fonts: Fonts = SolidFonts) = runBlocking {
        val reading = PageReading(Box(0, 0, WIDTH, HEIGHT), listOf(hotel, iban).map { listOf(TextLine(listOf(it), it.box.top + 15, 30)) }, confidence = 1f)
        val page = PageRebuilder(fonts).rebuild(photo().toPhoto(), PageLook.COLOR, markdown, recognized = "Hotel\n\nIBAN", reading)
        assertEquals(texts to pictures, page.texts.map { it.text } to page.pictures.size)
    }

    /** Every word is a black bar. */
    private fun photo() = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
        val (x, y) = index % WIDTH to index / WIDTH
        if (listOf(hotel, iban).any { x in it.box.left until it.box.right && y in it.box.top until it.box.bottom }) BLACK else WHITE
    })
}

/** Prints every text as a bar with the shape of the words in the photo. */
private object SolidFonts : Fonts {
    override fun boundsOf(text: String, font: Font) = InkBounds(0f, -1f, 10f / 3, 0f)

    override fun print(text: String, font: Font, placement: Placement) = FloatArray(placement.columns * placement.rows) { index ->
        val (x, y) = index % placement.columns to index / placement.columns
        if (x >= placement.x && x < placement.x + placement.size * 10 / 3 && y >= placement.baseline - placement.size && y < placement.baseline) 1f else 0f
    }
}

/** Prints a single dot instead of the word. */
private object WrongFonts : Fonts {
    override fun boundsOf(text: String, font: Font) = SolidFonts.boundsOf(text, font)

    override fun print(text: String, font: Font, placement: Placement) = FloatArray(placement.columns * placement.rows).also { it[it.size / 2] = 1f }
}
