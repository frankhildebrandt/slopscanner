package io.hildebrandt.slopscanner.ui.capture

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.capture.Hint

/** What to do for a better photo, or what went wrong. It is read out by screen readers whenever it changes. */
@Composable
fun HintLabel(viewModel: CaptureViewModel, modifier: Modifier = Modifier) {
    val message = if (viewModel.hasFailed) R.string.camera_failed else viewModel.hint?.message
    Box(modifier, contentAlignment = Alignment.Center) {
        if (message != null) Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text(
                stringResource(message),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@get:StringRes
private val Hint.message: Int
    get() = when (this) {
        Hint.FIND_PAGE -> R.string.hint_find_page
        Hint.MORE_LIGHT -> R.string.hint_more_light
        Hint.CLOSER -> R.string.hint_closer
        Hint.FARTHER -> R.string.hint_farther
        Hint.TURN -> R.string.hint_turn
        Hint.FROM_ABOVE -> R.string.hint_from_above
        Hint.REFLECTION -> R.string.hint_reflection
        Hint.HOLD_STILL -> R.string.hint_hold_still
        Hint.NEXT_PAGE -> R.string.hint_next_page
    }
