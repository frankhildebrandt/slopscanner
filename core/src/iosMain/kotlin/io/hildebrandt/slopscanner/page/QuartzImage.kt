package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.apple.useDictionary
import io.hildebrandt.slopscanner.apple.useString
import io.hildebrandt.slopscanner.apple.useUrl
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import okio.IOException
import okio.Path
import platform.CoreFoundation.CFRelease
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateWithName
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGBitmapByteOrder32Little
import platform.CoreGraphics.kCGColorSpaceSRGB
import platform.Foundation.NSFileHandle
import platform.Foundation.closeFile
import platform.Foundation.fileHandleForUpdatingAtPath
import platform.Foundation.synchronizeFile
import platform.ImageIO.CGImageDestinationAddImage
import platform.ImageIO.CGImageDestinationCreateWithURL
import platform.ImageIO.CGImageDestinationFinalize
import platform.ImageIO.CGImageSourceCreateImageAtIndex
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithURL
import platform.ImageIO.CGImageSourceRef
import platform.ImageIO.kCGImageDestinationLossyCompressionQuality
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize
import platform.UIKit.UIImage

internal const val JPEG_TYPE = "public.jpeg"
internal const val PNG_TYPE = "public.png"
private const val BITS = 8
private const val BYTES_PER_PIXEL = 4

/** Lets Quartz draw on the pixels. The origin is at the bottom left. */
internal fun <T> Pixels.useContext(action: (CGContextRef) -> T): T = colors.usePinned { pinned ->
    val space = CGColorSpaceCreateWithName(kCGColorSpaceSRGB)
    val layout = CGImageAlphaInfo.kCGImageAlphaNoneSkipFirst.value or kCGBitmapByteOrder32Little
    val context = checkNotNull(
        CGBitmapContextCreate(
            pinned.addressOf(0), width.convert(), height.convert(), BITS.convert(), (width * BYTES_PER_PIXEL).convert(), space, layout,
        ),
    )
    try {
        action(context)
    } finally {
        CGContextRelease(context)
        CGColorSpaceRelease(space)
    }
}

/** Lends a copy as an image of Quartz. */
internal fun <T> Pixels.useImage(action: (CGImageRef) -> T): T {
    val image = checkNotNull(useContext { CGBitmapContextCreateImage(it) })
    try {
        return action(image)
    } finally {
        CGImageRelease(image)
    }
}

/** For showing the photo. */
fun Photo.toImage(): UIImage = pixels.useImage { UIImage.imageWithCGImage(it) }

/** Transparent parts become white. */
internal fun CGImageRef.toPixels(): Pixels {
    val (width, height) = CGImageGetWidth(this).toInt() to CGImageGetHeight(this).toInt()
    val pixels = blankPhoto(width, height, opaqueColor(255, 255, 255)).pixels
    pixels.useContext { CGContextDrawImage(it, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()), this) }
    pixels.makeOpaque()
    return pixels
}

/** Quartz leaves the unused byte of a pixel in an unknown state. */
internal fun Pixels.makeOpaque() = parallelRows(height) { rows ->
    for (index in rows.first * width until (rows.last + 1) * width) colors[index] = colors[index] or (0xFF shl 24)
}

/** Opens an image upright. If it is longer than [maxEdge], it is scaled down. Throws an [IOException] if it is broken. */
internal fun openImage(path: String, maxEdge: Int): Pixels = useImageSource(path) { source ->
    useDictionary(
        kCGImageSourceCreateThumbnailFromImageAlways to true,
        kCGImageSourceCreateThumbnailWithTransform to true,
        kCGImageSourceThumbnailMaxPixelSize to maxEdge,
    ) { options -> CGImageSourceCreateThumbnailAtIndex(source, 0u, options) }
}

/** Opens an image as it is stored. */
internal fun openImage(path: String): Pixels = useImageSource(path) { CGImageSourceCreateImageAtIndex(it, 0u, null) }

private fun useImageSource(path: String, create: (CGImageSourceRef) -> CGImageRef?): Pixels {
    val source = useUrl(path) { CGImageSourceCreateWithURL(it, null) } ?: throw IOException("Cannot read $path")
    try {
        val image = create(source) ?: throw IOException("Cannot decode $path")
        return image.toPixels().also { CGImageRelease(image) }
    } finally {
        CFRelease(source)
    }
}

/** Writes an image of this [type] and waits until it is on the disk. */
internal fun CGImageRef.saveTo(file: Path, type: String) {
    val destination = useUrl(file.toString()) { url -> useString(type) { CGImageDestinationCreateWithURL(url, it, 1u, null) } }
        ?: throw IOException("Cannot create $file")
    useDictionary(kCGImageDestinationLossyCompressionQuality to JPEG_QUALITY) { CGImageDestinationAddImage(destination, this, it) }
    val isWritten = CGImageDestinationFinalize(destination)
    CFRelease(destination)
    if (!isWritten) throw IOException("Cannot write $file")
    NSFileHandle.fileHandleForUpdatingAtPath(file.toString())?.run { synchronizeFile(); closeFile() }
}
