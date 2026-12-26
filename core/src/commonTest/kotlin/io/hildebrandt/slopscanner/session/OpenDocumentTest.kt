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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
        scanner.awaitChanges()
        assertEquals("second", text.readText())
    }

    @Test
    fun `a model failure cannot hide an unsaved change`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flowOf(ModelAnswer("")) }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        files.createDirectories(scan / "0001.recognized.md" / "obstacle")
        document.edit(photo, "edited")
        document.state.first { it.notice == Notice.SAVE_FAILED }
        document.readAccurately(0)
        runCurrent()
        assertTrue(document.state.value.isIdle)
        assertEquals(Notice.SAVE_FAILED, document.state.value.notice)
        document.noticeShown()
        assertEquals(Notice.READ_FAILED, document.state.value.notice)
        document.noticeShown()
        assertEquals(null, document.state.value.notice)
        assertEquals("edited", document.state.value.pages.single().markdown)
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
        scanner.awaitChanges()
        val reopened = OpenDocument(SCAN, scanner, backgroundScope).state.first { it.isIdle }
        assertEquals("summary" to true, reopened.summary?.markdown to reopened.isSummaryOutdated("German"))
    }

    @Test
    fun `a page has the route that was saved with it`() = runTest {
        val points = listOf(GeoPoint(46.6, 8.4), GeoPoint(46.61, 8.42))
        val route = FoundRoute(listOf(RoutePart(points, listOf(Corner(0.1, 0.2), Corner(0.5, 0.25)), true)), offset = 0.7)
        val line = listOf(Corner(0.1, 0.2), Corner(0.3, 0.225), Corner(0.5, 0.25))
        RouteFile(photo).save(line, line, route)
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create())
        assertEquals(route, OpenDocument(SCAN, scanner, backgroundScope).state.first { it.isIdle }.pages.single().route)
    }

    @Test
    fun `a draft follows its page but not a new page with the same file name`() = runTest {
        val second = scan / "0002.jpg"
        second.writeText("map")
        (scan / "0002.md").writeText("map")
        (scan / "0002.codes.properties").writeText("# none\n")
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create())
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        val page = document.state.first { it.isIdle }.pages.last()
        val tap = Corner(0.1, 0.2)
        document.openRoute(page).tap(tap)
        document.movePage(1, 0)
        assertEquals(listOf(tap), document.openRoute(document.state.value.pages.first()).state.value.taps)

        document.deletePage(second)
        scanner.awaitChanges()
        second.writeText("new map")
        assertEquals(emptyList(), document.openRoute(page.copy(markdown = "new map")).state.value.taps)
    }

    @Test
    fun `opening a different map or the saved route discards the draft`() = runTest {
        val document = OpenDocument(SCAN, Scanner(folder, folder / "cache", UnusedPlatform.create()), backgroundScope)
        val page = document.state.first { it.isIdle }.pages.single()
        val tap = Corner(0.1, 0.2)
        document.openRoute(page).tap(tap)
        document.closeRoute()
        assertEquals(emptyList(), document.openRoute(page).state.value.taps)
        document.openRoute(page).tap(tap)
        document.openRoute(page.copy(original = scan / "0002.jpg"))
        assertEquals(emptyList(), document.openRoute(page).state.value.taps)
    }

    @Test
    fun `the answer to the last question is kept`() = runTest {
        val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { flowOf(ModelAnswer("tomorrow")) }))
        val document = OpenDocument(SCAN, scanner, backgroundScope)
        document.state.first { it.isIdle }
        document.ask("When?", "German")
        document.state.first { it.answer != null }
        scanner.awaitChanges()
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

        scanner.awaitChanges()
        val reopened = OpenDocument(SCAN, scanner, backgroundScope)
        assertEquals("Party", reopened.state.first { it.isIdle }.events.single().title)
        reopened.edit(photo, "Fest am 3. Dezember um 19 Uhr")
        assertEquals(1 to false, reopened.state.value.let { it.events.size to it.hasEventNotes })
        scanner.awaitChanges()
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

    @Test
    fun `an empty transcription never replaces the existing text or corrections`() = runTest {
        for (answer in listOf(emptyFlow(), flowOf(ModelAnswer("  \n ")), flowOf(ModelAnswer("", truncated = true)))) {
            val scanner = Scanner(folder, folder / "cache", UnusedPlatform.create(AnsweringModel { answer }))
            val document = OpenDocument(SCAN, scanner, backgroundScope)
            document.state.first { it.isIdle }
            document.edit(photo, "corrected")
            val original = document.state.value.pages.single()
            document.readAccurately(0)
            val state = document.state.first { it.isIdle && it.notice != null }
            assertEquals(Notice.READ_FAILED, state.notice)
            assertEquals(original, state.pages.single())
            scanner.awaitChanges()
            assertEquals("corrected", text.readText())
            assertEquals("read", (scan / "0001.recognized.md").readText())
        }
    }

    @Test
    fun `an obsolete page number or repeated tap cannot start another model run`() = runTest {
        var calls = 0
        val model = AnsweringModel { calls++; flow { awaitCancellation() } }
        val document = OpenDocument(SCAN, Scanner(folder, folder / "cache", UnusedPlatform.create(model)), backgroundScope)
        document.state.first { it.isIdle }
        document.readAccurately(-1)
        document.readAccurately(1)
        assertTrue(document.state.value.isIdle)
        document.readAccurately(0)
        document.state.first { it.usesModel }
        document.readAccurately(0)
        document.summarize("German")
        document.stopModel()
        val state = document.state.first { it.isIdle }
        assertEquals(1, calls)
        assertEquals("read", state.pages.single().markdown)
    }
}

private class AnsweringModel(private val answer: () -> Flow<ModelAnswer>) : LanguageModel {
    override val isInstalled = true

    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = answer()
}
