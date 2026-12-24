package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.Comparison
import io.hildebrandt.slopscanner.ui.rememberPhoto
import kotlin.math.roundToInt

/** How large a line of the photo is shown. A long line is scrolled rather than made too small to read. */
private val MIN_LINE_HEIGHT = 14.dp
private val MAX_LINE_HEIGHT = 32.dp
private val MAX_HEIGHT = 220.dp

/** Shows the piece of the photo that belongs to the [part] of a block of text. */
@Composable
fun PhotoStrip(comparison: Comparison, part: Int, modifier: Modifier = Modifier) {
    val image = rememberPhoto(comparison.page.photo) ?: return
    val excerpt = comparison.excerpts[part]
    val box = excerpt.box
    val ratio = image.width.toFloat() / comparison.size.width
    val painter = BitmapPainter(
        image = image,
        srcOffset = IntOffset((box.left * ratio).roundToInt(), (box.top * ratio).roundToInt()),
        srcSize = IntSize((box.width * ratio).toInt(), (box.height * ratio).toInt()),
    )
    BoxWithConstraints(
        modifier.heightIn(max = MAX_HEIGHT).clip(RoundedCornerShape(12.dp)).background(Color.White),
    ) {
        val lineHeight = (maxWidth * excerpt.lineHeight / box.width).coerceIn(MIN_LINE_HEIGHT, MAX_LINE_HEIGHT)
        val scale = with(LocalDensity.current) { lineHeight.toPx() / excerpt.lineHeight }
        val size = with(LocalDensity.current) { (box.width * scale).toDp() to (box.height * scale).toDp() }
        Image(
            painter = painter,
            contentDescription = stringResource(R.string.tab_photo),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState())
                .size(size.first, size.second),
            contentScale = ContentScale.FillBounds,
        )
    }
}
