package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.page.Fold
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentPage
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.SecondAction

/** What an open page shows. */
enum class PageView { PHOTO, TEXT, REBUILT, EDITOR }

private enum class PageDialog { TURN, DELETE }

/** Shows one page to compare its photo with its text, to correct it, or to turn, replace or delete it. */
@Composable
fun PageScreen(
    document: OpenDocument,
    state: DocumentState,
    page: Int,
    view: PageView,
    snackbar: SnackbarHostState,
    onOpen: (page: Int, view: PageView) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: () -> Unit,
    onClose: () -> Unit,
) {
    val current = state.pages[page]
    val isEditing = view == PageView.EDITOR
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
        modifier = Modifier.imePadding(),
        topBar = {
            DocumentTopBar(state.title ?: stringResource(R.string.untitled), onClose) {
                if (isEditing) {
                    IconAction(R.drawable.ic_check, R.string.done) { onOpen(page, PageView.TEXT) }
                } else {
                    IconAction(R.drawable.ic_edit, R.string.edit, state.isIdle) { onOpen(page, PageView.EDITOR) }
                    PageMenu(
                        isEnabled = state.isIdle,
                        onTurn = { if (current.isCorrected) dialog = PageDialog.TURN else document.turnPage(current.original) },
                        onReplace = { document.addPages(it, replaced = listOf(current.original)) },
                        onDelete = if (state.pages.size > 1) ({ dialog = PageDialog.DELETE }) else null,
                    )
                }
            }
        },
        bottomBar = {
            if (!isEditing) {
                DocumentBottomBar(state, onCancel = document::stopModel) {
                    SecondAction(R.drawable.ic_ink_pen, R.string.read_accurately, state.isIdle, onReadAccurately)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PageTabs(view, onView = { onOpen(page, it) })
            if (state.pages.size > 1) PageBar(page, state.pages.size, onPage = { onOpen(it, view) })
            ActivityBar(state.activity, state.pages.size)
            PagePager(state, page, isEditing, onPage = { onOpen(it, view) }) { index ->
                val shown = state.pages[index]
                PageContent(
                    state = state,
                    index = index,
                    view = view,
                    onEdit = { document.edit(shown.original, it) },
                    suggestFold = document::suggestFold,
                    rebuild = { document.rebuild(it, maxEdge = null) },
                    onSplit = { document.splitPage(shown, it) },
                    onCompare = onCompare,
                    onReadAccurately = onReadAccurately,
                )
            }
        }
    }
}

/** The editor belongs to the text. */
@Composable
private fun PageTabs(view: PageView, onView: (PageView) -> Unit) {
    val tabs = listOf(PageView.PHOTO to R.string.tab_original, PageView.TEXT to R.string.tab_text, PageView.REBUILT to R.string.tab_rebuilt)
    val selected = if (view == PageView.EDITOR) PageView.TEXT else view
    PrimaryTabRow(selectedTabIndex = tabs.indexOfFirst { it.first == selected }) {
        for ((tab, label) in tabs) Tab(tab == selected, onClick = { onView(tab) }, text = { Text(stringResource(label)) })
    }
}

/** While new pages are prepared or the language model reads, that work takes the place of the page. */
@Composable
private fun PageContent(
    state: DocumentState,
    index: Int,
    view: PageView,
    onEdit: (String) -> Unit,
    suggestFold: suspend (DocumentPage) -> Fold,
    rebuild: suspend (DocumentPage) -> Photo,
    onSplit: (Fold) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: () -> Unit,
) {
    val page = state.pages[index]
    val activity = state.activity
    when {
        activity is Activity.Importing -> ImportView(activity.progress)
        view == PageView.PHOTO -> PagePhoto(state, index, suggestFold, onSplit)
        activity is Activity.ReadingAccurately -> ReadingView(state, activity)
        activity is Activity.ReadingFast -> Unit
        view == PageView.REBUILT -> RebuiltView(page, state.style, rebuild)
        view == PageView.EDITOR -> MarkdownEditor(page.markdown, onEdit, Modifier.fillMaxSize())
        else -> PageText(page, index, state.isIdle, onCompare, onReadAccurately, Modifier.fillMaxSize())
    }
}
