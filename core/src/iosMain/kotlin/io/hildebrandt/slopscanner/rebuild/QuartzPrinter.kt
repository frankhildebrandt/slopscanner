package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.apple.toByteArray
import io.hildebrandt.slopscanner.page.BLUE
import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.RED
import io.hildebrandt.slopscanner.page.Sheet
import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.makeOpaque
import io.hildebrandt.slopscanner.page.useContext
import io.hildebrandt.slopscanner.page.useImage
import io.hildebrandt.slopscanner.page.width
import kotlin.math.roundToInt
import platform.CoreFoundation.CFDataCreateMutable
import platform.CoreGraphics.CGAffineTransformMake
import platform.CoreGraphics.CGContextBeginPage
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextEndPage
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGContextRestoreGState
import platform.CoreGraphics.CGContextSaveGState
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextSetTextMatrix
import platform.CoreGraphics.CGContextSetTextPosition
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGDataConsumerCreateWithCFData
import platform.CoreGraphics.CGDataConsumerRelease
import platform.CoreGraphics.CGPDFContextClose
import platform.CoreGraphics.CGPDFContextCreate
import platform.CoreGraphics.CGRectMake
import platform.CoreText.CTLineDraw
import platform.Foundation.CFBridgingRelease
import platform.Foundation.NSData

/** Draws rebuilt pages with Quartz, either on pixels or into a PDF. */
class QuartzPrinter(private val fonts: BundledFonts) : PagePrinter {
    override fun toPhoto(page: RebuiltPage, scale: Float): Photo {
        val photo = blankPhoto((page.width * scale).roundToInt(), (page.height * scale).roundToInt(), WHITE)
        photo.pixels.useContext { context ->
            context.flip(photo.height.toDouble())
            CGContextScaleCTM(context, scale.toDouble(), scale.toDouble())
            context.drawPage(page)
        }
        photo.pixels.makeOpaque()
        return photo
    }

    override fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray {
        val data = CFDataCreateMutable(null, 0)
        val consumer = CGDataConsumerCreateWithCFData(data)
        val context = checkNotNull(CGPDFContextCreate(consumer, null, null))
        for (page in pages) context.addSheet(page, Sheet.of(format, page.width, page.height))
        CGPDFContextClose(context)
        CGContextRelease(context)
        CGDataConsumerRelease(consumer)
        return (CFBridgingRelease(data) as NSData).toByteArray()
    }

    private fun CGContextRef.addSheet(page: RebuiltPage, sheet: Sheet) {
        CGContextBeginPage(this, CGRectMake(0.0, 0.0, sheet.width, sheet.height))
        flip(sheet.height)
        CGContextTranslateCTM(this, sheet.left, sheet.top)
        CGContextScaleCTM(this, sheet.photoWidth / page.width, sheet.photoHeight / page.height)
        drawPage(page)
        CGContextEndPage(this)
    }

    /** From now on places are seen from the top left, as in a photo. */
    private fun CGContextRef.flip(height: Double) {
        CGContextTranslateCTM(this, 0.0, height)
        CGContextScaleCTM(this, 1.0, -1.0)
    }

    private fun CGContextRef.drawPage(page: RebuiltPage) {
        page.pictures.forEach { drawPicture(it) }
        page.rules.forEach { drawRule(it) }
        page.texts.forEach { drawText(it) }
    }

    /** Quartz draws images upside down on a flipped canvas. */
    private fun CGContextRef.drawPicture(picture: Picture) {
        val (width, height) = picture.image.width.toDouble() to picture.image.height.toDouble()
        CGContextSaveGState(this)
        CGContextTranslateCTM(this, picture.left.toDouble(), picture.top.toDouble())
        flip(height)
        picture.image.pixels.useImage { CGContextDrawImage(this, CGRectMake(0.0, 0.0, width, height), it) }
        CGContextRestoreGState(this)
    }

    private fun CGContextRef.drawRule(rule: Rule) {
        val (start, length) = rule.start.toDouble() to rule.end + 1.0 - rule.start
        val first = rule.across - rule.thickness / 2
        setFill(rule.color)
        CGContextFillRect(this, if (rule.isUpright) CGRectMake(first, start, rule.thickness, length) else CGRectMake(start, first, length, rule.thickness))
    }

    /** The space at the end keeps words apart when they are copied from a PDF. */
    private fun CGContextRef.drawText(text: RebuiltText) {
        setFill(text.color)
        CGContextSetTextMatrix(this, CGAffineTransformMake(text.stretch.toDouble(), 0.0, 0.0, -1.0, 0.0, 0.0))
        CGContextSetTextPosition(this, text.x.toDouble(), text.baseline.toDouble())
        fonts.useLine("${text.text} ", text.font, text.size) { CTLineDraw(it, this) }
    }

    private fun CGContextRef.setFill(color: Int) =
        CGContextSetRGBFillColor(this, color.channel(RED) / 255.0, color.channel(GREEN) / 255.0, color.channel(BLUE) / 255.0, 1.0)
}
