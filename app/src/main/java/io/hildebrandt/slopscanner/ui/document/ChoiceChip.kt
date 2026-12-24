package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import io.hildebrandt.slopscanner.R

/** A chip that shows the current choice and opens a menu with all others. */
@Composable
fun <T> ChoiceChip(
    current: T,
    choices: List<T>,
    label: @Composable (T) -> String,
    @DrawableRes icon: Int? = null,
    onChoice: (T) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { isOpen = true },
            label = { Text(label(current)) },
            leadingIcon = icon?.let { { Icon(painterResource(it), contentDescription = null, Modifier.size(AssistChipDefaults.IconSize)) } },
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
