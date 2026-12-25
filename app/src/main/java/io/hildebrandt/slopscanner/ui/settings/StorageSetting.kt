package io.hildebrandt.slopscanner.ui.settings

import android.text.format.Formatter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.CompressionState
import io.hildebrandt.slopscanner.storage.PhotoCompressor
import io.hildebrandt.slopscanner.ui.ConfirmDialog

private const val USUAL_AGE = 30

/** Shows how much space the documents take and lets the user compress the photos of older ones. */
@Composable
fun StorageSetting(compressor: PhotoCompressor) {
    val state by compressor.state.collectAsStateWithLifecycle()
    var minDays by rememberSaveable { mutableIntStateOf(USUAL_AGE) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(compressor) { compressor.measure() }

    Text(
        stringResource(R.string.storage), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall,
    )
    ListItem(
        headlineContent = { Text(stringResource(R.string.documents)) },
        trailingContent = { state.use?.let { Text(Formatter.formatShortFileSize(LocalContext.current, it.bytes)) } },
    )
    AgeChoice(minDays, isEnabled = !state.isRunning, onChoice = { minDays = it })
    val count = state.use?.countCompressible(minDays) ?: 0
    Button(
        onClick = { isAsking = true },
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        enabled = count > 0 && !state.isRunning,
    ) { Text(compressLabel(state, count)) }
    if (state.hasFailed) Text(
        stringResource(R.string.compress_failed), Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
    )
    if (isAsking) ConfirmDialog(
        R.string.compress_title, R.string.compress_description, R.string.compress,
        onConfirm = {
            isAsking = false
            compressor.compress(minDays)
        },
        onDismiss = { isAsking = false },
    )
}

/** What the button does, or how far that is. */
@Composable
private fun compressLabel(state: CompressionState, count: Int): String = when {
    state.isRunning -> pluralStringResource(R.plurals.compress_remaining, state.remaining, state.remaining)
    count > 0 -> pluralStringResource(R.plurals.compress_documents, count, count)
    else -> stringResource(R.string.compress_nothing)
}
