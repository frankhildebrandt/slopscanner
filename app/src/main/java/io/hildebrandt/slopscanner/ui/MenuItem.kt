package io.hildebrandt.slopscanner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R

/** An entry of a menu with an icon in front of its [label]. A check mark tells that what it stands for [isOn]. */
@Composable
fun MenuItem(@DrawableRes icon: Int, @StringRes label: Int, isOn: Boolean = false, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(stringResource(label)) },
    onClick = onClick,
    leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
    trailingIcon = if (isOn) checkMark else null,
)

private val checkMark = @Composable { Icon(painterResource(R.drawable.ic_check), stringResource(R.string.turned_on)) }
