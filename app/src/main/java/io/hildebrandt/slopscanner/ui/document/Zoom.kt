package io.hildebrandt.slopscanner.ui.document

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

private const val MAX_SCALE = 6f

/** How much something is enlarged and how far it has been moved. It never leaves the space of the given [size]. */
class Zoom {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    var size = Size.Zero

    val isEnlarged: Boolean get() = scale > 1f

    /** The place under the [center], which is seen from the top left, stays where it is, apart from the [pan]. */
    fun change(center: Offset, factor: Float, pan: Offset) {
        val newScale = (scale * factor).coerceIn(1f, MAX_SCALE)
        val fromMiddle = center - Offset(size.width / 2, size.height / 2)
        val moved = fromMiddle - (fromMiddle - offset) * (newScale / scale) + pan
        val maxX = size.width * (newScale - 1) / 2
        val maxY = size.height * (newScale - 1) / 2
        scale = newScale
        offset = Offset(moved.x.coerceIn(-maxX, maxX), moved.y.coerceIn(-maxY, maxY))
    }
}
