package io.hildebrandt.slopscanner.page

private const val BANDS = 16

/** Runs the [action] for every index below [count] on all processor cores and waits until all are done. */
expect fun forEachParallel(count: Int, action: (index: Int) -> Unit)

/** Works on bands of rows at the same time. The [action] must not change anything that another band reads. */
fun parallelRows(height: Int, action: (rows: IntRange) -> Unit) =
    forEachParallel(BANDS) { band -> action(band * height / BANDS until (band + 1) * height / BANDS) }

/** Like map, but on all processor cores. The [transform] must not change anything. */
fun <T, R> List<T>.parallelMap(transform: (T) -> R): List<R> {
    val results = arrayOfNulls<Any?>(size)
    forEachParallel(size) { results[it] = transform(this[it]) }
    @Suppress("UNCHECKED_CAST")
    return results.asList() as List<R>
}
