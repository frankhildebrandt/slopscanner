package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.document.inOrder
import io.hildebrandt.slopscanner.event.EventNotes
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.page.Fold
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Splitting
import io.hildebrandt.slopscanner.recognition.TRANSCRIPTION_PROMPT
import io.hildebrandt.slopscanner.recognition.cutOut
import io.hildebrandt.slopscanner.recognition.linePlaces
import io.hildebrandt.slopscanner.recognition.locateAll
import io.hildebrandt.slopscanner.recognition.toSource
import io.hildebrandt.slopscanner.route.OpenRoute
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.stay.OpenReminder
import io.hildebrandt.slopscanner.storage.ImportProgress
import io.hildebrandt.slopscanner.storage.NewCode
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.ScanPage
import io.hildebrandt.slopscanner.storage.ScanStore
import io.hildebrandt.slopscanner.storage.SplitSpreads
import io.hildebrandt.slopscanner.storage.groupByPhoto
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.Summary
import io.hildebrandt.slopscanner.summary.TextAssistant
import io.hildebrandt.slopscanner.summary.WritingProgress
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

private const val SPREAD_FILE = "spread.jpg"

/** Running titles alternate between left and right pages. */
private const val NEIGHBOUR_DISTANCE = 2

/**
 * One open document. Changes are saved at once, even if the document is closed right after. Everything else ends with
 * the [viewScope], which has to run on the main thread.
 */
class OpenDocument(private val scanId: String, private val app: Scanner, private val viewScope: CoroutineScope) {
    private val _state = MutableStateFlow(DocumentState(createdAt = Instant.fromEpochMilliseconds(scanId.toLong())))
    val state: StateFlow<DocumentState> = _state.asStateFlow()

    private val loader = app.platform.photoLoader
    private val model = app.platform.languageModel
    private val assistant = TextAssistant(model)
    private val fastReader = FastReader(loader, app.photoReader)
    private val writer = DocumentWriter(loader, fastReader, app.pageRebuilder, app.platform.printer)
    private var modelWork: Job? = null
    private var pagesBeforeReading = emptyList<DocumentPage>()
    private var splitSpreads: SplitSpreads? = null
    private val opening = viewScope.launch { showAndRead() }

    /** A blank name brings back the title from the text. */
    fun rename(name: String) {
        val newName = name.trim().ifEmpty { null }
        _state.update { it.copy(name = newName) }
        save { saveName(scanId, newName) }
    }

    /** Replaces the text of a page. */
    fun edit(original: Path, markdown: String) {
        val page = state.value.pages.find { it.original == original } ?: return
        changeText(original, markdown, page.recognized, page.doubts)
    }

    private fun changeText(original: Path, markdown: String, recognized: String, doubts: Set<Int>) {
        _state.update { state -> state.withPage(original) { it.copy(markdown = markdown, recognized = recognized, doubts = doubts) } }
        save { saveText(scanId, original, markdown, recognized, doubts) }
    }

    private fun showRecognized(original: Path, markdown: String, doubts: Set<Int> = emptySet()) =
        changeText(original, markdown, recognized = markdown, doubts)

    /**
     * Finds a block in the photo of its page. Null if the text has changed and the block is gone.
     * Waits for the pages, because the app may have been restarted while the user was comparing.
     */
    suspend fun compare(place: BlockPlace): Comparison? = onMain {
        val page = state.first { it.pages.isNotEmpty() }.pages.getOrNull(place.page) ?: return@onMain null
        val reading = fastReader.readingOf(page)
        withContext(Dispatchers.Default) { compare(page, place.block, reading) }
    }

    /** Replaces the text of a block. */
    fun edit(comparison: Comparison, parts: List<String>) =
        edit(comparison.page.original, comparison.block.replaceIn(comparison.page.markdown, parts))

    /** Replaces the text of a block that the user has compared with the photo, so nothing in it is in doubt any more. */
    fun confirm(comparison: Comparison, parts: List<String>) {
        val page = comparison.page
        val markdown = if (parts == comparison.texts) page.markdown else comparison.block.replaceIn(page.markdown, parts)
        changeText(page.original, markdown, page.recognized, comparison.otherDoubts)
    }

    fun movePage(from: Int, to: Int) {
        val order = _state.updateAndGet { it.withPageMoved(from, to) }.pages.map { it.original }
        save { saveOrder(scanId, order) }
    }

    fun deletePage(original: Path) {
        fastReader.forget(original)
        _state.update { state -> state.copy(pages = state.pages.filter { it.original != original }) }
        save { deletePage(scanId, original) }
    }

