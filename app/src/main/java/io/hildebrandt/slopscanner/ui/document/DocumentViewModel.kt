package io.hildebrandt.slopscanner.ui.document

import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.document.DocxWriter
import io.hildebrandt.slopscanner.document.MarkdownDocument
import io.hildebrandt.slopscanner.document.SearchablePdf
import io.hildebrandt.slopscanner.document.transferEmphasis
import io.hildebrandt.slopscanner.export.ExportFile
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.export.createPdfPage
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.recognition.PageLayout
import io.hildebrandt.slopscanner.recognition.PageReading
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STOP_TIMEOUT_MS = 5_000L

class DocumentViewModel(private val scanId: String, private val app: ScannerApplication) : ViewModel() {
    private val _state = MutableStateFlow(DocumentState())
    val state: StateFlow<DocumentState> = _state.asStateFlow()

    val modelState: StateFlow<ModelState> = app.installer.states.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        if (app.installer.isInstalled) ModelState.Ready else ModelState.Missing,
    )

    private val readings = mutableMapOf<Int, PageReading>()
    private var accurateReading: Job? = null
    private var pagesBeforeReading = emptyList<DocumentPage>()

    init {
        viewModelScope.launch { open() }
    }

    /** Replaces the text of a page. It is saved even if the document is closed right after. */
    fun edit(page: Int, markdown: String) {
        _state.update { state -> state.withPage(page) { it.copy(markdown = markdown) } }
        val photo = state.value.pages[page].photo
        app.scope.launch { app.scans.saveText(scanId, photo, markdown) }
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

    fun undoReading() = pagesBeforeReading.forEachIndexed { index, page -> edit(index, page.markdown) }

    fun noticeShown() = _state.update { it.copy(notice = null) }

    fun downloadModel() = app.installer.start()

    fun cancelDownload() = app.installer.cancel()

    suspend fun export(name: String, format: ExportFormat): ExportFile {
        val markdown = state.value.markdown
        val content = when (format) {
            ExportFormat.MARKDOWN -> markdown.toByteArray()
            ExportFormat.WORD -> withContext(Dispatchers.Default) { DocxWriter.write(markdown) }
            ExportFormat.ORIGINAL_PDF -> createOriginalPdf()
        }
        return ExportFile(name, format, content)
    }

    private suspend fun createOriginalPdf(): ByteArray {
        val pages = state.value.pages.mapIndexed { index, page -> page to readingOf(index) }
        return withContext(Dispatchers.IO) {
            SearchablePdf(pages.map { (page, reading) -> createPdfPage(page.photo, page.markdown, reading) }).write()
        }
    }

    /** Shows the scan, reads new pages and passes handwriting on to the language model if it is installed. */
    private suspend fun open() {
        val scan = app.scans.find(scanId) ?: return
        _state.update { it.copy(pages = scan.pages.map { page -> DocumentPage(page.photo, page.markdown.orEmpty()) }) }
        scan.pages.indices.filter { scan.pages[it].markdown == null }.forEach { readFast(it) }
        _state.update { it.copy(activity = Activity.Idle) }
        val uncertain = state.value.pages.indexOfFirst { it.isUncertain }
        if (uncertain >= 0 && app.installer.isInstalled) readAccurately(uncertain)
    }

    private suspend fun readFast(page: Int) {
        _state.update { it.copy(activity = Activity.ReadingFast(page)) }
        val reading = readingOf(page)
        val markdown = withContext(Dispatchers.Default) {
            MarkdownDocument.render(PageLayout(reading.blocks).toDocument())
        }
        edit(page, addEmphasis(page, markdown))
        _state.update { state -> state.withPage(page) { it.copy(isUncertain = reading.isHandwritten) } }
    }

    /** Returns true if the text of the page did not fit. */
    private suspend fun transcribe(page: Int): Boolean {
        _state.update { it.copy(activity = Activity.ReadingAccurately(page)) }
        val result = app.gemma.recognize(app.photoLoader.load(state.value.pages[page].photo.toUri()))
            .onEach { recognized ->
                _state.update { it.copy(activity = Activity.ReadingAccurately(page, recognized.markdown)) }
            }
            .lastOrNull() ?: return false
        edit(page, addEmphasis(page, result.markdown))
        _state.update { state -> state.withPage(page) { it.copy(isUncertain = false) } }
        return result.truncated
    }

    /** Handwriting is left alone, because its slant and stroke width mean nothing. */
    private suspend fun addEmphasis(page: Int, markdown: String): String {
        val reading = readingOf(page)
        if (reading.isHandwritten) return markdown
        return withContext(Dispatchers.Default) { transferEmphasis(markdown, reading.words) }
    }

    /** The position of the words, only determined when needed because it takes a moment. */
    private suspend fun readingOf(page: Int): PageReading = readings.getOrPut(page) {
        app.photoReader.read(app.photoLoader.load(state.value.pages[page].photo.toUri()))
    }

    companion object {
        fun create(scanId: String, extras: CreationExtras) =
            DocumentViewModel(scanId, extras[APPLICATION_KEY] as ScannerApplication)
    }
}
