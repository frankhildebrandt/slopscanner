package io.hildebrandt.slopscanner.ui.document

import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.document.DocxWriter
import io.hildebrandt.slopscanner.document.SearchablePdf
import io.hildebrandt.slopscanner.export.ExportFile
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.export.createPdfPage
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.ScanStore
import java.io.File
import java.io.IOException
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
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STOP_TIMEOUT_MS = 5_000L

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
    fun addPages(pages: NewPages, replaced: File? = null) {
        app.scope.launch {
            opening.join()
            val notice = try {
                app.pageImporter.add(pages, scanId, replaced) { page ->
                    _state.update { it.copy(activity = Activity.Importing(page, pages.photos.size)) }
                }
                null
            } catch (_: IOException) {
                Notice.IMPORT_FAILED
            }
            _state.update { it.copy(activity = Activity.Idle, notice = notice) }
            viewModelScope.launch { showAndRead() }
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

    fun undoReading() = pagesBeforeReading.forEach { edit(it.original, it.markdown) }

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
        }
        return ExportFile(name, format, content)
    }

    /** Pages that have not been read since the document was opened are read now, which can take a while. */
    private suspend fun createOriginalPdf(): ByteArray {
        val document = state.value
        try {
            val pages = document.pages.mapIndexed { index, page ->
                _state.update { it.copy(activity = Activity.CreatingPdf(index)) }
                val reading = fastReader.readingOf(page)
                withContext(Dispatchers.IO) { createPdfPage(page.photo, document.style.format, page.markdown, reading) }
            }
            return withContext(Dispatchers.IO) { SearchablePdf(pages).write() }
        } finally {
            _state.update { it.copy(activity = Activity.Idle) }
        }
    }

    /** Shows the saved scan, reads new pages and passes handwriting on to the language model if it is installed. */
    private suspend fun showAndRead() {
        val scan = app.scans.find(scanId) ?: return
        val uncertain = state.value.pages.filter { it.isUncertain }.map { it.original }.toSet()
        val pages = scan.pages.map {
            DocumentPage(it.original, it.photo, it.markdown.orEmpty(), isUncertain = it.original in uncertain)
        }
        _state.update { it.copy(name = scan.name, pages = pages, style = scan.style) }
        val unread = scan.pages.indices.filter { scan.pages[it].markdown == null }
        unread.forEach { readFast(it) }
        _state.update { it.copy(activity = Activity.Idle) }
        val difficult = unread.firstOrNull { state.value.pages[it].isUncertain }
        if (difficult != null && app.installer.isInstalled) readAccurately(difficult)
    }

    private suspend fun readFast(index: Int) {
        _state.update { it.copy(activity = Activity.ReadingFast(index)) }
        val page = state.value.pages[index]
        edit(page.original, fastReader.readText(page))
        val isUncertain = fastReader.readingOf(page).isHandwritten
        _state.update { state -> state.withPage(page.original) { it.copy(isUncertain = isUncertain) } }
    }

    /** Returns true if the text of the page did not fit. */
    private suspend fun transcribe(index: Int): Boolean {
        _state.update { it.copy(activity = Activity.ReadingAccurately(index)) }
        val page = state.value.pages[index]
        val result = app.gemma.recognize(app.photoLoader.load(page.photo.toUri()))
            .onEach { recognized ->
                _state.update { it.copy(activity = Activity.ReadingAccurately(index, recognized.markdown)) }
            }
            .lastOrNull() ?: return false
        edit(page.original, fastReader.addEmphasis(page, result.markdown))
        _state.update { state -> state.withPage(page.original) { it.copy(isUncertain = false) } }
        return result.truncated
    }

    private fun save(change: suspend ScanStore.() -> Unit): Job = app.scope.launch { app.scans.change() }

    companion object {
        fun create(scanId: String, extras: CreationExtras) =
            DocumentViewModel(scanId, extras[APPLICATION_KEY] as ScannerApplication)
    }
}
