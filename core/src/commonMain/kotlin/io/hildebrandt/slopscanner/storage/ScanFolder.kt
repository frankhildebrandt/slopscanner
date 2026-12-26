package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.event.EventNotes
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.isLossless
import io.hildebrandt.slopscanner.page.openPhoto
import io.hildebrandt.slopscanner.page.saveTo
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.stay.HotelPlace
import io.hildebrandt.slopscanner.stay.parseHotelPlace
import io.hildebrandt.slopscanner.stay.toText
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.Summary
import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** Photos keep this one even if they are not compressed, so that their names stay the same for good. */
private const val PHOTO_EXTENSION = "jpg"
private const val DETAILS_FILE = "scan.properties"
private const val SUMMARY_FILE = "summary.properties"
private const val ANSWER_FILE = "answer.properties"
private const val EVENTS_FILE = "events.properties"
private const val HOTEL_FILE = "hotel.properties"
private const val MARKDOWN_KEY = "markdown"
private const val SOURCE_KEY = "source"
private const val QUESTION_KEY = "question"
private const val LINES_KEY = "lines"

/** Version 0.7.0 and older left the file empty, but they missed tiny codes. */
private const val NO_CODES = "# none\n"

/** The name of the photo of a new page. Numbers start at 1 and say nothing about the order of the pages. */
fun photoName(number: Int): String = "${number.toString().padStart(4, '0')}.$PHOTO_EXTENSION"

/** The name of a page, which is also the one of its photo without the extension. */
val Path.pageName: String get() = name.substringBeforeLast('.')

/** The unedited photo that a page was made from. */
fun Path.rawPhoto(): Path = sibling("$pageName.raw.$PHOTO_EXTENSION")

private fun Path.sibling(name: String): Path = checkNotNull(parent) / name

/** A QR code that has been cut out of a photo. */
class NewCode(val content: String, val picture: Photo)

/**
 * The files of one scan: a numbered photo per page, once it has been read a text file and a list of its codes, both of
 * the same name, the details and maybe a summary, an answer, notes about events and the place of a hotel. Edited copies of a photo are named after their look, like 0001.gray.jpg.
 * The route on a map is also kept here, but only read when the document is open.
 */
class ScanFolder(private val directory: Path) {
    private val files = FileSystem.SYSTEM
    private val detailsFile = directory / DETAILS_FILE
    private val summaryFile = directory / SUMMARY_FILE
    private val answerFile = directory / ANSWER_FILE
    private val eventsFile = directory / EVENTS_FILE
    private val hotelFile = directory / HOTEL_FILE

    var details: ScanDetails
        get() = detailsFile.readDetails()
        set(value) = detailsFile.writeDetails(value)

    /** The number for the next new page. */
    val nextNumber: Int get() = (photos().maxOfOrNull { it.pageName.toInt() } ?: 0) + 1

    fun exists(): Boolean = files.exists(directory)

    /** The clean photos in the order of the pages. Pages without a place in the order come last. */
    fun originals(): List<Path> {
        val places = details.order.withIndex().associate { (place, name) -> name to place }
        return photos().sortedWith(compareBy({ places[it.pageName] ?: Int.MAX_VALUE }, { it.name }))
    }

    fun editedPhoto(original: Path, look: PageLook): Path =
        if (look == PageLook.ORIGINAL) original
        else original.sibling("${original.pageName}.${look.name.lowercase()}.$PHOTO_EXTENSION")

    /**
     * Moves the photos of new pages here. They take the place of the first [replaced] page or else go to
     * the end. Returns where they are now.
     */
    fun add(photos: List<Path>, replaced: List<Path>): List<Path> {
        // An interrupted deletion may have left text, codes, a route or an edited copy under a reused number.
        val numbers = photos.map { it.pageName }.toSet()
        val pages = originals()
        check(pages.none { it.pageName in numbers })
        files.list(directory).filter { it.name.substringBefore('.') in numbers }.forEach(files::delete)

        fun moveCompanion(source: Path) {
            if (files.exists(source)) files.atomicMove(source, directory / source.name)
        }
        val added = photos.map { photo ->
            moveCompanion(photo.rawPhoto())
            moveCompanion(RouteFile(photo).file)
            (directory / photo.name).also { files.atomicMove(photo, it) }
        }
        val place = pages.indexOfFirst { it in replaced }.takeIf { it >= 0 } ?: pages.size
        saveOrder(pages.take(place) + added + pages.drop(place))
        replaced.forEach(::remove)
        return added
    }

    fun saveOrder(originals: List<Path>) {
        details = details.copy(order = originals.map { it.pageName })
    }

    /** Deletes a page with its text and all edited photos. */
    fun remove(original: Path) {
        val name = original.pageName
        files.list(directory).filter { it.name.substringBefore('.') == name }.forEach(files::delete)
        details = details.copy(numbers = details.numbers - name)
        saveOrder(originals())
    }

    /** Saves the text of a page, what it was when the app [recognized] it, and which of those words may be wrong. */
    fun saveText(original: Path, markdown: String, recognized: String, doubts: Set<Int> = emptySet()) {
        if (!files.exists(original)) return
        if (doubts != loadDoubts(original)) doubtsFile(original).replaceText(doubts.joinToString(" "))
        recognizedFile(original).replaceText(recognized)
        textFile(original).replaceText(markdown)
    }

