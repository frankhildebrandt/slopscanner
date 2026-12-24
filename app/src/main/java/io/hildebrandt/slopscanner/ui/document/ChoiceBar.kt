package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.label

/** Lets the user correct the kind and the paper size that were recognized and choose the colors. */
@Composable
fun ChoiceBar(state: DocumentState, onKind: (DocumentKind) -> Unit, onStyle: (PageStyle) -> Unit) {
    val style = state.style
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChoiceChip(state.kind, DocumentKind.entries, { stringResource(it.label) }, R.drawable.ic_label, onKind)
        ChoiceChip(style.format, listOf(null) + PageFormat.entries, { formatLabel(it) }) { onStyle(style.copy(format = it)) }
        ChoiceChip(style.look, PageLook.entries, { stringResource(it.label) }) { onStyle(style.copy(look = it)) }
    }
}

@Composable
private fun formatLabel(format: PageFormat?): String {
    if (format == null) return stringResource(R.string.format_free)
    val title = format.title ?: stringResource(R.string.format_book)
    return stringResource(R.string.format_size, title, format.width, format.height)
}

private val PageLook.label: Int
    get() = when (this) {
        PageLook.COLOR -> R.string.look_color
        PageLook.GRAY -> R.string.look_gray
        PageLook.BLACK_WHITE -> R.string.look_black_white
        PageLook.ORIGINAL -> R.string.look_original
    }
