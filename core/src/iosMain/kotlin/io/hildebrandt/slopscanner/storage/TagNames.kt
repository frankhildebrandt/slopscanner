package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.session.DocumentState

/** The names of the tags to choose from. The Swift export of Kotlin 2.5.0 crashes on a list of enum entries. */
val ScanSelection.tagNames: List<String> get() = tags.map { it.name }

val Scan.tagNames: List<String> get() = tags.map { it.name }

val DocumentState.tagNames: List<String> get() = tags.map { it.name }
