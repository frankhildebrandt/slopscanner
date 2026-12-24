package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.document.editedWords
import io.hildebrandt.slopscanner.document.endsInSplitWord
import io.hildebrandt.slopscanner.document.findPlaces
import io.hildebrandt.slopscanner.document.joinLines
import io.hildebrandt.slopscanner.document.wordsOfBlocks
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word

/**
 * What to print at the place of each word in the photo: the text with all corrections. The app has left some words out
 * of what it has [recognized], like the number of the page. They stay. What the user has deleted since then is empty.
 */
fun textsOfWords(markdown: String, recognized: String, reading: PageReading): Map<Word, String> {
    val split = reading.blocks.flatMap { it.splitWords() }
    val ends = split.associateBy { it.end }
    val starts = split.associateBy { it.start }
    val joined = reading.words.filter { it !in ends }.map { starts[it]?.joined ?: it }
    val placed = placeEdited(markdown, recognized, joined)
    val texts = buildMap {
        for (word in joined) put(word, placed[word] ?: word.text)
        for (pair in split) {
            val (start, end) = pair.split(remove(pair.joined) ?: pair.joined.text)
            put(pair.start, start)
            put(pair.end, end)
        }
    }
    val leftOut = joined.filter { it !in placed }.toSet()
    return texts + reading.blocks.flatten().filter { it.isDeleted(texts, leftOut) }.flatMap { it.words }.associateWith { "" }
}

/** The text at the place of each word, except for those that have been left out. */
private fun placeEdited(markdown: String, recognized: String, photo: List<Word>): Map<Word, String> {
    if (photo.isEmpty()) return emptyMap()
    val before = wordsOfBlocks(recognized)
    return findPlaces(before.flatten(), photo)
        .zip(editedWords(before, wordsOfBlocks(markdown)))
        .groupBy({ photo[it.first] }, { it.second })
        .mapValues { (_, texts) -> texts.filter { it.isNotEmpty() }.joinToString(" ") }
}

/** The number of a list item has been left out of the text, but goes together with it. */
private fun TextLine.isDeleted(texts: Map<Word, String>, leftOut: Set<Word>): Boolean =
    words.filter { it !in leftOut }.let { others -> others.isNotEmpty() && others.all { texts.getValue(it).isEmpty() } }

/** A word that is broken at the end of a line. */
private class SplitWord(val start: Word, val end: Word) {
    val joined = Word(joinLines(start.text, end.text), start.box)

    /** Breaks the [text] at the same place. */
    fun split(text: String): Pair<String, String> {
        val place = (text.length - end.text.length).coerceIn(0, text.length)
        val first = text.take(place)
        return (if (first.isEmpty() || first.endsWith("-")) first else "$first-") to text.drop(place)
    }
}

private fun List<TextLine>.splitWords(): List<SplitWord> = zipWithNext { line, next -> SplitWord(line.words.last(), next.words.first()) }
    .filter { endsInSplitWord(it.start.text) && ' ' !in it.joined.text }

/** The smallest box around a word and its surroundings, which grows by a [share] of its height. */
fun Box.grown(share: Double): Box {
    val margin = (height * share).toInt().coerceAtLeast(1)
    return Box(left - margin, top - margin, right + margin, bottom + margin)
}
