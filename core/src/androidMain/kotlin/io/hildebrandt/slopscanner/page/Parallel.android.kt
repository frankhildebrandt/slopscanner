package io.hildebrandt.slopscanner.page

import java.util.stream.IntStream

actual fun forEachParallel(count: Int, action: (index: Int) -> Unit) = IntStream.range(0, count).parallel().forEach(action)
