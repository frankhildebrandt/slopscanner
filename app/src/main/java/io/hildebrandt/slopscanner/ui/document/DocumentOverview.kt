package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.contact.Contact
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.ConfirmDialog
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction

private enum class Dialog { EXPORT, RENAME, REMAKE, FOLLOW_LINES, DELETE }

/** Shows the whole document: its pages and what is known about it, the text from beginning to end, or how it looks set again. */
@Composable
fun DocumentOverview(
    viewModel: DocumentViewModel,
    state: DocumentState,
    place: DocumentPlace,
    snackbar: SnackbarHostState,
    onPlace: (DocumentPlace) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onRoute: (page: Int) -> Unit,
    onReadAccurately: (page: Int) -> Unit,
    onClose: () -> Unit,
    onDelete: () -> Unit,
) {
    val document = viewModel.document
    var dialog by rememberSaveable { mutableStateOf<Dialog?>(null) }
    val title = state.title ?: stringResource(R.string.untitled)
    val export = rememberExportActions(title, document, snackbar)
    val saveContact = rememberContactSaver(snackbar)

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
                    document,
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
            PrimaryTabRow(selectedTabIndex = place.tab.ordinal) {
                DocumentTab.entries.forEach {
                    Tab(selected = it == place.tab, onClick = { onPlace(place.copy(tab = it)) }, text = { Text(stringResource(it.label)) })
                }
            }
            ActivityBar(state.activity, state.pages.size)
            val activity = state.activity
            if (activity is Activity.Importing) ImportView(activity.progress)
            else when (place.tab) {
                DocumentTab.PAGES -> DocumentPages(
                    state = state,
                    onOpen = { onPlace(place.copy(openPage = it, image = PageImage.SCAN)) },
                    onSection = { onPlace(place.copy(section = it)) },
                    onCompare = onCompare,
                    onSaveContact = saveContact,
                    onRoute = onRoute,
                    onAdd = document::addPages,
                )
                DocumentTab.TEXT -> DocumentText(
                    state = state,
                    onOpen = { onPlace(place.copy(openPage = it, image = PageImage.SCAN)) },
                    onEdit = { onPlace(place.copy(editedPage = it)) },
                    onCompare = onCompare,
                    onReadAccurately = onReadAccurately,
                )
                DocumentTab.REBUILT -> DocumentRebuilt(
                    state, document::rebuild, onOpen = { onPlace(place.copy(openPage = it, image = PageImage.REBUILT)) },
                )
            }
        }
    }
}

/** The pages first, and below them what is known about the document. Nothing is there before the pages have been loaded. */
@Composable
private fun DocumentPages(
    state: DocumentState,
    onOpen: (page: Int) -> Unit,
    onSection: (DocumentSection) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onSaveContact: (Contact) -> Unit,
    onRoute: (page: Int) -> Unit,
    onAdd: (NewPages) -> Unit,
) {
    if (state.pages.isEmpty()) return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        PageStripHeader(state, onArrange = { onSection(DocumentSection.ARRANGE) }, onAdd)
        PageStrip(state, onOpen)
        SectionList(state, onSection, onCompare, onSaveContact, onRoute, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
    }
}
