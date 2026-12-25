package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import okio.FileSystem
import okio.Path
import okio.SYSTEM

private const val NAME_KEY = "name"
private const val ORDER_KEY = "order"
private const val NUMBERS_KEY = "numbers"
private const val FORMAT_KEY = "format"
private const val LOOK_KEY = "look"

/** From when a scan had one tag at most. Those are read in the same way. */
private const val TAGS_KEY = "kind"

private const val FOLLOWS_LINES_KEY = "followsLines"
private const val SEPARATOR = ","
private const val NUMBER_SEPARATOR = ":"

/**
 * Everything about a scan that its photos and texts do not tell. The [order] lists the names of the pages,
 * [numbers] has the numbers that are printed on them. The [tags] are null until the user chooses them.
 * If it [followsLines], its pages are warped until everything that looks like a line is straight.
 */
data class ScanDetails(
    val name: String? = null,
    val order: List<String> = emptyList(),
    val numbers: Map<String, Int> = emptyMap(),
    val style: PageStyle = PageStyle(),
    val tags: Set<DocumentTag>? = null,
    val followsLines: Boolean = false,
)

fun Path.writeDetails(details: ScanDetails) {
    val properties = buildMap {
        details.name?.let { put(NAME_KEY, it) }
        put(ORDER_KEY, details.order.joinToString(SEPARATOR))
        put(NUMBERS_KEY, details.numbers.entries.joinToString(SEPARATOR) { it.key + NUMBER_SEPARATOR + it.value })
        details.style.format?.let { put(FORMAT_KEY, it.name) }
        put(LOOK_KEY, details.style.look.name)
        details.tags?.let { tags -> put(TAGS_KEY, tags.joinToString(SEPARATOR) { it.name }) }
        if (details.followsLines) put(FOLLOWS_LINES_KEY, true.toString())
    }
    replaceText(properties.toProperties())
}

/** Reads the details. Whatever is missing, unknown or damaged, as in older scans, has its default value. */
fun Path.readDetails(): ScanDetails {
    if (!FileSystem.SYSTEM.exists(this)) return ScanDetails()
    val properties = parseProperties(FileSystem.SYSTEM.read(this) { readUtf8() })
    return ScanDetails(
        name = properties[NAME_KEY],
        order = properties.getList(ORDER_KEY),
        numbers = properties.getList(NUMBERS_KEY).mapNotNull(::parseNumber).toMap(),
        style = PageStyle(
            format = PageFormat.entries.find { it.name == properties[FORMAT_KEY] },
            look = PageLook.entries.find { it.name == properties[LOOK_KEY] } ?: PageLook.ORIGINAL,
        ),
        tags = properties[TAGS_KEY]?.let { DocumentTag.entries.filter { tag -> tag.name in properties.getList(TAGS_KEY) }.toSet() },
        followsLines = properties[FOLLOWS_LINES_KEY].toBoolean(),
    )
}

/** The name of a page and its number. Null if the [entry] is damaged. */
private fun parseNumber(entry: String): Pair<String, Int>? =
    entry.substringAfter(NUMBER_SEPARATOR, missingDelimiterValue = "").toIntOrNull()?.let { entry.substringBefore(NUMBER_SEPARATOR) to it }

private fun Map<String, String>.getList(key: String): List<String> =
    get(key).orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }
