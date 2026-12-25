package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.recognition.matchWords

/**
 * The words of a text that the recognizer was not sure about in the [photo], as their indices among all of its words. A
 * punctuation mark on its own is not worth a look.
 */
fun findDoubts(markdown: String, photo: List<Word>): Set<Int> {
    if (photo.all { it.isSure }) return emptySet()
    val seen = photo.withoutSplitWords()
    val matches = matchWords(wordsOfBlocks(markdown).flatten(), seen.map { it.text })
    return matches.indices.filter { index -> matches[index]?.let { seen[it].isInDoubt } == true }.toSet()
}

private val Word.isInDoubt: Boolean get() = !isSure && text.any { it.isLetterOrDigit() }

/** Puts words together that are broken at the end of a line, like in the text. */
private fun List<Word>.withoutSplitWords(): List<Word> = fold(mutableListOf()) { words, next ->
    val last = words.lastOrNull()
    val joined = last?.takeIf { endsInSplitWord(it.text) }?.let { joinLines(it.text, next.text) }
    if (last == null || joined == null || ' ' in joined) words += next
    else words[words.lastIndex] = last.copy(text = joined, isSure = last.isSure && next.isSure)
    words
}

/**
 * Finds the [doubts] about a text in what the user has made of it. The keys are the indices of the words in the [edited]
 * text, the values those [before]. A word that has been changed is not in doubt any more.
 */
fun remainingDoubts(before: String, edited: String, doubts: Set<Int>): Map<Int, Int> {
    if (doubts.isEmpty() || before == edited) return doubts.associateWith { it }
    val (oldBlocks, newBlocks) = wordsOfBlocks(before) to wordsOfBlocks(edited)
    val (oldWords, newWords) = oldBlocks.flatten() to newBlocks.flatten()
    val places = findInOrder(newBlocks, oldBlocks)
    return buildMap {
        places.forEachIndexed { index, place -> if (place != null && place in doubts && newWords[index] == oldWords[place]) put(index, place) }
    }
}
