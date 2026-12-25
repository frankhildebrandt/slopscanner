package io.hildebrandt.slopscanner.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
import androidx.compose.runtime.Composable
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.toSource
import io.hildebrandt.slopscanner.ui.capture.ScanPages

/** Opens the camera, which takes any number of pages. */
@Composable
fun rememberDocumentScanner(onPages: (NewPages) -> Unit): () -> Unit {
    val scanner = rememberLauncherForActivityResult(ScanPages()) { photos ->
        if (photos.isNotEmpty()) onPages(NewPages(photos.map { PhotoSource(it) }, isCropped = false))
    }
    return { scanner.launch(Unit) }
}

/** Lets the user pick the pages of a document in their order. */
@Composable
fun rememberPhotoPicker(onPages: (NewPages) -> Unit): () -> Unit {
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia()) { photos ->
        if (photos.isNotEmpty()) onPages(NewPages(photos.map { it.toSource() }, isCropped = false))
    }
    return { picker.launch(PickVisualMediaRequest(ImageOnly, isOrderedSelection = true)) }
}
