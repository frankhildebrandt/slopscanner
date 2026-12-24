package io.hildebrandt.slopscanner.ui.library

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import io.hildebrandt.slopscanner.R

/** The orange sign of the app. */
@Composable
fun Bookmark(modifier: Modifier = Modifier) {
    Icon(
        painterResource(R.drawable.ic_bookmark),
        contentDescription = null,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.tertiary,
    )
}
