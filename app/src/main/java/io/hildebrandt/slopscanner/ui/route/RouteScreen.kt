package io.hildebrandt.slopscanner.ui.route

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.route.OpenRoute
import io.hildebrandt.slopscanner.route.RouteState
import io.hildebrandt.slopscanner.ui.ActionBar
import io.hildebrandt.slopscanner.ui.ConfirmDialog
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction
import io.hildebrandt.slopscanner.ui.document.DocumentTopBar
import io.hildebrandt.slopscanner.ui.document.ZoomablePhoto
import io.hildebrandt.slopscanner.ui.rememberPhoto

/** Lets the user tap along the route on a map, look for it on earth and share it. The [title] names the file. */
@Composable
fun RouteScreen(route: OpenRoute, title: String, onClose: () -> Unit) {
    val state by route.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val share = rememberRouteSharing(route, title, snackbar)
    var isSharing by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(route) { onDispose(route::stop) }

    if (isSharing) ConfirmDialog(
        title = R.string.route_disclaimer_title,
        description = R.string.route_disclaimer,
        action = R.string.share_gpx,
        onConfirm = { isSharing = false; share() },
        onDismiss = { isSharing = false },
    )

    Scaffold(
        topBar = {
            DocumentTopBar(stringResource(R.string.find_route), onClose) {
                IconAction(R.drawable.ic_undo, R.string.undo, enabled = state.taps.isNotEmpty() && state.progress == null, onClick = route::undo)
            }
        },
        bottomBar = { RouteActions(route, state, onShare = { isSharing = true }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            RouteStatus(state, Modifier.padding(16.dp).fillMaxWidth())
            val image = rememberPhoto(route.file) ?: return@Column
            ZoomablePhoto(
                image, format = null, readingPosition = null, Modifier.weight(1f).fillMaxWidth(),
                marks = { zoom -> drawRoute(state, zoom) },
                onTap = { place -> route.tap(Corner(place.x.toDouble(), place.y.toDouble())) },
            )
        }
    }
}

@Composable
private fun RouteActions(route: OpenRoute, state: RouteState, onShare: () -> Unit) = ActionBar(
    note = { if (state.route != null) RouteCredit(Modifier.padding(top = 8.dp)) },
) {
    when {
        state.progress != null -> SecondAction(R.drawable.ic_close, R.string.cancel, enabled = true, route::stop)
        state.route != null -> MainAction(R.drawable.ic_share, R.string.share_gpx, enabled = true, onShare)
        else -> MainAction(R.drawable.ic_search, R.string.search_route, state.canSearch, route::search)
    }
}
