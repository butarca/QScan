package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.emp.qscan.R
import com.emp.qscan.SeenCode
import com.emp.qscan.pickCode
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.delay

// Long enough for a cold camera start, short enough not to leave the worker looking at a black screen.
private const val NO_FRAMES_MS = 5_000L

fun qrScanner(): BarcodeScanner = BarcodeScanning.getClient(
    BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
)

/**
 * Camera preview that reports the first QR code read inside the viewfinder. The caller must already hold CAMERA.
 * [finished] is the code of the package just completed: it is not reported again.
 */
@Composable
fun ScannerScreen(finished: String?, onResult: (String) -> Unit, onError: () -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val controller = remember { LifecycleCameraController(context) }
    val preview = remember { PreviewView(context).apply { this.controller = controller } }
    var frames by remember { mutableIntStateOf(0) }
    var sawFinished by remember { mutableStateOf(false) }
    val result by rememberUpdatedState(onResult)
    val fail by rememberUpdatedState(onError)

    DisposableEffect(owner) {
        val main = ContextCompat.getMainExecutor(context)
        val scanner = qrScanner()
        // Frames and the init callback can still arrive after the first answer or after leaving.
        var done = false
        controller.setImageAnalysisAnalyzer(
            main,
            MlKitAnalyzer(listOf(scanner), ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED, main) { frame ->
                if (done) return@MlKitAnalyzer
                frames++
                val seen = frame.getValue(scanner).orEmpty().mapNotNull { code ->
                    code.boundingBox?.let {
                        SeenCode(code.rawValue.orEmpty(), it.centerX() - preview.width / 2, it.centerY() - preview.height / 2)
                    }
                }
                val raw = pickCode(seen, minOf(preview.width, preview.height) * VIEWFINDER_SHARE, finished)
                if (raw != null && raw == finished) {
                    sawFinished = true
                } else if (raw != null) {
                    done = true
                    result(raw)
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

    // CameraX keeps retrying in silence when another app holds the camera, so no frames means failure.
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            do {
                frames = 0
                delay(NO_FRAMES_MS)
            } while (frames > 0)
            fail()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { preview }, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ViewfinderMark(Color.White)
        }
        // A filled button, because text alone cannot be read over a white label in the camera picture.
        Button(
            onClick = onCancel,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp).heightIn(min = 48.dp),
        ) {
            Text("← " + stringResource(R.string.back), style = MaterialTheme.typography.titleSmall)
        }
        if (sawFinished) {
            Surface(
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(16.dp)
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(stringResource(R.string.scan_finished), Modifier.padding(16.dp))
            }
        }
    }
}
