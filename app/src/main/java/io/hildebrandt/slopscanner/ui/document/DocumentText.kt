package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.PageLabel
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.renderText

/**
 * The text of all pages to read and copy from. Above every page are links to its image and its editor, and the printed
 * page number, which is needed to quote from a book. After the language model has read a page, the text begins there.
 */
@Composable
fun DocumentText(
    state: DocumentState,
    onOpen: (page: Int) -> Unit,
    onEdit: (page: Int) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: (page: Int) -> Unit,
) {
    val activity = state.activity
    var startPage by rememberSaveable { mutableStateOf<Int?>(null) }
    if (activity is Activity.ReadingAccurately) {
        LaunchedEffect(Unit) { startPage = activity.page }
        ReadingView(state, activity)
        return
    }
    val resources = LocalResources.current
    val pages = state.pages.map { Triple(it.markdown, it.number, it.doubts) }
    val html = remember(pages, resources) {
        renderText(state, resources.getString(R.string.compare_hint)) { index ->
            val number = state.pages[index].number ?: (index + 1)
            PageLabel(
                title = resources.getString(R.string.page_number, number),
                original = resources.getString(R.string.original),
                edit = resources.getString(R.string.edit),
                number = number.toString(),
            )
        }
    }
    val uncertainPage = state.pages.indexOfFirst { it.isUncertain }
    Column(Modifier.fillMaxSize()) {
        if (state.isIdle && uncertainPage >= 0) AccurateSuggestion { onReadAccurately(uncertainPage) }
        HtmlView(
            html = html,
            modifier = Modifier.fillMaxSize(),
            startPage = startPage,
            onStarted = { startPage = null },
            onPage = onOpen,
            onEdit = { if (state.isIdle) onEdit(it) },
            onBlock = { if (state.isIdle) onCompare(it) },
        )
    }
}
