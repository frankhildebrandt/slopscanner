package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.documentTitle
import io.hildebrandt.slopscanner.storage.Scan
import io.hildebrandt.slopscanner.ui.rememberPhoto
import java.io.File
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val THUMBNAIL_SAMPLE_SIZE = 8

private val dateFormat =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withZone(ZoneId.systemDefault())

@Composable
fun ScanItem(scan: Scan, onClick: () -> Unit) {
    val title = remember(scan.markdown) { documentTitle(scan.markdown) }
    ListItem(
        headlineContent = {
            Text(title ?: stringResource(R.string.untitled), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = { ScanDetails(scan) },
        leadingContent = { Thumbnail(scan.pages.first().photo) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun ScanDetails(scan: Scan) {
    val pages = pluralStringResource(R.plurals.page_count, scan.pages.size, scan.pages.size)
    Text("${dateFormat.format(scan.createdAt)} · $pages")
}

@Composable
private fun Thumbnail(photo: File) {
    val image = rememberPhoto(photo, THUMBNAIL_SAMPLE_SIZE)
    Box(
        Modifier
            .size(width = 48.dp, height = 60.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        image?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}
