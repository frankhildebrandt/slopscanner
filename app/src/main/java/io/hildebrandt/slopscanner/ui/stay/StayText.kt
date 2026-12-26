package io.hildebrandt.slopscanner.ui.stay

import android.content.res.Resources
import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.icu.util.TimeZone
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.stay.Stay
import kotlinx.datetime.LocalDate

private const val DAY_MONTH_YEAR = "yMMMd"
private const val DAY_MILLIS = 86_400_000L

/** The days of a stay in the language of the app, like 14.–17. März 2026. */
fun Stay.daysText(resources: Resources): String =
    lastDay?.let { resources.format(firstDay, it) } ?: resources.getString(R.string.stay_from, resources.format(firstDay, firstDay))

/** The last day on which there is a reminder. */
fun Stay.endText(resources: Resources): String = resources.format(endsOn, endsOn)

private fun Resources.format(first: LocalDate, last: LocalDate): String =
    DateIntervalFormat.getInstance(DAY_MONTH_YEAR, configuration.locales[0]).apply { timeZone = TimeZone.GMT_ZONE }
        .format(DateInterval(first.toEpochDays() * DAY_MILLIS, last.toEpochDays() * DAY_MILLIS))
