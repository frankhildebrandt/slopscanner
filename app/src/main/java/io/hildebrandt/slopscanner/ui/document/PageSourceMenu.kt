package io.hildebrandt.slopscanner.ui.document

import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.MenuItem
import io.hildebrandt.slopscanner.ui.rememberDocumentScanner
import io.hildebrandt.slopscanner.ui.rememberPhotoPicker

/** Asks where new pages come from. It has to stay in the composition while it is closed to receive them. */
@Composable
fun PageSourceMenu(isOpen: Boolean, onDismiss: () -> Unit, onPages: (NewPages) -> Unit) {
    val scan = rememberDocumentScanner(onPages)
    val pick = rememberPhotoPicker(onPages)

    DropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        MenuItem(R.drawable.ic_document_scanner, R.string.scan) { onDismiss(); scan() }
        MenuItem(R.drawable.ic_photo_library, R.string.pick_photo) { onDismiss(); pick() }
    }
}
