package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.MenuItem

/** What can be done to the document as a whole. Without photos its pages cannot be made again. */
@Composable
fun DocumentMenu(state: DocumentState, onRename: () -> Unit, onRemake: () -> Unit, onFollowLines: () -> Unit, onDelete: () -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val close = { isOpen = false }

    Box {
        IconAction(R.drawable.ic_more_vert, R.string.more, state.isIdle) { isOpen = true }
        DropdownMenu(expanded = isOpen, onDismissRequest = close) {
            MenuItem(R.drawable.ic_edit, R.string.rename) { close(); onRename() }
            if (state.canRemakePages) {
                MenuItem(R.drawable.ic_auto_awesome, R.string.remake_pages) { close(); onRemake() }
                MenuItem(R.drawable.ic_straighten_lines, R.string.straighten_lines, isOn = state.followsLines) { close(); onFollowLines() }
            }
            MenuItem(R.drawable.ic_delete, R.string.delete) { close(); onDelete() }
        }
    }
}
