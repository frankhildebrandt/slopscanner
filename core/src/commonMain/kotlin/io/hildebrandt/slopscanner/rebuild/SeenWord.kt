package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Word

/** The width of a shorter word is not exact enough to tell its size or its font. */
const val MIN_LETTERS = 4

/** A word to be printed, as it looks in the photo. */
class SeenWord(val word: Word, val text: String, val ink: WordInk) {
    val isLong: Boolean get() = text.length >= MIN_LETTERS

    /** What the recognizer has found together with the letters that it has cut off. */
    val place: Box
        get() = Box(
            minOf(word.box.left, ink.box.left), minOf(word.box.top, ink.box.top),
            maxOf(word.box.right, ink.box.right), maxOf(word.box.bottom, ink.box.bottom),
        )
}
