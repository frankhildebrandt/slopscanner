package io.hildebrandt.slopscanner.ui.document

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.Notice

/** Shows a notice once. */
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
        Notice.READ_PARTLY -> R.string.read_partly
        Notice.TRUNCATED -> R.string.truncated
        Notice.READ_AGAIN -> R.string.read_again
        Notice.IMPORT_FAILED -> R.string.import_failed
        Notice.SPREADS_SPLIT -> R.string.spreads_split
        Notice.SAVE_FAILED -> R.string.save_failed
        Notice.SUMMARY_FAILED -> R.string.summary_failed
        Notice.ANSWER_FAILED -> R.string.answer_failed
        Notice.EVENTS_FAILED -> R.string.events_failed
    }
