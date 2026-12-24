package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageLook
import okio.FileSystem
import okio.Path
import okio.SYSTEM

private const val PHOTO_EXTENSION = "jpg"
private const val DETAILS_FILE = "scan.properties"

/** The name of the photo of a new page. Numbers start at 1 and say nothing about the order of the pages. */
fun photoName(number: Int): String = "${number.toString().padStart(4, '0')}.$PHOTO_EXTENSION"

/** The name of a page, which is also the one of its photo without the extension. */
val Path.pageName: String get() = name.substringBeforeLast('.')

/** The unedited photo that a page was made from. */
fun Path.rawPhoto(): Path = sibling("$pageName.raw.$PHOTO_EXTENSION")

private fun Path.sibling(name: String): Path = checkNotNull(parent) / name

/**
 * The files of one scan: a numbered photo per page, once it has been read a text file of the same name,
 * and the details. Edited copies of a photo are named after their look, like 0001.gray.jpg.
 */
class ScanFolder(private val directory: Path) {
    private val files = FileSystem.SYSTEM
    private val detailsFile = directory / DETAILS_FILE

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
        val pages = originals()
        val added = photos.map { photo ->
            photo.rawPhoto().takeIf(files::exists)?.let { files.atomicMove(it, directory / it.name) }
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

    /** Saves the text of a page and what it was when the app [recognized] it. */
    fun saveText(original: Path, markdown: String, recognized: String) {
        if (!files.exists(original)) return
        files.write(recognizedFile(original)) { writeUtf8(recognized) }
        files.write(textFile(original)) { writeUtf8(markdown) }
    }

    fun saveNumber(original: Path, number: Int) {
        if (files.exists(original)) details = details.copy(numbers = details.numbers + (original.pageName to number))
    }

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
            )
        }
        return Scan(directory.name, details.name, details.style, pages, details.kind, details.followsLines)
    }

    private fun photos(): List<Path> =
        files.listOrNull(directory).orEmpty().filter { it.name.substringAfter('.') == PHOTO_EXTENSION }

    private fun textFile(original: Path) = original.sibling("${original.pageName}.md")

    /** Pages of older scans do not have it. */
    private fun recognizedFile(original: Path) = original.sibling("${original.pageName}.recognized.md")

    private fun Path.readTextOrNull(): String? = takeIf(files::exists)?.let { file -> files.read(file) { readUtf8() } }
}
