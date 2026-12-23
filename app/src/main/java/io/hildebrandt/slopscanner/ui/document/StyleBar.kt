package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle

/** Lets the user correct the paper size that was recognized and choose the colors. */
@Composable
fun StyleBar(style: PageStyle, onStyle: (PageStyle) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChoiceChip(style.format, listOf(null) + PageFormat.entries, { formatLabel(it) }) { onStyle(style.copy(format = it)) }
        ChoiceChip(style.look, PageLook.entries, { stringResource(it.label) }) { onStyle(style.copy(look = it)) }
    }
}

/** A chip that shows the current choice and opens a menu with all others. */
@Composable
private fun <T> ChoiceChip(current: T, choices: List<T>, label: @Composable (T) -> String, onChoice: (T) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { isOpen = true },
            label = { Text(label(current)) },
            trailingIcon = { Icon(painterResource(R.drawable.ic_arrow_drop_down), contentDescription = null) },
        )
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            for (choice in choices) {
                DropdownMenuItem(
                    text = { Text(label(choice)) },
                    onClick = { isOpen = false; onChoice(choice) },
                    trailingIcon = {
                        if (choice == current) Icon(painterResource(R.drawable.ic_check), stringResource(R.string.current_choice))
                    },
                )
            }
        }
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
