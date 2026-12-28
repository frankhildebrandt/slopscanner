package io.hildebrandt.slopscanner.ui.route

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
    val activity = LocalActivity.current
    DisposableEffect(route, activity) {
        onDispose { if (activity?.isChangingConfigurations != true) route.stop() }
    }

    val draft = state.calibration
    BackHandler(enabled = draft != null, onBack = route::cancelCalibration)
    if (draft?.pending != null) CoordinateDialog(draft, route::addAnchor, route::removeAnchor, route::cancelAnchor)
    state.route?.let { result ->
        if (isSharing) RouteShareDialog(result, onConfirm = { isSharing = false; share() }, onDismiss = { isSharing = false })
    }

    Scaffold(
        topBar = {
            val title = if (draft == null) R.string.find_route else R.string.route_calibrate
            DocumentTopBar(stringResource(title), if (draft == null) onClose else route::cancelCalibration) {
                IconAction(R.drawable.ic_undo, R.string.undo, enabled = state.canUndo, onClick = route::undo)
            }
        },
        bottomBar = { RouteActions(route, state, onShare = { isSharing = true }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Keep at least half the space for the map, even in landscape or with large letters.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                key(state.failure, state.progress?.step, state.route != null, state.isTracing, draft?.anchors?.size, draft?.issue, state.calibratedMeters) {
                    val space = if (draft == null) 0.dp else minOf(248.dp, maxHeight / 2)
                    RouteStatus(route, state, Modifier.heightIn(min = space, max = maxHeight / 2).fillMaxWidth())
                }
            }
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
    note = { if (state.route != null) RouteCredit(Modifier.padding(top = 8.dp).heightIn(max = 80.dp).verticalScroll(rememberScrollState())) },
) {
    val draft = state.calibration
    when {
        draft != null -> {
            OutlinedButton(route::cancelCalibration, Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
            Button(route::applyCalibration, Modifier.weight(1f), enabled = draft.canApply) { Text(stringResource(R.string.route_apply)) }
        }
        state.progress != null -> SecondAction(R.drawable.ic_close, R.string.cancel, enabled = true, route::stop)
        state.route != null -> MainAction(R.drawable.ic_share, R.string.share_gpx, enabled = true, onShare)
        state.canRetryTracing -> MainAction(R.drawable.ic_route, R.string.retry, enabled = true, route::retryTracing)
        else -> {
            val label = if (state.usesMaps) R.string.search_route_maps else R.string.search_route
            MainAction(R.drawable.ic_search, label, state.canSearch, route::search)
        }
    }
}
