package io.hildebrandt.slopscanner.recognition

/** The indices of the most pixels that are brighter than the [threshold] and connected. */
fun Whiteness.largestBrightArea(threshold: Int = threshold()): IntArray =
    brightAreas(threshold = threshold).maxByOrNull { it.size } ?: IntArray(0)

/** The indices of the pixels in every connected area that is brighter than the [threshold] and has at least [minSize] of them. */
fun Whiteness.brightAreas(minSize: Int = 1, threshold: Int = threshold()): Sequence<IntArray> = sequence {
    val visited = BooleanArray(width * height) { this@brightAreas[it] <= threshold }
    for (start in visited.indices) {
        if (visited[start]) continue
        val area = collectArea(start, width, visited)
        if (area.size >= minSize) yield(area)
    }
}

/** The indices of all pixels that are connected with [start] and have not been [visited] yet. */
fun collectArea(start: Int, width: Int, visited: BooleanArray): IntArray {
    val area = PixelList()
    fun visit(pixel: Int) {
        if (visited[pixel]) return
        visited[pixel] = true
        area += pixel
    }
    visit(start)
    var next = 0
    while (next < area.size) {
        val pixel = area[next++]
        if (pixel >= width) visit(pixel - width)
        if (pixel + width < visited.size) visit(pixel + width)
        if (pixel % width > 0) visit(pixel - 1)
        if (pixel % width < width - 1) visit(pixel + 1)
    }
    return area.toArray()
}

/** A growing list of plain numbers, because a photo has too many pixels for a list of objects. */
private class PixelList {
    private var pixels = IntArray(64)
    var size = 0
        private set

    operator fun get(index: Int): Int = pixels[index]

    operator fun plusAssign(pixel: Int) {
        if (size == pixels.size) pixels = pixels.copyOf(2 * size)
        pixels[size++] = pixel
    }

    fun toArray(): IntArray = pixels.copyOf(size)
}
