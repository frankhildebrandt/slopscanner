package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import io.hildebrandt.slopscanner.R

/** Asks before something is lost for good. The button to go on says what will be done: the [action]. */
@Composable
fun ConfirmDialog(
    @StringRes title: Int,
    @StringRes description: Int,
    @StringRes action: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(description)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Asks before all pages are made once more, because changes to their text will be lost. */
@Composable
fun RemakeDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) =
    ConfirmDialog(R.string.remake_pages_title, R.string.remake_pages_description, R.string.remake_pages, onConfirm, onDismiss)

/** Explains what straightening the lines is good for. If it [isOn] already, the pages are just made once more without it. */
@Composable
fun FollowLinesDialog(isOn: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    if (isOn) ConfirmDialog(
        R.string.straighten_lines_off_title, R.string.remake_pages_description, R.string.remake_pages, onConfirm, onDismiss,
    )
    else ConfirmDialog(
        R.string.straighten_lines_title, R.string.straighten_lines_description, R.string.straighten_lines, onConfirm, onDismiss,
    )
}

/** Asks for the name of the document, which is also the name of exported files. The current one is selected. */
@Composable
fun RenameDialog(name: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(name, TextRange(0, name.length)))
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                supportingText = { Text(stringResource(R.string.rename_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { onRename(value.text) },
            )
        },
        confirmButton = { TextButton(onClick = { onRename(value.text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
