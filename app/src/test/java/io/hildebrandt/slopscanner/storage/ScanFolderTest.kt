package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScanFolderTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private lateinit var directory: File
    private lateinit var folder: ScanFolder

    @Before
    fun createScan() {
        directory = temporary.newFolder("1700000000000")
        folder = ScanFolder(directory)
        for (number in 1..3) File(directory, photoName(number)).writeText("photo $number")
    }

    private fun pages() = folder.load()?.pages?.map { it.original.nameWithoutExtension }

    private fun page(number: Int) = File(directory, photoName(number))

    private fun newPhotos(vararg numbers: Int): List<File> {
        val incoming = temporary.newFolder()
        return numbers.map { File(incoming, photoName(it)).apply { writeText("photo $it") } }
    }

    @Test
    fun `pages without an order are sorted by number`() = assertEquals(listOf("0001", "0002", "0003"), pages())

    @Test
    fun `pages keep the order they were given`() {
        folder.saveOrder(listOf(page(3), page(1), page(2)))
        assertEquals(listOf("0003", "0001", "0002"), pages())
    }

    @Test
    fun `new pages go to the end, even after the others were moved`() {
        folder.saveOrder(listOf(page(3), page(1), page(2)))
        assertEquals(4, folder.nextNumber)
        folder.add(newPhotos(4, 5), replaced = emptyList())
        assertEquals(listOf("0003", "0001", "0002", "0004", "0005"), pages())
    }

    @Test
    fun `the unedited photo comes and goes with its page`() {
        val photos = newPhotos(4, 5)
        photos.first().rawPhoto().writeText("raw 4")
        folder.add(photos, replaced = emptyList())
        assertEquals(listOf(null, null, null, "raw 4", null), folder.load()?.pages?.map { it.raw?.readText() })
        folder.remove(page(4))
        assertFalse(page(4).rawPhoto().exists())
    }

    @Test
    fun `new pages take the place of the one they replace`() {
        folder.saveText(page(2), "blurred")
        folder.add(newPhotos(4, 5), replaced = listOf(page(2)))
        assertEquals(listOf("0001", "0004", "0005", "0003"), pages())
        assertEquals(List(4) { null }, folder.load()?.pages?.map { it.markdown })
    }

    @Test
    fun `new pages go to the end if the one to replace is gone`() {
        folder.remove(page(2))
        folder.add(newPhotos(4), replaced = listOf(page(2)))
        assertEquals(listOf("0001", "0003", "0004"), pages())
    }

    @Test
    fun `a removed page leaves nothing behind`() {
        folder.saveText(page(3), "text")
        folder.editedPhoto(page(3), PageLook.GRAY).writeText("gray")
        folder.remove(page(3))
        assertEquals(setOf("0001.jpg", "0002.jpg", "scan.properties"), directory.list()?.toSet())
        folder.saveText(page(3), "too late")
        assertEquals(listOf("0001", "0002"), pages())
        assertEquals(3, folder.nextNumber)
    }

    @Test
    fun `several pages can be replaced at once`() {
        val added = folder.add(newPhotos(4), replaced = listOf(page(1), page(2)))
        assertEquals(listOf(page(4)), added)
        assertEquals(listOf("0004", "0003"), pages())
    }

    @Test
    fun `a printed number belongs to its page until that is removed`() {
        folder.saveNumber(page(2), 43)
        folder.saveNumber(page(3), 44)
        assertEquals(listOf(null, 43, 44), folder.load()?.pages?.map { it.number })
        folder.remove(page(3))
        assertEquals(mapOf("0002" to 43), folder.details.numbers)
    }

    @Test
    fun `changes to the pages keep the name and the style`() {
        val details = ScanDetails(name = "Hotel", style = PageStyle(look = PageLook.GRAY))
        folder.details = details
        folder.saveOrder(listOf(page(2), page(1), page(3)))
        folder.remove(page(1))
        assertEquals(details.copy(order = listOf("0002", "0003")), folder.details)
        assertEquals("0002.gray.jpg", folder.load()?.pages?.first()?.photo?.name)
    }

    @Test
    fun `the title is the name or else comes from the text`() {
        folder.saveText(page(1), "# Rechnung")
        assertEquals("Rechnung", folder.load()?.title)
        folder.details = folder.details.copy(name = "Hotel Adler")
        assertEquals("Hotel Adler", folder.load()?.title)
    }

    @Test
    fun `a folder without pages is no scan`() = assertNull(ScanFolder(temporary.newFolder("1")).load())
}
