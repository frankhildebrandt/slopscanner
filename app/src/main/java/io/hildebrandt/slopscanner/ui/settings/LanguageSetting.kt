package io.hildebrandt.slopscanner.ui.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.hildebrandt.slopscanner.R

/** Opens the system's language setting for this app. Before Android 13 the app follows the system language. */
@Composable
fun LanguageSetting() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    ListItem(
        headlineContent = { Text(stringResource(R.string.language)) },
        leadingContent = { Icon(painterResource(R.drawable.ic_language), contentDescription = null) },
        modifier = Modifier.clickable {
            context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, "package:${context.packageName}".toUri()))
        },
    )
}
