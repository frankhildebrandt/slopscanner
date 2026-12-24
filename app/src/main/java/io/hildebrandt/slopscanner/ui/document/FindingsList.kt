package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.storage.SavedCode
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.rememberPhoto

private const val MAX_LINES = 4

/** Everything in the document that is of use on its own: its QR codes, and what can be called, written to, opened or visited. */
@Composable
fun FindingsList(state: DocumentState, actions: FindingActions) {
    if (state.isIdle && state.codes.isEmpty() && state.findings.isEmpty()) {
        Text(stringResource(R.string.no_findings), Modifier.padding(24.dp))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.codes) { CodeItem(it, actions) }
        items(state.findings) { FindingItem(it, actions) }
    }
}

@Composable
private fun CodeItem(code: SavedCode, actions: FindingActions) = TextItem(
    text = code.content,
    link = code.link,
    action = if (code.link == null) R.string.qr_code else R.string.open_code,
    actions = actions,
    leading = {
        rememberPhoto(code.picture)?.let {
            Image(
                it,
                stringResource(R.string.share_code),
                Modifier.size(72.dp).clip(MaterialTheme.shapes.small).clickable { actions.share(code) },
            )
        }
    },
)

@Composable
private fun FindingItem(finding: Finding, actions: FindingActions) = TextItem(
    text = finding.text,
    link = finding.link,
    action = finding.kind.action,
    actions = actions,
    leading = { Icon(painterResource(finding.kind.icon), contentDescription = null) },
)

/** A [text] to copy. A tap on it does what it is meant for. */
@Composable
private fun TextItem(
    text: String,
    link: String?,
    action: Int,
    actions: FindingActions,
    leading: @Composable () -> Unit,
) {
    val shape = Modifier.clip(MaterialTheme.shapes.large)
    ListItem(
        headlineContent = { Text(text, maxLines = MAX_LINES, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(stringResource(action)) },
        leadingContent = leading,
        trailingContent = { IconAction(R.drawable.ic_content_copy, R.string.copy) { actions.copy(text) } },
        modifier = if (link == null) shape else shape.clickable { actions.open(link) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}

private val FindingKind.icon: Int
    get() = when (this) {
        FindingKind.PHONE -> R.drawable.ic_call
        FindingKind.EMAIL -> R.drawable.ic_mail
        FindingKind.WEBSITE -> R.drawable.ic_language
        FindingKind.ADDRESS -> R.drawable.ic_location_on
        FindingKind.IBAN -> R.drawable.ic_account_balance
    }

/** What a tap does. A bank account can only be copied. */
private val FindingKind.action: Int
    get() = when (this) {
        FindingKind.PHONE -> R.string.call
        FindingKind.EMAIL -> R.string.write_email
        FindingKind.WEBSITE -> R.string.open_website
        FindingKind.ADDRESS -> R.string.show_on_map
        FindingKind.IBAN -> R.string.bank_account
    }
