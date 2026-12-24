package io.hildebrandt.slopscanner.recognition

/** Where a line of text is, as shares of the size of the page. */
data class LinePlace(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

fun PageReading.linePlaces(): List<LinePlace> = blocks.flatten().map { line ->
    val (width, height) = size.width.toFloat() to size.height.toFloat()
    LinePlace(line.left / width, line.words.minOf { it.box.top } / height, line.right / width, line.words.maxOf { it.box.bottom } / height)
}
