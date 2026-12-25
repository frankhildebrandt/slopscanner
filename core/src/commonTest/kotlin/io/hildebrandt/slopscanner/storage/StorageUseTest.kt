package io.hildebrandt.slopscanner.storage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.test.runTest

class StorageUseTest {
    private fun scan(age: Int, isCompressible: Boolean = true) =
        ScanSize((Clock.System.now() - age.days).toEpochMilliseconds().toString(), bytes = 100, isCompressible)

    @Test
    fun `only scans that are old enough and not compressed yet are counted`() {
        val use = StorageUse(listOf(scan(0), scan(10), scan(40), scan(50, isCompressible = false)))
        assertEquals(400, use.bytes)
        assertEquals(listOf(3, 2, 1, 0, 0), DOCUMENT_AGES.map(use::countCompressible))
    }

    @Test
    fun `everything in the folder of a scan takes space`() = runTest {
        val folder = newFolder()
        val scans = ScanStore(folder / "scans", Settings(folder / "settings.properties"))
        assertEquals(0, scans.measure().bytes)
        val scan = folder / "scans" / "1700000000000"
        files.createDirectories(scan)
        (scan / "0001.jpg").writeText("photo")
        (scan / "0001.md").writeText("text")
        assertEquals(9, scans.measure().bytes)
        assertEquals(0, scans.measure().countCompressible(minDays = 0))
    }
}
