package io.hildebrandt.slopscanner.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.DOCUMENT_AGES

/** Lets the user choose how many days old a document has to be at least. */
@Composable
fun AgeChoice(minDays: Int, isEnabled: Boolean, onChoice: (Int) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(stringResource(R.string.age_choice)) },
        trailingContent = {
            Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ageLabel(minDays))
                    Icon(painterResource(R.drawable.ic_arrow_drop_down), contentDescription = null)
                }
                DropdownMenu(isOpen, onDismissRequest = { isOpen = false }) {
                    for (age in DOCUMENT_AGES) DropdownMenuItem(
                        text = { Text(ageLabel(age)) },
                        onClick = {
                            isOpen = false
                            onChoice(age)
                        },
                    )
                }
            }
        },
        modifier = Modifier.clickable(isEnabled) { isOpen = true },
    )
}

@Composable
private fun ageLabel(days: Int): String =
    if (days == 0) stringResource(R.string.age_all) else stringResource(R.string.age_older, days)
