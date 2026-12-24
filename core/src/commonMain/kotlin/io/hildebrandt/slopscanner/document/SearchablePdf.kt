package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.page.Sheet
import kotlin.math.abs
import kotlin.math.roundToLong
import okio.Buffer

/** All characters of Courier are equally wide, so a text can be fitted into its box without font metrics. */
private const val CHARACTER_WIDTH = 0.6
private const val DESCENT = 0.2

private const val FIRST_CODE = 33
private const val LAST_CODE = 255
private const val MAX_MAPPINGS_PER_BLOCK = 100

private const val FIRST_PAGE_OBJECT = 5
private const val OBJECTS_PER_PAGE = 3

/** A photo as JPEG file and its size in pixels. */
class JpegPhoto(val bytes: ByteArray, val width: Int, val height: Int)

/** A [sheet] with a photo and the text that belongs on top of it. */
class PdfPage(val photo: JpegPhoto, val sheet: Sheet, val texts: List<PlacedText>) {
    private val scaleX = sheet.photoWidth / photo.width
    private val scaleY = sheet.photoHeight / photo.height

    /** Draws the photo and stretches each text to its box. The space at the end keeps words apart when copied. */
    fun content(encode: (String) -> String): String = buildString {
        val bottom = sheet.height - sheet.top - sheet.photoHeight
        val size = "${number(sheet.photoWidth)} 0 0 ${number(sheet.photoHeight)}"
        appendLine("q $size ${number(sheet.left)} ${number(bottom)} cm /Photo Do Q")
        appendLine("BT 3 Tr")
        texts.forEach { appendLine("${placement(it)} Tm <${encode(it.text + " ")}> Tj") }
        appendLine("ET")
    }

    private fun placement(placed: PlacedText): String {
        val size = placed.box.height * scaleY
        val naturalWidth = placed.text.symbols().size * CHARACTER_WIDTH * size
        val stretch = 100 * placed.box.width * scaleX / naturalWidth
        val x = sheet.left + placed.box.left * scaleX
        val y = sheet.height - sheet.top - (placed.box.bottom - placed.box.height * DESCENT) * scaleY
        return "/Text ${number(size)} Tf ${number(stretch)} Tz 1 0 0 1 ${number(x)} ${number(y)}"
    }
}

/** Writes a PDF that looks like the photos and has their text invisibly on top for search and copy. */
class SearchablePdf(private val pages: List<PdfPage>) {
    /** European documents have fewer different characters than a simple font has codes. Any others are left out. */
    private val codes: Map<String, Int> = pages.flatMap { it.texts }
        .flatMap { it.text.symbols() }
        .plus(" ")
        .distinct()
        .take(LAST_CODE - FIRST_CODE + 1)
        .withIndex()
        .associate { (index, symbol) -> symbol to FIRST_CODE + index }

    fun write(): ByteArray = PdfFile().apply {
        val pageNumbers = pages.indices.map { FIRST_PAGE_OBJECT + it * OBJECTS_PER_PAGE }
        add("<< /Type /Catalog /Pages 2 0 R >>")
        add("<< /Type /Pages /Kids [${pageNumbers.joinToString(" ") { "$it 0 R" }}] /Count ${pages.size} >>")
        add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /ToUnicode 4 0 R >>")
        addStream("", characterMap().encodeToByteArray())
        pages.zip(pageNumbers).forEach { (page, number) -> addPage(page, number) }
    }.finish()

    /** Adds the page itself, its content and its photo, which are numbered in this order. */
    private fun PdfFile.addPage(page: PdfPage, number: Int) {
        add(
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${number(page.sheet.width)} ${number(page.sheet.height)}] " +
                "/Contents ${number + 1} 0 R " +
                "/Resources << /XObject << /Photo ${number + 2} 0 R >> /Font << /Text 3 0 R >> >> >>",
        )
        addStream("", page.content(::encode).encodeToByteArray())
        addStream(
            "/Type /XObject /Subtype /Image /Width ${page.photo.width} /Height ${page.photo.height} " +
                "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode",
            page.photo.bytes,
        )
    }

    private fun encode(text: String): String =
        text.symbols().mapNotNull { codes[it] }.joinToString("") { it.hex(2) }

    /** Tells the reader which character each code stands for. */
    private fun characterMap() = buildString {
        appendLine("/CIDInit /ProcSet findresource begin 12 dict begin begincmap")
        appendLine("/CMapName /Text def /CMapType 2 def")
        appendLine("1 begincodespacerange <00> <FF> endcodespacerange")
        for (block in codes.entries.chunked(MAX_MAPPINGS_PER_BLOCK)) {
            appendLine("${block.size} beginbfchar")
            block.forEach { (symbol, code) -> appendLine("<${code.hex(2)}> <${symbol.utf16()}>") }
            appendLine("endbfchar")
        }
        appendLine("endcmap CMapName currentdict /CMap defineresource pop end end")
    }

    private fun String.utf16(): String = map { it.code.hex(4) }.joinToString("")
}

/** The characters of a text. Some of them, like an emoji, take two places in it. */
private fun String.symbols(): List<String> = buildList {
    for (char in this@symbols) if (char.isLowSurrogate() && isNotEmpty()) add(removeLast() + char) else add(char.toString())
}

private fun Int.hex(digits: Int): String = toString(16).uppercase().padStart(digits, '0')

/** Two decimal places are far more exact than any printer. */
private fun number(value: Double): String {
    val hundredths = (abs(value) * 100).roundToLong()
    val sign = if (value < 0 && hundredths > 0) "-" else ""
    return "$sign${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
}

/** Collects numbered PDF objects and remembers where they start for the table at the end of the file. */
private class PdfFile {
    private val output = Buffer()
    private val offsets = mutableListOf<Long>()

    init {
        print("%PDF-1.4\n")
    }

    fun add(content: String) {
        offsets += output.size
        print("${offsets.size} 0 obj\n$content\nendobj\n")
    }

    fun addStream(attributes: String, content: ByteArray) {
        offsets += output.size
        print("${offsets.size} 0 obj\n<< $attributes /Length ${content.size} >>\nstream\n")
        output.write(content)
        print("\nendstream\nendobj\n")
    }

    fun finish(): ByteArray {
        val tableOffset = output.size
        print("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { print("${it.toString().padStart(10, '0')} 00000 n \n") }
        print("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$tableOffset\n%%EOF\n")
        return output.readByteArray()
    }

    private fun print(text: String) {
        output.writeUtf8(text)
    }
}
