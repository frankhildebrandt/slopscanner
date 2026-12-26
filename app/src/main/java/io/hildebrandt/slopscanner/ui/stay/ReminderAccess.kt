package io.hildebrandt.slopscanner.ui.stay

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.reminder.hasLocationAccuracy
import io.hildebrandt.slopscanner.reminder.locationQuestion
import io.hildebrandt.slopscanner.ui.ConfirmDialog
import kotlinx.coroutines.launch

/** The system only shows its questions if the location is asked for in both ways, and the background after that on its own. */
private val FIRST_PERMISSIONS = listOfNotNull(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null,
).toTypedArray()

/** Whether the app can remind of a place ([isAllowed]), whether the user has refused that, and how to [ask] them for it. */
class ReminderAccess(val isAllowed: Boolean, val isDenied: Boolean, val ask: () -> Unit)

/** Asks for everything that a reminder needs, one after another, and calls [onAllowed] if the user agrees to all of it. */
@Composable
fun rememberReminderAccess(onAllowed: () -> Unit): ReminderAccess {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isAllowed by remember { mutableStateOf(context.mayRemind()) }
    var isDenied by rememberSaveable { mutableStateOf(false) }
    var isExplaining by rememberSaveable { mutableStateOf(false) }

    fun finish() {
        isAllowed = context.mayRemind()
        isDenied = !isAllowed
        if (isAllowed) onAllowed()
    }

    val location = rememberLauncherForActivityResult(StartIntentSenderForResult()) { finish() }

    fun askForLocation() {
        scope.launch {
            val question = if (context.hasPermissions()) context.locationQuestion() else null
            if (question != null) location.launch(question) else finish()
        }
    }

    val background = rememberLauncherForActivityResult(RequestPermission()) { askForLocation() }
    val first = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        val needsBackground = context.has(Manifest.permission.ACCESS_FINE_LOCATION) && !context.has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        if (needsBackground) isExplaining = true else askForLocation()
    }
    LifecycleResumeEffect(Unit) {
        isAllowed = context.mayRemind()
        onPauseOrDispose {}
    }
    if (isExplaining) {
        ConfirmDialog(
            title = R.string.stay_background_title,
            description = R.string.stay_background,
            action = R.string.open_settings,
            onConfirm = { isExplaining = false; background.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
            onDismiss = { isExplaining = false; finish() },
        )
    }
    return ReminderAccess(isAllowed, isDenied && !isAllowed) { if (context.mayRemind()) onAllowed() else first.launch(FIRST_PERMISSIONS) }
}

private fun Context.mayRemind(): Boolean = hasPermissions() && hasLocationAccuracy

private fun Context.hasPermissions(): Boolean = has(Manifest.permission.ACCESS_FINE_LOCATION) &&
    has(Manifest.permission.ACCESS_BACKGROUND_LOCATION) &&
    NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.has(permission: String): Boolean = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
