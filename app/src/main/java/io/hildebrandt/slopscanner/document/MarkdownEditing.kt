package io.hildebrandt.slopscanner.document

/** A text and its selected range, which is empty if there is only a cursor. */
data class TextSelection(val text: String, val start: Int, val end: Int)

/** Puts [marker] around the selection or the word at the cursor, or removes it if it is already there. */
fun TextSelection.toggleMarker(marker: String): TextSelection = expandToWord().toggleMarkerAround(marker)

private fun TextSelection.expandToWord(): TextSelection {
    if (start != end) return this
    val before = text.take(start).takeLastWhile { it.isLetterOrDigit() }.length
    val after = text.drop(end).takeWhile { it.isLetterOrDigit() }.length
    return copy(start = start - before, end = end + after)
}

private fun TextSelection.toggleMarkerAround(marker: String): TextSelection {
    val selected = text.substring(start, end)
    val isMarked = text.startsWith(marker, end) && text.take(start).endsWith(marker)
    return if (isMarked) {
        TextSelection(
            text = text.take(start - marker.length) + selected + text.drop(end + marker.length),
            start = start - marker.length,
            end = end - marker.length,
        )
    } else {
        TextSelection(
            text = text.take(start) + marker + selected + marker + text.drop(end),
            start = start + marker.length,
            end = end + marker.length,
        )
    }
}

/** Puts [prefix] in front of every selected line, or removes it if all lines already have it. */
fun TextSelection.toggleLinePrefix(prefix: String): TextSelection {
    val from = text.lastIndexOf('\n', start - 1) + 1
    val to = text.indexOf('\n', end).let { if (it < 0) text.length else it }
    val lines = text.substring(from, to).lines()
    val changed = if (lines.all { it.startsWith(prefix) }) {
        lines.map { it.removePrefix(prefix) }
    } else {
        lines.map { if (it.startsWith(prefix)) it else prefix + it }
    }.joinToString("\n")
    val cursor = from + changed.length
    return TextSelection(text.replaceRange(from, to, changed), if (start == end) cursor else from, cursor)
}
