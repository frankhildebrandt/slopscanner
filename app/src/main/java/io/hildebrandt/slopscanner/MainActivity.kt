package io.hildebrandt.slopscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.hildebrandt.slopscanner.ui.ScannerApp
import io.hildebrandt.slopscanner.ui.ScannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ScannerTheme { ScannerApp() } }
    }
}
