package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.ui.IconAction

/** Lets the user correct the text of one [page]. Every change is saved at once. */
@Composable
fun EditorScreen(document: OpenDocument, state: DocumentState, page: Int, snackbar: SnackbarHostState, onClose: () -> Unit) {
    val current = state.pages[page]
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            DocumentTopBar(stringResource(R.string.page_number, page + 1), onClose) {
                IconAction(R.drawable.ic_check, R.string.done, onClick = onClose)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        MarkdownEditor(current.markdown, { document.edit(current.original, it) }, Modifier.padding(padding).fillMaxSize())
    }
}
