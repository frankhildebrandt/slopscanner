package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.PageLabel
import io.hildebrandt.slopscanner.document.renderPages
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState

/**
 * The text of all pages to read and copy from. Every page begins with a link that opens it for editing and
 * shows the printed page number, which is needed to quote from a book.
 */
@Composable
fun DocumentText(
    state: DocumentState,
    onEdit: (page: Int) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: (page: Int) -> Unit,
) {
    val activity = state.activity
    if (activity is Activity.ReadingAccurately) {
        ReadingView(state, activity)
        return
    }
    val resources = LocalResources.current
    val pages = state.pages.map { it.markdown to it.number }
    val html = remember(pages, resources) {
        renderPages(pages.map { it.first }, resources.getString(R.string.compare_hint)) { index ->
            val number = pages[index].second ?: (index + 1)
            PageLabel(resources.getString(R.string.edit_page, number), number.toString())
        }
    }
    val uncertainPage = state.pages.indexOfFirst { it.isUncertain }
    Column(Modifier.fillMaxSize()) {
        if (state.isIdle && uncertainPage >= 0) AccurateSuggestion { onReadAccurately(uncertainPage) }
        HtmlView(
            html = html,
            modifier = Modifier.fillMaxSize(),
            onPage = { if (state.isIdle) onEdit(it) },
            onBlock = { if (state.isIdle) onCompare(it) },
        )
    }
}
