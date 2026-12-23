package io.hildebrandt.slopscanner.model

/** Where the language model is on its way onto the device. */
sealed interface ModelState {
    data object Missing : ModelState
    data class Downloading(val progress: Float, val waiting: Boolean) : ModelState
    data object Verifying : ModelState
    data object Failed : ModelState
    data object Ready : ModelState
}
