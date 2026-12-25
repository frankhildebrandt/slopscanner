package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.ui.label

/** What the app has recognized or chosen itself and the user can change. */
enum class DocumentChoice(@StringRes val label: Int, @DrawableRes val icon: Int) {
    KIND(R.string.choice_kind, R.drawable.ic_label),
    FORMAT(R.string.choice_format, R.drawable.ic_description),
    LOOK(R.string.choice_look, R.drawable.ic_photo_library),
}

/** What is chosen now. */
@Composable
fun DocumentChoice.current(state: DocumentState): String = when (this) {
    DocumentChoice.KIND -> stringResource(state.kind.label)
    DocumentChoice.FORMAT -> formatLabel(state.style.format)
    DocumentChoice.LOOK -> stringResource(state.style.look.label)
}

/** Lets the user correct the kind and the paper size that were recognized, or choose the colors. Closed without a [choice]. */
@Composable
fun ChoiceMenu(choice: DocumentChoice?, state: DocumentState, document: OpenDocument, onDismiss: () -> Unit) {
    val style = state.style
    DropdownMenu(expanded = choice != null, onDismissRequest = onDismiss) {
        when (choice) {
            DocumentChoice.KIND -> Choices(state.kind, DocumentKind.entries, { stringResource(it.label) }) { onDismiss(); document.changeKind(it) }
            DocumentChoice.FORMAT -> Choices(style.format, listOf(null) + PageFormat.entries, { formatLabel(it) }) {
                onDismiss()
                document.changeStyle(style.copy(format = it))
            }
            DocumentChoice.LOOK -> Choices(style.look, PageLook.entries, { stringResource(it.label) }) {
                onDismiss()
                document.changeStyle(style.copy(look = it))
            }
            null -> Unit
        }
    }
}

@Composable
private fun <T> Choices(current: T, choices: List<T>, label: @Composable (T) -> String, onChoice: (T) -> Unit) {
    for (choice in choices) {
        DropdownMenuItem(
            text = { Text(label(choice)) },
            onClick = { onChoice(choice) },
            trailingIcon = { if (choice == current) Icon(painterResource(R.drawable.ic_check), stringResource(R.string.current_choice)) },
        )
    }
}

@Composable
private fun formatLabel(format: PageFormat?): String {
    if (format == null) return stringResource(R.string.format_free)
    val title = format.title ?: stringResource(R.string.format_book)
    return stringResource(R.string.format_size, title, format.width, format.height)
}

private val PageLook.label: Int
    get() = when (this) {
        PageLook.COLOR -> R.string.look_color
        PageLook.GRAY -> R.string.look_gray
        PageLook.BLACK_WHITE -> R.string.look_black_white
        PageLook.ORIGINAL -> R.string.look_original
    }
