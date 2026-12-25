package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.width
import kotlin.math.abs

/** Vision scales a photo down. It is read in several bands, or else it would miss small print and single digits. */
private const val BANDS = 3

/** How far a band reaches into its neighbours, as a share of the photo, so that no line is cut. */
private const val OVERLAP = 0.06

/** How far text may be tilted before the photo is taken to lie on its side, in degrees. */
private const val MAX_TILT = 45

/**
 * Uses the text recognition of the system. It claims to be sure even when it is wrong. That is why a word counts as
 * uncertain if the whole photo and the band read it differently.
 */
class VisionTextLocator : TextLocator {
    private val recognizer = VisionRecognizer()

    override suspend fun locate(photo: Photo): PageReading {
        val whole = recognizer.recognize(photo.pixels)
        val angle = whole.usualAngle()
        val seen = if (whole.isEmpty() || abs(angle) > MAX_TILT) whole else photo.pixels.recognizeInBands().compareWith(whole)
        val lines = seen.map { TextLine(it.words.joinAmount(), it.box.run { (top + bottom) / 2 }, it.height) }
        return PageReading(Box(0, 0, photo.width, photo.height), findBlocks(lines), seen.usualConfidence(), angle)
    }

    /** On the whole photo, small print may be missing. That says nothing about how it was read in a band. */
    private fun List<SeenLine>.compareWith(other: List<SeenLine>): List<SeenLine> {
        val others = other.flatMap { it.words }
        return map { line ->
            line.copy(words = line.words.map { word ->
                val same = others.filter { word.box.isRepetitionOf(it.box) }.map { it.text }
                word.copy(isSure = same.isEmpty() || agrees(word.text, same))
            })
        }
    }

    private fun Pixels.recognizeInBands(): List<SeenLine> {
        val overlap = (height * OVERLAP).toInt()
        val lines = (0 until BANDS).flatMap { band ->
            val core = height * band / BANDS until height * (band + 1) / BANDS
            val top = (core.first - overlap).coerceAtLeast(0)
            val bottom = (core.last + 1 + overlap).coerceAtMost(height)
            recognizer.recognize(rows(top, bottom)).map { it.movedDown(top) }.filter { it.isWithin(core, tolerance = overlap / 4) }
        }
        return lines.withoutRepetitions()
    }

    private fun Pixels.rows(top: Int, bottom: Int) = Pixels(width, bottom - top, colors.copyOfRange(top * width, bottom * width))

    private fun SeenLine.isWithin(rows: IntRange, tolerance: Int) = (box.top + box.bottom) / 2 in rows.first - tolerance..rows.last + tolerance

    /** Neighbouring bands may both have found a line that lies between them. */
    private fun List<SeenLine>.withoutRepetitions(): List<SeenLine> {
        val known = mutableListOf<Box>()
        return mapNotNull { line ->
            val words = line.words.filter { word -> known.none { word.box.isRepetitionOf(it) } }
            known += words.map { it.box }
            if (words.isEmpty()) null else line.copy(words = words)
        }
    }

    private fun Box.isRepetitionOf(other: Box) = (left + right) / 2 in other.left..other.right && (top + bottom) / 2 in other.top..other.bottom

    /** Long lines count more than short ones. */
    private fun List<SeenLine>.usualAngle(): Float =
        flatMap { line -> List(line.length) { line.angle } }.sorted().let { it.getOrElse(it.size / 2) { 0f } }

    private fun List<SeenLine>.usualConfidence(): Float =
        if (isEmpty()) 0f else sumOf { it.confidence.toDouble() * it.length }.toFloat() / sumOf { it.length }
}
