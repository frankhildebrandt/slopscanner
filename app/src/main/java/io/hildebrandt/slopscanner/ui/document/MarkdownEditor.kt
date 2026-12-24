package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.TextSelection
import io.hildebrandt.slopscanner.document.toggleLinePrefix
import io.hildebrandt.slopscanner.document.toggleMarker
import io.hildebrandt.slopscanner.ui.IconAction

/** Edits Markdown with buttons for the common formats, so that nobody has to know the syntax. */
@Composable
fun MarkdownEditor(markdown: String, onEdit: (String) -> Unit, modifier: Modifier = Modifier) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(markdown)) }

    fun change(newValue: TextFieldValue) {
        if (newValue.text != value.text) onEdit(newValue.text)
        value = newValue
    }

    fun format(transform: TextSelection.() -> TextSelection) {
        val result = TextSelection(value.text, value.selection.min, value.selection.max).transform()
        change(TextFieldValue(result.text, TextRange(result.start, result.end)))
    }

    Column(modifier) {
        TextField(
            value = value,
            onValueChange = ::change,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 8.dp)) {
                IconAction(R.drawable.ic_title, R.string.format_heading) { format { toggleLinePrefix("## ") } }
                IconAction(R.drawable.ic_format_bold, R.string.format_bold) { format { toggleMarker("**") } }
                IconAction(R.drawable.ic_format_italic, R.string.format_italic) { format { toggleMarker("*") } }
                IconAction(R.drawable.ic_format_list_bulleted, R.string.format_list) { format { toggleLinePrefix("- ") } }
            }
        }
    }
}
