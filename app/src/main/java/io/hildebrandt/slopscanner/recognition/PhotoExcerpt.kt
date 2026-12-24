package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs

/** How much is shown around the words, and how far apart the lines of a block can be, in line heights. */
private const val PADDING = 0.6
private const val MAX_LINE_DISTANCE = 3

/** The part of a photo that shows a piece of its text, whose lines are about [lineHeight] pixels high. */
class PhotoExcerpt(val box: Box, val lineHeight: Int)

/**
 * Finds a block of a transcription in the photo. It begins with the word at [start] and consists of parts
 * with the given numbers of words. Several parts are cells next to each other.
 *
 * If most of the words cannot be recognized, as in handwriting, the excerpt reaches from the text before to the
 * text after them. The same goes for a single cell, which may be empty because its text was missed.
 */
fun findExcerpts(transcription: List<String>, start: Int, partSizes: List<Int>, photo: PageReading): List<PhotoExcerpt> {
    val matches = matchWords(transcription, photo.words.map { it.text }).map { index -> index?.let { photo.words[it].box } }
    val lineHeight = photo.words.map { it.box.height }.median(default = photo.size.height / 40)
    val end = start + partSizes.sum()
    val found = matches.subList(start, end).filterNotNull().withoutStrays(MAX_LINE_DISTANCE * lineHeight)
    val gap = photo.size.between(matches.take(start).lastOrNull { it != null }, matches.drop(end).firstOrNull { it != null })
    val isReadable = found.isNotEmpty() && found.size * 2 >= end - start
    val block = (if (isReadable) found else found + gap).enclosing()!!

    val starts = partSizes.runningFold(start) { position, size -> position + size }
    val parts = partSizes.indices.map { part ->
        matches.subList(starts[part], starts[part + 1]).filter { it in found }.filterNotNull().enclosing()
    }
    return parts.mapIndexed { index, part ->
        val box = if (parts.size == 1) block else part ?: Box(
            left = parts.take(index).lastOrNull { it != null }?.right ?: photo.size.left,
            top = block.top,
            right = parts.drop(index + 1).firstOrNull { it != null }?.left ?: photo.size.right,
            bottom = block.bottom,
        )
        PhotoExcerpt(box.padded((PADDING * lineHeight).toInt()).within(photo.size), lineHeight)
    }
}

private fun List<Int>.median(default: Int): Int = sorted().getOrElse(size / 2) { default }

/** Drops words that were found somewhere else on the page. The others are at most [distance] apart. */
private fun List<Box>.withoutStrays(distance: Int): List<Box> {
    val groups = mutableListOf<MutableList<Box>>()
    for (box in sortedBy { it.centerY }) {
        val group = groups.lastOrNull()?.takeIf { abs(box.centerY - it.last().centerY) <= distance }
        if (group != null) group += box else groups += mutableListOf(box)
    }
    return groups.maxByOrNull { it.size }.orEmpty()
}

private val Box.centerY: Int get() = (top + bottom) / 2

private fun List<Box>.enclosing(): Box? =
    if (isEmpty()) null else Box(minOf { it.left }, minOf { it.top }, maxOf { it.right }, maxOf { it.bottom })

/** The page below the text [before] and above the text [after], or both of them if they stand side by side. */
private fun Box.between(before: Box?, after: Box?): Box {
    val gap = copy(top = before?.bottom ?: top, bottom = after?.top ?: bottom)
    return if (gap.top < gap.bottom) gap else listOfNotNull(before, after).enclosing()!!.copy(left = left, right = right)
}

private fun Box.padded(padding: Int) = Box(left - padding, top - padding, right + padding, bottom + padding)

private fun Box.within(outer: Box) =
    Box(maxOf(left, outer.left), maxOf(top, outer.top), minOf(right, outer.right), minOf(bottom, outer.bottom))
