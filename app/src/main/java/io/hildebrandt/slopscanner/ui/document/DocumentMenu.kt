package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.MenuItem
import io.hildebrandt.slopscanner.ui.tagLabels

/** What can be done to the document as a whole. Without photos its pages cannot be made again. */
@Composable
fun DocumentMenu(
    document: OpenDocument,
    state: DocumentState,
    onRename: () -> Unit,
    onRemake: () -> Unit,
    onFollowLines: () -> Unit,
    onDelete: () -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var openChoice by rememberSaveable { mutableStateOf<DocumentChoice?>(null) }
    var isTagging by rememberSaveable { mutableStateOf(false) }
    val close = { isOpen = false }

    Box {
        IconAction(R.drawable.ic_more_vert, R.string.more, state.isIdle) { isOpen = true }
        DropdownMenu(expanded = isOpen, onDismissRequest = close) {
            MenuItem(R.drawable.ic_edit, R.string.rename) { close(); onRename() }
            ChoiceItem(R.drawable.ic_label, R.string.tags, tagLabels(state.tags).ifEmpty { stringResource(R.string.no_tag) }) {
                close()
                isTagging = true
            }
            for (choice in DocumentChoice.entries) {
                ChoiceItem(choice.icon, choice.label, choice.current(state)) { close(); openChoice = choice }
            }
            if (state.canRemakePages) {
                MenuItem(R.drawable.ic_auto_awesome, R.string.remake_pages) { close(); onRemake() }
                MenuItem(R.drawable.ic_straighten_lines, R.string.straighten_lines, isOn = state.followsLines) { close(); onFollowLines() }
            }
            MenuItem(R.drawable.ic_delete, R.string.delete) { close(); onDelete() }
        }
        ChoiceMenu(openChoice, state, document, onDismiss = { openChoice = null })
    }
    if (isTagging) TagSheet(state.tags, onToggle = document::toggleTag, onDismiss = { isTagging = false })
}

/** Something to choose and what is chosen [now]. */
@Composable
private fun ChoiceItem(@DrawableRes icon: Int, @StringRes label: Int, now: String, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(stringResource(label) + " · " + now) },
    onClick = onClick,
    leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
)
