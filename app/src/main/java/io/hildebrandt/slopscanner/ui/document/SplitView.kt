package io.hildebrandt.slopscanner.ui.document

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R

private val LINE_WIDTH = 2.dp

/** Both pages have to be wide enough to show something. */
private val FOLDS = 0.1f..0.9f

/** Lets the user move a line onto the fold of an open book and split it there. */
@Composable
fun SplitView(image: ImageBitmap, onSplit: (fold: Float) -> Unit, onCancel: () -> Unit) {
    var fold by rememberSaveable { mutableFloatStateOf(0.5f) }
    val description = stringResource(R.string.split_page)
    BackHandler(onBack = onCancel)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(R.string.split_hint))
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.tab_photo),
            modifier = Modifier.fillMaxWidth().foldLine(fold, MaterialTheme.colorScheme.tertiary),
            contentScale = ContentScale.FillWidth,
        )
        Slider(
            value = fold,
            onValueChange = { fold = it.coerceIn(FOLDS) },
            modifier = Modifier.semantics { contentDescription = description },
            colors = SliderDefaults.colors(activeTrackColor = MaterialTheme.colorScheme.secondaryContainer),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onCancel, Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
            Button(onClick = { onSplit(fold) }, Modifier.weight(1f)) { Text(stringResource(R.string.split_here)) }
        }
    }
}

private fun Modifier.foldLine(fold: Float, color: Color): Modifier = drawWithContent {
    drawContent()
    val x = size.width * fold
    drawLine(color, Offset(x, 0f), Offset(x, size.height), LINE_WIDTH.toPx())
}
