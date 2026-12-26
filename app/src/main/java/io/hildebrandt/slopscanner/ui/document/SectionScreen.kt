package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.rememberFindingActions
import io.hildebrandt.slopscanner.ui.stay.StayCard

/** Shows one [section] of the document on a screen of its own. */
@Composable
fun SectionScreen(
    section: DocumentSection,
    viewModel: DocumentViewModel,
    state: DocumentState,
    modelState: ModelState,
    snackbar: SnackbarHostState,
    onOpen: (page: Int) -> Unit,
    onClose: () -> Unit,
) {
    val document = viewModel.document
    Scaffold(
        topBar = { DocumentTopBar(stringResource(section.label), onClose) {} },
        bottomBar = { if (state.usesModel) DocumentBottomBar(state, onCancel = document::stopModel) {} },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            ActivityBar(state.activity, state.pages.size)
            val activity = state.activity
            if (activity is Activity.Importing) ImportView(activity.progress)
            else when (section) {
                DocumentSection.ARRANGE -> {
                    val actions = remember(document) { PageGridActions(onOpen, document::movePage, document::addPages) }
                    if (state.pages.isNotEmpty()) PageGrid(state, actions, Modifier.fillMaxSize())
                }
                DocumentSection.FINDINGS -> {
                    val actions = rememberFindingActions(snackbar)
                    FindingsList(state, actions) { StayCard(it, viewModel.reminder, actions.open, viewModel::refreshReminders) }
                }
                DocumentSection.EVENTS -> EventList(
                    state, modelState, snackbar, document::findEvents, viewModel::downloadModel, viewModel::cancelDownload,
                )
                DocumentSection.SUMMARY -> DocumentSummary(
                    state, modelState, document::summarize, viewModel::downloadModel, viewModel::cancelDownload,
                )
                DocumentSection.QUESTION -> DocumentQuestion(
                    state, modelState, document::ask, viewModel::downloadModel, viewModel::cancelDownload,
                )
            }
        }
    }
}
