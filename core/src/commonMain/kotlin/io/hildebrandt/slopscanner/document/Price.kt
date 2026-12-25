package io.hildebrandt.slopscanner.document

/** A number with two decimals, but no part of a date like 14.03.26. */
private val PRICE = Regex("""(?<![\d.,])\d+(?:[.,]\d{3})*[.,]\d{2}(?![.,]?\d)|[€$£]""")

internal fun hasPrice(line: String): Boolean = PRICE.containsMatchIn(line)
