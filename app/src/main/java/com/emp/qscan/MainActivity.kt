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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.emp.qscan.ui.HistoryScreen
import com.emp.qscan.ui.LoginScreen
import com.emp.qscan.ui.PackageScreen
import com.emp.qscan.ui.ScanScreen
import com.emp.qscan.ui.ScannerScreen
import com.emp.qscan.ui.TasksScreen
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
                        QScanApp(userName, model)
                    }
                }
            }
        }
    }
}

@Composable
private fun QScanApp(userName: String, model: QScanViewModel) {
    val context = LocalContext.current
    // Answers immediately, without a dialog, when the permission is already granted.
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.openScanner() else model.closeScanner(R.string.error_permission)
    }

    val scan = model.scan
    when {
        // A one-time permission can expire in the background; Android then restores this screen without it.
        model.scanning && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ->
            LaunchedEffect(Unit) { model.closeScanner(R.string.error_permission) }
        model.scanning -> ScannerScreen(
            finished = model.finished,
            onResult = model::onCode,
            onError = { model.closeScanner(R.string.error_scanner) },
            onCancel = { model.closeScanner() },
        )
        model.showingHistory -> HistoryScreen(model.history, model.error, onBack = model::backToStart, onRetry = model::openHistory)
        model.showingTasks -> TasksScreen(model.tasks, model.error, onBack = model::backToStart, onRetry = model::openTasks)
        scan == null -> ScanScreen(
            userName,
            model.error,
            model.busy,
            onScan = { camera.launch(Manifest.permission.CAMERA) },
            onTasks = model::openTasks,
            onHistory = model::openHistory,
            onLogout = model::logout,
        )
        else -> PackageScreen(scan.pkg, model.error, model.busy, onBack = model::backToStart, onDone = model::done)
    }
}