    /** Adds pages at the end or in place of [replaced] and reads them. */
    fun addPages(pages: NewPages, replaced: List<Path> = emptyList()) = changePages(replaced) {
        app.pageImporter.add(pages, scanId, replaced, ::showProgress)
    }

    /** Turns a page to the right by 90 degrees and reads it again. */
    fun turnPage(original: Path) = changePages(listOf(original)) { app.pageImporter.turn(scanId, original) }

    /** Makes all pages once more from their photos and reads them again. Changes to their text are lost. */
    fun remakePages() = changeAllPages { app.pageRemaker.remake(scanId, ::showProgress) }

    /**
     * Turns on or off that every line of text and every printed line is straightened on its own, and makes all pages
     * once more to match. Changes to their text are lost.
     */
    fun followLines(isOn: Boolean) = changeAllPages {
        app.scans.saveFollowsLines(scanId, isOn)
        app.pageRemaker.remake(scanId, ::showProgress)
    }

    private fun changeAllPages(change: suspend () -> Unit) = changePages(state.value.pages.map { it.original }, change)

    private fun showProgress(progress: ImportProgress) = _state.update { it.copy(activity = Activity.Importing(progress)) }

    /** Lets a [change] put new pages in place of [replaced] and reads them. */
    private fun changePages(replaced: List<Path>, change: suspend () -> Unit) {
        app.scope.launch {
            opening.join()
            modelWork?.cancelAndJoin()
            replaced.forEach(fastReader::forget)
            val notice = try {
                change()
                null
            } catch (_: IOException) {
                Notice.IMPORT_FAILED
            }
            _state.update { it.copy(activity = Activity.Idle, notice = notice) }
            viewScope.launch { showAndRead() }
        }
    }

    /** Where the photo of an open book is probably best split. */
    suspend fun suggestFold(page: DocumentPage): Fold = onMain { fastReader.suggestFold(page) }

    /** Makes two pages out of one that shows an open book. A copy of its photo is kept to undo that. */
    fun splitPage(page: DocumentPage, fold: Fold) {
        viewScope.launch {
            val copy = app.cache / SPREAD_FILE
            try {
                withContext(Dispatchers.IO) { FileSystem.SYSTEM.copy(page.uncut, copy) }
                addPages(
                    NewPages(listOf(copy.toSource()), isCropped = page.raw == null, Splitting.At(fold)),
                    replaced = listOf(page.original),
                )
            } catch (_: IOException) {
                showNotice(Notice.IMPORT_FAILED)
            }
        }
    }

    /** Opens the hiking route on a page that shows a map, or starts to look for one. */
    fun openRoute(page: DocumentPage) = OpenRoute(page.original, app, viewScope) { route ->
        _state.update { state -> state.withPage(page.original) { it.copy(route = route) } }
    }

    /** Lets the user be reminded of the PINs on the key card of a hotel. */
    fun openReminder() = OpenReminder(scanId, app, viewScope)

    /** Adds the [tag] or takes it away. From then on, the tags are no longer recognized from the text. */
    fun toggleTag(tag: DocumentTag) {
        val tags = state.value.tags.let { if (tag in it) it - tag else it + tag }.inOrder()
        _state.update { it.copy(chosenTags = tags) }
        save { saveTags(scanId, tags) }
    }

    /** Changes the format or the colors of all pages. The photos follow as soon as they have been edited. */
    fun changeStyle(style: PageStyle) {
        _state.update { it.copy(style = style) }
        viewScope.launch {
            save { saveStyle(scanId, style) }.join()
            val scan = app.scans.find(scanId)?.takeIf { it.style == state.value.style } ?: return@launch
            for (page in scan.pages) {
                _state.update { state -> state.withPage(page.original) { it.copy(photo = page.photo) } }
            }
        }
    }

    /** Reads a page again with the language model. If it is an uncertain one, all of those are read. */
    fun readAccurately(page: Int) {
        val pages = state.value.pages
        val targets = if (pages[page].isUncertain) pages.indices.filter { pages[it].isUncertain } else listOf(page)
        pagesBeforeReading = pages
        modelWork = viewScope.launch {
            var notice: Notice? = null
            try {
                val isTruncated = targets.map { transcribe(it) }.any { it }
                notice = if (isTruncated) Notice.TRUNCATED else Notice.READ_AGAIN
            } catch (e: CancellationException) {
                notice = Notice.READ_AGAIN.takeIf { state.value.pages != pagesBeforeReading }
                throw e
            } catch (_: Exception) {
                notice = Notice.READ_FAILED
            } finally {
                _state.update { it.copy(activity = Activity.Idle, notice = notice) }
            }
        }
    }

