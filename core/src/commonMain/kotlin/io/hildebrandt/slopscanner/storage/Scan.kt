package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.document.documentTitle
import io.hildebrandt.slopscanner.document.joinPages
import io.hildebrandt.slopscanner.document.tagsOf
import io.hildebrandt.slopscanner.document.toLocalDate
import io.hildebrandt.slopscanner.event.EventNotes
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.finding.codeLink
import io.hildebrandt.slopscanner.finding.findAll
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.stay.HotelPlace
import io.hildebrandt.slopscanner.stay.Stay
import io.hildebrandt.slopscanner.stay.findStay
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.Summary
import kotlin.time.Instant
import okio.Path

/** A QR code with its [content] and a [picture] of it that can be scanned again. */
data class SavedCode(val content: String, val picture: Path) {
    /** What the code opens. Null if it holds something else. */
    val link: String? get() = codeLink(content)
}

/**
 * One photographed page. The [original] shows it flat and in its own colors. It never changes and identifies
 * the page. [photo] is what it looks like in the current style, [raw] what the camera saw. Older scans do not
 * have that. [markdown] is null until the photo has been read for the first time. [recognized] is the same text before
 * the user changed it. The [number] is the one that is printed on the page, if there is any. [codes] is null until
 * the photo has been searched for them. The [doubts] are the words of the [recognized] text that may be wrong, counted from 0.
 */
data class ScanPage(
    val original: Path,
    val photo: Path,
    val raw: Path?,
    val markdown: String?,
    val number: Int?,
    val recognized: String? = markdown,
    val codes: List<SavedCode>? = null,
    val doubts: Set<Int> = emptySet(),
) {
    /** Reused while the user types. A page with edited text starts with a fresh value. */
    internal val searchText: String by lazy { searchableText(markdown.orEmpty()) }
}

/**
 * A saved document of at least one page. The [name] and the [chosenTags] are null until the user sets them. If it
 * [followsLines], its pages are warped until everything that looks like a line is straight. The [summary],
 * the [answer] and the [eventNotes] of the language model are null until the user asks for them.
 * The [hotelPlace] is where they want to be reminded of a PIN.
 */
data class Scan(
    val id: String,
    val name: String?,
    val style: PageStyle,
    val pages: List<ScanPage>,
    val chosenTags: Set<DocumentTag>? = null,
    val followsLines: Boolean = false,
    val summary: Summary? = null,
    val answer: Answer? = null,
    val eventNotes: EventNotes? = null,
    val hotelPlace: HotelPlace? = null,
) {
    val createdAt: Instant = Instant.fromEpochMilliseconds(id.toLong())

    private val markdown = joinPages(pages.mapNotNull { it.markdown })

    /** What the user has chosen or else what the text suggests. */
    val tags: Set<DocumentTag> = chosenTags ?: tagsOf(markdown, pages.map { it.number })

    /** The name or what the text suggests. Null if there is neither. */
    val title: String? = name ?: documentTitle(markdown, tags)

    /** Everything in the text and the QR codes that is of use on its own, without repetitions. */
    val findings: List<Finding> by lazy { findAll(markdown) + codes.map { Finding(FindingKind.CODE, it.content, it.link) } }

    /** What the text tells if it is the key card of a hotel. */
    val stay: Stay? by lazy { findStay(markdown, findings, createdAt.toLocalDate()) }

    /** Both pages of an open book have the same ones, because they come from the same photo. */
    private val codes: List<SavedCode> get() = pages.flatMap { it.codes.orEmpty() }.distinctBy { it.content }
}
