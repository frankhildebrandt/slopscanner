package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentTag

/** The scans the user wants to see. The [tags] are those that all scans have, [tag] is the only one that is shown. */
class ScanSelection(val tags: List<DocumentTag>, val tag: DocumentTag?, val matches: List<ScanMatch>)

/** Finds the scans with a [tag] that fit the [query]. A tag that no scan has any more is ignored. */
fun List<Scan>.select(tag: DocumentTag?, query: String): ScanSelection {
    val tags = flatMap { it.tags }.distinct().sorted()
    val shownTag = tag?.takeIf { it in tags }
    return ScanSelection(tags, shownTag, filter { shownTag == null || shownTag in it.tags }.search(query))
}
