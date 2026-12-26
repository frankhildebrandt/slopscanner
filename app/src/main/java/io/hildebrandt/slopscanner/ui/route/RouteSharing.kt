package io.hildebrandt.slopscanner.ui.route

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.fileNameOf
import io.hildebrandt.slopscanner.export.DocumentExporter
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.route.GpxTexts
import io.hildebrandt.slopscanner.route.OpenRoute
import io.hildebrandt.slopscanner.route.TRAIL_CREDIT
import java.io.IOException
import kotlinx.coroutines.launch

private const val GPX_TYPE = "application/gpx+xml"

@Composable
internal fun RouteShareDialog(route: FoundRoute, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.route_disclaimer_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                TrailWarnings(route)
                Text(stringResource(R.string.route_disclaimer))
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.share_gpx)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Returns what writes the route to a file and hands it to another app. */
@Composable
fun rememberRouteSharing(route: OpenRoute, title: String, snackbar: SnackbarHostState): () -> Unit {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val exporter = remember { DocumentExporter(context) }

    fun texts(): GpxTexts {
        val result = route.state.value.route
        val notes = listOfNotNull(
            resources.getString(R.string.route_uncertain_note).takeIf { result?.geometryMatches == false },
            resources.dataDate(result?.checkedOn),
            resources.getString(R.string.route_data_note),
            resources.getString(R.string.route_disclaimer),
        )
        return GpxTexts(title, notes.joinToString(" "), resources.getString(R.string.route_gap), resources.trailLabels())
    }

    return {
        scope.launch {
            try {
                context.startActivity(exporter.createShareIntent(route.export(fileNameOf(title), texts()), GPX_TYPE, TRAIL_CREDIT))
            } catch (_: IOException) {
                snackbar.showSnackbar(resources.getString(R.string.export_failed))
            }
        }
    }
}
