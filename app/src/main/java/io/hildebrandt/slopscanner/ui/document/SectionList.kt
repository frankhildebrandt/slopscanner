package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.MarkerColor

/** Leads to what the app knows about the document, and says what is there. */
@Composable
fun SectionList(
    state: DocumentState,
    onOpen: (DocumentSection) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    val found = state.codes.map { it.content } + state.findings.map { it.text }
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column {
            val doubts = state.doubtfulPlaces
            if (state.isIdle && doubts.isNotEmpty()) {
                SectionItem(
                    icon = R.drawable.ic_help,
                    title = R.string.doubts,
                    description = stringResource(R.string.doubts_description),
                    count = { MarkedCount(doubts.size) },
                ) { onCompare(doubts.first()) }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
            SectionItem(
                icon = R.drawable.ic_data,
                title = DocumentSection.FINDINGS.label,
                description = found.joinToString().ifEmpty { stringResource(R.string.no_findings_short) },
                count = { if (found.isNotEmpty()) Text(found.size.toString(), style = MaterialTheme.typography.labelLarge) },
            ) { onOpen(DocumentSection.FINDINGS) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SectionItem(
                icon = R.drawable.ic_description,
                title = DocumentSection.SUMMARY.label,
                description = stringResource(summaryLabel(state)),
            ) { onOpen(DocumentSection.SUMMARY) }
        }
    }
}

@StringRes
private fun summaryLabel(state: DocumentState): Int = when {
    state.summary == null -> R.string.summary_missing
    state.isSummaryOutdated -> R.string.summary_old
    else -> R.string.saved
}

/** Has the color of the marks in the text. */
@Composable
private fun MarkedCount(count: Int) = Surface(shape = CircleShape, color = MarkerColor, contentColor = Color.Black) {
    Text(count.toString(), Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun SectionItem(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    description: String,
    count: @Composable () -> Unit = {},
    onClick: () -> Unit,
) = ListItem(
    headlineContent = { Text(stringResource(title)) },
    supportingContent = { Text(description, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    leadingContent = { Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    trailingContent = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            count()
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    },
    modifier = Modifier.clickable(onClick = onClick),
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
)
