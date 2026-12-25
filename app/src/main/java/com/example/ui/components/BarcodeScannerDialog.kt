package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyObsidian
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import kotlinx.coroutines.delay

@Composable
fun BarcodeScannerDialog(
    title: String = "Scan Barcode / QR Code",
    hint: String = "Point camera at barcode or QR, or enter code manually",
    onResult: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var manualCode by remember { mutableStateOf("") }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraReady by remember { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }
    var detected by remember { mutableStateOf(false) }
    var photoScanError by remember { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoScanError = null
            val decoded = decodeImageUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                detected = true
                onResult(decoded.trim())
            } else {
                photoScanError = "No QR code or barcode found in that photo. Try a sharper image."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Fallback gracefully if the camera takes too long to open/configure (e.g., emulated cameras)
    LaunchedEffect(hasPermission, retryTick, cameraError) {
        if (hasPermission && cameraError == null) {
            cameraReady = false
            delay(4500)
            if (!cameraReady && cameraError == null) {
                cameraError = "Camera preview timed out. Enter or scan code manually below."
            }
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            // COMPATIBLE (TextureView) avoids SurfaceView configuration timeouts inside Compose Dialogs
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(
                        BarcodeFormat.QR_CODE,
                        BarcodeFormat.CODE_128,
                        BarcodeFormat.CODE_39,
                        BarcodeFormat.EAN_13,
                        BarcodeFormat.EAN_8,
                        BarcodeFormat.UPC_A,
                        BarcodeFormat.UPC_E
                    ),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                analysisExecutor.shutdownNow()
            } catch (_: Exception) {
            }
        }
    }

    // Bind & cleanly unbind CameraX whenever permission or retry state changes
    DisposableEffect(hasPermission, retryTick, cameraError) {
        var boundProvider: ProcessCameraProvider? = null
        var boundCameraInfo: androidx.camera.core.CameraInfo? = null
        var stateObserver: androidx.lifecycle.Observer<CameraState>? = null
        var streamObserver: androidx.lifecycle.Observer<PreviewView.StreamState>? = null
        var cancelled = false

        if (hasPermission && cameraError == null) {
            val mainExecutor = ContextCompat.getMainExecutor(context)
            streamObserver = androidx.lifecycle.Observer { state ->
                if (!cancelled && state == PreviewView.StreamState.STREAMING) {
                    cameraReady = true
                }
            }
            previewView.previewStreamState.observe(lifecycleOwner, streamObserver)

            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                if (cancelled) return@addListener
                try {
                    val provider = future.get()
                    boundProvider = provider

                    val selector = when {
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }
                    if (selector == null) {
                        cameraError = "No camera detected. Use manual or USB barcode input below."
                        return@addListener
                    }

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build()
                        .also { it.surfaceProvider = previewView.surfaceProvider }

                    val analyzer = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                try {
                                    if (!detected && !cancelled) {
                                        val raw = decodeImageProxy(reader, imageProxy)
                                        if (!raw.isNullOrBlank()) {
                                            detected = true
                                            previewView.post {
                                                if (!cancelled) onResult(raw.trim())
                                            }
                                        }
                                    }
                                } finally {
                                    imageProxy.close()
                                }
                            }
                        }

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        analyzer
                    )
                    boundCameraInfo = camera.cameraInfo
                    stateObserver = androidx.lifecycle.Observer { camState ->
                        if (cancelled) return@Observer
                        if (camState.type == CameraState.Type.OPEN) {
                            cameraReady = true
                        }
                        if (camState.error != null) {
                            cameraError = "Camera unavailable (${camState.error?.code}). Use manual/USB entry below."
                        }
                    }
                    camera.cameraInfo.cameraState.observe(lifecycleOwner, stateObserver)
                } catch (_: Exception) {
                    if (!cancelled) {
                        cameraError = "Camera unavailable on this device. Use manual/USB entry below."
                    }
                }
            }, mainExecutor)
        }

        onDispose {
            cancelled = true
            try {
                streamObserver?.let { previewView.previewStreamState.removeObserver(it) }
                stateObserver?.let { boundCameraInfo?.cameraState?.removeObserver(it) }
                boundProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close scanner")
                    }
                }

                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NavyObsidian),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasPermission && cameraError == null) {
                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(230.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 200.dp, height = 175.dp)
                                .border(2.dp, GoldLight, RoundedCornerShape(14.dp))
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = cameraError ?: "Camera permission needed for live barcode scanning",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            if (!hasPermission) {
                                OutlinedButton(
                                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) }
                                ) {
                                    Text("Allow Camera", color = GoldLight)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        cameraError = null
                                        detected = false
                                        retryTick++
                                    },
                                    border = BorderStroke(1.dp, GoldLight)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry Camera", color = GoldLight)
                                }
                            }
                        }
                    }
                }

                if (photoScanError != null) {
                    Text(
                        text = photoScanError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoScanError = null
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scan_from_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan QR / Barcode from Photo", fontWeight = FontWeight.SemiBold)
                }

                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    label = { Text("Or enter / scan code manually") },
                    placeholder = { Text("e.g. K-1001, RDY-EM-10, +971...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (manualCode.isNotBlank()) onResult(manualCode.trim())
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_barcode_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (manualCode.isNotBlank()) onResult(manualCode.trim())
                        },
                        enabled = manualCode.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("apply_barcode_button")
                    ) {
                        Text("Lookup Code", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun decodeImageProxy(reader: MultiFormatReader, imageProxy: ImageProxy): String? {
    return try {
        val plane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val width = imageProxy.width
        val height = imageProxy.height
        val data = ByteArray(buffer.remaining())
        buffer.get(data)
        val source = if (rowStride >= width && data.size >= rowStride * (height - 1) + width) {
            PlanarYUVLuminanceSource(
                data,
                rowStride,
                height,
                0,
                0,
                width,
                height,
                false
            )
        } else {
            return null
        }
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        reader.decodeWithState(bitmap).text
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }
}

private fun decodeImageUri(context: Context, uri: Uri): String? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 1200 || opts.outHeight / sample > 1200) {
            sample *= 2
        }
        val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, loadOpts)
        } ?: return null

        val width = bmp.width
        val height = bmp.height
        val pixels = IntArray(width * height)
        bmp.getPixels(pixels, 0, width, 0, 0, width, height)
        bmp.recycle()

        val source = RGBLuminanceSource(width, height, pixels)
        val reader = MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(
                        BarcodeFormat.QR_CODE,
                        BarcodeFormat.CODE_128,
                        BarcodeFormat.CODE_39,
                        BarcodeFormat.EAN_13,
                        BarcodeFormat.EAN_8,
                        BarcodeFormat.UPC_A,
                        BarcodeFormat.UPC_E
                    ),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
        try {
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
        } catch (_: Exception) {
            reader.reset()
            reader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(source))).text
        } finally {
            reader.reset()
        }
    } catch (_: Exception) {
        null
    }
}
