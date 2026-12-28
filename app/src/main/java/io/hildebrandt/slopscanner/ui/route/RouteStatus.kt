package io.hildebrandt.slopscanner.ui.route

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import io.hildebrandt.slopscanner.route.OpenRoute
import io.hildebrandt.slopscanner.route.RouteFailure
import io.hildebrandt.slopscanner.route.RouteProgress
import io.hildebrandt.slopscanner.route.RouteState
import io.hildebrandt.slopscanner.route.RouteStep
import io.hildebrandt.slopscanner.route.SEARCHES_PER_DAY
import io.hildebrandt.slopscanner.route.TrailAccess
import io.hildebrandt.slopscanner.route.TrailDifficulty
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

private val LINE_HEIGHT = 16.sp
private const val USUAL_LINES = 11

/** Keep space for instructions while tracing. Only the text that exceeds the available space needs to scroll. */
@Composable
fun RouteStatus(route: OpenRoute, state: RouteState, modifier: Modifier = Modifier) = Column(
    modifier.heightIn(min = with(LocalDensity.current) { LINE_HEIGHT.toDp() } * USUAL_LINES)
        .verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    val draft = state.calibration
    if (draft != null) {
        CalibrationStatus(draft, route::editAnchor)
        return@Column
    }
    val progress = state.progress
    val result = state.route
    state.failure?.let { Text(stringResource(it.message, SEARCHES_PER_DAY), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall) }
    when {
        progress != null -> Working(messageOf(progress))
        result != null -> Result(result, state.canUndo, route::undo)
        state.isTracing -> Working(stringResource(R.string.route_tracing))
        state.needsTaps -> Text(stringResource(R.string.route_hint), style = MaterialTheme.typography.bodyMedium)
        state.line.isNotEmpty() -> {
            val manual = state.anchors.isNotEmpty()
            state.calibratedMeters?.let { meters ->
                val length = meters.toKilometers(LocalConfiguration.current.locales[0])
                Text(stringResource(R.string.route_calibrated, length), style = MaterialTheme.typography.titleSmall)
            }
            if (state.canCalibrate) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(route::beginCalibration) { Text(stringResource(R.string.route_calibrate)) }
                if (manual) TextButton(route::clearCalibration) { Text(stringResource(R.string.route_automatic)) }
            }
            Text(stringResource(R.string.route_check_line), style = MaterialTheme.typography.bodyMedium)
            Note(stringResource(state.searchNote, SEARCHES_PER_DAY))
        }
    }
}

@Composable
private fun Working(message: String) {
    Text(message, style = MaterialTheme.typography.labelLarge)
    LinearProgressIndicator(Modifier.fillMaxWidth())
}

/** Keep the strongest warning visible even in the document's single-line summary. */
@Composable
fun resultOf(route: FoundRoute): String {
    val length = route.meters.toKilometers(LocalConfiguration.current.locales[0])
    val grade = route.report.highestDifficulty
    return when {
        route.report.access == TrailAccess.CLOSED -> "${stringResource(R.string.route_closed_short)} · $length"
        route.report.hasRestrictions -> "${stringResource(R.string.route_access_short)} · $length"
        route.report.hasViaFerrata -> "${stringResource(R.string.route_ferrata)} · $length"
        grade != null && grade != TrailDifficulty.HIKING -> "${grade.code} · $length"
        else -> stringResource(if (route.fitsTrails) R.string.route_fits else R.string.route_uncertain, length)
    }
}

@Composable
private fun Result(route: FoundRoute, canEdit: Boolean, onEdit: () -> Unit) {
    var showNotes by rememberSaveable { mutableStateOf(false) }
    if (showNotes) TrailSheet(route, onDismiss = { showNotes = false })
    val summary = if (route.report.hasRestrictions) resultOf(route) else {
        val length = route.meters.toKilometers(LocalConfiguration.current.locales[0])
        stringResource(if (route.fitsTrails) R.string.route_fits else R.string.route_uncertain, length)
    }
    Text(
        summary,
        color = if (route.fitsTrails) Color.Unspecified else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.titleMedium,
    )
    TrailWarnings(route)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { showNotes = true }) { Text(stringResource(R.string.route_trail_notes)) }
        TextButton(onClick = onEdit, enabled = canEdit) { Text(stringResource(R.string.route_edit)) }
    }
    if (!route.geometryMatches) Text(stringResource(R.string.route_uncertain_note), style = MaterialTheme.typography.bodyMedium)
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

/** What the search sends. */
private val RouteState.searchNote: Int
    @StringRes get() = when {
        usesMaps -> R.string.route_maps_first
        anchors.isEmpty() -> R.string.route_sends
        else -> R.string.route_manual_sends
    }

private val RouteFailure.message: Int
    @StringRes get() = when (this) {
        RouteFailure.LIMIT_REACHED -> R.string.route_limit_reached
        RouteFailure.READ_FAILED -> R.string.route_read_failed
        RouteFailure.NO_NAMES -> R.string.route_no_names
        RouteFailure.NOT_FOUND -> R.string.route_not_found
        RouteFailure.NOT_IN_MAPS -> R.string.route_not_in_maps
        RouteFailure.TOO_LARGE -> R.string.route_too_large
        RouteFailure.NO_TRAILS -> R.string.route_no_trails
        RouteFailure.BUSY -> R.string.route_busy
        RouteFailure.OFFLINE -> R.string.route_offline
        RouteFailure.SERVICE_FAILED -> R.string.route_service_failed
        RouteFailure.NOT_SAVED -> R.string.route_not_saved
    }

private fun Double.toKilometers(locale: Locale): String = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
    .format(Measure(BigDecimal(this / 1000).setScale(1, RoundingMode.HALF_UP), MeasureUnit.KILOMETER))
