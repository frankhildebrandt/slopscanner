package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.finding.withoutLabelledPins

private const val WORD = """\p{Lu}[\p{L}\d&'’.-]*"""
private const val KIND = """(?:\p{Lu}[\p{L}-]*)?(?:[Hh]otel|HOTEL|[Hh]ostel|HOSTEL|Hostal|HOSTAL|Motel|MOTEL|Pension|PENSION|Pensión|Gasthof|GASTHOF|Gasthaus|GASTHAUS|[Hh]erberge|HERBERGE|Resort|RESORT|Apart(?:e)?ments?|APARTMENTS?|(?<!\p{L})(?:Inn|INN))"""
private const val SMALL_WORD = """(?:zum|zur|am|an der|im|the|de|del|la|of|&)"""
private val NAME = Regex("""(?:$WORD )*$KIND(?!\p{L})(?: (?:$SMALL_WORD )*$WORD)*""")

/** How cards greet their guests before they name the hotel. */
private val GREETING = Regex(
    """^(?:(?:herzlich|willkommen|welcome|bienvenid[oa]s?|ihre?|unser|your|our|su|im|in|to|the|das|al?)(?: |$))+""",
    RegexOption.IGNORE_CASE,
)

/** Finds what a hotel is called. A word like hotel on its own is no name. */
internal fun findHotelName(lines: List<String>): String? = lines
    .flatMap { NAME.findAll(it.withoutLabelledPins()) }
    .map { it.value.replace(GREETING, "").trimEnd('.', '-', ' ') }
    .firstOrNull { ' ' in it }
