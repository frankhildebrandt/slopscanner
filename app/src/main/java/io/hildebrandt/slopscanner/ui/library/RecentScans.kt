package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.Scan
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.toJavaInstant

private const val SAMPLE_SIZE = 4
private const val PAGE_RATIO = 4f / 5

private val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())

/** The first pages of the latest [scans], large enough to know them again at a glance. */
@Composable
fun RecentScans(scans: List<Scan>, onOpen: (id: String) -> Unit) = LazyRow(
    contentPadding = PaddingValues(horizontal = 8.dp),
) {
    items(scans, key = { it.id }) { RecentScan(it, onClick = { onOpen(it.id) }) }
}

@Composable
private fun RecentScan(scan: Scan, onClick: () -> Unit) = Column(
    Modifier.width(148.dp).clip(MaterialTheme.shapes.large).clickable(onClick = onClick).padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    Thumbnail(scan.pages.first().photo, SAMPLE_SIZE, Modifier.fillMaxWidth().aspectRatio(PAGE_RATIO))
    Text(
        scan.title ?: stringResource(R.string.untitled),
        Modifier.padding(top = 4.dp),
        fontWeight = FontWeight.Medium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        dateFormat.format(scan.createdAt.toJavaInstant()),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}
