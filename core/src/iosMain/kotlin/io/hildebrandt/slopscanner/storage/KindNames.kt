package io.hildebrandt.slopscanner.storage

/** The names of the kinds to choose from. The Swift export of Kotlin 2.5.0 crashes on a list of enum entries. */
val ScanSelection.kindNames: List<String> get() = kinds.map { it.name }
