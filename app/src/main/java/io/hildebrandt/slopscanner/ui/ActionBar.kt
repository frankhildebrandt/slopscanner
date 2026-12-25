package io.hildebrandt.slopscanner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Holds the main actions of a screen within reach of the thumb, and maybe a [note] below them. */
@Composable
fun ActionBar(note: @Composable () -> Unit = {}, actions: @Composable RowScope.() -> Unit) {
    val insets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.windowInsetsPadding(insets).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), content = actions)
            note()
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
