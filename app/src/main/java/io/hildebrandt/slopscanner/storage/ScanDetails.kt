package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import java.io.File
import java.util.Properties

private const val NAME_KEY = "name"
private const val ORDER_KEY = "order"
private const val FORMAT_KEY = "format"
private const val LOOK_KEY = "look"
private const val ORDER_SEPARATOR = ","

/** Everything about a scan that its photos and texts do not tell. The [order] lists the names of the pages. */
data class ScanDetails(
    val name: String? = null,
    val order: List<String> = emptyList(),
    val style: PageStyle = PageStyle(),
)

fun File.writeDetails(details: ScanDetails) {
    val properties = Properties().apply {
        details.name?.let { setProperty(NAME_KEY, it) }
        setProperty(ORDER_KEY, details.order.joinToString(ORDER_SEPARATOR))
        details.style.format?.let { setProperty(FORMAT_KEY, it.name) }
        setProperty(LOOK_KEY, details.style.look.name)
    }
    writer().use { properties.store(it, null) }
}

/** Reads the details. Whatever is missing or unknown, as in older scans, has its default value. */
fun File.readDetails(): ScanDetails {
    if (!exists()) return ScanDetails()
    val properties = Properties().apply { reader().use { load(it) } }
    return ScanDetails(
        name = properties.getProperty(NAME_KEY),
        order = properties.getProperty(ORDER_KEY).orEmpty().split(ORDER_SEPARATOR).filter { it.isNotEmpty() },
        style = PageStyle(
            format = PageFormat.entries.find { it.name == properties.getProperty(FORMAT_KEY) },
            look = PageLook.entries.find { it.name == properties.getProperty(LOOK_KEY) } ?: PageLook.ORIGINAL,
        ),
    )
}
