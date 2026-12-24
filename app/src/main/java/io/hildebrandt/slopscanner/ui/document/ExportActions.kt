package io.hildebrandt.slopscanner.ui.document

import android.content.ClipData
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.fileNameOf
import io.hildebrandt.slopscanner.export.CreateExportFile
import io.hildebrandt.slopscanner.export.DocumentExporter
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.export.PdfPrinter
import io.hildebrandt.slopscanner.export.SaveRequest
import io.hildebrandt.slopscanner.session.OpenDocument
import java.io.IOException
import kotlinx.coroutines.launch

/** Everything the export sheet can do. */
class ExportActions(
    val copy: () -> Unit,
    val save: (ExportFormat) -> Unit,
    val share: (ExportFormat) -> Unit,
    val print: () -> Unit,
)

/** Connects the export with the system dialogs. It belongs to the screen, so it outlives the export sheet. */
@Composable
fun rememberExportActions(title: String, document: OpenDocument, snackbar: SnackbarHostState): ExportActions {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val exporter = remember { DocumentExporter(context) }
    val printer = remember { PdfPrinter(context) }
    var savedFormat by rememberSaveable { mutableStateOf(ExportFormat.MARKDOWN) }
    val name = fileNameOf(title)

    /** Runs a file operation and tells the user if it failed. */
    fun launchExport(operation: suspend () -> Unit) = scope.launch {
        try {
            operation()
        } catch (_: IOException) {
            snackbar.showSnackbar(resources.getString(R.string.export_failed))
        }
    }

    val saveDialog = rememberLauncherForActivityResult(CreateExportFile()) { target ->
        if (target != null) {
            launchExport {
                exporter.save(document.export(name, savedFormat), target)
                snackbar.showSnackbar(resources.getString(R.string.saved))
            }
        }
    }
    return ExportActions(
        copy = {
            val clip = ClipData.newPlainText(null, document.state.value.markdown)
            scope.launch { clipboard.setClipEntry(ClipEntry(clip)) }
        },
        save = { format ->
            savedFormat = format
            saveDialog.launch(SaveRequest(name, format))
        },
        share = { format ->
            launchExport { context.startActivity(exporter.createShareIntent(document.export(name, format), format.mimeType)) }
        },
        print = { document.state.value.let { printer.print(name, it.markdown, it.paperFormat) } },
    )
}
