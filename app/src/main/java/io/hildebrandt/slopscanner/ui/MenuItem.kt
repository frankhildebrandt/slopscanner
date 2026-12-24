package io.hildebrandt.slopscanner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

/** An entry of a menu with an icon in front of its [label]. */
@Composable
fun MenuItem(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(stringResource(label)) },
    onClick = onClick,
    leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
)
