package io.hildebrandt.slopscanner.recognition

/** A rectangle in photo pixels. */
data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top

    /** The same place in a photo of another size. */
    operator fun times(scale: Double) =
        Box((left * scale).toInt(), (top * scale).toInt(), (right * scale).toInt(), (bottom * scale).toInt())
}

/** The smallest rectangle around all of them. Null if there are none. */
fun List<Box>.enclosing(): Box? =
    if (isEmpty()) null else Box(minOf { it.left }, minOf { it.top }, maxOf { it.right }, maxOf { it.bottom })

data class Emphasis(val bold: Boolean = false, val italic: Boolean = false)

/** A word as it appears in the photo. Unless it [isSure], it may have been read wrong. */
data class Word(val text: String, val box: Box, val emphasis: Emphasis = Emphasis(), val isSure: Boolean = true)
