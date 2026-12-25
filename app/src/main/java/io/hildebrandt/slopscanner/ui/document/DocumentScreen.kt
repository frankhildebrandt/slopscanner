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

/** Shows one scan: the overview, or what has been opened from there, which is the [startPage] at first. */
@Composable
fun DocumentScreen(viewModel: DocumentViewModel, startPage: Int?, onClose: () -> Unit, onDelete: () -> Unit) {
    val document = viewModel.document
    val state by document.state.collectAsStateWithLifecycle()
    val modelState by viewModel.modelState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val screens = rememberSaveableStateHolder()
    var place by rememberSaveable { mutableStateOf(DocumentPlace(openPage = startPage)) }
    var comparedPlace by rememberSaveable { mutableStateOf<String?>(null) }
    var pageForModel by rememberSaveable { mutableStateOf<Int?>(null) }

    fun startReading(page: Int) {
        document.readAccurately(page)
        place = DocumentPlace(DocumentTab.TEXT)
    }

    fun readAccurately(page: Int) {
        if (modelState == ModelState.Ready) startReading(page) else pageForModel = page
    }

    NoticeEffect(state.notice, snackbar, onUndo = document::undo, onShown = document::noticeShown)

    pageForModel?.let { page ->
        ModelSheet(
            state = modelState,
            onDownload = viewModel::downloadModel,
            onCancelDownload = viewModel::cancelDownload,
            onRead = { pageForModel = null; startReading(page) },
            onDismiss = { pageForModel = null },
        )
    }

    comparedPlace?.let(BlockPlace::parse)?.let { block ->
        CompareSheet(
            place = block,
            load = document::compare,
            onSave = { comparison, parts -> document.edit(comparison, parts) },
            onDismiss = { comparedPlace = null },
        )
    }

    BackHandler(enabled = !place.isOverview) { place = place.back() }
    val editedPage = place.editedPage?.takeIf { it in state.pages.indices }
    val openPage = place.openPage?.takeIf { it in state.pages.indices }
    val section = place.section
    when {
        editedPage != null -> EditorScreen(document, state, editedPage, snackbar, onClose = { place = place.back() })
        openPage != null -> PageScreen(
            document = document,
            state = state,
            page = openPage,
            image = place.image,
            snackbar = snackbar,
            onPage = { place = place.copy(openPage = it) },
            onEdit = { place = place.copy(editedPage = openPage) },
            onReadAccurately = { readAccurately(openPage) },
            onClose = { place = place.back() },
        )
        section != null -> screens.SaveableStateProvider(section) {
            SectionScreen(
                section, viewModel, state, modelState, snackbar,
                onOpen = { place = place.copy(openPage = it, image = PageImage.SCAN) },
                onClose = { place = place.back() },
            )
        }
        else -> screens.SaveableStateProvider("overview") {
            DocumentOverview(
                viewModel, state, place, snackbar,
                onPlace = { place = it },
                onCompare = { comparedPlace = it.toString() },
                onReadAccurately = ::readAccurately,
                onClose = onClose,
                onDelete = onDelete,
            )
        }
    }
}
