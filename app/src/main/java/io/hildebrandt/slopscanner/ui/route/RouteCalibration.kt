package io.hildebrandt.slopscanner.ui.route

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.CalibrationDraft
import io.hildebrandt.slopscanner.route.CalibrationIssue
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.route.parseMapCoordinates

@Composable
internal fun CalibrationStatus(draft: CalibrationDraft, onEdit: (Int) -> Unit) {
    val count = draft.anchors.size
    Text(stringResource(R.string.route_anchor_count, count), style = MaterialTheme.typography.titleSmall)
    val error = when (draft.issue) {
        CalibrationIssue.TOO_CLOSE -> R.string.route_anchor_close
        CalibrationIssue.SCALE -> R.string.route_anchor_scale
        CalibrationIssue.INCONSISTENT -> R.string.route_anchor_inconsistent
        CalibrationIssue.TOO_FEW, null -> null
    }
    when {
        error != null -> Text(stringResource(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
        count < 2 -> Text(stringResource(R.string.route_anchor_hint), style = MaterialTheme.typography.bodyMedium)
        count == 2 -> Text(stringResource(R.string.route_anchor_third), style = MaterialTheme.typography.bodyMedium)
        draft.canApply -> Text(stringResource(R.string.route_anchor_ready), style = MaterialTheme.typography.bodyMedium)
    }
    Column {
        draft.anchors.forEachIndexed { index, anchor ->
            TextButton(onClick = { onEdit(index) }) {
                Text("${index + 1} · ${anchor.coordinates}")
                Spacer(Modifier.size(8.dp))
                Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit), Modifier.size(18.dp))
            }
        }
    }
}

/** A text keyboard also has signs, separators and directions. A single field accepts a pair copied from a map app. */
@Composable
internal fun CoordinateDialog(draft: CalibrationDraft, onAdd: (GeoPoint) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    val editing = draft.editing
    var value by rememberSaveable(draft.pendingNumber) { mutableStateOf(editing?.coordinates.orEmpty()) }
    val point = remember(value) { parseMapCoordinates(value) }
    val invalid = value.isNotBlank() && point == null
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.route_coordinates)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    singleLine = true,
                    isError = invalid,
                    supportingText = { if (invalid) Text(stringResource(R.string.route_coordinate_invalid)) },
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { point?.let(onAdd) }),
                )
                Text(stringResource(R.string.route_coordinate_hint), style = MaterialTheme.typography.bodySmall)
                if (editing != null) {
                    TextButton(onClick = onRemove) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { point?.let(onAdd) }, enabled = point != null) {
                Text(stringResource(if (editing == null) R.string.route_add_anchor else R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
