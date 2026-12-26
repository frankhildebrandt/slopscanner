package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.ModelAnswer
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.TextLocator
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.Path

@OptIn(ExperimentalCoroutinesApi::class)
class TranscriptionTest {
    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `a failed last page leaves manual corrections alone and the first page can be restored`() = readAndUndo(blockSave = false)

    @Test
    fun `a failed write is reported before offering to undo the transcription`() = readAndUndo(blockSave = true)

    private fun readAndUndo(blockSave: Boolean) = runTest {
        val folder = newFolder()
        val id = "1700000000000"
        val scan = folder / "scans" / id
        files.createDirectories(scan)
        for (page in 1..3) {
            (scan / "000$page.jpg").writeText("photo")
            (scan / "000$page.codes.properties").writeText("# none\n")
        }
        val calls = mutableListOf<String>()
        val model = object : LanguageModel {
            override var isInstalled = false
            override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> {
                val name = checkNotNull(photo).name
                calls += name
                return flowOf(ModelAnswer(if (name == "0001.jpg") "transcribed" else ""))
            }
        }
        val loader = object : PhotoLoader {
            override suspend fun load(source: PhotoSource) = blankPhoto(200, 100, 0xFFFFFFFF.toInt())
        }
        val locator = object : TextLocator {
            override suspend fun locate(photo: Photo): PageReading {
                val line = TextLine(listOf(Word("read", Box(10, 45, 70, 55))), centerY = 50, height = 10)
                return PageReading(Box(0, 0, 200, 100), listOf(listOf(line)), confidence = 0.1f)
            }
        }
        val app = Scanner(folder, folder / "cache", UnusedPlatform.create(model, loader, locator))
        val document = OpenDocument(id, app, backgroundScope)
        val pages = document.state.first { it.isIdle }.pages
        assertTrue(pages.all { it.needsAccurateReading })
        document.edit(pages[1].original, "my correction")
        app.awaitChanges()
        val obstacle = scan / "0001.recognized.md.new"
        if (blockSave) files.createDirectories(obstacle)
        model.isInstalled = true
        document.readAccurately(0)
        document.state.first { it.isIdle && it.notice != null }
        app.awaitChanges()
        if (blockSave) {
            assertEquals(Notice.SAVE_FAILED, document.state.value.notice)
            files.delete(obstacle)
            document.noticeShown()
        }
        val state = document.state.value
        assertEquals(Notice.READ_PARTLY, state.notice)
        assertEquals(listOf("0001.jpg", "0003.jpg"), calls)
        assertEquals(listOf("transcribed", "my correction", pages.last().markdown), state.pages.map { it.markdown })

        document.undo()
        assertTrue(document.state.value.pages.first().needsAccurateReading)
        app.awaitChanges()
        val reopened = OpenDocument(id, app, backgroundScope).state.first { it.isIdle }
        assertEquals(listOf(pages.first().markdown, "my correction", pages.last().markdown), reopened.pages.map { it.markdown })
    }
}
