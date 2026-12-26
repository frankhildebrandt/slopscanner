package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.document.escapeXml
import kotlin.math.roundToLong

/** The route title and notes, the name of a [gap] and the same [trails] labels as on the map. */
class GpxTexts(val name: String, val description: String, val gap: String, val trails: TrailLabels)

/**
 * Many apps only keep the track, so it repeats the source and lists the warnings with their distances. A waypoint
 * marks the start of each gap and warning, even if an app joins the track segments without showing where.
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
    val notices = StringBuilder()
    for (section in report.sections) {
        val name = "${section.number} · ${texts.trails.describe(section.info)}".escapeXml()
        val from = section.fromMeters.roundToLong()
        val to = section.toMeters.roundToLong()
        val range = if (from == to) "$from m" else "$from–$to m"
        val condition = section.info.condition?.let { " · $it" }.orEmpty()
        val details = "$range$condition".escapeXml()
        notices.append("\n$name · $details")
        val point = section.point ?: continue
        appendLine(point.toXml("wpt", "<name>$name</name><desc>$details</desc>"))
    }
    appendLine("<trk><name>${texts.name.escapeXml()}</name>")
    if (notices.isNotEmpty()) appendLine("<desc>${texts.description.escapeXml()}$notices</desc>")
    appendLine("<src>Map matching using © OpenStreetMap contributors (ODbL 1.0)</src>")
    var previous: RoutePart? = null
    for (part in parts) {
        // A change of hiking grade is still one continuous walk. Keep gaps, access restrictions and gates separate.
        val pointNotice = part.meters == 0.0 && part.info.needsWarning
        val joined = !pointNotice && previous != null && previous.isOnTrail && part.isOnTrail &&
            previous.info.access == null && part.info.access == null && previous.points.last() == part.points.first()
        if (!joined && previous != null) appendLine("</trkseg>")
        if (pointNotice) {
            previous = null // A gate is already marked by a waypoint.
            continue
        }
        if (!joined) appendLine("<trkseg>")
        val start = if (joined) 1 else 0
        for (i in start..part.points.lastIndex) appendLine(part.points[i].toXml("trkpt", ""))
        previous = part
    }
    if (previous != null) appendLine("</trkseg>")
    appendLine("</trk></gpx>")
}

private fun GeoPoint.toXml(tag: String, content: String) =
    """<$tag lat="${latitude.decimalDegrees()}" lon="${longitude.decimalDegrees()}">$content</$tag>"""
