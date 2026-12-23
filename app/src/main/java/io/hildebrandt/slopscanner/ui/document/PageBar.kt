package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.ui.IconAction

/** Turns the pages of a document, which are counted from 0. */
@Composable
fun PageBar(page: Int, pageCount: Int, onPage: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(R.drawable.ic_chevron_left, R.string.previous_page, enabled = page > 0) { onPage(page - 1) }
        Text(stringResource(R.string.page_of, page + 1, pageCount), style = MaterialTheme.typography.labelLarge)
        IconAction(R.drawable.ic_chevron_right, R.string.next_page, enabled = page < pageCount - 1) { onPage(page + 1) }
    }
}
