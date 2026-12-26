package io.hildebrandt.slopscanner.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.GeofencingEvent
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.session.Scanner
import kotlinx.coroutines.launch

/** Shows the PINs when the user gets to a hotel. They come from the scan, so they are up to date. */
class ArrivalReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent)?.takeIf { !it.hasError() } ?: return
        val scans = event.triggeringGeofences.orEmpty().map { it.requestId }
        work(context) { scanner -> scans.mapNotNull { scanner.stayReminders.find(it) }.forEach(context::notifyOf) }
    }
}

/** Watches the places again after the device has been restarted. */
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) work(context) { it.stayReminders.refresh() }
    }
}

/** Keeps the app alive until the [action] is done. */
private fun BroadcastReceiver.work(context: Context, action: suspend (Scanner) -> Unit) {
    val scanner = (context.applicationContext as ScannerApplication).scanner
    val result = goAsync()
    scanner.scope.launch {
        try {
            action(scanner)
        } finally {
            result.finish()
        }
    }
}
