package io.hildebrandt.slopscanner.ui.document

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R

/** Shows a notice once. Text that was replaced by reading it again can be brought back. */
@Composable
fun NoticeEffect(notice: Notice?, snackbar: SnackbarHostState, onUndo: () -> Unit, onShown: () -> Unit) {
    val message = notice?.let { stringResource(it.message) }
    val undo = stringResource(R.string.undo)
    LaunchedEffect(notice) {
        if (notice == null || message == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = message,
            actionLabel = undo.takeIf { notice.canUndo },
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) onUndo()
        onShown()
    }
}

private val Notice.message: Int
    get() = when (this) {
        Notice.READ_FAILED -> R.string.reading_failed
        Notice.TRUNCATED -> R.string.truncated
        Notice.READ_AGAIN -> R.string.read_again
        Notice.IMPORT_FAILED -> R.string.import_failed
    }

private val Notice.canUndo: Boolean get() = this == Notice.TRUNCATED || this == Notice.READ_AGAIN
