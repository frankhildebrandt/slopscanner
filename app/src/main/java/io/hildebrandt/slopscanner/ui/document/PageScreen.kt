package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.ui.ConfirmDialog
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction

private enum class PageDialog { TURN, DELETE }

/** Shows the [image] of one page to look at it closely, to find a route on it, and to correct, turn, replace or delete it. */
@Composable
fun PageScreen(
    document: OpenDocument,
    state: DocumentState,
    page: Int,
    image: PageImage,
    snackbar: SnackbarHostState,
    onPage: (Int) -> Unit,
    onEdit: () -> Unit,
    onReadAccurately: () -> Unit,
    onFindRoute: () -> Unit,
    onClose: () -> Unit,
) {
    val current = state.pages[page]
    var dialog by rememberSaveable { mutableStateOf<PageDialog?>(null) }

    when (dialog) {
        PageDialog.TURN -> ConfirmDialog(
            title = R.string.turn_page_title,
            description = R.string.corrections_lost,
            action = R.string.turn_page,
            onConfirm = { dialog = null; document.turnPage(current.original) },
            onDismiss = { dialog = null },
        )
        PageDialog.DELETE -> ConfirmDialog(
            title = R.string.delete_page_title,
            description = R.string.delete_page_description,
            action = R.string.delete,
            onConfirm = { dialog = null; onClose(); document.deletePage(current.original) },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }

    Scaffold(
        topBar = {
            DocumentTopBar(state.title ?: stringResource(R.string.untitled), onClose) {
                PageMenu(
                    isEnabled = state.isIdle,
                    onFindRoute = onFindRoute,
                    onTurn = { if (current.isCorrected) dialog = PageDialog.TURN else document.turnPage(current.original) },
                    onReplace = { document.addPages(it, replaced = listOf(current.original)) },
                    onDelete = if (state.pages.size > 1) ({ dialog = PageDialog.DELETE }) else null,
                )
            }
        },
        bottomBar = {
            DocumentBottomBar(state, onCancel = document::stopModel) {
                SecondAction(R.drawable.ic_edit, R.string.edit, state.isIdle, onEdit)
                MainAction(R.drawable.ic_ink_pen, R.string.read_accurately, state.isIdle, onReadAccurately)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            ActivityBar(state.activity, state.pages.size)
            PagePager(state, page, onPage, Modifier.weight(1f)) { index ->
                val activity = state.activity
                if (activity is Activity.Importing) ImportView(activity.progress)
                else PageView(
                    state = state,
                    index = index,
                    image = image,
                    suggestFold = document::suggestFold,
                    rebuild = { document.rebuild(it, maxEdge = null) },
                    onSplit = { document.splitPage(state.pages[index], it) },
                )
            }
            if (state.pages.size > 1) PageBar(page, state.pages.size, onPage)
        }
    }
}
