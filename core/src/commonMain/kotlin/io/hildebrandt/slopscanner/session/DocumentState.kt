package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.contact.Contact
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.document.PageLabel
import io.hildebrandt.slopscanner.document.documentTitle
import io.hildebrandt.slopscanner.document.joinPages
import io.hildebrandt.slopscanner.document.tagsOf
import io.hildebrandt.slopscanner.document.remainingDoubts
import io.hildebrandt.slopscanner.document.renderPages
import io.hildebrandt.slopscanner.document.wordsOfBlocks
import io.hildebrandt.slopscanner.event.Event
import io.hildebrandt.slopscanner.event.EventNotes
import io.hildebrandt.slopscanner.event.findEvents
import io.hildebrandt.slopscanner.event.readEvents
import io.hildebrandt.slopscanner.event.with
import io.hildebrandt.slopscanner.event.withoutPins
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.PinNumbers
import io.hildebrandt.slopscanner.finding.findAll
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.recognition.LinePlace
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.stay.Stay
import io.hildebrandt.slopscanner.stay.findStay
import io.hildebrandt.slopscanner.storage.ImportProgress
import io.hildebrandt.slopscanner.storage.SavedCode
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.Summary
import io.hildebrandt.slopscanner.summary.WritingProgress
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import okio.Path

/** What the app is currently doing. Pages are counted from 0. */
sealed interface Activity {
    data object Idle : Activity
    data class ReadingFast(val page: Int = 0) : Activity

    /**
     * [text] grows while the language model writes. It is empty while the model is still starting. The
     * [position] is where in the photo it ends, from 0 at the top to 1 at the bottom, or null if unknown.
     */
    data class ReadingAccurately(val page: Int, val text: String = "", val position: Float? = null) : Activity

    /** Photos are being turned into new pages. */
    data class Importing(val progress: ImportProgress) : Activity

    data class CreatingPdf(val page: Int) : Activity

    /** The language model writes a summary. */
    data class Summarizing(val progress: WritingProgress = WritingProgress()) : Activity

    /** The language model answers a question. */
    data class Answering(val progress: WritingProgress = WritingProgress()) : Activity

    /** The language model looks for events. */
    data class FindingEvents(val progress: WritingProgress = WritingProgress()) : Activity
}

/** Something the user should be told once. If it [canUndo], it is about what the app did on its own. */
enum class Notice(val canUndo: Boolean) {
    READ_FAILED(false), READ_PARTLY(true), TRUNCATED(true), READ_AGAIN(true), IMPORT_FAILED(false), SPREADS_SPLIT(true), SAVE_FAILED(false), SUMMARY_FAILED(false),
    ANSWER_FAILED(false), EVENTS_FAILED(false)
}

/**
 * A page and its text. The [original] identifies it, [raw] is the photo it was made from, [number] is what is
 * printed on it. [recognized] is the text before the user changed it. [isUncertain] is true if the fast reading probably got it wrong. The [newLines] of text have just
 * been found in the photo. The [doubts] are the words of the [recognized] text that may be wrong, counted from 0. The [route]
 * is the one that was found last on the map that the page shows.
 */
data class DocumentPage(
    val original: Path,
    val photo: Path,
    val raw: Path?,
    val markdown: String,
    val number: Int? = null,
    val isUncertain: Boolean = false,
    val newLines: List<LinePlace> = emptyList(),
    val recognized: String = markdown,
    val codes: List<SavedCode> = emptyList(),
    val doubts: Set<Int> = emptySet(),
    val route: FoundRoute? = null,
) {
    /** The photo as it was taken. Older scans have only kept the page. */
    val uncut: Path get() = raw ?: original

    /** Whether the user has changed the text, which is lost if the page is read again. */
    val isCorrected: Boolean get() = markdown != recognized

    /** A correction takes precedence over an automatic suggestion to read the page again. */
    val needsAccurateReading: Boolean get() = isUncertain && !isCorrected

    /** The words that are still in doubt, and which ones they were in the recognized text. */
    val doubtfulWords: Map<Int, Int> by lazy { remainingDoubts(recognized, markdown, doubts) }

    /** The same for each block that has any. */
    val doubtfulBlocks: Map<Int, Map<Int, Int>> by lazy {
        if (doubtfulWords.isEmpty()) return@lazy emptyMap()
        val blockOfWord = wordsOfBlocks(markdown).flatMapIndexed { block, words -> words.map { block } }
        doubtfulWords.entries.groupBy({ blockOfWord[it.key] }, { it.toPair() }).mapValues { it.value.toMap() }
    }
}

/**
 * The [name] and the [chosenTags] are null until the user sets them. If it [followsLines], even crumpled pages get flat.
 * The [summary], the [answer] to the last question and the [eventNotes] are null until they have been written for the first time.
 */
