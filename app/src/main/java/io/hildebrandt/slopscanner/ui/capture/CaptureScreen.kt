package io.hildebrandt.slopscanner.ui.capture

import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.camera.core.ViewPort
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.ui.IconAction

/** What the camera sees, what to do for a better photo, and how much of that the camera does on its own. */
@Composable
fun CaptureScreen(viewModel: CaptureViewModel, onClose: () -> Unit, onDone: (List<String>) -> Unit) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val display = LocalView.current.display
    var isLeaving by remember { mutableStateOf(false) }
    val leave = { if (photos.isEmpty()) onClose() else isLeaving = true }

    BackHandler(onBack = leave)
    Surface(Modifier.fillMaxSize().keepScreenOn(), color = Color.Black, contentColor = Color.White) {
        Viewfinder(viewModel, Modifier.fillMaxSize().onSizeChanged { viewModel.open(owner, it.toViewPort(display.rotation)) })
        Column(Modifier.safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(8.dp)) {
                FloatingBox { IconAction(R.drawable.ic_close, R.string.cancel, onClick = leave) }
                HintLabel(viewModel, Modifier.weight(1f))
                FloatingBox { LampSwitch(viewModel.isLampOn, viewModel::toggleLamp) }
            }
            Spacer(Modifier.weight(1f))
            ModePicker(viewModel.mode, viewModel::choose)
            CaptureBar(
                photos, isTaking = viewModel.isTaking,
                onDiscard = viewModel::discardLastPhoto, onTake = viewModel::takePhoto, onDone = { onDone(photos) },
            )
        }
    }
    if (isLeaving) DiscardDialog(onDismiss = { isLeaving = false }, onDiscard = onClose)
}

private fun IntSize.toViewPort(rotation: Int): ViewPort = ViewPort.Builder(Rational(width, height), rotation).build()

@Composable
private fun DiscardDialog(onDismiss: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.discard_photos_title)) },
        confirmButton = { TextButton(onDiscard) { Text(stringResource(R.string.discard)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
