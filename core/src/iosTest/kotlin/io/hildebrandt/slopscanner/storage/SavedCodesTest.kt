package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.page.openPhoto
import io.hildebrandt.slopscanner.page.saveTo
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PlacedCode
import io.hildebrandt.slopscanner.recognition.cutOut
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import okio.Path

private const val PAPER = 0xFFF0EAD6.toInt()

/** Photos can only be written on iOS here, because the tests for Android run without its graphics. */
class SavedCodesTest {
    private lateinit var directory: Path
    private lateinit var folder: ScanFolder
    private val page: Path get() = directory / photoName(1)
    private val photo: Photo = blankPhoto(200, 100, PAPER)

    @BeforeTest
    fun createScan() {
        directory = (newFolder() / "1700000000000").also(files::createDirectory)
        folder = ScanFolder(directory)
        photo.saveTo(page)
    }

    private fun codes() = folder.load()?.pages?.single()?.codes

    @Test
    fun `codes are kept with their pictures`() {
        val contents = listOf("https://adler.example/?a=1", "BEGIN:VCARD\nFN:Jonas Weber\nEND:VCARD")
        folder.saveCodes(page, contents.map { NewCode(it, photo.cutOut(PlacedCode(it, Box(100, 20, 140, 60)))) })
        assertEquals(contents, codes()?.map { it.content })
        assertEquals(listOf(52, 52), codes()?.map { openPhoto(it.picture).width })
    }

    @Test
    fun `a page without codes is not searched again`() {
        assertNull(codes())
        folder.saveCodes(page, emptyList())
        assertEquals(emptyList(), codes())
    }

    @Test
    fun `a page is searched again if an older version has found nothing`() {
        (directory / "0001.codes.properties").writeText("")
        assertNull(codes())
    }

    @Test
    fun `a removed page takes its codes along`() {
        folder.saveCodes(page, listOf(NewCode("code", photo)))
        folder.remove(page)
        assertEquals(listOf("scan.properties"), files.list(directory).map { it.name })
    }

    @Test
    fun `a code at the edge of the photo is cut out as far as possible`() =
        assertEquals(46, photo.cutOut(PlacedCode("code", Box(160, 0, 200, 40))).width)
}
