package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.useImage
import kotlinx.cinterop.autoreleasepool
import platform.Vision.VNBarcodeObservation
import platform.Vision.VNBarcodeSymbologyQR
import platform.Vision.VNDetectBarcodesRequest
import platform.Vision.VNImageRequestHandler

/** Uses the code recognition of the system. */
class VisionCodeLocator : CodeLocator {
    override suspend fun locate(photo: Photo): List<PlacedCode>? = autoreleasepool {
        val request = VNDetectBarcodesRequest().apply { symbologies = listOf(VNBarcodeSymbologyQR) }
        val hasWorked = photo.pixels.useImage {
            VNImageRequestHandler(it, options = emptyMap<Any?, Any>()).performRequests(listOf(request), null)
        }
        if (!hasWorked) return null
        val corners = Corners(photo.pixels.width, photo.pixels.height)
        request.results.orEmpty().filterIsInstance<VNBarcodeObservation>().mapNotNull { code ->
            code.payloadStringValue?.let { PlacedCode(it, corners.boxOf(code)) }
        }
    }
}
