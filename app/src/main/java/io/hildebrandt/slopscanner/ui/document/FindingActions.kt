package io.hildebrandt.slopscanner.ui.document

import android.content.ClipData
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.export.DocumentExporter
import io.hildebrandt.slopscanner.storage.SavedCode
import kotlinx.coroutines.launch

private const val PICTURE_TYPE = "image/jpeg"

/** Everything that can be done with what was found in a document. */
class FindingActions(val open: (link: String) -> Unit, val copy: (text: String) -> Unit, val share: (SavedCode) -> Unit)

/** Connects the findings with the other apps on the device. The phone only dials, the user has to start the call. */
@Composable
fun rememberFindingActions(snackbar: SnackbarHostState): FindingActions {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val exporter = remember { DocumentExporter(context) }

    return FindingActions(
        open = { link ->
            try {
                uriHandler.openUri(link)
            } catch (_: IllegalArgumentException) {
                scope.launch { snackbar.showSnackbar(resources.getString(R.string.no_app)) }
            }
        },
        copy = { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, text))) } },
        share = { code -> context.startActivity(exporter.createShareIntent(code.picture, PICTURE_TYPE)) },
    )
}
