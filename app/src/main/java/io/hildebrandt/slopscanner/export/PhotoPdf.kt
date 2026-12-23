package io.hildebrandt.slopscanner.export

import io.hildebrandt.slopscanner.document.JpegPhoto
import io.hildebrandt.slopscanner.document.PdfPage
import io.hildebrandt.slopscanner.document.placeText
import io.hildebrandt.slopscanner.document.plainWords
import io.hildebrandt.slopscanner.recognition.PageReading
import java.io.File

/** Keeps the look of the [photo] and adds the current text, including corrections, as a hidden layer. */
fun createPdfPage(photo: File, markdown: String, reading: PageReading): PdfPage = PdfPage(
    photo = JpegPhoto(photo.readBytes(), reading.size.width, reading.size.height),
    texts = placeText(plainWords(markdown), reading.words, reading.size),
)
