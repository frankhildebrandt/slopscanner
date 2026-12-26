package io.hildebrandt.slopscanner.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.hildebrandt.slopscanner.MainActivity
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.stay.StayReminder
import io.hildebrandt.slopscanner.ui.stay.daysText

private const val CHANNEL = "stay"
private const val SCAN_EXTRA = "io.hildebrandt.slopscanner.SCAN"

/** The scan that a tap on a notification should open. */
val Intent.notifiedScan: String? get() = getStringExtra(SCAN_EXTRA)

/** Shows the PINs of a stay. The number of the room is left out, because others may see the lock screen. */
fun Context.notifyOf(reminder: StayReminder) {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val manager = NotificationManagerCompat.from(this)
    manager.createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH).setName(getString(R.string.stay_channel)).build(),
    )
    val pins = reminder.stay.pins.joinToString()
    val notification = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_key)
        .setContentTitle(reminder.title ?: getString(R.string.stay))
        .setContentText("${getString(R.string.pin)} $pins · ${reminder.stay.daysText(resources)}")
        .setContentIntent(openScan(reminder.scanId))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setOnlyAlertOnce(true)
        .setAutoCancel(true)
        .build()
    manager.notify(reminder.scanId, 0, notification)
}

private fun Context.openScan(id: String): PendingIntent {
    val intent = Intent(this, MainActivity::class.java)
        .putExtra(SCAN_EXTRA, id)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(this, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
