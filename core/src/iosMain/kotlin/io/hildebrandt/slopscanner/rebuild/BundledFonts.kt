package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.apple.useDictionary
import io.hildebrandt.slopscanner.apple.useString
import io.hildebrandt.slopscanner.apple.useUrl
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreFoundation.CFAttributedStringCreate
import platform.CoreFoundation.CFRelease
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGContextSetTextPosition
import platform.CoreGraphics.CGDataProviderCreateWithURL
import platform.CoreGraphics.CGDataProviderRelease
import platform.CoreGraphics.CGFontCreateWithDataProvider
import platform.CoreGraphics.CGFontRef
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreText.CTFontCreateWithGraphicsFont
import platform.CoreText.CTLineCreateWithAttributedString
import platform.CoreText.CTLineDraw
import platform.CoreText.CTLineGetBoundsWithOptions
import platform.CoreText.CTLineRef
import platform.CoreText.kCTFontAttributeName
import platform.CoreText.kCTForegroundColorFromContextAttributeName
import platform.CoreText.kCTLigatureAttributeName
import platform.CoreText.kCTLineBoundsUseGlyphPathBounds
import platform.Foundation.CFBridgingRelease
import platform.Foundation.NSLock

/** Any size will do, because outlines are measured exactly. */
private const val MEASURED_SIZE = 1000f
private const val BITS = 8

/** Loads the fonts from the [folder] of the app that has them. */
class BundledFonts(private val folder: String) : Fonts {
    private val fonts = mutableMapOf<Font, CGFontRef>()
    private val lock = NSLock()

    override fun boundsOf(text: String, font: Font): InkBounds = useLine(text, font, MEASURED_SIZE) { line ->
        CTLineGetBoundsWithOptions(line, kCTLineBoundsUseGlyphPathBounds).useContents {
            InkBounds(
                left = origin.x.toFloat() / MEASURED_SIZE,
                top = -(origin.y + size.height).toFloat() / MEASURED_SIZE,
                right = (origin.x + size.width).toFloat() / MEASURED_SIZE,
                bottom = -origin.y.toFloat() / MEASURED_SIZE,
            )
        }
    }

    override fun print(text: String, font: Font, placement: Placement): FloatArray {
        val (columns, rows) = placement.columns to placement.rows
        val ink = UByteArray(columns * rows)
        ink.usePinned { pinned ->
            val context = CGBitmapContextCreate(
                pinned.addressOf(0), columns.convert(), rows.convert(), BITS.convert(), columns.convert(), null,
                CGImageAlphaInfo.kCGImageAlphaOnly.value,
            )
            CGContextSetTextPosition(context, placement.x.toDouble(), (rows - placement.baseline).toDouble())
            useLine(text, font, placement.size) { CTLineDraw(it, context) }
            CGContextRelease(context)
        }
        return FloatArray(ink.size) { ink[it].toInt() / 255f }
    }

    /** Sets a text in one line, in the fill color of whatever it is drawn on. */
    internal fun <T> useLine(text: String, font: Font, size: Float, action: (CTLineRef) -> T): T {
        val sized = CTFontCreateWithGraphicsFont(load(font), size.toDouble(), null, null)
        val line = useDictionary(
            kCTFontAttributeName to CFBridgingRelease(sized),
            kCTLigatureAttributeName to 0,
            kCTForegroundColorFromContextAttributeName to true,
        ) { attributes ->
            val styled = useString(text) { CFAttributedStringCreate(null, it, attributes) }
            CTLineCreateWithAttributedString(styled).also { CFRelease(styled) }
        }
        try {
            return action(checkNotNull(line))
        } finally {
            CFRelease(line)
        }
    }

    private fun load(font: Font): CGFontRef {
        lock.lock()
        try {
            return fonts.getOrPut(font) { openFont("$folder/${font.file}") }
        } finally {
            lock.unlock()
        }
    }

    private fun openFont(path: String): CGFontRef {
        val data = checkNotNull(useUrl(path) { CGDataProviderCreateWithURL(it) }) { "$path is missing" }
        return checkNotNull(CGFontCreateWithDataProvider(data)).also { CGDataProviderRelease(data) }
    }
}
