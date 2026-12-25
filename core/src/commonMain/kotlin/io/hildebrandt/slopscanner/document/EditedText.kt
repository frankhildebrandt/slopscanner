package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.recognition.alignWords
import kotlin.math.abs

/** The words of each paragraph, heading, list item and table row. */
fun wordsOfBlocks(markdown: String): List<List<String>> = MarkdownDocument.parse(markdown).blockNodes().map { it.plainWords() }

/**
 * What has become of each word [before] the user [edited] the text. It is empty if the word has been deleted. New words
 * take the places of deleted ones, or else stand behind the word before them.
 */
fun editedWords(before: List<List<String>>, edited: List<List<String>>): List<String> {
    val size = before.sumOf { it.size }
    if (size == 0) return emptyList()
    val places = fillGaps(findInOrder(edited, before), size) { free, needed -> free.take(needed) }
    val words = edited.flatten().zip(places).groupBy({ it.second }, { it.first })
    return List(size) { words[it].orEmpty().joinToString(" ") }
}

/** The index [before] of every word of the [edited] text. Blocks that have not been changed come first, because the rows of an invoice are often alike. */
fun findInOrder(edited: List<List<String>>, before: List<List<String>>): List<Int?> {
    val unchanged = findUnchanged(edited, before)
    val starts = before.runningFold(0) { start, block -> start + block.size }
    val rest = (before.indices - unchanged.filterNotNull().toSet()).flatMap { starts[it] until starts[it + 1] }
    val words = before.flatten()
    val changed = edited.filterIndexed { index, _ -> unchanged[index] == null }.flatten()
    val matches = alignWords(changed, rest.map { words[it] }).iterator()
    return edited.zip(unchanged).flatMap { (block, index) ->
        block.indices.map { place -> if (index != null) starts[index] + place else matches.next()?.let(rest::get) }
    }
}

/** The index [before] of each block that is still the same. */
private fun findUnchanged(edited: List<List<String>>, before: List<List<String>>): List<Int?> {
    val unused = before.indices.toMutableSet()
    var expected = 0
    return edited.map { block ->
        unused.filter { before[it] == block }.minByOrNull { abs(it - expected) }?.also {
            unused -= it
            expected = it + 1
        }
    }
}
