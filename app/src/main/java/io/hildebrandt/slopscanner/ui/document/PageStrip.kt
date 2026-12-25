package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.IconAction

/** Tells how many pages there are and lets the user add some. Only several ones can be put in another order. */
@Composable
fun PageStripHeader(state: DocumentState, onArrange: () -> Unit, onAdd: (NewPages) -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val count = state.pages.size
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(pluralStringResource(R.plurals.page_count, count, count), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (count > 1) TextButton(onArrange) { Text(stringResource(R.string.arrange)) }
        Box {
            IconAction(R.drawable.ic_add, R.string.add_page, state.isIdle) { isMenuOpen = true }
            PageSourceMenu(isMenuOpen, onDismiss = { isMenuOpen = false }, onAdd)
        }
    }
}

/** All pages side by side, so that there is still room below them. A single page is shown large. */
@Composable
fun PageStrip(state: DocumentState, onOpen: (page: Int) -> Unit) {
    val isSingle = state.pages.size == 1
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, if (isSingle) Alignment.CenterHorizontally else Alignment.Start),
    ) {
        itemsIndexed(state.pages, key = { _, page -> page.original.toString() }) { index, _ ->
            PageTile(state, index, Modifier.width(if (isSingle) 260.dp else 112.dp).clickable { onOpen(index) }, isLarge = isSingle)
        }
    }
}
