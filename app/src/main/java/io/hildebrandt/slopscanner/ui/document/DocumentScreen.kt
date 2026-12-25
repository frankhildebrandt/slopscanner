package io.hildebrandt.slopscanner.ui.document

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.model.ModelState

/** Shows one scan: all of its pages or the one that has been opened, which is the [startPage] at first. */
@Composable
fun DocumentScreen(viewModel: DocumentViewModel, startPage: Int?, onClose: () -> Unit, onDelete: () -> Unit) {
    val document = viewModel.document
    val state by document.state.collectAsStateWithLifecycle()
    val modelState by viewModel.modelState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val overview = rememberSaveableStateHolder()
    var openPage by rememberSaveable { mutableStateOf(startPage) }
    var view by rememberSaveable { mutableStateOf(PageView.PHOTO) }
    var comparedPlace by rememberSaveable { mutableStateOf<String?>(null) }
    var pageForModel by rememberSaveable { mutableStateOf<Int?>(null) }

    fun open(page: Int, newView: PageView) {
        view = newView
        openPage = page
    }

    fun compare(place: BlockPlace) {
        comparedPlace = place.toString()
    }

    fun readAccurately(page: Int) {
        if (modelState == ModelState.Ready) document.readAccurately(page) else pageForModel = page
    }

    NoticeEffect(state.notice, snackbar, onUndo = document::undo, onShown = document::noticeShown)

    pageForModel?.let { page ->
        ModelSheet(
            state = modelState,
            onDownload = viewModel::downloadModel,
            onCancelDownload = viewModel::cancelDownload,
            onRead = { pageForModel = null; document.readAccurately(page) },
            onDismiss = { pageForModel = null },
        )
    }

    comparedPlace?.let(BlockPlace::parse)?.let { place ->
        CompareSheet(
            place = place,
            load = document::compare,
            onSave = { comparison, parts -> document.edit(comparison, parts) },
            onDismiss = { comparedPlace = null },
        )
    }

    val page = openPage?.takeIf { it in state.pages.indices }
    if (page == null) {
        overview.SaveableStateProvider("overview") {
            DocumentOverview(viewModel, state, modelState, snackbar, ::open, ::compare, ::readAccurately, onClose, onDelete)
        }
    } else {
        BackHandler { openPage = null }
        PageScreen(
            document = document,
            state = state,
            page = page,
            view = view,
            snackbar = snackbar,
            onOpen = ::open,
            onCompare = ::compare,
            onReadAccurately = { view = PageView.TEXT; readAccurately(page) },
            onClose = { openPage = null },
        )
    }
}