    /**
     * Lets the language model summarize the text and keeps the result until the next summary. The [language] is the
     * English name of the one to write in.
     */
    fun summarize(language: String) = write(Activity::Summarizing, Notice.SUMMARY_FAILED) { text, onProgress ->
        val summary = Summary.of(text, language, assistant.summarize(text, language, onProgress))
        _state.update { it.copy(summary = summary) }
        save { saveSummary(scanId, summary) }
    }

    /**
     * Lets the language model answer a [question] about the text, or do what it asks for, and keeps the result until the
     * next question. The [language] is the English name of the one to write in.
     */
    fun ask(question: String, language: String) = write(Activity::Answering, Notice.ANSWER_FAILED) { text, onProgress ->
        val answer = Answer(question, assistant.answer(question, text, language, onProgress))
        _state.update { it.copy(answer = answer) }
        save { saveAnswer(scanId, answer) }
    }

    /**
     * Lets the language model look for events that the app has missed or not understood, and keeps the result until the
     * text changes. The [language] is the English name of the one for the titles.
     */
    fun findEvents(language: String) = write(Activity::FindingEvents, Notice.EVENTS_FAILED) { text, onProgress ->
        val notes = EventNotes.of(text, assistant.listEvents(text, state.value.scannedAt.date, language, onProgress))
        _state.update { it.copy(eventNotes = notes) }
        save { saveEventNotes(scanId, notes) }
    }

    /** Runs [work] of the language model on the text of the document. */
    private fun write(
        activity: (WritingProgress) -> Activity,
        failure: Notice,
        work: suspend (text: String, onProgress: (WritingProgress) -> Unit) -> Unit,
    ) {
        if (!state.value.isIdle) return
        val text = state.value.markdown
        fun show(progress: WritingProgress) = _state.update { it.copy(activity = activity(progress)) }
        show(WritingProgress())
        modelWork = viewScope.launch {
            try {
                work(text, ::show)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showNotice(failure)
            } finally {
                _state.update { it.copy(activity = Activity.Idle) }
            }
        }
    }

    /** Stops the language model, whether it is reading or writing. */
    fun stopModel() {
        modelWork?.cancel()
    }

    /** Takes back what the current notice is about. */
    fun undo() {
        val spreads = splitSpreads
        if (state.value.notice == Notice.SPREADS_SPLIT && spreads != null) {
            addPages(spreads.photos.copy(splitting = Splitting.Never), spreads.originals)
        } else {
            pagesBeforeReading.forEach { changeText(it.original, it.markdown, it.recognized, it.doubts) }
        }
    }

    fun noticeShown() = _state.update { it.copy(notice = null) }

    /** Writes the document to a file, which replaces the one from the last export. Its [name] has no extension. */
    @Throws(IOException::class, CancellationException::class)
    suspend fun export(name: String, format: ExportFormat): Path = onMain { writeFile(name, format) }

    private suspend fun writeFile(name: String, format: ExportFormat): Path = try {
        val content = writer.write(state.value, format) { page -> _state.update { it.copy(activity = Activity.CreatingPdf(page)) } }
        withContext(Dispatchers.IO) { app.exports.write("$name.${format.extension}", content) }
    } finally {
        _state.update { it.copy(activity = Activity.Idle) }
    }

    /**
     * Shows how a page looks once it is set again with real letters where the photo has them. It gets as large as its
     * photo, but not larger than [maxEdge].
     */
    suspend fun rebuild(page: DocumentPage, maxEdge: Int?): Photo = onMain { writer.rebuild(page, state.value.style.look, maxEdge) }

    /** Shows the saved scan, reads new pages and passes handwriting on to the language model if it is installed. */
    private suspend fun showAndRead() {
        val scan = app.scans.find(scanId) ?: return
        val uncertain = state.value.pages.filter { it.isUncertain }.map { it.original }.toSet()
        val routes = withContext(Dispatchers.IO) { scan.pages.map { RouteFile(it.original).load()?.route } }
        val pages = scan.pages.zip(routes) { page, route ->
            DocumentPage(
                page.original, page.photo, page.raw, page.markdown.orEmpty(), page.number, page.original in uncertain,
                recognized = page.recognized.orEmpty(), codes = page.codes.orEmpty(), doubts = page.doubts, route = route,
            )
        }
        _state.update {
            it.copy(
                name = scan.name, chosenTags = scan.chosenTags, pages = pages, style = scan.style, followsLines = scan.followsLines,
                summary = scan.summary, answer = scan.answer, eventNotes = scan.eventNotes,
            )
        }
        val unread = scan.pages.indices.filter { scan.pages[it].markdown == null }
        readFast(unread)
        findCodes(scan.pages.filter { it.codes == null })
        app.pageImporter.takeSplit(scanId)?.let { splitSpreads = it; showNotice(Notice.SPREADS_SPLIT) }
        _state.update { it.copy(activity = Activity.Idle) }
        val difficult = unread.firstOrNull { state.value.pages[it].isUncertain }
        if (difficult != null && model.isInstalled) readAccurately(difficult)
    }

