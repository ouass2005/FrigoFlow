package fr.paris8.frigoflow.ui.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import fr.paris8.frigoflow.data.validProductBarcode

@Composable
internal fun BarcodeCamera(modifier: Modifier, onBarcode: (String) -> Unit, onError: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val controller = remember(context) { LifecycleCameraController(context) }
    val preview =
        remember(context) {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                outlineProvider = android.view.ViewOutlineProvider.BOUNDS
                clipToOutline = true
                this.controller = controller
            }
        }
    var streaming by remember { mutableStateOf(false) }
    val currentBarcode by rememberUpdatedState(onBarcode)
    val currentError by rememberUpdatedState(onError)
    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        AndroidView(factory = { preview }, modifier = Modifier.matchParentSize())
        if (!streaming) CircularProgressIndicator()
    }
    DisposableEffect(controller, owner) {
        val streamObserver =
            androidx.lifecycle.Observer<PreviewView.StreamState> {
                streaming = it == PreviewView.StreamState.STREAMING
            }
        preview.previewStreamState.observe(owner, streamObserver)
        val scanner =
            BarcodeScanning.getClient(
                BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_CODE_128,
                    )
                    .build(),
            )
        val executor = ContextCompat.getMainExecutor(context)
        var delivered = false
        controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        controller.setImageAnalysisAnalyzer(
            executor,
            MlKitAnalyzer(listOf(scanner), ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL, executor) {
                result ->
                if (!delivered) {
                    val code =
                        result
                            .getValue(scanner)
                            ?.mapNotNull { it.rawValue }
                            ?.firstOrNull(::validProductBarcode)
                    if (code != null) {
                        delivered = true
                        currentBarcode(code)
                    } else if (result.getThrowable(scanner) != null) {
                        delivered = true
                        currentError()
                    }
                }
            },
        )
        val observer =
            androidx.lifecycle.Observer<androidx.camera.core.CameraState> { state ->
                if (state.error != null && !delivered) {
                    delivered = true
                    currentError()
                }
            }
        controller.initializationFuture.addListener(
            {
                if (!delivered) {
                    try {
                        controller.initializationFuture.get()
                        controller.bindToLifecycle(owner)
                        controller.cameraInfo?.cameraState?.observe(owner, observer)
                    } catch (_: Exception) {
                        delivered = true
                        currentError()
                    }
                }
            },
            executor,
        )
        onDispose {
            delivered = true
            preview.previewStreamState.removeObserver(streamObserver)
            controller.cameraInfo?.cameraState?.removeObserver(observer)
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            scanner.close()
        }
    }
}
