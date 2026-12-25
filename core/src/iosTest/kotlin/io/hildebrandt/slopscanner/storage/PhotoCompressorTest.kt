package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.page.isLossless
import io.hildebrandt.slopscanner.page.openPhoto
import io.hildebrandt.slopscanner.page.readJpeg
import io.hildebrandt.slopscanner.page.width
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okio.Path

private const val PAPER = 0xFFF0EAD6.toInt()
private const val OLD_SCAN = "1700000000000"

/** Photos can only be written on iOS here, because the tests for Android run without its graphics. */
class PhotoCompressorTest {
    private val folder = newFolder()
    private val directory = folder / "scans"
    private val settings = Settings(folder / "settings.properties")
    private val scans = ScanStore(directory, settings)

    /** A page with its photo and an edited copy. */
    private suspend fun createScan(): String {
        val photo = blankPhoto(200, 100, PAPER)
        return scans.create(flowOf(NewPage(photo, raw = photo))).also { scans.saveStyle(it, PageStyle(look = PageLook.COLOR)) }
    }

    private suspend fun createOldScan() = files.atomicMove(directory / createScan(), directory / OLD_SCAN)

    private fun photosOf(id: String): List<Path> = files.list(directory / id).filter { it.name.endsWith(".jpg") }

    private suspend fun CoroutineScope.compress(minDays: Int): CompressionState {
        val compressor = PhotoCompressor(scans, this)
        compressor.measure()
        compressor.state.first { it.use != null }
        compressor.compress(minDays)
        return compressor.state.first { !it.isRunning }
    }

    @Test
    fun `new pages are only compressed if the user wants that`() = runTest {
        assertEquals(List(3) { true }, photosOf(createScan()).map { it.isLossless() })
        settings.compressesPhotos = true
        createOldScan()
        assertEquals(List(3) { false }, photosOf(OLD_SCAN).map { it.isLossless() })
    }

    @Test
    fun `only the photos of old scans are compressed`() = runTest {
        createOldScan()
        val new = createScan()
        val before = scans.find(OLD_SCAN)
        val state = backgroundScope.compress(minDays = 30)
        assertFalse(state.hasFailed)
        assertEquals(listOf(new), state.use?.findCompressible(minDays = 0))
        assertTrue(photosOf(new).all { it.isLossless() })
        assertTrue(photosOf(OLD_SCAN).none { it.isLossless() })
        assertEquals(List(3) { 200 }, photosOf(OLD_SCAN).map { openPhoto(it).width })
        assertEquals(before, scans.find(OLD_SCAN))
    }

    @Test
    fun `a broken photo is reported and left alone`() = runTest {
        createOldScan()
        val broken = photosOf(OLD_SCAN).first()
        val start = files.read(broken) { readByteArray(8) }
        files.write(broken) { write(start) }
        assertTrue(backgroundScope.compress(minDays = 30).hasFailed)
        assertContentEquals(start, files.read(broken) { readByteArray() })
    }

    @Test
    fun `an export gets a JPEG in any case`() = runTest {
        val photo = photosOf(createScan()).first()
        assertTrue(photo.isLossless())
        val jpeg = folder / "export.jpg"
        files.write(jpeg) { write(photo.readJpeg()) }
        assertFalse(jpeg.isLossless())
        assertContentEquals(files.read(jpeg) { readByteArray() }, jpeg.readJpeg())
    }
}
