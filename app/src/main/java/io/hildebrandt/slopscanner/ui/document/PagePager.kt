package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import io.hildebrandt.slopscanner.session.DocumentState
import kotlinx.coroutines.flow.drop

/** Turns the pages by swiping. While the text [isEditing], a finger moves the cursor instead. */
@Composable
fun PagePager(
    state: DocumentState,
    page: Int,
    isEditing: Boolean,
    onPage: (Int) -> Unit,
    content: @Composable (page: Int) -> Unit,
) {
    val pager = rememberPagerState(initialPage = page) { state.pages.size }
    val currentOnPage by rememberUpdatedState(onPage)
    LaunchedEffect(page) { if (pager.currentPage != page) pager.animateScrollToPage(page) }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { currentOnPage(it) } }
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !isEditing && state.isIdle,
        key = { state.pages.getOrNull(it)?.original?.toString() ?: it },
    ) { index -> if (index in state.pages.indices) content(index) }
}
