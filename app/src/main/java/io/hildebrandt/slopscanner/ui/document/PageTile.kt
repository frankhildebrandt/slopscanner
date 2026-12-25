package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.rememberPhoto

private const val THUMBNAIL_SAMPLE_SIZE = 4
private const val LARGE_SAMPLE_SIZE = 2
private const val A4_RATIO = 210f / 297

/** The page at [index] with its number and with what is being read on it. */
@Composable
fun PageTile(state: DocumentState, index: Int, modifier: Modifier, isLarge: Boolean = false) {
    val image = rememberPhoto(state.pages[index].photo, if (isLarge) LARGE_SAMPLE_SIZE else THUMBNAIL_SAMPLE_SIZE)
    val label = stringResource(R.string.page_number, index + 1)
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = label }.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val paper = Modifier
            .fillMaxWidth()
            .shadow(1.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
        if (image == null) Box(paper.aspectRatio(A4_RATIO)) else PhotoOnSheet(image, state.style.format, paper, Modifier.readingMarks(state, index))
        Text((index + 1).toString(), style = MaterialTheme.typography.labelLarge)
    }
}

/** Shows how the page at [index] is being read and what has been found on it. */
@Composable
private fun Modifier.readingMarks(state: DocumentState, index: Int): Modifier {
    val position = state.readingPosition(index)
    val lines = state.pages[index].newLines
    return when {
        position != null -> readingLine(position)
        lines.isNotEmpty() -> foundLines(lines)
        state.activity == Activity.ReadingFast(index) -> readingLight()
        else -> this
    }
}