    /** All pages have to be read before their margins can be told apart from their text. */
    private suspend fun readFast(unread: List<Int>) {
        val pages = state.value.pages
        for (index in unread.withNeighbours(pages.indices)) {
            _state.update { it.copy(activity = Activity.ReadingFast(index)) }
            val lines = fastReader.readingOf(pages[index]).linePlaces()
            if (index in unread) _state.update { state -> state.withPage(pages[index].original) { it.copy(newLines = lines) } }
        }
        val margins = fastReader.findMargins(pages)
        for (index in unread) {
            val page = pages[index]
            val number = margins[index].number
            val markdown = fastReader.readText(page, margins[index])
            showRecognized(page.original, markdown, fastReader.findDoubts(page, markdown))
            number?.let { save { saveNumber(scanId, page.original, it) } }
            val isUncertain = fastReader.readingOf(page).isUncertain
            _state.update { state -> state.withPage(page.original) { it.copy(number = number, isUncertain = isUncertain) } }
        }
    }

    /** The pages of an open book share a photo, which is searched only once. */
    private suspend fun findCodes(pages: List<ScanPage>) {
        val shared = withContext(Dispatchers.IO) { pages.groupByPhoto() }
        val single = pages.filter { it.raw == null }.map { listOf(it) }
        (shared + single).forEach { findCodesInPhoto(it) }
    }

    /**
     * Looks for codes in the photo of these [pages] as it was taken, because straightening a page can bend them until
     * nothing can read them. If that fails, it is tried again the next time the document is opened.
     */
    private suspend fun findCodesInPhoto(pages: List<ScanPage>) {
        val photo = loader.load(pages.first().let { it.raw ?: it.original })
        val codes = withContext(Dispatchers.Default) {
            app.platform.codeLocator.locateAll(photo)?.map { NewCode(it.content, photo.cutOut(it)) }
        } ?: return
        pages.forEach { page -> saveNow { saveCodes(scanId, page.original, codes) } }
        val saved = app.scans.find(scanId)?.pages.orEmpty().associate { it.original to it.codes.orEmpty() }
        pages.forEach { page -> _state.update { state -> state.withPage(page.original) { it.copy(codes = saved[page.original].orEmpty()) } } }
    }

    /**
     * Returns true if the text of the page did not fit. The model may write faster than its place in the photo
     * can be found, so only the latest text counts.
     */
    private suspend fun transcribe(index: Int): Boolean {
        _state.update { it.copy(activity = Activity.ReadingAccurately(index)) }
        val page = state.value.pages[index]
        val result = model.answer(TRANSCRIPTION_PROMPT, page.photo)
            .conflate()
            .onEach { recognized ->
                val position = fastReader.findPosition(page, recognized.markdown)
                _state.update { it.copy(activity = Activity.ReadingAccurately(index, recognized.markdown, position)) }
            }
            .lastOrNull() ?: return false
        showRecognized(page.original, fastReader.addEmphasis(page, result.markdown))
        _state.update { state -> state.withPage(page.original) { it.copy(isUncertain = false) } }
        return result.truncated
    }

    /** Swift does not call from the main thread, on which everything about the document has to happen. */
    private suspend fun <T> onMain(action: suspend () -> T): T = withContext(Dispatchers.Main.immediate) { action() }

    private fun showNotice(notice: Notice) = _state.update { it.copy(notice = notice) }

    private fun save(change: suspend ScanStore.() -> Unit): Job = app.scope.launch { saveNow(change) }

    /** If a [change] cannot be saved, the document stays open with it, so that nothing gets lost before the user knows. */
    private suspend fun saveNow(change: suspend ScanStore.() -> Unit) = try {
        app.scans.change()
    } catch (_: IOException) {
        showNotice(Notice.SAVE_FAILED)
    }
}

/** Adds the pages before and after, which are needed to recognize running titles. */
private fun List<Int>.withNeighbours(pages: IntRange): List<Int> =
    flatMap { it - NEIGHBOUR_DISTANCE..it + NEIGHBOUR_DISTANCE }.distinct().filter { it in pages }.sorted()
