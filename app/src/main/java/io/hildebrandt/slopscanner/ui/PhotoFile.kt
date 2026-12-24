package io.hildebrandt.slopscanner.ui

import android.graphics.ImageDecoder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path

/** Loads a photo, reduced by [sampleSize] in both directions. Null until it is ready or if it has been deleted. */
@Composable
fun rememberPhoto(file: Path, sampleSize: Int = 1): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, file) { value = decode(file, sampleSize) }
    return image
}

private suspend fun decode(file: Path, sampleSize: Int): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file.toFile())) { decoder, _, _ ->
            decoder.setTargetSampleSize(sampleSize)
        }.asImageBitmap()
    } catch (_: IOException) {
        null
    }
}
