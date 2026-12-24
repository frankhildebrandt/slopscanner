package io.hildebrandt.slopscanner.page

import java.util.stream.Collectors
import java.util.stream.IntStream

private const val BANDS = 16

/** Works on bands of rows at the same time. The [action] must not change anything that another band reads. */
fun parallelRows(height: Int, action: (rows: IntRange) -> Unit) {
    IntStream.range(0, BANDS).parallel().forEach { band ->
        action(band * height / BANDS until (band + 1) * height / BANDS)
    }
}

/** Like map, but on all processor cores. The [transform] must not change anything. */
fun <T, R> List<T>.parallelMap(transform: (T) -> R): List<R> =
    IntStream.range(0, size).parallel().mapToObj { transform(this[it]) }.collect(Collectors.toList())
