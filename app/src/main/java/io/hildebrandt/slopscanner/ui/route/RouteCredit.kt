package io.hildebrandt.slopscanner.ui.route

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.CREDIT_URL
import io.hildebrandt.slopscanner.route.FIX_URL
import io.hildebrandt.slopscanner.route.LICENSE_URL

/** Where the trails come from, under which license and where to report mistakes, which has to be visible wherever they are shown. */
@Composable
fun RouteCredit(modifier: Modifier = Modifier) {
    val style = TextLinkStyles(SpanStyle(MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        appendLine(stringResource(R.string.route_credit))
        withLink(LinkAnnotation.Url(CREDIT_URL, style)) { append("© OpenStreetMap contributors") }
        append(" · ")
        withLink(LinkAnnotation.Url(LICENSE_URL, style)) { append("ODbL 1.0") }
        append(" · ")
        withLink(LinkAnnotation.Url(FIX_URL, style)) { append(stringResource(R.string.route_fix_map)) }
    }
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}
