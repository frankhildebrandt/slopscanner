package io.hildebrandt.slopscanner.page

fun List<Double>.median(): Double = sorted()[size / 2]

fun List<Double>.medianOrNull(): Double? = if (isEmpty()) null else median()
