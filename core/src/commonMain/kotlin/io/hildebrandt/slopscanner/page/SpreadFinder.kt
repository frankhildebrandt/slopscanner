package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine

/** The width of an open book divided by its height. */
private val SPREAD_RATIOS = 1.05..1.9

/** How far the fold may lean to one side from top to bottom, as shares of the height. An upright one comes first. */
private val SLANTS = (0..20).flatMap { listOf(it / 100f, -it / 100f) }.distinct()

/**
 * Finds the fold between two pages of an open book. A sheet with two columns of text also has a gap in its
 * middle, so there must be a shadow too or two page numbers that follow each other. Returns null if there
 * is no fold.
 */
fun findFold(photo: Pixels, lines: List<TextLine>): Fold? {
    if (photo.width.toDouble() / photo.height !in SPREAD_RATIOS) return null
    val views = SLANTS.map { SlantedView(photo, lines, it) }
    return views.findShadow() ?: views.widest().takeIf { it.hasFollowingNumbers() }?.middle
}

/** The most likely fold of a photo that is known to show two pages. Upright in the middle if nothing hints at it. */
fun suggestFold(photo: Pixels, lines: List<TextLine>): Fold {
    val views = SLANTS.map { SlantedView(photo, lines, it) }
    return views.findShadow() ?: views.widest().middle ?: Fold(0.5f, 0.5f)
}

/** The fold in the clearest shadow of all slants. */
private fun List<SlantedView>.findShadow(): Fold? =
    mapNotNull { view -> view.findShadow()?.let { view to it } }
        .maxByOrNull { (_, shadow) -> shadow.clarity }
        ?.let { (view, shadow) -> view.foldAt(shadow.x) }

/** The slant with the most space between the texts. */
private fun List<SlantedView>.widest(): SlantedView = maxBy { view -> view.gap?.width ?: 0 }
