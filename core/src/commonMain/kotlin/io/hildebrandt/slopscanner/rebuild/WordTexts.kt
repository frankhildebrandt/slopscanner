package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.document.endsInSplitWord
import io.hildebrandt.slopscanner.document.joinLines
import io.hildebrandt.slopscanner.document.placeText
import io.hildebrandt.slopscanner.document.plainWords
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word

/**
 * What to print at the place of each word in the photo. That is the current text with all corrections. Words
 * that it leaves out, like the number of the page, keep what has been recognized.
 */
fun textsOfWords(markdown: String, reading: PageReading): Map<Word, String> {
    val split = reading.blocks.flatMap { it.splitWords() }
    val ends = split.associateBy { it.end }
    val starts = split.associateBy { it.start }
    val joined = reading.words.filter { it !in ends }.map { starts[it]?.joined ?: it }
    val placed = placeText(plainWords(markdown), joined, reading.size).groupBy({ it.box }, { it.text })
    return buildMap {
        for (word in joined) put(word, placed[word.box]?.joinToString(" ") ?: word.text)
        for (pair in split) {
            val (start, end) = pair.split(remove(pair.joined) ?: pair.joined.text)
            put(pair.start, start)
            put(pair.end, end)
        }
    }
}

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
