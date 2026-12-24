package io.hildebrandt.slopscanner.page

import java.io.Serializable

/** The line between two pages of an open book: where it meets the top and the bottom edge, as shares of the width. */
data class Fold(val top: Float, val bottom: Float) : Serializable
