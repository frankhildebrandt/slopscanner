package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.model.ModelState

/** Explains the one-time model download, shows its progress and offers to read once it is done. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSheet(
    state: ModelState,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.read_accurately), style = MaterialTheme.typography.headlineSmall)
            when (state) {
                ModelState.Missing -> SheetStep(R.string.model_missing, R.string.model_download, onDownload)
                ModelState.Failed -> SheetStep(R.string.model_failed, R.string.retry, onDownload)
                ModelState.Ready -> SheetStep(R.string.model_ready, R.string.read_now, onRead)
                ModelState.Verifying -> {
                    Text(stringResource(R.string.model_verifying))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                is ModelState.Downloading -> DownloadProgress(state, onCancelDownload)
            }
        }
    }
}

@Composable
private fun SheetStep(text: Int, action: Int, onAction: () -> Unit) {
    Text(stringResource(text))
    Button(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(stringResource(action)) }
}

@Composable
private fun DownloadProgress(state: ModelState.Downloading, onCancel: () -> Unit) {
    val label = if (state.waiting) R.string.model_waiting else R.string.model_downloading
    Text(stringResource(label, (state.progress * 100).toInt()))
    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
    Text(stringResource(R.string.model_background_hint), style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel_download)) }
}
