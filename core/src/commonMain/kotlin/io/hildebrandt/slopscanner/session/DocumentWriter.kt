package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.document.DocxWriter
import io.hildebrandt.slopscanner.document.SearchablePdf
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.export.createPdfPage
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.rebuild.PagePrinter
import io.hildebrandt.slopscanner.rebuild.PageRebuilder
import io.hildebrandt.slopscanner.rebuild.RebuiltPage
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** Turns a document into the content of a file. */
class DocumentWriter(
    private val loader: PhotoLoader,
    private val reader: FastReader,
    private val rebuilder: PageRebuilder,
    private val printer: PagePrinter,
) {
    /**
     * Pages that have not been read since the document was opened are read now, which can take a while.
     * [onPage] is told which one is next.
     */
    suspend fun write(document: DocumentState, format: ExportFormat, onPage: (Int) -> Unit): ByteArray = when (format) {
        ExportFormat.MARKDOWN -> document.markdown.encodeToByteArray()
        ExportFormat.WORD -> withContext(Dispatchers.Default) { DocxWriter.write(document.markdown, document.paperFormat) }
        ExportFormat.ORIGINAL_PDF -> writeOriginal(document, onPage)
        ExportFormat.REBUILT_PDF -> writeRebuilt(document, onPage)
    }

    /**
     * Sets a page again with real letters where the photo has them, to look at it. It gets as large as its photo, but
     * not larger than [maxEdge].
     */
    suspend fun rebuild(page: DocumentPage, look: PageLook, maxEdge: Int?): Photo {
        val rebuilt = setAgain(page, look)
        return withContext(Dispatchers.Default) { printer.toPhoto(rebuilt, rebuilt.scaleTo(maxEdge)) }
    }

    private suspend fun setAgain(page: DocumentPage, look: PageLook): RebuiltPage {
        val reading = reader.readingOf(page)
        return rebuilder.rebuild(loader.load(page.photo), look, page.markdown, page.recognized, reading)
    }

    private suspend fun writeOriginal(document: DocumentState, onPage: (Int) -> Unit): ByteArray {
        val pages = document.pages.mapIndexed { index, page ->
            onPage(index)
            val reading = reader.readingOf(page)
            withContext(Dispatchers.IO) { createPdfPage(page.photo, document.style.format, page.markdown, reading) }
        }
        return withContext(Dispatchers.IO) { SearchablePdf(pages).write() }
    }

    private suspend fun writeRebuilt(document: DocumentState, onPage: (Int) -> Unit): ByteArray {
        val pages = document.pages.mapIndexed { index, page ->
            onPage(index)
            setAgain(page, document.style.look)
        }
        return withContext(Dispatchers.IO) { printer.toPdf(pages, document.style.format) }
    }
}
