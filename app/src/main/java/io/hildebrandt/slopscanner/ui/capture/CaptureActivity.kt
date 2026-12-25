package io.hildebrandt.slopscanner.ui.capture

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import io.hildebrandt.slopscanner.ui.DarkColors

/** The camera for pages. It is always dark, so that it does not light up the paper. */
class CaptureActivity : ComponentActivity() {
    private val capture: CaptureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            MaterialTheme(DarkColors) {
                CameraAccess(onClose = ::finish) { CaptureScreen(capture, onClose = ::finish, onDone = ::finishScan) }
            }
        }
    }
}
