package io.hildebrandt.slopscanner.export

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

/** What to suggest in the system's save dialog. */
data class SaveRequest(val name: String, val format: ExportFormat)

/** Lets the user pick where to save a file. */
class CreateExportFile : ActivityResultContract<SaveRequest, Uri?>() {
    override fun createIntent(context: Context, input: SaveRequest): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.format.mimeType)
            .putExtra(Intent.EXTRA_TITLE, "${input.name}.${input.format.extension}")

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data?.takeIf { resultCode == Activity.RESULT_OK }
}
