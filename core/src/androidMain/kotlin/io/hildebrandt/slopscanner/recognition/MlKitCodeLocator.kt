package io.hildebrandt.slopscanner.recognition

import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import io.hildebrandt.slopscanner.page.Photo
import kotlinx.coroutines.tasks.await

/** Uses the ML Kit model bundled in the app. */
class MlKitCodeLocator : CodeLocator {
    private val client by lazy {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }

    override suspend fun locate(photo: Photo): List<PlacedCode>? = try {
        client.process(InputImage.fromBitmap(photo, 0)).await().mapNotNull { it.toPlacedCode() }
    } catch (_: MlKitException) {
        null
    }

    private fun Barcode.toPlacedCode(): PlacedCode? {
        val box = boundingBox ?: return null
        return rawValue?.let { PlacedCode(it, box.toBox()) }
    }
}