data class DocumentState(
    val name: String? = null,
    val chosenTags: Set<DocumentTag>? = null,
    val pages: List<DocumentPage> = emptyList(),
    val style: PageStyle = PageStyle(),
    val followsLines: Boolean = false,
    val summary: Summary? = null,
    val answer: Answer? = null,
    val eventNotes: EventNotes? = null,
    val createdAt: Instant = Instant.fromEpochMilliseconds(0),
    val activity: Activity = Activity.ReadingFast(),
    private val actionNotice: Notice? = null,
    private val saveFailed: Boolean = false,
) {
    /** A write can fail before or after a model run finishes. Show the failure first, then offer undo. */
    val notice: Notice? get() = if (saveFailed) Notice.SAVE_FAILED else actionNotice

    /** The text of the whole document. */
    val markdown: String by lazy { joinPages(pages.map { it.markdown }) }

    /** What the user has chosen or else what the text suggests. */
    val tags: Set<DocumentTag> by lazy { chosenTags ?: tagsOf(markdown, pages.map { it.number }) }

    /** The name or what the text suggests. Null if there is neither. */
    val title: String? by lazy { name ?: documentTitle(markdown, tags) }

    /** What can be typed in, called, written to, opened or visited. */
    val findings: List<Finding> by lazy { findAll(markdown) }

    /** What the text tells if it is the key card of a hotel. */
    val stay: Stay? by lazy { findStay(markdown, findings, scannedAt.date) }

    /** When the document was scanned, by the clock of this device. */
    internal val scannedAt: LocalDateTime get() = createdAt.toLocalDateTime(TimeZoneContext.System.currentTimeZone())

    /** Whether the language model has already looked for events in exactly this text. */
    val hasEventNotes: Boolean get() = eventNotes?.isOf(markdown) == true

    /** What took place or was due after the document was scanned, in this order. Notes about another text do not count. */
    val events: List<Event> by lazy {
        val found = findEvents(markdown, title, scannedAt)
        val events = eventNotes?.takeIf { hasEventNotes }?.let { readEvents(it, markdown, scannedAt).with(found) } ?: found
        if (events.isEmpty()) return@lazy events
        val pins = PinNumbers(findings)
        events.map { it.withoutPins(pins) }
    }

    /** Whose business cards were scanned, ready to be added to the contacts on the device. */
    val contacts: List<Contact> by lazy { contactsOf(pages, tags) }

    /** The QR codes of all pages. Both pages of an open book have the same ones, because they come from the same photo. */
    val codes: List<SavedCode> by lazy { pages.flatMap { it.codes }.distinctBy { it.content } }

    /** Whether the summary was written for another text or in another [language], given by its English name. */
    fun isSummaryOutdated(language: String): Boolean = summary?.isOf(markdown, language) == false

    /** Everything that the user should compare with the photo, in reading order. */
    val doubtfulPlaces: List<BlockPlace> by lazy {
        pages.flatMapIndexed { index, page -> page.doubtfulBlocks.keys.sorted().map { BlockPlace(index, it) } }
    }

    /** What to look at next. Null if there is nothing after this [place]. */
    fun nextDoubtfulPlace(place: BlockPlace): BlockPlace? = doubtfulPlaces.firstOrNull { it > place }

    /** The paper for a newly formatted document. */
    val paperFormat: PageFormat get() = style.format ?: PageFormat.A4

    /** Whether at least one page can be made once more from its photo. */
    val canRemakePages: Boolean get() = pages.any { it.raw != null }

    val isIdle: Boolean get() = activity == Activity.Idle

    /** Whether the language model is at work, which can be stopped. */
    val usesModel: Boolean get() = activity is Activity.ReadingAccurately || activity is Activity.Summarizing || activity is Activity.Answering ||
        activity is Activity.FindingEvents

    /** How far the language model has read the page with this [index], if it is reading that one. */
    fun readingPosition(index: Int): Float? =
        (activity as? Activity.ReadingAccurately)?.takeIf { it.page == index }?.position

    /**
     * The page to show if the one at this [index] was open, which may be gone by now. Nobody knows that before the
     * pages have been loaded.
     */
    fun openPage(index: Int): Int = if (pages.isEmpty()) index else index.coerceAtMost(pages.lastIndex)

    fun withPage(original: Path, change: (DocumentPage) -> DocumentPage): DocumentState =
        copy(pages = pages.map { if (it.original == original) change(it) else it })

    fun withPageMoved(from: Int, to: Int): DocumentState =
        copy(pages = pages.toMutableList().apply { add(to, removeAt(from)) })
}

/** Renders the text of all pages to read on the screen and marks what is in doubt. */
fun renderText(state: DocumentState, label: (Int) -> PageLabel): String =
    renderPages(state.pages.map { it.markdown }, { page, word -> word in state.pages[page].doubtfulWords }, label)
