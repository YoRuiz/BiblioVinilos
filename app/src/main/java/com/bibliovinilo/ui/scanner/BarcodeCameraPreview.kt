package com.bibliovinilo.ui.scanner

import android.os.SystemClock
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bibliovinilo.domain.scanner.ScanStabilizer
import com.google.mlkit.vision.barcode.BarcodeScanning

/**
 * Vista previa de la cámara trasera con lectura de códigos de barras (RF-01).
 *
 * CameraX entrega los fotogramas a ML Kit (modelo empaquetado, en el dispositivo) y
 * [ScanStabilizer] convierte las lecturas en un único código confirmado, que llega a
 * [onBarcode] una sola vez.
 */
@Composable
fun BarcodeCameraPreview(
    torchEnabled: Boolean,
    onTorchAvailable: (Boolean) -> Unit,
    onBarcode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val currentOnTorchAvailable by rememberUpdatedState(onTorchAvailable)
    val controller = remember { LifecycleCameraController(context) }

    DisposableEffect(lifecycleOwner) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val scanner = BarcodeScanning.getClient(ScannerConfig.options())
        val stabilizer = ScanStabilizer()

        controller.cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        controller.setImageAnalysisAnalyzer(
            mainExecutor,
            MlKitAnalyzer(listOf(scanner), ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL, mainExecutor) { result ->
                val values = result.getValue(scanner).orEmpty().mapNotNull { it.rawValue }
                // El estabilizador solo confirma un código si se repite: basta con ofrecer el primero.
                stabilizer.offer(values.firstOrNull(), SystemClock.elapsedRealtime())?.let(currentOnBarcode)
            },
        )
        controller.bindToLifecycle(lifecycleOwner)
        controller.initializationFuture.addListener(
            { currentOnTorchAvailable(controller.cameraInfo?.hasFlashUnit() == true) },
            mainExecutor,
        )

        onDispose {
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            scanner.close()
        }
    }

    LaunchedEffect(torchEnabled) {
        if (controller.cameraInfo?.hasFlashUnit() == true) controller.enableTorch(torchEnabled)
    }

    AndroidView(
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                this.controller = controller
            }
        },
        modifier = modifier,
    )
}
