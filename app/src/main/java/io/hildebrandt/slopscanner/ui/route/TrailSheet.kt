package io.hildebrandt.slopscanner.ui.route

import android.content.res.Resources
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.route.TrailAccess
import io.hildebrandt.slopscanner.route.TrailLabels
import io.hildebrandt.slopscanner.route.TrailSection
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToLong

internal fun Resources.trailLabels() = TrailLabels(
    getString(R.string.route_closed), getString(R.string.route_restricted), getString(R.string.route_conditional),
    getString(R.string.route_ferrata), getString(R.string.route_hiking), getString(R.string.route_mountain),
    getString(R.string.route_demanding_mountain), getString(R.string.route_alpine), getString(R.string.route_demanding_alpine),
    getString(R.string.route_difficult_alpine),
)

internal fun Resources.dataDate(checkedOn: String?): String {
    if (checkedOn == null) return getString(R.string.route_no_data)
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(configuration.locales[0])
    return getString(R.string.route_data_date, LocalDate.parse(checkedOn).format(formatter))
}

/** The map and the confirmation before sharing show the same access and difficulty warnings. */
@Composable
internal fun TrailWarnings(route: FoundRoute) {
    val report = route.report
    val error = MaterialTheme.colorScheme.error
    val style = MaterialTheme.typography.titleSmall
    val restriction = when (report.access) {
        TrailAccess.CLOSED -> R.string.route_closed
        TrailAccess.RESTRICTED -> R.string.route_restricted
        TrailAccess.CONDITIONAL -> R.string.route_conditional
        null -> null
    }
    if (restriction != null) {
        Text("${stringResource(restriction)} · ${stringResource(R.string.route_access_warning)}", color = error, style = style)
    }
    if (report.hasViaFerrata) Text(stringResource(R.string.route_ferrata), color = error, style = style)
    report.highestDifficulty?.let { difficulty ->
        Text(stringResource(R.string.route_max_grade, LocalResources.current.trailLabels().grade(difficulty)), style = style)
    }
    if (route.checkedOn == null) Text(stringResource(R.string.route_no_data), style = MaterialTheme.typography.bodyMedium)
}

/** The numbers and colors identify the same stretches on the map. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrailSheet(route: FoundRoute, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    val distances = remember(locale) { MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT) }
    val labels = resources.trailLabels()
    val report = route.report
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.route_trail_notes), style = MaterialTheme.typography.headlineSmall)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(resources.dataDate(route.checkedOn), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.route_data_note), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                val grade = report.highestDifficulty
                val summary = if (grade == null) stringResource(R.string.route_grade_unknown)
                else stringResource(R.string.route_max_grade, labels.grade(grade))
                Text(summary, style = MaterialTheme.typography.bodyMedium)
            }
            if (!report.hasWarnings && route.checkedOn != null) item {
                Text(stringResource(R.string.route_no_warnings), style = MaterialTheme.typography.bodyMedium)
            }
            items(report.sections, key = { it.number }) { section ->
                HorizontalDivider()
                TrailRow(section, labels, distances)
            }
            item { RouteCredit() }
        }
    }
}

@Composable
private fun TrailRow(section: TrailSection, labels: TrailLabels, distances: MeasureFormat) {
    fun distance(meters: Double) = distances.format(Measure(meters.roundToLong(), MeasureUnit.METER))
    val info = section.info
    Row(Modifier.padding(top = 12.dp).semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.defaultMinSize(minWidth = 28.dp, minHeight = 28.dp).background(info.warningColor, CircleShape).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(section.number.toString(), color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val start = distance(section.fromMeters)
            Text(if (section.isPoint) start else "$start – ${distance(section.toMeters)}", style = MaterialTheme.typography.labelLarge)
            Text(labels.describe(info), style = MaterialTheme.typography.bodyLarge)
            info.condition?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.route_osm_rule, it), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
