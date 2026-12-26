package io.hildebrandt.slopscanner.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Opens the page of the system where the user can change what this app may do. */
fun Context.openSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
