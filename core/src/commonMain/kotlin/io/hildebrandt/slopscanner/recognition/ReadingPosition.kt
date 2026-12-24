package io.hildebrandt.slopscanner.recognition

/** A single word may have been found elsewhere on the page, so several of them decide. */
private const val DECIDING_WORDS = 3

/**
 * How far down the photo the end of an unfinished [transcription] is, from 0 at the top to 1 at the bottom.
 * Null as long as none of its words can be found, which may be so to the end in handwriting.
 */
fun findReadingPosition(transcription: List<String>, photo: PageReading): Float? {
    val bottoms = matchWords(transcription, photo.words.map { it.text })
        .filterNotNull()
        .takeLast(DECIDING_WORDS)
        .map { photo.words[it].box.bottom }
        .sorted()
    return bottoms.getOrNull(bottoms.size / 2)?.let { it.toFloat() / photo.size.height }
}
