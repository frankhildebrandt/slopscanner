package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.Fold

private val LINE_WIDTH = 2.dp
private val HANDLE_RADIUS = 14.dp
private val TOUCH_HEIGHT = 48.dp

/** Both pages have to be wide enough to show something. */
private val FOLDS = 0.1f..0.9f

/** A photo with a line across it. Each end of the line can be moved along the edge of the photo. */
@Composable
fun FoldPicker(image: ImageBitmap, fold: Fold, onChange: (Fold) -> Unit) {
    Box {
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.tab_photo),
            modifier = Modifier
                .padding(vertical = TOUCH_HEIGHT / 2)
                .aspectRatio(image.width.toFloat() / image.height)
                .foldLine(fold, MaterialTheme.colorScheme.tertiary),
        )
        Column(Modifier.matchParentSize(), verticalArrangement = Arrangement.SpaceBetween) {
            InvisibleSlider(R.string.fold_top, fold.top) { onChange(fold.copy(top = it)) }
            InvisibleSlider(R.string.fold_bottom, fold.bottom) { onChange(fold.copy(bottom = it)) }
        }
    }
}

/** Moves one end of the line, which is drawn as its handle. */
@Composable
private fun InvisibleSlider(@StringRes label: Int, position: Float, onMove: (Float) -> Unit) {
    val description = stringResource(label)
    Slider(
        value = position,
        onValueChange = { onMove(it.coerceIn(FOLDS)) },
        modifier = Modifier.height(TOUCH_HEIGHT).semantics { contentDescription = description },
        colors = SliderDefaults.colors(Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent),
    )
}

private fun Modifier.foldLine(fold: Fold, color: Color): Modifier = drawWithContent {
    drawContent()
    val top = Offset(size.width * fold.top, 0f)
    val bottom = Offset(size.width * fold.bottom, size.height)
    drawLine(color, top, bottom, LINE_WIDTH.toPx())
    for (end in listOf(top, bottom)) drawCircle(color, HANDLE_RADIUS.toPx(), end)
}
