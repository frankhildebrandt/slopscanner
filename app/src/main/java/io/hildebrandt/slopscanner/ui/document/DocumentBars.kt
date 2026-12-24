package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.ui.ActionBar
import io.hildebrandt.slopscanner.ui.IconAction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { IconAction(R.drawable.ic_arrow_back, R.string.back, onClick = onBack) },
        actions = actions,
    )
}

/** Shows the [actions], or the one to stop the language model while it is reading. */
@Composable
fun DocumentBottomBar(activity: Activity, onCancel: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    ActionBar {
        if (activity is Activity.ReadingAccurately) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
        } else {
            actions()
        }
    }
}
