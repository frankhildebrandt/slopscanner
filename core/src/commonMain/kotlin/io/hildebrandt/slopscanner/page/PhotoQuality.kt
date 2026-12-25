package io.hildebrandt.slopscanner.page

/** How well a photo is stored, as a [share] of the best that JPEG can do. */
enum class PhotoQuality(val share: Double) {
    /** Next to nothing is lost, so a photo can be edited and saved several times. The file is about twice as large. */
    FULL(1.0),

    /** Looks the same, as long as it is not compressed again and again. */
    COMPACT(0.92),
}