    private fun loadDoubts(original: Path): Set<Int> =
        doubtsFile(original).readTextOrNull().orEmpty().split(' ').mapNotNull { it.toIntOrNull() }.toSet()

    fun saveNumber(original: Path, number: Int) {
        if (files.exists(original)) details = details.copy(numbers = details.numbers + (original.pageName to number))
    }

    /** Saves the codes of a page. An empty list tells that there are none. */
    fun saveCodes(original: Path, codes: List<NewCode>) {
        if (!files.exists(original)) return
        codes.forEachIndexed { index, code -> code.picture.saveTo(codePicture(original, index)) }
        val contents = codes.withIndex().associate { (index, code) -> index.toString() to code.content }
        codesFile(original).replaceText(contents.toProperties().ifEmpty { NO_CODES })
    }

    /** Null if the page has yet to be searched, or if an older version of the app has found nothing. */
    private fun loadCodes(original: Path): List<SavedCode>? = codesFile(original).readTextOrNull()?.ifEmpty { null }?.let { text ->
        parseProperties(text).mapNotNull { (index, content) ->
            val number = index.toIntOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
            SavedCode(content, codePicture(original, number))
        }
    }

    fun saveSummary(summary: Summary) =
        summaryFile.replaceText(mapOf(SOURCE_KEY to summary.source, MARKDOWN_KEY to summary.markdown).toProperties())

    private fun loadSummary(): Summary? {
        val properties = parseProperties(summaryFile.readTextOrNull() ?: return null)
        return Summary(properties[MARKDOWN_KEY] ?: return null, properties[SOURCE_KEY].orEmpty())
    }

    fun saveAnswer(answer: Answer) =
        answerFile.replaceText(mapOf(QUESTION_KEY to answer.question, MARKDOWN_KEY to answer.markdown).toProperties())

    private fun loadAnswer(): Answer? {
        val properties = parseProperties(answerFile.readTextOrNull() ?: return null)
        return Answer(properties[QUESTION_KEY] ?: return null, properties[MARKDOWN_KEY] ?: return null)
    }

    fun saveEventNotes(notes: EventNotes) =
        eventsFile.replaceText(mapOf(SOURCE_KEY to notes.source, LINES_KEY to notes.lines).toProperties())

    private fun loadEventNotes(): EventNotes? {
        val properties = parseProperties(eventsFile.readTextOrNull() ?: return null)
        return EventNotes(properties[LINES_KEY] ?: return null, properties[SOURCE_KEY] ?: return null)
    }

    /** Null forgets where the hotel is. */
    fun saveHotelPlace(place: HotelPlace?) = if (place == null) files.delete(hotelFile) else hotelFile.replaceText(place.toText())

    fun measure(): ScanSize {
        val content = files.listOrNull(directory).orEmpty()
        return ScanSize(directory.name, content.sumOf { files.metadataOrNull(it)?.size ?: 0 }, content.any { it.isLosslessPhoto() })
    }

    /** Compresses one photo after another. If the app is ended meanwhile, the others can still be compressed later. */
    fun compress() = files.list(directory).filter { it.isLosslessPhoto() }.forEach { photo ->
        openPhoto(photo).saveTo(photo.newVersion)
        files.atomicMove(photo.newVersion, photo)
    }

    private fun Path.isLosslessPhoto(): Boolean = name.endsWith(".$PHOTO_EXTENSION") && isLossless()

    /** Null if there are no pages. */
    fun load(): Scan? {
        val originals = originals().ifEmpty { return null }
        val details = details
        val pages = originals.map { original ->
            val markdown = textFile(original).readTextOrNull()
            ScanPage(
                original = original,
                photo = editedPhoto(original, details.style.look),
                raw = original.rawPhoto().takeIf(files::exists),
                markdown = markdown,
                number = details.numbers[original.pageName],
                recognized = recognizedFile(original).readTextOrNull() ?: markdown,
                codes = loadCodes(original),
                doubts = loadDoubts(original),
            )
        }
        return Scan(
            directory.name, details.name, details.style, pages, details.tags, details.followsLines, loadSummary(), loadAnswer(), loadEventNotes(),
            hotelFile.readTextOrNull()?.let(::parseHotelPlace),
        )
    }

    private fun photos(): List<Path> =
        files.listOrNull(directory).orEmpty().filter {
            it.name.substringAfter('.') == PHOTO_EXTENSION && it.pageName.toIntOrNull() in 1 until Int.MAX_VALUE
        }

    private fun textFile(original: Path) = original.sibling("${original.pageName}.md")

    /** Pages of older scans do not have it. */
    private fun recognizedFile(original: Path) = original.sibling("${original.pageName}.recognized.md")

    /** Most pages do not have it. */
    private fun doubtsFile(original: Path) = original.sibling("${original.pageName}.doubts.txt")

    private fun codesFile(original: Path) = original.sibling("${original.pageName}.codes.properties")

    private fun codePicture(original: Path, index: Int) = original.sibling("${original.pageName}.code$index.$PHOTO_EXTENSION")

    private fun Path.readTextOrNull(): String? = takeIf(files::exists)?.let { file -> files.read(file) { readUtf8() } }
}
