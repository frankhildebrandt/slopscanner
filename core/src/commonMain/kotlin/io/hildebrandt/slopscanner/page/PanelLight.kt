package io.hildebrandt.slopscanner.page

/** The light falls on every panel of a folded letter at another angle, but never makes one much darker than the next. */
private const val MIN_PANEL_BRIGHTNESS = 0.75f

/** How much more the light may change one color than another one. Old paper and a white table differ more. */
private const val MAX_TINT_CHANGE = 1.07f

/** Whether two colors on either side of a line can both be the same paper, because only the light on it changes there. */
fun isSamePaper(first: Int, second: Int): Boolean {
    val changes = CHANNELS.map { first.channel(it).coerceAtLeast(1).toFloat() / second.channel(it).coerceAtLeast(1) }
    return changes.min() >= MIN_PANEL_BRIGHTNESS && changes.max() <= 1 / MIN_PANEL_BRIGHTNESS &&
        changes.max() <= MAX_TINT_CHANGE * changes.min()
}
