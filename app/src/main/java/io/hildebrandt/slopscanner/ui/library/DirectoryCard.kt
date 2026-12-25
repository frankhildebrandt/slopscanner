package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.storage.DirectorySection
import io.hildebrandt.slopscanner.ui.SectionItem
import io.hildebrandt.slopscanner.ui.icon
import io.hildebrandt.slopscanner.ui.label

/** Leads to the phone numbers, addresses and all else that was found in the scans, and says how much there is. */
@Composable
fun DirectoryCard(sections: List<DirectorySection>, onOpen: (FindingKind) -> Unit) = Card(
    Modifier.padding(horizontal = 16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    sections.forEachIndexed { index, section ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        SectionItem(
            icon = section.kind.icon,
            title = section.kind.label,
            count = { Text(section.entries.size.toString(), style = MaterialTheme.typography.labelLarge) },
        ) { onOpen(section.kind) }
    }
}
