package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentKind

/** The scans the user wants to see. The [kinds] are those that all scans have, [kind] is the only one that is shown. */
class ScanSelection(val kinds: List<DocumentKind>, val kind: DocumentKind?, val matches: List<ScanMatch>)

/** Finds the scans of a [kind] that fit the [query]. A kind that no scan has any more is ignored. */
fun List<Scan>.select(kind: DocumentKind?, query: String): ScanSelection {
    val kinds = map { it.kind }.distinct().filter { it != DocumentKind.OTHER }.sorted()
    val shownKind = kind?.takeIf { it in kinds }
    return ScanSelection(kinds, shownKind, filter { shownKind == null || it.kind == shownKind }.search(query))
}
