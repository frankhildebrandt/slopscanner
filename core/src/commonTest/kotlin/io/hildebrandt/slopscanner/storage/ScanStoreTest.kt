package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.recognition.PhotoSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ScanStoreTest {
    @Test
    fun `a mixed import looks for the paper only in the photos`() {
        val photo = PhotoSource("photo")
        val pdf = PhotoSource("book.pdf", page = 0)
        val pages = NewPages(listOf(photo, pdf), isCropped = false)
        assertFalse(pages.isCropped(photo))
        assertTrue(pages.isCropped(pdf))
        assertTrue(pages.copy(isCropped = true).isCropped(photo))
    }

    @Test
    fun `stray directories cannot prevent opening the library`() = runTest {
        val folder = newFolder()
        val scans = folder / "scans"
        val id = "1700000000000"
        for (name in listOf(id, "old")) {
            files.createDirectories(scans / name)
            (scans / name / "0001.jpg").writeText("photo")
        }
        val store = ScanStore(scans, Settings(folder / "settings.properties"))
        assertEquals(listOf(id), store.scans.first().map { it.id })
        assertEquals(5L, store.measure().bytes)
    }
}
