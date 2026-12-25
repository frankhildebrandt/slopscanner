package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.document.escapeXml
import kotlin.math.abs
import kotlin.math.roundToLong

/** Six digits are about ten centimeters. */
private const val DIGITS = 6
private const val PARTS = 1_000_000

/** The [name] of the route, a [description] with everything one has to know before using it, and the name of a [gap]. */
class GpxTexts(val name: String, val description: String, val gap: String)

/**
 * Writes the route as a track. Where the trails come from is written twice, because many apps only keep the track. Every
 * change between a known trail and the mere drawing starts a new segment, and a waypoint marks the start of every gap,
 * because many apps join the segments of a track without showing where.
 */
internal fun FoundRoute.toGpx(texts: GpxTexts): String = buildString {
    appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
    appendLine("""<gpx version="1.1" creator="Slopscanner" xmlns="http://www.topografix.com/GPX/1/1">""")
    appendLine("<metadata><name>${texts.name.escapeXml()}</name><desc>${texts.description.escapeXml()} $TRAIL_CREDIT</desc>")
    appendLine("""<link href="$CREDIT_URL"><text>© OpenStreetMap contributors</text></link>""")
    appendLine("""<link href="$LICENSE_URL"><text>Open Database License 1.0</text></link></metadata>""")
    gaps.forEachIndexed { index, gap ->
        appendLine(gap.points.first().toXml("wpt", "<name>${texts.gap.escapeXml()} ${index + 1}</name>"))
    }
    appendLine("<trk><name>${texts.name.escapeXml()}</name>")
    appendLine("<src>Map matching using © OpenStreetMap contributors (ODbL 1.0)</src>")
    for (part in parts) {
        appendLine("<trkseg>")
        part.points.forEach { appendLine(it.toXml("trkpt", "")) }
        appendLine("</trkseg>")
    }
    appendLine("</trk></gpx>")
}

private fun GeoPoint.toXml(tag: String, content: String) =
    """<$tag lat="${latitude.toFixed()}" lon="${longitude.toFixed()}">$content</$tag>"""

/** Never uses an exponent, which GPX does not allow. */
private fun Double.toFixed(): String {
    val parts = (this * PARTS).roundToLong()
    val sign = if (parts < 0) "-" else ""
    return "$sign${abs(parts) / PARTS}.${(abs(parts) % PARTS).toString().padStart(DIGITS, '0')}"
}
