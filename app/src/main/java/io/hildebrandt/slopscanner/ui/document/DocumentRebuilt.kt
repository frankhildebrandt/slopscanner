package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentPage
import io.hildebrandt.slopscanner.session.DocumentState

/** Sharp enough for the width of a phone. A page has to be opened to look at it in its full size. */
private const val MAX_EDGE = 1600
private const val A4_RATIO = 210f / 297

/** All pages as they look when they are set again, one below the other. A tap opens a page to enlarge it. */
@Composable
fun DocumentRebuilt(state: DocumentState, rebuild: suspend (DocumentPage, maxEdge: Int?) -> Photo, onOpen: (page: Int) -> Unit) {
    val activity = state.activity
    if (activity is Activity.ReadingFast) return
    if (activity is Activity.ReadingAccurately) return ReadingView(state, activity)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(state.pages, key = { _, page -> page.original.toString() }) { index, page ->
            RebuiltPage(page, index + 1, state.style, rebuild, onOpen = { onOpen(index) })
        }
    }
}

/** As large as an A4 page until it is ready, so that not all pages are set again at once. */
@Composable
private fun RebuiltPage(
    page: DocumentPage,
    number: Int,
    style: PageStyle,
    rebuild: suspend (DocumentPage, maxEdge: Int?) -> Photo,
    onOpen: () -> Unit,
) {
    val image = rememberRebuilt(page, style.look) { rebuild(it, MAX_EDGE) }
    val label = stringResource(R.string.page_number, number)
    val paper = Modifier
        .fillMaxWidth()
        .shadow(1.dp)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
        .semantics { contentDescription = label }
        .clickable(onClick = onOpen)
    if (image == null) Rebuilding(Modifier.fillMaxWidth().aspectRatio(A4_RATIO)) else PhotoOnSheet(image, style.format, paper)
}
