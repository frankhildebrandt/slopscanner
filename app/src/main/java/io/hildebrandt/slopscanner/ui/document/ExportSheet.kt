package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.export.ExportFormat
import io.hildebrandt.slopscanner.ui.IconAction

/** Lists every way to get the document out of the app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(actions: ExportActions, onDismiss: () -> Unit) {
    fun closeAnd(action: () -> Unit): () -> Unit = { onDismiss(); action() }

    @Composable
    fun FileActions(format: ExportFormat) {
        IconAction(R.drawable.ic_download, R.string.save, onClick = closeAnd { actions.save(format) })
        IconAction(R.drawable.ic_share, R.string.share, onClick = closeAnd { actions.share(format) })
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.export),
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            ExportRow(R.drawable.ic_picture_as_pdf, R.string.original_pdf, R.string.original_pdf_description) {
                FileActions(ExportFormat.ORIGINAL_PDF)
            }
            ExportRow(R.drawable.ic_picture_as_pdf, R.string.rebuilt_pdf, R.string.rebuilt_pdf_description) {
                FileActions(ExportFormat.REBUILT_PDF)
            }
            ExportRow(R.drawable.ic_picture_as_pdf, R.string.formatted_pdf, R.string.formatted_pdf_description) {
                IconAction(R.drawable.ic_print, R.string.save_or_print, onClick = closeAnd(actions.print))
            }
            ExportRow(R.drawable.ic_description, R.string.word, R.string.word_description) {
                FileActions(ExportFormat.WORD)
            }
            ExportRow(R.drawable.ic_description, R.string.markdown, R.string.markdown_description) {
                IconAction(R.drawable.ic_content_copy, R.string.copy, onClick = closeAnd(actions.copy))
                FileActions(ExportFormat.MARKDOWN)
            }
        }
    }
}

@Composable
private fun ExportRow(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes description: Int,
    actions: @Composable () -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(description)) },
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        trailingContent = { Row { actions() } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
