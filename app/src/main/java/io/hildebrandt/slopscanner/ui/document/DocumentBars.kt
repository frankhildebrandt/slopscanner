package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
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

/** Holds the main actions within reach of the thumb. The language model can be stopped from everywhere. */
@Composable
fun DocumentBottomBar(activity: Activity, onCancel: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Surface(tonalElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (activity is Activity.ReadingAccurately) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
            } else {
                actions()
            }
        }
    }
}

@Composable
fun RowScope.MainAction(@DrawableRes icon: Int, @StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick, Modifier.weight(1f), enabled) { ActionContent(icon, label) }
}

@Composable
fun RowScope.SecondAction(@DrawableRes icon: Int, @StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.weight(1f), enabled) { ActionContent(icon, label) }
}

@Composable
private fun ActionContent(@DrawableRes icon: Int, @StringRes label: Int) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(stringResource(label), maxLines = 1)
}
