package io.hildebrandt.slopscanner.document

import kotlinx.datetime.DayOfWeek

/** The German, English and Spanish names and their short forms, from Monday on. */
private val NAMES = listOf(
    "montag|mo|monday|mon|lunes|lun", "dienstag|di|tuesday|tues?|martes|mar", "mittwoch|mi|wednesday|wed|mi[ée]rcoles|mi[ée]",
    "donnerstag|do|thursday|thu(?:rs?)?|jueves|jue", "freitag|fr|friday|fri|viernes|vie", "samstag|sonnabend|sa|saturday|sat|s[áa]bado|s[áa]b",
    "sonntag|so|sunday|sun|domingo|dom",
)

/** Part of a pattern that ignores the case. */
internal val WEEKDAY = "(?:${NAMES.joinToString("|")})(?!\\p{L})"

private val DAYS = NAMES.map { Regex(it, RegexOption.IGNORE_CASE) }

internal fun weekdayOf(name: String): DayOfWeek? = DAYS.indexOfFirst { it.matches(name) }.takeIf { it >= 0 }?.let { DayOfWeek(it + 1) }
