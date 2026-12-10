package com.emp.qscan

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emp.qscan.ui.PackageScreen
import com.emp.qscan.ui.ScanScreen
import com.emp.qscan.ui.ScannerScreen
import com.emp.qscan.ui.theme.QScanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QScanTheme {
                Surface(Modifier.fillMaxSize()) { QScanApp() }
            }
        }
    }
}

@Composable
fun QScanApp() {
    // Raw payload survives rotation; parsing is cheap so it is redone on read.
    var payload by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var scanning by rememberSaveable { mutableStateOf(false) }
    val info = payload?.let(::parsePackage)

    // Answers immediately, without a dialog, when the permission is already granted.
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanning = true else error = R.string.error_permission
    }

    fun scan() {
        error = null
        camera.launch(Manifest.permission.CAMERA)
    }

    when {
        scanning -> ScannerScreen(
            onResult = { raw ->
                scanning = false
                if (raw != null && parsePackage(raw) != null) payload = raw else error = R.string.error_invalid
            },
            onError = { scanning = false; error = R.string.error_scanner },
            onCancel = { scanning = false },
        )
        info == null -> ScanScreen(error, ::scan)
        else -> PackageScreen(
            info,
            onBack = { payload = null },
            onDone = { payload = null; scan() },
        )
    }
}
