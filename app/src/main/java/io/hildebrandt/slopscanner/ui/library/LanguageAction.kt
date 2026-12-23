package io.hildebrandt.slopscanner.ui.library

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.ui.IconAction

/** Opens the system's language setting for this app. Before Android 13 the app follows the system language. */
@Composable
fun LanguageAction() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    IconAction(R.drawable.ic_language, R.string.language) {
        context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, "package:${context.packageName}".toUri()))
    }
}
