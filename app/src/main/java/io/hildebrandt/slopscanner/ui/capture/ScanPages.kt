package io.hildebrandt.slopscanner.ui.capture

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract

private const val PHOTOS = "photos"

/** Opens the camera for any number of pages and returns the paths of the photos, or none if the user has changed their mind. */
class ScanPages : ActivityResultContract<Unit, List<String>>() {
    override fun createIntent(context: Context, input: Unit) = Intent(context, CaptureActivity::class.java)

    override fun parseResult(resultCode: Int, intent: Intent?): List<String> = intent?.getStringArrayListExtra(PHOTOS).orEmpty()
}

/** Closes the camera and hands over the [photos]. */
fun Activity.finishScan(photos: List<String>) {
    setResult(Activity.RESULT_OK, Intent().putStringArrayListExtra(PHOTOS, ArrayList(photos)))
    finish()
}
