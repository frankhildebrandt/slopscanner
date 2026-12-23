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
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.rememberDocumentScanner
import io.hildebrandt.slopscanner.ui.rememberPhotoPicker

/** Asks where new pages come from. It has to stay in the composition while it is closed to receive them. */
@Composable
fun PageSourceMenu(isOpen: Boolean, onDismiss: () -> Unit, onPages: (NewPages) -> Unit) {
    val scan = rememberDocumentScanner(onPages)
    val pick = rememberPhotoPicker(onPages)

    @Composable
    fun Source(@DrawableRes icon: Int, @StringRes label: Int, open: () -> Unit) = DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = { onDismiss(); open() },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
    )

    DropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        Source(R.drawable.ic_document_scanner, R.string.scan, scan)
        Source(R.drawable.ic_photo_library, R.string.pick_photo, pick)
    }
}
