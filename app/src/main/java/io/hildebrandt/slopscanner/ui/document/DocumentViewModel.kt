package io.hildebrandt.slopscanner.ui.document

import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.DocxWriter
import io.hildebrandt.slopscanner.document.SearchablePdf
import io.hildebrandt.slopscanner.export.ExportFile
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.export.createPdfPage
import io.hildebrandt.slopscanner.export.writeRebuiltPdf
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.page.Fold
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.Splitting
import io.hildebrandt.slopscanner.rebuild.RebuiltPage
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.ScanStore
import io.hildebrandt.slopscanner.storage.SplitSpreads
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STOP_TIMEOUT_MS = 5_000L

private const val SPREAD_FILE = "spread.jpg"

/** Running titles alternate between left and right pages. */
private const val NEIGHBOUR_DISTANCE = 2

/** One open document. Changes are saved at once, even if the document is closed right after. */
class DocumentViewModel(private val scanId: String, private val app: ScannerApplication) : ViewModel() {
    private val _state = MutableStateFlow(DocumentState())
    val state: StateFlow<DocumentState> = _state.asStateFlow()

    val modelState: StateFlow<ModelState> = app.installer.states.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        if (app.installer.isInstalled) ModelState.Ready else ModelState.Missing,
    )

    private val fastReader = FastReader(app.photoLoader, app.photoReader)
    private var accurateReading: Job? = null
    private var pagesBeforeReading = emptyList<DocumentPage>()
    private var splitSpreads: SplitSpreads? = null
    private val opening = viewModelScope.launch { showAndRead() }

    /** A blank name brings back the title from the text. */
    fun rename(name: String) {
        val newName = name.trim().ifEmpty { null }
        _state.update { it.copy(name = newName) }
        save { saveName(scanId, newName) }
    }

    /** Replaces the text of a page. */
    fun edit(original: File, markdown: String) {
        _state.update { state -> state.withPage(original) { it.copy(markdown = markdown) } }
        save { saveText(scanId, original, markdown) }
    }

    /**
     * Finds a block in the photo of its page. Null if the text has changed and the block is gone.
     * Waits for the pages, because the app may have been restarted while the user was comparing.
     */
    suspend fun compare(place: BlockPlace): Comparison? {
        val page = state.first { it.pages.isNotEmpty() }.pages.getOrNull(place.page) ?: return null
        val reading = fastReader.readingOf(page)
        return withContext(Dispatchers.Default) { compare(page, place.block, reading) }
    }

    /** Replaces the text of a block. */
    fun edit(comparison: Comparison, parts: List<String>) =
        edit(comparison.page.original, comparison.block.replaceIn(comparison.page.markdown, parts))

    fun movePage(from: Int, to: Int) {
        val order = _state.updateAndGet { it.withPageMoved(from, to) }.pages.map { it.original }
        save { saveOrder(scanId, order) }
    }

    fun deletePage(original: File) {
        fastReader.forget(original)
        _state.update { state -> state.copy(pages = state.pages.filter { it.original != original }) }
        save { deletePage(scanId, original) }
    }

    /** Adds pages at the end or in place of [replaced] and reads them. */
    fun addPages(pages: NewPages, replaced: List<File> = emptyList()) = changePages(replaced) {
        app.pageImporter.add(pages, scanId, replaced) { progress ->
            _state.update { it.copy(activity = Activity.Importing(progress)) }
        }
    }

    /** Turns a page to the right by 90 degrees and reads it again. */
    fun turnPage(original: File) = changePages(listOf(original)) { app.pageImporter.turn(scanId, original) }

    /** Lets a [change] put new pages in place of [replaced] and reads them. */
    private fun changePages(replaced: List<File>, change: suspend () -> Unit) {
        app.scope.launch {
            opening.join()
            accurateReading?.cancelAndJoin()
            replaced.forEach(fastReader::forget)
            val notice = try {
                change()
                null
            } catch (_: IOException) {
                Notice.IMPORT_FAILED
            }
            _state.update { it.copy(activity = Activity.Idle, notice = notice) }
            viewModelScope.launch { showAndRead() }
        }
    }

    /** Where the photo of an open book is probably best split. */
    suspend fun suggestFold(page: DocumentPage): Fold = fastReader.suggestFold(page)

    /** Makes two pages out of one that shows an open book. A copy of its photo is kept to undo that. */
    fun splitPage(page: DocumentPage, fold: Fold) {
        viewModelScope.launch {
            val copy = File(app.cacheDir, SPREAD_FILE)
            try {
                withContext(Dispatchers.IO) { page.uncut.copyTo(copy, overwrite = true) }
                addPages(
                    NewPages(listOf(copy.toUri()), isCropped = page.raw == null, Splitting.At(fold)),
                    replaced = listOf(page.original),
                )
            } catch (_: IOException) {
                showNotice(Notice.IMPORT_FAILED)
            }
        }
    }

    /** Changes the format or the colors of all pages. The photos follow as soon as they have been edited. */
    fun changeStyle(style: PageStyle) {
        _state.update { it.copy(style = style) }
        viewModelScope.launch {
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
        accurateReading = viewModelScope.launch {
            var notice: Notice? = Notice.READ_FAILED
            try {
                val isTruncated = targets.map { transcribe(it) }.any { it }
                notice = if (isTruncated) Notice.TRUNCATED else Notice.READ_AGAIN
            } catch (e: CancellationException) {
                notice = Notice.READ_AGAIN.takeIf { state.value.pages != pagesBeforeReading }
                throw e
            } catch (e: Exception) {
                Log.e("Slopscanner", "Accurate reading failed", e)
            } finally {
                _state.update { it.copy(activity = Activity.Idle, notice = notice) }
            }
        }
    }

    fun cancelReading() {
        accurateReading?.cancel()
    }

    /** Takes back what the current notice is about. */
    fun undo() {
        val spreads = splitSpreads
        if (state.value.notice == Notice.SPREADS_SPLIT && spreads != null) {
            addPages(spreads.photos.copy(splitting = Splitting.Never), spreads.originals)
        } else {
            pagesBeforeReading.forEach { edit(it.original, it.markdown) }
        }
    }

    fun noticeShown() = _state.update { it.copy(notice = null) }

    fun downloadModel() = app.installer.start()

    fun cancelDownload() = app.installer.cancel()

    /** The paper for a newly formatted document. */
    val paperFormat: PageFormat get() = state.value.style.format ?: PageFormat.A4

    suspend fun export(name: String, format: ExportFormat): ExportFile {
        val markdown = state.value.markdown
        val content = when (format) {
            ExportFormat.MARKDOWN -> markdown.toByteArray()
            ExportFormat.WORD -> withContext(Dispatchers.Default) { DocxWriter.write(markdown, paperFormat) }
            ExportFormat.ORIGINAL_PDF -> createOriginalPdf()
            ExportFormat.REBUILT_PDF -> createRebuiltPdf()
        }
        return ExportFile(name, format, content)
    }

    /** Sets a page again with real letters where the photo has them. */
    suspend fun rebuild(page: DocumentPage): RebuiltPage {
        val reading = fastReader.readingOf(page)
        return app.pageRebuilder.rebuild(app.photoLoader.load(page.photo.toUri()), state.value.style.look, page.markdown, reading)
    }

    private suspend fun createOriginalPdf(): ByteArray {
        val format = state.value.style.format
        val pages = preparePages { page ->
            val reading = fastReader.readingOf(page)
            withContext(Dispatchers.IO) { createPdfPage(page.photo, format, page.markdown, reading) }
        }
        return withContext(Dispatchers.IO) { SearchablePdf(pages).write() }
    }

    private suspend fun createRebuiltPdf(): ByteArray {
        val format = state.value.style.format
        val pages = preparePages(::rebuild)
        return withContext(Dispatchers.IO) { writeRebuiltPdf(pages, format) }
    }

    /** Pages that have not been read since the document was opened are read now, which can take a while. */
    private suspend fun <T> preparePages(prepare: suspend (DocumentPage) -> T): List<T> = try {
        state.value.pages.mapIndexed { index, page ->
            _state.update { it.copy(activity = Activity.CreatingPdf(index)) }
            prepare(page)
        }
    } finally {
        _state.update { it.copy(activity = Activity.Idle) }
    }

    /** Shows the saved scan, reads new pages and passes handwriting on to the language model if it is installed. */
    private suspend fun showAndRead() {
        val scan = app.scans.find(scanId) ?: return
        val uncertain = state.value.pages.filter { it.isUncertain }.map { it.original }.toSet()
        val pages = scan.pages.map {
            DocumentPage(it.original, it.photo, it.raw, it.markdown.orEmpty(), it.number, it.original in uncertain)
        }
        _state.update { it.copy(name = scan.name, pages = pages, style = scan.style) }
        val unread = scan.pages.indices.filter { scan.pages[it].markdown == null }
        readFast(unread)
        app.pageImporter.takeSplit(scanId)?.let { splitSpreads = it; showNotice(Notice.SPREADS_SPLIT) }
        _state.update { it.copy(activity = Activity.Idle) }
        val difficult = unread.firstOrNull { state.value.pages[it].isUncertain }
        if (difficult != null && app.installer.isInstalled) readAccurately(difficult)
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
            edit(page.original, fastReader.readText(page, margins[index]))
            number?.let { save { saveNumber(scanId, page.original, it) } }
            val isUncertain = fastReader.readingOf(page).isHandwritten
            _state.update { state -> state.withPage(page.original) { it.copy(number = number, isUncertain = isUncertain) } }
        }
    }

    /**
     * Returns true if the text of the page did not fit. The model may write faster than its place in the photo
     * can be found, so only the latest text counts.
     */
    private suspend fun transcribe(index: Int): Boolean {
        _state.update { it.copy(activity = Activity.ReadingAccurately(index)) }
        val page = state.value.pages[index]
        val result = app.gemma.recognize(app.photoLoader.load(page.photo.toUri()))
            .conflate()
            .onEach { recognized ->
                val position = fastReader.findPosition(page, recognized.markdown)
                _state.update { it.copy(activity = Activity.ReadingAccurately(index, recognized.markdown, position)) }
            }
            .lastOrNull() ?: return false
        edit(page.original, fastReader.addEmphasis(page, result.markdown))
        _state.update { state -> state.withPage(page.original) { it.copy(isUncertain = false) } }
        return result.truncated
    }

    private fun showNotice(notice: Notice) = _state.update { it.copy(notice = notice) }

    private fun save(change: suspend ScanStore.() -> Unit): Job = app.scope.launch { app.scans.change() }

    companion object {
        fun create(scanId: String, extras: CreationExtras) =
            DocumentViewModel(scanId, extras[APPLICATION_KEY] as ScannerApplication)
    }
}

/** Adds the pages before and after, which are needed to recognize running titles. */
private fun List<Int>.withNeighbours(pages: IntRange): List<Int> =
    flatMap { it - NEIGHBOUR_DISTANCE..it + NEIGHBOUR_DISTANCE }.distinct().filter { it in pages }.sorted()
