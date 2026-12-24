package io.hildebrandt.slopscanner.page

/** The middle value, or the mean of the two in the middle. */
fun List<Double>.median(): Double = sorted().let { (it[(size - 1) / 2] + it[size / 2]) / 2 }

fun List<Double>.medianOrNull(): Double? = if (isEmpty()) null else median()
