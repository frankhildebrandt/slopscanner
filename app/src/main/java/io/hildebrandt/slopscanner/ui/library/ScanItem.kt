package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.storage.Excerpt
import io.hildebrandt.slopscanner.storage.Scan
import io.hildebrandt.slopscanner.storage.ScanMatch
import io.hildebrandt.slopscanner.ui.label
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.toJavaInstant

private const val THUMBNAIL_SAMPLE_SIZE = 8

private val dateFormat =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withZone(ZoneId.systemDefault())

/** A scan with what was found in it. */
@Composable
fun ScanItem(match: ScanMatch, onClick: () -> Unit) {
    val scan = match.scan
    ListItem(
        headlineContent = {
            Text(
                scan.title ?: stringResource(R.string.untitled),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = { match.excerpt?.let { ExcerptText(it) } ?: ScanDetails(scan) },
        leadingContent = { Thumbnail(scan.pages.first().photo, THUMBNAIL_SAMPLE_SIZE, Modifier.size(width = 48.dp, height = 60.dp)) },
        modifier = Modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}

@Composable
private fun ScanDetails(scan: Scan) {
    val pages = pluralStringResource(R.plurals.page_count, scan.pages.size, scan.pages.size)
    val kind = if (scan.kind == DocumentKind.OTHER) null else stringResource(scan.kind.label)
    Text(listOfNotNull(dateFormat.format(scan.createdAt.toJavaInstant()), pages, kind).joinToString(" · "))
}

/** The words that were searched for stand out. */
@Composable
private fun ExcerptText(excerpt: Excerpt) {
    val hit = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    val page = stringResource(R.string.page_number, excerpt.index + 1)
    val text = buildAnnotatedString {
        append("$page:")
        excerpt.words.forEachIndexed { index, word ->
            append(' ')
            if (index in excerpt.hits) withStyle(hit) { append(word) } else append(word)
        }
    }
    Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
