package io.hildebrandt.slopscanner.ui.route

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.route.RouteFailure
import io.hildebrandt.slopscanner.route.RouteProgress
import io.hildebrandt.slopscanner.route.RouteState
import io.hildebrandt.slopscanner.route.RouteStep
import io.hildebrandt.slopscanner.route.SEARCHES_PER_DAY
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

private val LINE_HEIGHT = 16.sp
private const val USUAL_LINES = 6

/** Tells what to do next, what is being done or what was found. It is always as high as its longer texts, so that the photo below does not move while the user taps. */
@Composable
fun RouteStatus(state: RouteState, modifier: Modifier = Modifier) = Column(
    modifier.heightIn(min = with(LocalDensity.current) { LINE_HEIGHT.toDp() } * USUAL_LINES),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    val progress = state.progress
    val route = state.route
    when {
        progress != null -> Working(messageOf(progress))
        route != null -> Result(route)
        state.isTracing -> Working(stringResource(R.string.route_tracing))
        state.needsTaps -> Text(stringResource(R.string.route_hint), style = MaterialTheme.typography.bodyMedium)
        else -> {
            state.failure?.let { Text(stringResource(it.message, SEARCHES_PER_DAY), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall) }
            Text(stringResource(R.string.route_check_line), style = MaterialTheme.typography.bodyMedium)
            Note(stringResource(R.string.route_sends, SEARCHES_PER_DAY))
        }
    }
}

@Composable
private fun Working(message: String) {
    Text(message, style = MaterialTheme.typography.labelLarge)
    LinearProgressIndicator(Modifier.fillMaxWidth())
}

/** Tells how long a [route] is and how well it fits the known trails. */
@Composable
fun resultOf(route: FoundRoute): String =
    stringResource(if (route.fitsTrails) R.string.route_fits else R.string.route_uncertain, route.meters.toKilometers(LocalConfiguration.current.locales[0]))

@Composable
private fun Result(route: FoundRoute) {
    Text(
        resultOf(route),
        color = if (route.fitsTrails) Color.Unspecified else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.titleMedium,
    )
    if (!route.fitsTrails) Text(stringResource(R.string.route_uncertain_note), style = MaterialTheme.typography.bodyMedium)
    val gaps = route.gaps.size
    if (gaps > 0) Text(pluralStringResource(R.plurals.route_gaps, gaps, gaps), color = GapColor, style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.route_check_result), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Note(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

@Composable
private fun messageOf(progress: RouteProgress): String = when (progress.step) {
    RouteStep.READING -> stringResource(R.string.route_reading)
    RouteStep.PLACES -> stringResource(R.string.route_places, progress.done + 1, progress.total)
    RouteStep.TRAILS -> stringResource(R.string.route_trails)
    RouteStep.MATCHING -> stringResource(R.string.route_matching)
}

private val RouteFailure.message: Int
    @StringRes get() = when (this) {
        RouteFailure.LIMIT_REACHED -> R.string.route_limit_reached
        RouteFailure.NO_NAMES -> R.string.route_no_names
        RouteFailure.NOT_FOUND -> R.string.route_not_found
        RouteFailure.TOO_LARGE -> R.string.route_too_large
        RouteFailure.NO_TRAILS -> R.string.route_no_trails
        RouteFailure.BUSY -> R.string.route_busy
        RouteFailure.OFFLINE -> R.string.route_offline
        RouteFailure.SERVICE_FAILED -> R.string.route_service_failed
    }

private fun Double.toKilometers(locale: Locale): String = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
    .format(Measure(BigDecimal(this / 1000).setScale(1, RoundingMode.HALF_UP), MeasureUnit.KILOMETER))
