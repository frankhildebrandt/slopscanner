package io.hildebrandt.slopscanner.ui.document

import android.content.ActivityNotFoundException
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.contact.Contact
import io.hildebrandt.slopscanner.contact.toIntent
import kotlinx.coroutines.launch

/** Hands a contact over to the contacts app, and says so if there is none. */
@Composable
fun rememberContactSaver(snackbar: SnackbarHostState): (Contact) -> Unit {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    return { contact ->
        try {
            context.startActivity(contact.toIntent())
        } catch (_: ActivityNotFoundException) {
            scope.launch { snackbar.showSnackbar(resources.getString(R.string.no_app)) }
        }
    }
}
