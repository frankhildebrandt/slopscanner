package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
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
import io.hildebrandt.slopscanner.ui.rememberPhoto
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.toJavaInstant
import okio.Path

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
        leadingContent = { Thumbnail(scan.pages.first().photo) },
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

/** Shows the top of the page, because a letterhead or a heading tells documents apart best. */
@Composable
private fun Thumbnail(photo: Path) {
    val image = rememberPhoto(photo, THUMBNAIL_SAMPLE_SIZE)
    Box(
        Modifier
            .size(width = 48.dp, height = 60.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
    ) {
        image?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), Alignment.TopCenter, ContentScale.Crop) }
    }
}
