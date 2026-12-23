package io.hildebrandt.slopscanner.ui.document

import io.hildebrandt.slopscanner.document.joinPages
import io.hildebrandt.slopscanner.page.PageStyle
import java.io.File

/** What the app is currently doing. Pages are counted from 0. */
sealed interface Activity {
    data object Idle : Activity
    data class ReadingFast(val page: Int = 0) : Activity

    /** [text] grows while the language model writes. It is empty while the model is still starting. */
    data class ReadingAccurately(val page: Int, val text: String = "") : Activity
}

/** Something the user should be told once. */
enum class Notice { READ_FAILED, TRUNCATED, READ_AGAIN }

/** A page and its text. [isUncertain] is true if the fast reading probably got it wrong. */
data class DocumentPage(val original: File, val photo: File, val markdown: String, val isUncertain: Boolean = false)

data class DocumentState(
    val pages: List<DocumentPage> = emptyList(),
    val style: PageStyle = PageStyle(),
    val activity: Activity = Activity.ReadingFast(),
    val notice: Notice? = null,
) {
    /** The text of the whole document. */
    val markdown: String = joinPages(pages.map { it.markdown })

    fun withPage(index: Int, change: (DocumentPage) -> DocumentPage): DocumentState =
        copy(pages = pages.mapIndexed { i, page -> if (i == index) change(page) else page })
}
