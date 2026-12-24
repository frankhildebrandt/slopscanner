package io.hildebrandt.slopscanner.ui

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.toSource
import java.io.File

/**
 * Opens the document scanner of the Play services, which takes any number of pages, cuts them out and
 * straightens them on the device. Where it is not available, the camera app takes a single photo instead.
 */
@Composable
fun rememberDocumentScanner(onPages: (NewPages) -> Unit): () -> Unit {
    val activity = checkNotNull(LocalActivity.current)
    val takePhoto = rememberCamera(onPages)
    val scanner = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages.orEmpty()
            if (pages.isNotEmpty()) onPages(NewPages(pages.map { it.imageUri.toSource() }, isCropped = true))
        }
    }
    return {
        GmsDocumentScanning.getClient(scannerOptions).getStartScanIntent(activity)
            .addOnSuccessListener { scanner.launch(IntentSenderRequest.Builder(it).build()) }
            .addOnFailureListener { takePhoto() }
    }
}

/** Lets the user pick the pages of a document in their order. */
@Composable
fun rememberPhotoPicker(onPages: (NewPages) -> Unit): () -> Unit {
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia()) { photos ->
        if (photos.isNotEmpty()) onPages(NewPages(photos.map { it.toSource() }, isCropped = false))
    }
    return { picker.launch(PickVisualMediaRequest(ImageOnly, isOrderedSelection = true)) }
}

@Composable
private fun rememberCamera(onPages: (NewPages) -> Unit): () -> Unit {
    val context = LocalContext.current
    val target = remember { cameraFileUri(context) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken ->
        if (taken) onPages(NewPages(listOf(target.toSource()), isCropped = false))
    }
    return { camera.launch(target) }
}

/** Always the same file, so the photo is found again if the app was ended while the camera was open. */
private fun cameraFileUri(context: Context): Uri {
    val directory = File(context.cacheDir, "photos").apply { mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}.files", File(directory, "camera.jpg"))
}

private val scannerOptions = GmsDocumentScannerOptions.Builder()
    .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE)
    .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
    .build()
