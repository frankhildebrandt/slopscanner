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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.stay.Stay
import io.hildebrandt.slopscanner.storage.SavedCode
import io.hildebrandt.slopscanner.ui.FindingActions
import io.hildebrandt.slopscanner.ui.FindingItem
import io.hildebrandt.slopscanner.ui.rememberPhoto

/**
 * Everything in the document that is of use on its own: its QR codes, and what can be typed in, called, written to, opened
 * or visited. If it is the key card of a hotel, the [stayCard] comes first.
 */
@Composable
fun FindingsList(state: DocumentState, actions: FindingActions, stayCard: @Composable (Stay) -> Unit) {
    if (state.isIdle && state.codes.isEmpty() && state.findings.isEmpty()) {
        Text(stringResource(R.string.no_findings), Modifier.padding(24.dp))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.stay?.let { stay -> item { stayCard(stay) } }
        items(state.codes) { CodeItem(it, actions) }
        items(state.findings) { FindingItem(it, actions) }
    }
}

/** Shows the picture of the code, which can be shared to be scanned again. */
@Composable
private fun CodeItem(code: SavedCode, actions: FindingActions) =
    FindingItem(Finding(FindingKind.CODE, code.content, code.link), actions) {
        rememberPhoto(code.picture)?.let {
            Image(
                it,
                stringResource(R.string.share_code),
                Modifier.size(72.dp).clip(MaterialTheme.shapes.small).clickable { actions.share(code) },
            )
        }
    }
