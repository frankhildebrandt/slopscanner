package io.hildebrandt.slopscanner.capture

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.toPixels
import platform.UIKit.UIImage

/** For the [CaptureGuide]. This image is kept until the memory is cleaned up, so it must not belong to the camera. */
fun UIImage.toPicture(): Pixels = checkNotNull(CGImage).toPixels()
