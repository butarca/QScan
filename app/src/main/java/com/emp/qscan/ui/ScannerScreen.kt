package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emp.qscan.R
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

fun qrScanner(): BarcodeScanner = BarcodeScanning.getClient(
    BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
)

/** Camera preview that reports the first QR code it reads. The caller must already hold CAMERA. */
@Composable
fun ScannerScreen(onResult: (String?) -> Unit, onError: () -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val controller = remember { LifecycleCameraController(context) }
    val result by rememberUpdatedState(onResult)
    val fail by rememberUpdatedState(onError)

    DisposableEffect(owner) {
        val main = ContextCompat.getMainExecutor(context)
        val scanner = qrScanner()
        // Frames and the init callback can still arrive after the first answer or after leaving.
        var done = false
        controller.setImageAnalysisAnalyzer(
            main,
            MlKitAnalyzer(listOf(scanner), ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL, main) { frame ->
                if (done) return@MlKitAnalyzer
                val code = frame.getValue(scanner)?.firstOrNull()
                if (code != null) {
                    done = true
                    result(code.rawValue)
                } else if (frame.getThrowable(scanner) != null) {
                    done = true
                    fail()
                }
            },
        )
        // Bind only after the camera is chosen: binding a missing back camera fails.
        controller.initializationFuture.addListener({
            if (done) return@addListener
            val ready = runCatching {
                controller.initializationFuture.get()
                if (!controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    controller.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                }
                check(controller.hasCamera(controller.cameraSelector))
                controller.bindToLifecycle(owner)
            }.isSuccess
            if (!ready) {
                done = true
                fail()
            }
        }, main)
        onDispose {
            done = true
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            scanner.close()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { PreviewView(it).apply { this.controller = controller } },
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ViewfinderMark(Color.White)
        }
        Button(
            onClick = onCancel,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.safeDrawingPadding().padding(16.dp).heightIn(min = 48.dp),
        ) {
            Text("← " + stringResource(R.string.back))
        }
    }
}
