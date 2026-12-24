package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.documentTitle
import io.hildebrandt.slopscanner.document.joinPages
import io.hildebrandt.slopscanner.page.PageStyle
import java.io.File
import java.time.Instant

/**
 * One photographed page. The [original] shows it flat and in its own colors. It never changes and identifies
 * the page. [photo] is what it looks like in the current style, [raw] what the camera saw. Older scans do not
 * have that. [markdown] is null until the photo has been read for the first time. The
 * [number] is the one that is printed on the page, if there is any.
 */
data class ScanPage(val original: File, val photo: File, val raw: File?, val markdown: String?, val number: Int?)

/** A saved document of at least one page. The [name] is null until the user gives it one. */
data class Scan(val id: String, val name: String?, val style: PageStyle, val pages: List<ScanPage>) {
    val createdAt: Instant = Instant.ofEpochMilli(id.toLong())

    /** The name or what the text suggests. Null if there is neither. */
    val title: String? = name ?: documentTitle(joinPages(pages.mapNotNull { it.markdown }))
}
