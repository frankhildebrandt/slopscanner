package io.hildebrandt.slopscanner.export

import io.hildebrandt.slopscanner.document.JpegPhoto
import io.hildebrandt.slopscanner.document.PdfPage
import io.hildebrandt.slopscanner.document.placeText
import io.hildebrandt.slopscanner.document.plainWords
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Sheet
import io.hildebrandt.slopscanner.recognition.PageReading
import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** Keeps the look of the [photo] and adds the current text, including corrections, as a hidden layer. */
fun createPdfPage(photo: Path, format: PageFormat?, markdown: String, reading: PageReading): PdfPage = PdfPage(
    photo = JpegPhoto(FileSystem.SYSTEM.read(photo) { readByteArray() }, reading.size.width, reading.size.height),
    sheet = Sheet.of(format, reading.size.width, reading.size.height),
    texts = placeText(plainWords(markdown), reading.words, reading.size),
)
