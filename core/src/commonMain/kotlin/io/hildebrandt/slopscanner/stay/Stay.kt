package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.document.plainLines
import io.hildebrandt.slopscanner.document.today
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Some cards do not tell when a stay ends, but nobody wants to be reminded of an old PIN. */
private const val USUAL_DAYS = 14

/** A bank sends PINs as well, but not together with one of these words. */
private val LODGING = Regex(
    """hotel|hostel|motel|hostal|gasthof|gasthaus|g[äa]stehaus|herberge|unterkunft|ferienwohnung|apart(?:e)?ment|resort|check-?(?:in|out)|anreise|abreise|zimmer|habitaci[óo]n|alojamiento|hu[ée]sped|key ?card|(?<!\p{L})(?:pensi[óo]n|inn|rooms?|suite|guests?|arrival|departure)(?!\p{L})""",
    RegexOption.IGNORE_CASE,
)

/**
 * What the key card of a hotel or a holiday flat tells: the [pins] that open the doors, and maybe the name and the address.
 * Without any date the stay starts on the day of the scan. The [lastDay] is null if it is not on the card.
 */
data class Stay(val pins: List<String>, val hotel: String?, val address: String?, val firstDay: LocalDate, val lastDay: LocalDate?) {
    /** The last day on which the PINs are of use. */
    val endsOn: LocalDate get() = lastDay ?: firstDay.plus(USUAL_DAYS, DateTimeUnit.DAY)

    val isOver: Boolean get() = endsOn < today()
}

/** Finds out if a document is a key card with a PIN. The [findings] are the ones in its text. */
internal fun findStay(markdown: String, findings: List<Finding>, scannedOn: LocalDate): Stay? {
    val pins = findings.filter { it.kind == FindingKind.PIN }.map { it.text }
    val lines = plainLines(markdown)
    if (pins.isEmpty() || lines.none { LODGING.containsMatchIn(it) }) return null
    val dates = findStayDates(lines, scannedOn)
    val lastDay = dates?.last
    return Stay(
        pins = pins,
        hotel = findHotelName(lines),
        address = findings.find { it.kind == FindingKind.ADDRESS }?.text,
        firstDay = dates?.first ?: minOf(scannedOn, lastDay ?: scannedOn),
        lastDay = lastDay,
    )
}
