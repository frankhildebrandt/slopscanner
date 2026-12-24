package io.hildebrandt.slopscanner.ui

import androidx.annotation.StringRes
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentKind

/** How the user knows a kind of document. */
@get:StringRes
val DocumentKind.label: Int
    get() = when (this) {
        DocumentKind.RECEIPT -> R.string.kind_receipt
        DocumentKind.BOOK -> R.string.kind_book
        DocumentKind.RECIPE -> R.string.kind_recipe
        DocumentKind.LETTER -> R.string.kind_letter
        DocumentKind.OTHER -> R.string.kind_other
    }
