package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.rebuild.Font
import io.hildebrandt.slopscanner.rebuild.Fonts
import io.hildebrandt.slopscanner.rebuild.InkBounds
import io.hildebrandt.slopscanner.rebuild.PagePrinter
import io.hildebrandt.slopscanner.rebuild.Placement
import io.hildebrandt.slopscanner.rebuild.RebuiltPage
import io.hildebrandt.slopscanner.recognition.CodeLocator
import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.PlacedCode
import io.hildebrandt.slopscanner.recognition.Recognition
import io.hildebrandt.slopscanner.recognition.TextLocator
import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.readText
import io.hildebrandt.slopscanner.storage.writeText
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.Path

private const val SCAN = "1700000000000"

@OptIn(ExperimentalCoroutinesApi::class)
class OpenDocumentTest {
    private val folder = newFolder()
    private val scan = folder / "scans" / SCAN
    private val photo = scan / "0001.jpg"
    private val text = scan / "0001.md"

    @BeforeTest
    fun createScan() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        files.createDirectories(scan)
        photo.writeText("photo")
        text.writeText("read")
        (scan / "0001.codes.properties").writeText("")
    }

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `a change that cannot be saved is reported and kept until it can`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create())
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        val obstacle = scan / "0001.recognized.md" / "obstacle"
        files.createDirectories(obstacle)

        document.edit(photo, "first")
        val state = document.state.first { it.notice != null }
        assertEquals(Notice.SAVE_FAILED to "first", state.notice to state.pages.single().markdown)
        assertEquals("read", text.readText())

        files.deleteRecursively(scan / "0001.recognized.md")
        document.edit(photo, "second")
        scanner.scans.saveName(SCAN, "saved after the text")
        assertEquals("second", text.readText())
    }
}

/** For documents that have been read already. */
private object UnusedPlatform : PhotoLoader, TextLocator, CodeLocator, Fonts, PagePrinter, LanguageModel {
    override val isInstalled = false

    fun create() = Platform(this, this, this, this, this, this)

    override suspend fun load(source: PhotoSource): Photo = unused()
    override suspend fun locate(photo: Photo): Nothing = unused()
    override fun boundsOf(text: String, font: Font): InkBounds = unused()
    override fun print(text: String, font: Font, placement: Placement): FloatArray = unused()
    override fun toPhoto(page: RebuiltPage): Photo = unused()
    override fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray = unused()
    override fun recognize(photo: Path): Flow<Recognition> = unused()

    private fun unused(): Nothing = error("Not needed in this test")
}
