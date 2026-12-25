package io.hildebrandt.slopscanner.ui.capture

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.capture.CaptureMode
import io.hildebrandt.slopscanner.ui.IconAction

private const val RESTING = 0.4f

/** Dark enough for white symbols, whatever is behind them. */
private val floating = Color.Black.copy(alpha = 0.65f)

/** Keeps the controls readable on top of the picture of the camera. */
@Composable
fun FloatingBox(content: @Composable () -> Unit) = Surface(shape = CircleShape, color = floating, contentColor = Color.White, content = content)

/** Shows whether the lamp is on, no matter whether the user or the assistant has turned it on. */
@Composable
fun LampSwitch(isOn: Boolean, onToggle: () -> Unit) {
    if (isOn) IconAction(R.drawable.ic_flash_on, R.string.lamp_off, onClick = onToggle)
    else IconAction(R.drawable.ic_flash_off, R.string.lamp_on, onClick = onToggle)
}

/** How much the camera does on its own. */
@Composable
fun ModePicker(current: CaptureMode, onChoice: (CaptureMode) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        for (mode in CaptureMode.entries) {
            FilterChip(
                selected = mode == current, onClick = { onChoice(mode) }, label = { Text(stringResource(mode.label)) },
                colors = FilterChipDefaults.filterChipColors(containerColor = floating, labelColor = Color.White),
            )
        }
    }
}

/** The number of photos with a way to take the last one back, the shutter, and the way out. */
@Composable
fun CaptureBar(photos: List<String>, isTaking: Boolean, onDiscard: () -> Unit, onTake: () -> Unit, onDone: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (photos.isNotEmpty()) PhotoCount(photos.size, enabled = !isTaking, onDiscard)
        }
        Shutter(enabled = !isTaking, onTake)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (photos.isNotEmpty()) Button(
                onDone, enabled = !isTaking, colors = ButtonDefaults.buttonColors(disabledContainerColor = floating),
            ) { Text(stringResource(R.string.done), maxLines = 1) }
        }
    }
}

@Composable
private fun PhotoCount(count: Int, enabled: Boolean, onDiscard: () -> Unit) = FloatingBox {
    Row(Modifier.padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconAction(R.drawable.ic_undo, R.string.discard_photo, enabled = enabled, onClick = onDiscard)
        Text(pluralStringResource(R.plurals.photo_count, count, count), maxLines = 1)
    }
}

@Composable
private fun Shutter(enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(R.string.take_photo)
    val color = if (enabled) Color.White else Color.White.copy(alpha = RESTING)
    Box(
        Modifier.size(72.dp).clip(CircleShape).background(floating).border(4.dp, color, CircleShape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(9.dp).background(color, CircleShape),
    )
}

@get:StringRes
private val CaptureMode.label: Int
    get() = when (this) {
        CaptureMode.MANUAL -> R.string.capture_manual
        CaptureMode.AUTO -> R.string.capture_auto
        CaptureMode.ASSISTED -> R.string.capture_assisted
    }
