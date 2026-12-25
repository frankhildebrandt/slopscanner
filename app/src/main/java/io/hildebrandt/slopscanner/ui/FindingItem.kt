package io.hildebrandt.slopscanner.ui

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.finding.Finding

private const val MAX_LINES = 4

/** A [finding] to copy. A tap on it does what it is meant for. */
@Composable
fun FindingItem(
    finding: Finding,
    actions: FindingActions,
    leading: @Composable () -> Unit = { Icon(painterResource(finding.kind.icon), contentDescription = null) },
) {
    val shape = Modifier.clip(MaterialTheme.shapes.large)
    ListItem(
        headlineContent = { Text(finding.text, maxLines = MAX_LINES, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(stringResource(finding.action)) },
        leadingContent = leading,
        trailingContent = { IconAction(R.drawable.ic_content_copy, R.string.copy) { actions.copy(finding.text) } },
        modifier = finding.link?.let { shape.clickable { actions.open(it) } } ?: shape,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}
