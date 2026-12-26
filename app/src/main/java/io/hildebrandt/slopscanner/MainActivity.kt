package io.hildebrandt.slopscanner

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.hildebrandt.slopscanner.reminder.notifiedScan
import io.hildebrandt.slopscanner.storage.sharedFiles
import io.hildebrandt.slopscanner.ui.ScannerApp
import io.hildebrandt.slopscanner.ui.ScannerTheme
import io.hildebrandt.slopscanner.ui.library.LibraryViewModel

class MainActivity : ComponentActivity() {
    private val library: LibraryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            importSharedFiles()
            openNotifiedScan(intent)
        }
        setContent { ScannerTheme { ScannerApp(library) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openNotifiedScan(intent)
    }

    private fun openNotifiedScan(intent: Intent) {
        intent.notifiedScan?.let(library::openIfPresent)
    }

    /** Only when the activity is new. Otherwise they would be imported again whenever it is restored. */
    private fun importSharedFiles() {
        val files = intent.sharedFiles()
        if (files.isNotEmpty()) library.importFiles(files)
    }
}
