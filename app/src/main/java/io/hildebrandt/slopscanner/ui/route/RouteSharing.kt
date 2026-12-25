package io.hildebrandt.slopscanner.ui.route

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.fileNameOf
import io.hildebrandt.slopscanner.export.DocumentExporter
import io.hildebrandt.slopscanner.route.GpxTexts
import io.hildebrandt.slopscanner.route.OpenRoute
import io.hildebrandt.slopscanner.route.TRAIL_CREDIT
import java.io.IOException
import kotlinx.coroutines.launch

private const val GPX_TYPE = "application/gpx+xml"

/** Returns what writes the route to a file and hands it to another app. */
@Composable
fun rememberRouteSharing(route: OpenRoute, title: String, snackbar: SnackbarHostState): () -> Unit {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val exporter = remember { DocumentExporter(context) }

    fun texts(): GpxTexts {
        val notes = listOfNotNull(
            resources.getString(R.string.route_uncertain_note).takeIf { route.state.value.route?.fitsTrails == false },
            resources.getString(R.string.route_disclaimer),
        )
        return GpxTexts(title, notes.joinToString(" "), resources.getString(R.string.route_gap))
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
