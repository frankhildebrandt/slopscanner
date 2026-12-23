package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.documentTitle
import io.hildebrandt.slopscanner.model.ModelState

private enum class DocumentTab(@StringRes val label: Int) { TEXT(R.string.tab_text), PHOTO(R.string.tab_photo) }

private enum class Dialog { EXPORT, MODEL, DELETE }

/** Shows one scan: its text next to the photo, with everything that can be done with it. */
@Composable
fun DocumentScreen(viewModel: DocumentViewModel, onClose: () -> Unit, onDelete: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val modelState by viewModel.modelState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(DocumentTab.TEXT) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<Dialog?>(null) }

    val untitled = stringResource(R.string.untitled)
    val title = remember(state.markdown) { documentTitle(state.markdown) } ?: untitled
    val export = rememberExportActions(title, viewModel, snackbar)

    fun readAccurately() {
        tab = DocumentTab.TEXT
        if (modelState == ModelState.Ready) viewModel.readAccurately(page) else dialog = Dialog.MODEL
    }

    NoticeEffect(state.notice, snackbar, onUndo = viewModel::undoReading, onShown = viewModel::noticeShown)

    when (dialog) {
        Dialog.EXPORT -> ExportSheet(export, onDismiss = { dialog = null })
        Dialog.MODEL -> ModelSheet(
            state = modelState,
            onDownload = viewModel::downloadModel,
            onCancelDownload = viewModel::cancelDownload,
            onRead = { dialog = null; viewModel.readAccurately(page) },
            onDismiss = { dialog = null },
        )
        Dialog.DELETE -> DeleteDialog(onDelete, onDismiss = { dialog = null })
        null -> Unit
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            DocumentTopBar(
                title = title,
                editing = editing,
                canEdit = state.activity == Activity.Idle,
                onClose = onClose,
                onEdit = { editing = it; tab = DocumentTab.TEXT },
                onDelete = { dialog = Dialog.DELETE },
            )
        },
        bottomBar = {
            if (!editing) {
                DocumentActions(
                    activity = state.activity,
                    canExport = state.markdown.isNotBlank(),
                    onReadAccurately = ::readAccurately,
                    onCancel = viewModel::cancelReading,
                    onExport = { dialog = Dialog.EXPORT },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tab.ordinal) {
                DocumentTab.entries.forEach {
                    Tab(selected = it == tab, onClick = { tab = it }, text = { Text(stringResource(it.label)) })
                }
            }
            if (state.pages.size > 1) PageBar(page, state.pages.size, onPage = { page = it })
            val current = state.pages.getOrNull(page) ?: return@Column
            key(page) {
                when {
                    tab == DocumentTab.PHOTO -> Column {
                        StyleBar(state.style, viewModel::changeStyle)
                        ZoomablePhoto(current.photo, state.style.format, Modifier.fillMaxSize())
                    }
                    editing -> MarkdownEditor(current.markdown, { viewModel.edit(page, it) }, Modifier.fillMaxSize())
                    state.activity != Activity.Idle -> ReadingProgress(state.activity, state.pages.size)
                    else -> PageText(current, onReadAccurately = ::readAccurately, Modifier.fillMaxSize())
                }
            }
        }
    }
}

/** Shows a notice once. Text that was replaced by reading it again can be brought back. */
@Composable
private fun NoticeEffect(notice: Notice?, snackbar: SnackbarHostState, onUndo: () -> Unit, onShown: () -> Unit) {
    val message = notice?.let { stringResource(it.message) }
    val undo = stringResource(R.string.undo)
    LaunchedEffect(notice) {
        if (notice == null || message == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = message,
            actionLabel = undo.takeIf { notice != Notice.READ_FAILED },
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
    }
