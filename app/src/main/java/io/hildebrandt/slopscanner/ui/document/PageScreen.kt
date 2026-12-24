package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.SecondAction

/** What an open page shows. */
enum class PageView { PHOTO, TEXT, EDITOR }

/** Shows one page to compare its photo with its text, to correct it, or to replace or delete it. */
@Composable
fun PageScreen(
    viewModel: DocumentViewModel,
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
    var isDeleting by rememberSaveable { mutableStateOf(false) }

    if (isDeleting) {
        DeleteDialog(
            title = R.string.delete_page_title,
            description = R.string.delete_page_description,
            onDelete = { isDeleting = false; onClose(); viewModel.deletePage(current.original) },
            onDismiss = { isDeleting = false },
        )
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            DocumentTopBar(state.title ?: stringResource(R.string.untitled), onClose) {
                if (isEditing) {
                    IconAction(R.drawable.ic_check, R.string.done) { onOpen(page, PageView.TEXT) }
                } else {
                    IconAction(R.drawable.ic_edit, R.string.edit, state.isIdle) { onOpen(page, PageView.EDITOR) }
                    ReplaceAction(state.isIdle) { viewModel.addPages(it, replaced = listOf(current.original)) }
                    if (state.pages.size > 1) {
                        IconAction(R.drawable.ic_delete, R.string.delete_page, state.isIdle) { isDeleting = true }
                    }
                }
            }
        },
        bottomBar = {
            if (!isEditing) {
                DocumentBottomBar(state.activity, onCancel = viewModel::cancelReading) {
                    SecondAction(R.drawable.ic_ink_pen, R.string.read_accurately, state.isIdle, onReadAccurately)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = if (view == PageView.PHOTO) 0 else 1) {
                PageTab(R.string.tab_photo, isSelected = view == PageView.PHOTO) { onOpen(page, PageView.PHOTO) }
                PageTab(R.string.tab_text, isSelected = view != PageView.PHOTO) { onOpen(page, PageView.TEXT) }
            }
            if (state.pages.size > 1) PageBar(page, state.pages.size, onPage = { onOpen(it, view) })
            ActivityBar(state.activity, state.pages.size)
            key(current.original) {
                PageContent(
                    state = state,
                    index = page,
                    view = view,
                    onEdit = { viewModel.edit(current.original, it) },
                    onSplit = { viewModel.splitPage(current.original, it) },
                    onCompare = onCompare,
                    onReadAccurately = onReadAccurately,
                )
            }
        }
    }
}

@Composable
private fun PageTab(label: Int, isSelected: Boolean, onClick: () -> Unit) =
    Tab(isSelected, onClick, text = { Text(stringResource(label)) })

@Composable
private fun ReplaceAction(isEnabled: Boolean, onPages: (NewPages) -> Unit) {
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconAction(R.drawable.ic_swap, R.string.replace_page, isEnabled) { isMenuOpen = true }
        PageSourceMenu(isMenuOpen, onDismiss = { isMenuOpen = false }, onPages)
    }
}

/** While the language model reads, its work takes the place of the old text. */
@Composable
private fun PageContent(
    state: DocumentState,
    index: Int,
    view: PageView,
    onEdit: (String) -> Unit,
    onSplit: (fold: Float) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: () -> Unit,
) {
    val page = state.pages[index]
    val activity = state.activity
    when {
        view == PageView.PHOTO -> PagePhoto(state, index, onSplit)
        activity is Activity.ReadingAccurately -> ReadingView(state, activity)
        !state.isIdle -> Unit
        view == PageView.EDITOR -> MarkdownEditor(page.markdown, onEdit, Modifier.fillMaxSize())
        else -> PageText(page, index, onCompare, onReadAccurately, Modifier.fillMaxSize())
    }
}
