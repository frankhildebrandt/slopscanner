package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.rememberPhoto

private const val PHOTO_SAMPLE_SIZE = 2

/** Shows how the language model works its way down a page, and below it what it has written so far. */
@Composable
fun ReadingView(state: DocumentState, activity: Activity.ReadingAccurately) {
    val image = rememberPhoto(state.pages[activity.page].photo, PHOTO_SAMPLE_SIZE)
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            image?.let { PhotoOnSheet(it, state.style.format, Modifier.shadow(1.dp), Modifier.readingLine(activity.position)) }
        }
        HorizontalDivider()
        GrowingText(activity.text, Modifier.weight(1f).fillMaxWidth())
    }
}

/** Shows the text while it is being written and follows its end. */
@Composable
fun GrowingText(text: String, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    LaunchedEffect(text) { scroll.scrollTo(scroll.maxValue) }
    Text(text, modifier.verticalScroll(scroll).padding(16.dp))
}
