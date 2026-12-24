package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.recognition.matchWords

/** Text at a place in the photo. */
data class PlacedText(val text: String, val box: Box)

/**
 * Places every word of the transcription on the photo. Words without a counterpart, which is common
 * for handwriting, share the unused boxes between their neighbours, so no text gets lost.
 */
fun placeText(transcription: List<String>, photo: List<Word>, page: Box): List<PlacedText> {
    if (transcription.isEmpty()) return emptyList()
    if (photo.isEmpty()) return listOf(PlacedText(transcription.joinToString(" "), page))
    return transcription.zip(findPlaces(transcription, photo))
        .chunkedBy { it.second }
        .map { group -> PlacedText(group.joinToString(" ") { it.first }, photo[group.first().second].box) }
}

/** The index of a word in the photo for every word of the transcription. There has to be at least one in the photo. */
fun findPlaces(transcription: List<String>, photo: List<Word>): List<Int> =
    fillGaps(matchWords(transcription, photo.map { it.text }), photo.size) { free, _ -> free }

/**
 * Replaces each run of missing matches by evenly chosen unused indices between the matches around it. If there are more of
 * them than needed, [choose] can leave some out.
 */
fun fillGaps(matches: List<Int?>, photoSize: Int, choose: (free: List<Int>, needed: Int) -> List<Int>): List<Int> {
    val used = matches.filterNotNull().toSet()
    val indices = matches.toMutableList()
    var start = 0
    while (start < indices.size) {
        if (indices[start] != null) {
            start++
            continue
        }
        val end = (start until indices.size).firstOrNull { indices[it] != null } ?: indices.size
        val before = indices.getOrNull(start - 1) ?: -1
        val after = indices.getOrNull(end) ?: photoSize
        val free = (before + 1 until after).filter { it !in used }.let { choose(it, end - start) }.ifEmpty { listOf(before.coerceAtLeast(0)) }
        for (index in start until end) indices[index] = free[(index - start) * free.size / (end - start)]
        start = end
    }
    return indices.map { checkNotNull(it) }
}

/** Groups neighbouring elements with the same key. */
private fun <T, K> List<T>.chunkedBy(key: (T) -> K): List<List<T>> {
    val chunks = mutableListOf<MutableList<T>>()
    for (element in this) {
        val chunk = chunks.lastOrNull()
        if (chunk != null && key(chunk.last()) == key(element)) chunk += element else chunks += mutableListOf(element)
    }
    return chunks
}
