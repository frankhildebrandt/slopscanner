package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.floor

/** Finds the [places] around another one fast, by keeping them in square cells of the given [size]. */
internal class PlaceIndex(private val places: List<Corner>, private val size: Double) {
    private val cells: Map<Pair<Int, Int>, List<Int>> = places.indices.groupBy { places[it].cell() }

    /** Tells the index and the distance of every place that is at most [size] away. */
    inline fun forEachNear(place: Corner, action: (index: Int, distance: Double) -> Unit) {
        val (column, row) = place.cell()
        for (x in column - 1..column + 1) for (y in row - 1..row + 1) {
            for (index in cells[x to y].orEmpty()) {
                val distance = places[index].distanceTo(place)
                if (distance <= size) action(index, distance)
            }
        }
    }

    private fun Corner.cell() = floor(x / size).toInt() to floor(y / size).toInt()
}
