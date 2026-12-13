package com.emp.qscan

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.emp.qscan.ui.LoginScreen
import com.emp.qscan.ui.PackageScreen
import com.emp.qscan.ui.ScanScreen
import com.emp.qscan.ui.ScannerScreen
import com.emp.qscan.ui.theme.QScanTheme

class MainActivity : ComponentActivity() {
    private val model: QScanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QScanTheme {
                Surface(Modifier.fillMaxSize()) {
                    val userName = model.userName
                    if (userName == null) {
                        LoginScreen(model.server, model.loginError, model.loggingIn, model::login)
                    } else {
                        QScanApp(userName, model::logout)
                    }
                }
            }
        }
    }
}

@Composable
fun QScanApp(userName: String, onLogout: () -> Unit) {
    // Raw payload survives rotation; parsing is cheap so it is redone on read.
    var payload by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var scanning by rememberSaveable { mutableStateOf(false) }
    // The package just completed, so the scanner does not reopen it while the phone still points at it.
    var finished by rememberSaveable { mutableStateOf<String?>(null) }
    val info = payload?.let(::parsePackage)
    val context = LocalContext.current

    // Answers immediately, without a dialog, when the permission is already granted.
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanning = true else error = R.string.error_permission
    }

    fun scan(justFinished: String? = null) {
        finished = justFinished
        error = null
        camera.launch(Manifest.permission.CAMERA)
    }

    when {
        // A one-time permission can expire in the background; Android then restores this screen without it.
        scanning && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ->
            LaunchedEffect(Unit) { scanning = false; error = R.string.error_permission }
        scanning -> ScannerScreen(
            finished = finished,
            onResult = { raw ->
                scanning = false
                if (parsePackage(raw) != null) payload = raw else error = R.string.error_invalid
            },
            onError = { scanning = false; error = R.string.error_scanner },
            onCancel = { scanning = false },
        )
        info == null -> ScanScreen(userName, error, onScan = { scan() }, onLogout = onLogout)
        else -> PackageScreen(
            info,
            onBack = { payload = null },
            onDone = { scan(justFinished = payload); payload = null },
        )
    }
}
