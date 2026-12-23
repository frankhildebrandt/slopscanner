package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
fun DocumentTopBar(
    title: String,
    editing: Boolean,
    canEdit: Boolean,
    onClose: () -> Unit,
    onEdit: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { IconAction(R.drawable.ic_arrow_back, R.string.back, onClick = onClose) },
        actions = {
            when {
                editing -> IconAction(R.drawable.ic_check, R.string.done) { onEdit(false) }
                canEdit -> {
                    IconAction(R.drawable.ic_edit, R.string.edit) { onEdit(true) }
                    IconAction(R.drawable.ic_delete, R.string.delete, onClick = onDelete)
                }
            }
        },
    )
}

/** The main actions within reach of the thumb. */
@Composable
fun DocumentActions(
    activity: Activity,
    canExport: Boolean,
    onReadAccurately: () -> Unit,
    onCancel: () -> Unit,
    onExport: () -> Unit,
) {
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
                val isIdle = activity == Activity.Idle
                OutlinedButton(onClick = onReadAccurately, enabled = isIdle, modifier = Modifier.weight(1f)) {
                    ButtonContent(R.drawable.ic_ink_pen, R.string.read_accurately)
                }
                Button(onClick = onExport, enabled = isIdle && canExport, modifier = Modifier.weight(1f)) {
                    ButtonContent(R.drawable.ic_share, R.string.export)
                }
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: Int, label: Int) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(stringResource(label), maxLines = 1)
}

@Composable
fun DeleteDialog(onDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_description)) },
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
