package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.rememberPhoto
import okio.Path

private const val THUMBNAIL_SAMPLE_SIZE = 4
private const val SINGLE_PAGE_SAMPLE_SIZE = 2
private const val HELD_SCALE = 1.05f
private const val A4_RATIO = 210f / 297

/** What can be done with the pages of a document. Pages are counted from 0. */
class PageGridActions(
    val open: (page: Int) -> Unit,
    val move: (from: Int, to: Int) -> Unit,
    val add: (NewPages) -> Unit,
)

/**
 * All pages in their order, of which there must be at least one. They can be opened, dragged to another
 * place and added to. A single page is shown large.
 */
@Composable
fun PageGrid(state: DocumentState, actions: PageGridActions, modifier: Modifier = Modifier) {
    val grid = rememberLazyGridState()
    val drag = rememberPageDrag(grid, actions.move)
    SideEffect { drag.keepScrollPosition() }
    val isSingle = state.pages.size == 1
    LazyVerticalGrid(
        columns = if (isSingle) GridCells.Fixed(1) else GridCells.Adaptive(minSize = 144.dp),
        modifier = modifier.padding(horizontal = 16.dp),
        state = grid,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(state.pages, key = { _, page -> page.original.toFile() }) { index, page ->
            val file = page.original.toFile()
            val isHeld = drag.page == file
            PageTile(
                photo = page.photo,
                photoModifier = Modifier.readingMarks(state, index),
                sampleSize = if (isSingle) SINGLE_PAGE_SAMPLE_SIZE else THUMBNAIL_SAMPLE_SIZE,
                format = state.style.format,
                number = index + 1,
                modifier = (if (state.isIdle) Modifier.dragPage(file, drag) else Modifier)
                    .zIndex(if (isHeld) 1f else 0f)
                    .then(if (isHeld) Modifier.heldBy(drag) else Modifier.animateItem())
                    .movable(index, state.pages.lastIndex, isEnabled = state.isIdle, actions.move)
                    .clickable(enabled = drag.page == null) { actions.open(index) },
            )
        }
        item(key = "add", span = { GridItemSpan(maxLineSpan) }) { AddPages(isEnabled = state.isIdle, actions.add) }
    }
}

@Composable
private fun PageTile(
    photo: Path,
    sampleSize: Int,
    format: PageFormat?,
    number: Int,
    modifier: Modifier,
    photoModifier: Modifier,
) {
    val image = rememberPhoto(photo, sampleSize)
    val label = stringResource(R.string.page_number, number)
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = label }.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val paper = Modifier
            .fillMaxWidth()
            .shadow(1.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
        if (image == null) Box(paper.aspectRatio(A4_RATIO)) else PhotoOnSheet(image, format, paper, photoModifier)
        Text(number.toString(), style = MaterialTheme.typography.labelLarge)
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

/** The place for more pages at the end of the document. */
@Composable
private fun AddPages(isEnabled: Boolean, onPages: (NewPages) -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Box(Modifier.padding(top = 8.dp, bottom = 24.dp)) {
        OutlinedButton(onClick = { isMenuOpen = true }, enabled = isEnabled, modifier = Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Text(stringResource(R.string.add_page), Modifier.padding(start = 8.dp))
        }
        PageSourceMenu(isMenuOpen, onDismiss = { isMenuOpen = false }, onPages)
    }
}

/** Follows the finger. */
private fun Modifier.heldBy(drag: PageDrag): Modifier = graphicsLayer {
    val offset = drag.offset()
    translationX = offset.x
    translationY = offset.y
    scaleX = HELD_SCALE
    scaleY = HELD_SCALE
}

/** Offers moving to people who use a screen reader and cannot drag. */
@Composable
private fun Modifier.movable(index: Int, lastIndex: Int, isEnabled: Boolean, onMove: (Int, Int) -> Unit): Modifier {
    val forward = stringResource(R.string.move_forward)
    val back = stringResource(R.string.move_back)
    return semantics {
        customActions = buildList {
            if (isEnabled && index > 0) add(CustomAccessibilityAction(forward) { onMove(index, index - 1); true })
            if (isEnabled && index < lastIndex) add(CustomAccessibilityAction(back) { onMove(index, index + 1); true })
        }
    }
}
