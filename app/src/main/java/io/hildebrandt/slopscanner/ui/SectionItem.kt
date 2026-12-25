package io.hildebrandt.slopscanner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.hildebrandt.slopscanner.R

/** A row in a card that leads to a screen of its own and says what is there. */
@Composable
fun SectionItem(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    description: String? = null,
    count: @Composable () -> Unit = {},
    onClick: () -> Unit,
) = ListItem(
    headlineContent = { Text(stringResource(title)) },
    supportingContent = description?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
    leadingContent = { Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    trailingContent = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            count()
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    },
    modifier = Modifier.clickable(onClick = onClick),
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
)
