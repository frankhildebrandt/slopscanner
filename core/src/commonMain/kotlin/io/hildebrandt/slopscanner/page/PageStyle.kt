package io.hildebrandt.slopscanner.page

/** How the pages of a document look. The [format] is null if the pages just keep their own shape. */
data class PageStyle(val format: PageFormat? = null, val look: PageLook = PageLook.ORIGINAL)
