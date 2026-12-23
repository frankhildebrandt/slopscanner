package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs

private const val MIN_SIMILARITY = 0.7

/** Only longer words are distinctive enough to be matched far away from the previous match. */
private const val MIN_LENGTH_FOR_JUMP = 5
private const val MAX_STEP = 6

/** How many words of distance outweigh the difference between an identical and a dissimilar word. */
private const val SIMILARITY_WEIGHT = 200

/**
 * Finds the words of a transcription in the photo. The two may differ in spelling and order, because
 * they come from different recognizers or because the user corrected the text.
 *
 * Returns for each transcribed word the index of the word in the photo, or null if there is none.
 */
fun matchWords(transcription: List<String>, photo: List<String>): List<Int?> {
    val used = BooleanArray(photo.size)
    val normalizedPhoto = photo.map { it.normalized() }
    var expected = 0
    return transcription.map { word ->
        val normalized = word.normalized()
        val match = photo.indices
            .filter { !used[it] && (normalized.length >= MIN_LENGTH_FOR_JUMP || abs(it - expected) <= MAX_STEP) }
            .map { it to similarity(normalized, normalizedPhoto[it]) }
            .filter { (_, similarity) -> similarity >= MIN_SIMILARITY }
            .minByOrNull { (index, similarity) -> (1 - similarity) * SIMILARITY_WEIGHT + abs(index - expected) }
            ?.first
        if (match != null) {
            used[match] = true
            expected = match + 1
        }
        match
    }
}

/** Ignores case and punctuation, unless the word consists of nothing else. */
private fun String.normalized(): String = lowercase().filter { it.isLetterOrDigit() }.ifEmpty { this }

/** 1 for identical words, 0 for entirely different ones. */
private fun similarity(a: String, b: String): Double {
    val longest = maxOf(a.length, b.length)
    val bestPossible = minOf(a.length, b.length).toDouble() / longest
    return if (bestPossible < MIN_SIMILARITY) 0.0 else 1 - editDistance(a, b).toDouble() / longest
}

private fun editDistance(a: String, b: String): Int {
    var previous = IntArray(b.length + 1) { it }
    for (i in a.indices) {
        val current = IntArray(b.length + 1)
        current[0] = i + 1
        for (j in b.indices) {
            val substitution = previous[j] + if (a[i] == b[j]) 0 else 1
            current[j + 1] = minOf(substitution, previous[j + 1] + 1, current[j] + 1)
        }
        previous = current
    }
    return previous[b.length]
}
