package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import io.hildebrandt.slopscanner.R
import java.io.Serializable

/** The ways to look at the whole document. */
enum class DocumentTab(@StringRes val label: Int) { PAGES(R.string.tab_pages), TEXT(R.string.tab_text), REBUILT(R.string.tab_rebuilt) }

/** What has a screen of its own, because it is not needed all the time. */
enum class DocumentSection(@StringRes val label: Int) {
    ARRANGE(R.string.arrange),
    FINDINGS(R.string.findings),
    EVENTS(R.string.events),
    SUMMARY(R.string.summary),
    QUESTION(R.string.ask_document),
}

/** What an open page looks like: cleaned up or set again. */
enum class PageImage(@StringRes val label: Int) { SCAN(R.string.version_scan), REBUILT(R.string.tab_rebuilt) }

/**
 * Where the user is in a document. The [editedPage] or the [routePage], on whose map there is a route, covers the
 * [openPage], that one the [section], and that one the overview. Pages are counted from 0.
 */
data class DocumentPlace(
    val tab: DocumentTab = DocumentTab.PAGES,
    val section: DocumentSection? = null,
    val openPage: Int? = null,
    val image: PageImage = PageImage.SCAN,
    val editedPage: Int? = null,
    val routePage: Int? = null,
) : Serializable {
    val isOverview: Boolean get() = editedPage == null && routePage == null && openPage == null && section == null

    fun back(): DocumentPlace = when {
        editedPage != null -> copy(editedPage = null)
        routePage != null -> copy(routePage = null)
        openPage != null -> copy(openPage = null)
        else -> copy(section = null)
    }
}
