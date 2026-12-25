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
import io.hildebrandt.slopscanner.recognition.ModelAnswer
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.PlacedCode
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.IOException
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

    @Test
    fun `a summary is kept and known to be outdated once the text has changed`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flowOf(ModelAnswer("summary")) }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.summarize()
        val state = document.state.first { it.summary != null }
        assertEquals("summary" to false, state.summary?.markdown to state.isSummaryOutdated)

        document.edit(photo, "changed")
        scanner.scans.saveName(SCAN, "saved after the summary")
        val reopened = OpenDocument(SCAN, scanner, backgroundScope).state.first { it.isIdle }
        assertEquals("summary" to true, reopened.summary?.markdown to reopened.isSummaryOutdated)
    }

    @Test
    fun `a summary that fails is reported and leaves the document usable`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flow { throw IOException("failed") } }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.summarize()
        val state = document.state.first { it.notice != null && it.isIdle }
        assertEquals(Notice.SUMMARY_FAILED to null, state.notice to state.summary)
    }
}

/** For documents that have been read already. */
private object UnusedPlatform : PhotoLoader, TextLocator, CodeLocator, Fonts, PagePrinter, LanguageModel {
    override val isInstalled = false

    fun create(model: LanguageModel = this) = Platform(this, this, this, this, this, model)

    override suspend fun load(source: PhotoSource): Photo = unused()
    override suspend fun locate(photo: Photo): Nothing = unused()
    override fun boundsOf(text: String, font: Font): InkBounds = unused()
    override fun print(text: String, font: Font, placement: Placement): FloatArray = unused()
    override fun toPhoto(page: RebuiltPage, scale: Float): Photo = unused()
    override fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray = unused()
    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = unused()

    private fun unused(): Nothing = error("Not needed in this test")
}

private class AnsweringModel(private val answer: () -> Flow<ModelAnswer>) : LanguageModel {
    override val isInstalled = true

    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = answer()
}
