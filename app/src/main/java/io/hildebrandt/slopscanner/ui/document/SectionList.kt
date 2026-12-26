package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.contact.Contact
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.MarkerColor
import io.hildebrandt.slopscanner.ui.SectionItem
import io.hildebrandt.slopscanner.ui.route.resultOf

/**
 * Leads to what the app knows about the document, and says what is there. What has been found is left out if there is
 * nothing. The events, the summary and the question are always there, because this is where the user asks for them.
 */
@Composable
fun SectionList(
    state: DocumentState,
    onOpen: (DocumentSection) -> Unit,
    onCompare: (BlockPlace) -> Unit,
    onSaveContact: (Contact) -> Unit,
    onRoute: (page: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val found = state.codes.map { it.content } + state.findings.map { it.text }
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column {
            val doubts = state.doubtfulPlaces
            if (state.isIdle && doubts.isNotEmpty()) {
                SectionItem(
                    icon = R.drawable.ic_help,
                    title = R.string.doubts,
                    count = { MarkedCount(doubts.size) },
                ) { onCompare(doubts.first()) }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
            for (contact in state.contacts) {
                SectionItem(icon = R.drawable.ic_id_card, title = R.string.save_contact, description = contact.label) { onSaveContact(contact) }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
            state.pages.forEachIndexed { index, page ->
                page.route?.let { route ->
                    SectionItem(
                        icon = R.drawable.ic_route,
                        title = R.string.route,
                        description = resultOf(route),
                        count = {
                            if (state.pages.size > 1) {
                                Text(stringResource(R.string.page_number, index + 1), style = MaterialTheme.typography.labelLarge)
                            }
                        },
                    ) { onRoute(index) }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
            if (found.isNotEmpty()) {
                SectionItem(
                    icon = R.drawable.ic_data,
                    title = DocumentSection.FINDINGS.label,
                    description = found.joinToString(),
                    count = { Text(found.size.toString(), style = MaterialTheme.typography.labelLarge) },
                ) { onOpen(DocumentSection.FINDINGS) }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
            SectionItem(
                icon = R.drawable.ic_event,
                title = DocumentSection.EVENTS.label,
                description = state.events.joinToString { it.summary(context) }.ifEmpty { stringResource(R.string.no_events) },
                count = { if (state.events.isNotEmpty()) Text(state.events.size.toString(), style = MaterialTheme.typography.labelLarge) },
            ) { onOpen(DocumentSection.EVENTS) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SectionItem(
                icon = R.drawable.ic_description,
                title = DocumentSection.SUMMARY.label,
                description = stringResource(summaryLabel(state)),
            ) { onOpen(DocumentSection.SUMMARY) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SectionItem(
                icon = R.drawable.ic_chat_bubble,
                title = DocumentSection.QUESTION.label,
                description = state.answer?.question ?: stringResource(R.string.own_question),
            ) { onOpen(DocumentSection.QUESTION) }
        }
    }
}

@Composable
@StringRes
private fun summaryLabel(state: DocumentState): Int = when {
    state.summary == null -> R.string.summary_missing
    state.isSummaryOutdated(stringResource(R.string.prompt_language)) -> R.string.summary_old
    else -> R.string.saved
}

/** Has the color of the marks in the text. */
@Composable
private fun MarkedCount(count: Int) = Surface(shape = CircleShape, color = MarkerColor, contentColor = Color.Black) {
    Text(count.toString(), Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelLarge)
}
