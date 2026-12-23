package io.hildebrandt.slopscanner.page

import java.io.File
import java.util.Properties

private const val FORMAT_KEY = "format"
private const val LOOK_KEY = "look"

/** How the pages of a document look. The [format] is null if the pages just keep their own shape. */
data class PageStyle(val format: PageFormat? = null, val look: PageLook = PageLook.ORIGINAL)

fun File.writeStyle(style: PageStyle) {
    val properties = Properties().apply {
        style.format?.let { setProperty(FORMAT_KEY, it.name) }
        setProperty(LOOK_KEY, style.look.name)
    }
    writer().use { properties.store(it, null) }
}

/** Reads a style. Whatever is missing or unknown, as in older scans, has its default value. */
fun File.readStyle(): PageStyle {
    if (!exists()) return PageStyle()
    val properties = Properties().apply { reader().use { load(it) } }
    return PageStyle(
        format = PageFormat.entries.find { it.name == properties.getProperty(FORMAT_KEY) },
        look = PageLook.entries.find { it.name == properties.getProperty(LOOK_KEY) } ?: PageLook.ORIGINAL,
    )
}
