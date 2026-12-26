package io.hildebrandt.slopscanner.export

import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.readText
import io.hildebrandt.slopscanner.storage.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.test.runTest

class ExportFolderTest {
    private val cache = newFolder()
    private val folder = cache / "shared"
    private val exports = ExportFolder(folder)

    @Test
    fun `each recipient can still open the file that was shared with it`() = runTest {
        val first = exports.write("Plan.gpx", "first".encodeToByteArray())
        val second = exports.write("Plan.gpx", "second".encodeToByteArray())
        val pdf = reserveExportFile(cache.toString(), "Plan.pdf")
        assertEquals(folder, pdf.parent?.parent)
        assertFalse(files.exists(pdf))
        pdf.writeText("formatted")
        val original = exports.write("Plan.pdf", "original".encodeToByteArray())
        assertNotEquals(first.parent, second.parent)
        assertEquals("Plan.gpx", first.name)
        assertEquals("first", first.readText())
        assertEquals("second", second.readText())
        assertEquals("formatted", pdf.readText())
        assertEquals("original", original.readText())
    }

    @Test
    fun `file names stay inside their own directory and keep the extension`() {
        val file = exports.write("../../Scan\\Page:1.md", "text".encodeToByteArray())
        assertEquals(folder, file.parent?.parent)
        assertEquals("text", file.readText())
        assertTrue(file.name.endsWith(".md"))
        assertFalse(file.name.any { it in "/\\:" })
        assertEquals("Slopscanner.pdf", exports.reserve(".pdf").name)
        val long = exports.write("書".repeat(79) + "📄".repeat(100) + ".docx", "word".encodeToByteArray())
        assertTrue(long.name.encodeToByteArray().size <= 255)
        assertTrue(long.name.endsWith(".docx"))
        assertFalse('�' in long.name || '?' in long.name)
    }

    @Test
    fun `the next export cleans up stale shares and files from older versions`() {
        val first = exports.write("Scan.md", "text".encodeToByteArray())
        val old = folder / "old.pdf"
        old.writeText("older version")
        val later = object : Clock {
            override fun now() = Clock.System.now() + 2.hours
        }
        val next = ExportFolder(folder, later).write("Scan.md", "new".encodeToByteArray())
        assertEquals(listOf(next.parent), files.list(folder))
        assertFalse(files.exists(first))
        assertFalse(files.exists(old))
        assertEquals("new", next.readText())
    }
}
