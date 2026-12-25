package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction

private enum class DocumentTab(@StringRes val label: Int) {
    PAGES(R.string.tab_pages),
    TEXT(R.string.tab_text),
    REBUILT(R.string.tab_rebuilt),
    FINDINGS(R.string.tab_findings),
    SUMMARY(R.string.tab_summary),
}

private enum class Dialog { EXPORT, RENAME, REMAKE, FOLLOW_LINES, DELETE }

/** Shows the whole document: all pages, the text from beginning to end, how it looks set again, what can be done with it, or a summary. */
@Composable
fun DocumentOverview(
    viewModel: DocumentViewModel,
    state: DocumentState,
    modelState: ModelState,
    snackbar: SnackbarHostState,
    onOpen: (page: Int, view: PageView) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: (page: Int) -> Unit,
    onClose: () -> Unit,
    onDelete: () -> Unit,
) {
    val document = viewModel.document
    var tab by rememberSaveable { mutableStateOf(DocumentTab.PAGES) }
    var dialog by rememberSaveable { mutableStateOf<Dialog?>(null) }
    val title = state.title ?: stringResource(R.string.untitled)
    val export = rememberExportActions(title, document, snackbar)

    when (dialog) {
        Dialog.EXPORT -> ExportSheet(export, onDismiss = { dialog = null })
        Dialog.RENAME -> RenameDialog(
            name = state.title.orEmpty(),
            onRename = { dialog = null; document.rename(it) },
            onDismiss = { dialog = null },
        )
        Dialog.REMAKE -> RemakeDialog(
            onConfirm = { dialog = null; document.remakePages() },
            onDismiss = { dialog = null },
        )
        Dialog.FOLLOW_LINES -> FollowLinesDialog(
            isOn = state.followsLines,
            onConfirm = { dialog = null; document.followLines(!state.followsLines) },
            onDismiss = { dialog = null },
        )
        Dialog.DELETE -> ConfirmDialog(
            title = R.string.delete_title,
            description = R.string.delete_description,
            action = R.string.delete,
            onConfirm = onDelete,
            onDismiss = { dialog = null },
        )
        null -> Unit
    }

    Scaffold(
        topBar = {
            DocumentTopBar(title, onClose) {
                DocumentMenu(
                    state,
                    onRename = { dialog = Dialog.RENAME },
                    onRemake = { dialog = Dialog.REMAKE },
                    onFollowLines = { dialog = Dialog.FOLLOW_LINES },
                    onDelete = { dialog = Dialog.DELETE },
                )
            }
        },
        bottomBar = {
            DocumentBottomBar(state, onCancel = document::stopModel) {
                SecondAction(R.drawable.ic_download, R.string.export, enabled = state.isIdle) { dialog = Dialog.EXPORT }
                MainAction(R.drawable.ic_share, R.string.share_pdf, enabled = state.isIdle) {
                    export.share(ExportFormat.ORIGINAL_PDF)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 0.dp) {
                DocumentTab.entries.forEach {
                    Tab(selected = it == tab, onClick = { tab = it }, text = { Text(stringResource(it.label)) })
                }
            }
            ActivityBar(state.activity, state.pages.size)
            val activity = state.activity
            if (activity is Activity.Importing) ImportView(activity.progress)
            else when (tab) {
                DocumentTab.PAGES -> {
                    if (state.isIdle) ChoiceBar(state, document::changeKind, document::changeStyle)
                    val actions = remember(document) {
                        PageGridActions({ onOpen(it, PageView.PHOTO) }, document::movePage, document::addPages)
                    }
                    if (state.pages.isNotEmpty()) PageGrid(state, actions, Modifier.fillMaxSize())
                }
                DocumentTab.TEXT -> DocumentText(state, onEdit = { onOpen(it, PageView.EDITOR) }, onCompare, onReadAccurately)
                DocumentTab.REBUILT -> DocumentRebuilt(state, document::rebuild, onOpen = { onOpen(it, PageView.REBUILT) })
                DocumentTab.FINDINGS -> FindingsList(state, rememberFindingActions(snackbar))
                DocumentTab.SUMMARY -> DocumentSummary(
                    state, modelState, document::summarize, viewModel::downloadModel, viewModel::cancelDownload,
                )
            }
        }
    }
}
