package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.ModelAnswer
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.route.RoutePart
import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.readText
import io.hildebrandt.slopscanner.storage.writeText
import io.hildebrandt.slopscanner.summary.Answer
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
        (scan / "0001.codes.properties").writeText("# none\n")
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
    fun `a summary is kept and known to be outdated once the text or the language has changed`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flowOf(ModelAnswer("summary")) }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.summarize("German")
        val state = document.state.first { it.summary != null }
        assertEquals("summary" to false, state.summary?.markdown to state.isSummaryOutdated("German"))
        assertTrue(state.isSummaryOutdated("English"))

        document.edit(photo, "changed")
        scanner.scans.saveName(SCAN, "saved after the summary")
        val reopened = OpenDocument(SCAN, scanner, backgroundScope).state.first { it.isIdle }
        assertEquals("summary" to true, reopened.summary?.markdown to reopened.isSummaryOutdated("German"))
    }

    @Test
    fun `a page has the route that was saved with it`() = runTest {
        val points = listOf(GeoPoint(46.6, 8.4), GeoPoint(46.61, 8.42))
        val route = FoundRoute(listOf(RoutePart(points, listOf(Corner(0.1, 0.2), Corner(0.5, 0.25)), true)), offset = 0.7)
        RouteFile(photo).save(emptyList(), emptyList(), route)
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create())
        assertEquals(route, OpenDocument(SCAN, scanner, backgroundScope).state.first { it.isIdle }.pages.single().route)
    }

    @Test
    fun `the answer to the last question is kept`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flowOf(ModelAnswer("tomorrow")) }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.ask("When?", "German")
        document.state.first { it.answer != null }
        scanner.scans.saveName(SCAN, "saved after the answer")
        val reopened = OpenDocument(SCAN, scanner, backgroundScope).state.first { it.isIdle }
        assertEquals(Answer("When?", "tomorrow"), reopened.answer)
    }

    @Test
    fun `events of the language model are kept until the text changes`() = runTest {
        val model = AnsweringModel { flowOf(ModelAnswer("2023-12-02 | - | 19:00 | - | Party | Oxford")) }
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(model))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.edit(photo, "Fest am 2. Dezember um 19 Uhr")
        assertEquals("Fest am 2. Dezember um 19 Uhr" to false, document.state.value.let { it.events.single().title to it.hasEventNotes })
        document.findEvents("English")
        document.state.first { it.hasEventNotes }

        scanner.scans.saveName(SCAN, "saved after the events")
        val reopened = OpenDocument(SCAN, scanner, backgroundScope)
        assertEquals("Party", reopened.state.first { it.isIdle }.events.single().title)
        reopened.edit(photo, "Fest am 3. Dezember um 19 Uhr")
        assertEquals(1 to false, reopened.state.value.let { it.events.size to it.hasEventNotes })
    }

    @Test
    fun `a summary that fails is reported and leaves the document usable`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flow { throw IOException("failed") } }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.summarize("German")
        val state = document.state.first { it.notice != null && it.isIdle }
        assertEquals(Notice.SUMMARY_FAILED to null, state.notice to state.summary)
    }
}

private class AnsweringModel(private val answer: () -> Flow<ModelAnswer>) : LanguageModel {
    override val isInstalled = true

    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = answer()
}
