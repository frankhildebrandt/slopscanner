package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.apple.useUrl
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.makeOpaque
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.page.useContext
import io.hildebrandt.slopscanner.page.width
import kotlinx.cinterop.useContents
import okio.IOException
import platform.CoreGraphics.CGContextConcatCTM
import platform.CoreGraphics.CGContextDrawPDFPage
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGPDFDocumentCreateWithURL
import platform.CoreGraphics.CGPDFDocumentGetNumberOfPages
import platform.CoreGraphics.CGPDFDocumentGetPage
import platform.CoreGraphics.CGPDFDocumentIsUnlocked
import platform.CoreGraphics.CGPDFDocumentRef
import platform.CoreGraphics.CGPDFDocumentRelease
import platform.CoreGraphics.CGPDFPageGetBoxRect
import platform.CoreGraphics.CGPDFPageGetDrawingTransform
import platform.CoreGraphics.CGPDFPageGetRotationAngle
import platform.CoreGraphics.CGPDFPageRef
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGPDFCropBox

private const val HALF_TURN = 180

/** All pages of the PDF at this [path]. Throws an [IOException] if it is broken or protected by a password. */
@Throws(IOException::class)
fun findPdfPages(path: String): List<PhotoSource> =
    usePdf(path) { pdf -> List(CGPDFDocumentGetNumberOfPages(pdf).toInt()) { PhotoSource(path, it) } }

/** Turns a [page], counted from 0, into a photo whose longer side has the length [edge]. */
internal fun renderPdfPage(path: String, page: Int, edge: Int): Photo = usePdf(path) { pdf ->
    val sheet = CGPDFDocumentGetPage(pdf, (page + 1).toULong()) ?: throw IOException("Cannot find page $page of $path")
    val (width, height) = sheet.uprightSize()
    val scale = edge / maxOf(width, height)
    blankPhoto((width * scale).toInt(), (height * scale).toInt(), opaqueColor(255, 255, 255)).also { photo ->
        photo.pixels.useContext { context ->
            CGContextScaleCTM(context, photo.width / width, photo.height / height)
            CGContextConcatCTM(context, CGPDFPageGetDrawingTransform(sheet, kCGPDFCropBox, CGRectMake(0.0, 0.0, width, height), 0, true))
            CGContextDrawPDFPage(context, sheet)
        }
        photo.pixels.makeOpaque()
    }
}

/** The width and the height of a page the way it is meant to be read. */
private fun CGPDFPageRef.uprightSize(): Pair<Double, Double> {
    val (width, height) = CGPDFPageGetBoxRect(this, kCGPDFCropBox).useContents { size.width to size.height }
    return if (CGPDFPageGetRotationAngle(this) % HALF_TURN == 0) width to height else height to width
}

private fun <T> usePdf(path: String, action: (CGPDFDocumentRef) -> T): T {
    val pdf = useUrl(path) { CGPDFDocumentCreateWithURL(it) } ?: throw IOException("Cannot read $path")
    try {
        if (!CGPDFDocumentIsUnlocked(pdf)) throw IOException("$path needs a password")
        return action(pdf)
    } finally {
        CGPDFDocumentRelease(pdf)
    }
}
