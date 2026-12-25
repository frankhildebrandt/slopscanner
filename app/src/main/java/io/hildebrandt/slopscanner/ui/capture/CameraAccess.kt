package io.hildebrandt.slopscanner.ui.capture

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.hildebrandt.slopscanner.R

/** Shows the [content] once the user has allowed the camera, even if they do so in the settings. */
@Composable
fun CameraAccess(onClose: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.mayUseCamera()) }
    var isDenied by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(RequestPermission()) { isAllowed = it; isDenied = !it }

    LaunchedEffect(Unit) { if (!isAllowed) request.launch(Manifest.permission.CAMERA) }
    LifecycleResumeEffect(Unit) {
        isAllowed = context.mayUseCamera()
        onPauseOrDispose {}
    }
    if (isAllowed) content()
    else if (isDenied) CameraDenied(onClose, onSettings = { context.openSettings() })
}

@Composable
private fun CameraDenied(onClose: () -> Unit, onSettings: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.camera_denied), textAlign = TextAlign.Center)
            Button(onSettings) { Text(stringResource(R.string.open_settings)) }
            TextButton(onClose) { Text(stringResource(R.string.cancel)) }
        }
    }
}

private fun Context.mayUseCamera(): Boolean =
    checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.openSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
