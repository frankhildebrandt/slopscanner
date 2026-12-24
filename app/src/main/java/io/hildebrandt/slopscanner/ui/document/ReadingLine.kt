package io.hildebrandt.slopscanner.ui.document

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R

private val LINE_WIDTH = 2.dp
private val BOOKMARK_SIZE = 24.dp
private val UNREAD_SHADE = Color.Black.copy(alpha = 0.35f)

/** Marks how far a photo has been read, from 0 at the top to 1 at the bottom, and shades the rest of it. Does nothing if that is unknown. */
@Composable
fun Modifier.readingLine(position: Float?): Modifier {
    if (position == null) return this
    val animated by animateFloatAsState(position, spring(stiffness = Spring.StiffnessLow))
    val color = MaterialTheme.colorScheme.tertiary
    val bookmark = painterResource(R.drawable.ic_bookmark)
    return drawWithContent {
        drawContent()
        val y = size.height * animated
        drawRect(UNREAD_SHADE, Offset(0f, y), Size(size.width, size.height - y))
        drawLine(color, Offset(0f, y), Offset(size.width, y), LINE_WIDTH.toPx())
        val bookmarkSize = BOOKMARK_SIZE.toPx()
        translate(size.width - bookmarkSize, (y - bookmarkSize / 6).coerceAtMost(size.height - bookmarkSize)) {
            with(bookmark) { draw(Size(bookmarkSize, bookmarkSize), colorFilter = ColorFilter.tint(color)) }
        }
    }
}
