package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageLook
import java.io.File

private const val PHOTO_EXTENSION = "jpg"
private const val DETAILS_FILE = "scan.properties"

/** The name of the photo of a new page. Numbers start at 1 and say nothing about the order of the pages. */
fun photoName(number: Int): String = "%04d.%s".format(number, PHOTO_EXTENSION)

/** The unedited photo that a page was made from. */
fun File.rawPhoto(): File = resolveSibling("$nameWithoutExtension.raw.$PHOTO_EXTENSION")

/**
 * The files of one scan: a numbered photo per page, once it has been read a text file of the same name,
 * and the details. Edited copies of a photo are named after their look, like 0001.gray.jpg.
 */
class ScanFolder(private val directory: File) {
    private val detailsFile = File(directory, DETAILS_FILE)

    var details: ScanDetails
        get() = detailsFile.readDetails()
        set(value) = detailsFile.writeDetails(value)

    /** The number for the next new page. */
    val nextNumber: Int get() = (photos().maxOfOrNull { it.nameWithoutExtension.toInt() } ?: 0) + 1

    fun exists(): Boolean = directory.exists()

    /** The clean photos in the order of the pages. Pages without a place in the order come last. */
    fun originals(): List<File> {
        val places = details.order.withIndex().associate { (place, name) -> name to place }
        return photos().sortedWith(compareBy({ places[it.nameWithoutExtension] ?: Int.MAX_VALUE }, { it.name }))
    }

    fun editedPhoto(original: File, look: PageLook): File =
        if (look == PageLook.ORIGINAL) original
        else original.resolveSibling("${original.nameWithoutExtension}.${look.name.lowercase()}.$PHOTO_EXTENSION")

    /**
     * Moves the photos of new pages here. They take the place of the first [replaced] page or else go to
     * the end. Returns where they are now.
     */
    fun add(photos: List<File>, replaced: List<File>): List<File> {
        val pages = originals()
        val added = photos.map { photo ->
            photo.rawPhoto().let { it.renameTo(File(directory, it.name)) }
            File(directory, photo.name).also { photo.renameTo(it) }
        }
        val place = pages.indexOfFirst { it in replaced }.takeIf { it >= 0 } ?: pages.size
        saveOrder(pages.take(place) + added + pages.drop(place))
        replaced.forEach(::remove)
        return added
    }

    fun saveOrder(originals: List<File>) {
        details = details.copy(order = originals.map { it.nameWithoutExtension })
    }

    /** Deletes a page with its text and all edited photos. */
    fun remove(original: File) {
        val name = original.nameWithoutExtension
        directory.listFiles { file -> file.name.substringBefore('.') == name }.orEmpty().forEach { it.delete() }
        details = details.copy(numbers = details.numbers - name)
        saveOrder(originals())
    }

    fun saveText(original: File, markdown: String) {
        if (original.exists()) textFile(original).writeText(markdown)
    }

    fun saveNumber(original: File, number: Int) {
        if (original.exists()) details = details.copy(numbers = details.numbers + (original.nameWithoutExtension to number))
    }

    /** Null if there are no pages. */
    fun load(): Scan? {
        val originals = originals().ifEmpty { return null }
        val details = details
        val pages = originals.map { original ->
            val markdown = textFile(original).takeIf(File::exists)?.readText()
            ScanPage(
                original = original,
                photo = editedPhoto(original, details.style.look),
                raw = original.rawPhoto().takeIf(File::exists),
                markdown = markdown,
                number = details.numbers[original.nameWithoutExtension],
            )
        }
        return Scan(directory.name, details.name, details.style, pages, details.kind)
    }

    private fun photos(): List<File> = directory
        .listFiles { file -> file.extension == PHOTO_EXTENSION && '.' !in file.nameWithoutExtension }
        .orEmpty().toList()

    private fun textFile(original: File) = original.resolveSibling("${original.nameWithoutExtension}.md")
}
