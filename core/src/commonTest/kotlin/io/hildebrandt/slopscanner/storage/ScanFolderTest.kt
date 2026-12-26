package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.Summary
import okio.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.BeforeTest
import kotlin.test.Test

class ScanFolderTest {
    private lateinit var directory: Path
    private lateinit var folder: ScanFolder

    @BeforeTest
    fun createScan() {
        directory = (newFolder() / "1700000000000").also(files::createDirectory)
        folder = ScanFolder(directory)
        for (number in 1..3) page(number).writeText("photo $number")
    }

    private fun pages() = folder.load()?.pages?.map { it.original.pageName }

    private fun page(number: Int) = directory / photoName(number)

    private fun newPhotos(vararg numbers: Int): List<Path> {
        val incoming = newFolder()
        return numbers.map { (incoming / photoName(it)).apply { writeText("photo $it") } }
    }

    @Test
    fun `pages without an order are sorted by number`() = assertEquals(listOf("0001", "0002", "0003"), pages())

    @Test
    fun `pages keep the order they were given`() {
        folder.saveOrder(listOf(page(3), page(1), page(2)))
        assertEquals(listOf("0003", "0001", "0002"), pages())
    }

    @Test
    fun `new pages go to the end even after the others were moved`() {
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
        assertFalse(files.exists(page(4).rawPhoto()))
    }

    @Test
    fun `a new photo cannot inherit files left by an interrupted move`() {
        val number = folder.nextNumber
        val original = page(number)
        val route = RouteFile(original).file
        route.writeText("previous route")
        original.rawPhoto().writeText("previous raw photo")
        (directory / "0004.md").writeText("previous text")
        (directory / "0004.codes.properties").writeText("0=previous code")
        (directory / "0004.gray.jpg").writeText("previous photo")
        assertEquals(number, folder.nextNumber)

        folder.add(newPhotos(number), replaced = emptyList())
        assertEquals("photo $number", original.readText())
        assertFalse(files.exists(route))
        assertFalse(files.exists(original.rawPhoto()))
        assertNull(folder.load()?.pages?.last()?.markdown)
        assertNull(folder.load()?.pages?.last()?.codes)
        assertFalse(files.exists(directory / "0004.gray.jpg"))
    }

    @Test
    fun `a damaged code index and unnumbered photos do not break a scan`() {
        (directory / "0001.codes.properties").writeText("0=first\nbroken=wrong\n-1=wrong\n3=second")
        (directory / "thumbnail.jpg").writeText("preview")
        (directory / "99999999999999999999.jpg").writeText("invalid")
        assertEquals(4, folder.nextNumber)
        assertEquals(listOf("0001", "0002", "0003"), pages())
        assertEquals(listOf("first", "second"), folder.load()?.pages?.first()?.codes?.map { it.content })
    }

    @Test
    fun `the recognized text is kept next to the changed one`() {
        folder.saveText(page(1), "changed", "recognized")
        assertEquals("changed" to "recognized", folder.load()?.pages?.first()?.run { markdown to recognized })
    }

    @Test
    fun `words in doubt are kept until there are none`() {
        folder.saveText(page(1), "text", "text", setOf(3, 17))
        assertEquals(setOf(3, 17), folder.load()?.pages?.first()?.doubts)
        folder.saveText(page(1), "text", "text", emptySet())
        assertEquals(emptySet(), folder.load()?.pages?.first()?.doubts)
    }

    @Test
    fun `the text of an older scan counts as recognized`() {
        (directory / "0001.md").writeText("text")
        assertEquals("text", folder.load()?.pages?.first()?.recognized)
    }

    @Test
    fun `new pages take the place of the one they replace`() {
        folder.saveText(page(2), "blurred", "blurred")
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
        folder.saveText(page(3), "text", "text")
        folder.editedPhoto(page(3), PageLook.GRAY).writeText("gray")
        folder.remove(page(3))
        assertEquals(setOf("0001.jpg", "0002.jpg", "scan.properties"), files.list(directory).map { it.name }.toSet())
        folder.saveText(page(3), "too late", "too late")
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
    fun `the summary and the answer are kept even if the pages change`() {
        assertNull(folder.load()?.summary)
        val summary = Summary.of("text", "English", "An invoice:\n\n- 14.03.2026\n- 1.876,00 €")
        val answer = Answer("When is it due?\nAnd how much?", "- 14.03.2026\n- 1.876,00 €")
        folder.saveSummary(summary)
        folder.saveAnswer(answer)
        folder.remove(page(1))
        assertEquals(summary to answer, folder.load()?.let { it.summary to it.answer })
    }

    @Test
    fun `the title is the name or else comes from the text`() {
        folder.saveText(page(1), "# Rechnung", "# Rechnung")
        assertEquals("Rechnung", folder.load()?.title)
        folder.details = folder.details.copy(name = "Hotel Adler")
        assertEquals("Hotel Adler", folder.load()?.title)
    }

    @Test
    fun `a folder without pages is no scan`() = assertNull(ScanFolder(newFolder()).load())
}
