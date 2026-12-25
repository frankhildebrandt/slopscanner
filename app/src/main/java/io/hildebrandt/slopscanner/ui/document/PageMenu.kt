package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.MenuItem

private enum class OpenMenu { ACTIONS, SOURCES }

/** What can be done with a page as a whole. The only page of a document cannot be deleted, so [onDelete] is null. */
@Composable
fun PageMenu(isEnabled: Boolean, onFindRoute: () -> Unit, onTurn: () -> Unit, onReplace: (NewPages) -> Unit, onDelete: (() -> Unit)?) {
    var menu by rememberSaveable { mutableStateOf<OpenMenu?>(null) }
    val close = { menu = null }

    Box {
        IconAction(R.drawable.ic_more_vert, R.string.more, isEnabled) { menu = OpenMenu.ACTIONS }
        DropdownMenu(expanded = menu == OpenMenu.ACTIONS, onDismissRequest = close) {
            MenuItem(R.drawable.ic_route, R.string.find_route) { close(); onFindRoute() }
            MenuItem(R.drawable.ic_rotate_right, R.string.turn_page) { close(); onTurn() }
            MenuItem(R.drawable.ic_swap, R.string.replace_page) { menu = OpenMenu.SOURCES }
            if (onDelete != null) MenuItem(R.drawable.ic_delete, R.string.delete_page) { close(); onDelete() }
        }
        PageSourceMenu(menu == OpenMenu.SOURCES, onDismiss = close, onReplace)
    }
}
