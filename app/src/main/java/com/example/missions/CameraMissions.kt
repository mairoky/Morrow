package com.example.missions

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.MissionTargetEntity
import com.example.model.MissionDifficulty
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import kotlin.math.roundToInt

private const val CAMERA_MISSION_TAG = "MorrowCameraMission"

@Composable
fun QrBarcodeMissionView(
    difficulty: MissionDifficulty,
    savedTarget: MissionTargetEntity?,
    accessibleAlternativesEnabled: Boolean,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useAccessibleMode by remember(accessibleAlternativesEnabled) {
        mutableStateOf(accessibleAlternativesEnabled)
    }
    var torchOn by remember { mutableStateOf(false) }
    var statusMessage by remember(savedTarget) {
        mutableStateOf(
            if (savedTarget != null && savedTarget.barcodeValue.isNotBlank()) {
                "Point your camera at \"${savedTarget.label}\""
            } else {
                "Point your camera at any QR code or barcode"
            }
        )
    }
    var matched by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (savedTarget != null && savedTarget.barcodeValue.isNotBlank()) {
                "Scan ${savedTarget.label}"
            } else {
                "Scan a QR Code or Barcode"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = if (matched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Spacer(Modifier.height(16.dp))

        if (useAccessibleMode) {
            AccessibleCameraFallbackCard(
                title = "Accessible Verification",
                subtitle = if (savedTarget != null && savedTarget.barcodeValue.isNotBlank()) {
                    "Enter the last 4 characters of your saved code, or tap the check button below to confirm you are out of bed."
                } else {
                    "Tap the button 8 times slowly once you are out of bed to dismiss this mission."
                },
                expectedCodeSuffix = savedTarget?.barcodeValue?.takeLast(4).orEmpty(),
                difficulty = difficulty,
                onComplete = onComplete
            )
        } else if (!hasCameraPermission) {
            CameraPermissionPromptCard(
                icon = Icons.Default.QrCodeScanner,
                title = "Camera access needed",
                body = "Morrow uses the camera only on your phone to scan your wake-up QR code or barcode.",
                onGrant = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseAccessible = { useAccessibleMode = true }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .testTag("qr_camera_preview"),
                contentAlignment = Alignment.Center
            ) {
                BarcodeCameraPreview(
                    torchEnabled = torchOn,
                    onBarcodeDetected = { rawValue ->
                        if (matched) return@BarcodeCameraPreview
                        val expected = savedTarget?.barcodeValue.orEmpty()
                        if (PhotoSpotMatcher.matchesBarcode(expected, rawValue)) {
                            matched = true
                            statusMessage = "Code matched!"
                            onComplete()
                        } else {
                            statusMessage = "Different code scanned. Find \"${savedTarget?.label ?: "your saved code"}\"."
                        }
                    }
                )

                // Viewfinder framing reticle
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .border(
                            width = 2.5.dp,
                            color = if (matched) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(22.dp)
                        )
                )

                // Torch toggle button
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = { torchOn = !torchOn },
                        modifier = Modifier.testTag("qr_torch_toggle")
                    ) {
                        Icon(
                            imageVector = if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = if (torchOn) "Turn off flashlight" else "Turn on flashlight",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = { useAccessibleMode = !useAccessibleMode },
            modifier = Modifier
                .height(48.dp)
                .testTag("qr_accessible_toggle")
        ) {
            Text(
                if (useAccessibleMode) "Back to camera scanner"
                else "Camera unavailable? Use accessible check"
            )
        }
    }
}

@Composable
fun PhotoSpotMissionView(
    difficulty: MissionDifficulty,
    savedTarget: MissionTargetEntity?,
    accessibleAlternativesEnabled: Boolean,
    reducedMotion: Boolean,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val requiredThreshold = PhotoSpotMatcher.thresholdFor(difficulty)
    val referenceBitmap = remember(savedTarget?.photoPath) {
        savedTarget?.photoPath?.let { PhotoSpotMatcher.loadReferenceBitmap(it) }
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useAccessibleMode by remember(accessibleAlternativesEnabled) {
        mutableStateOf(accessibleAlternativesEnabled)
    }
    var torchOn by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var lastScore by remember { mutableFloatStateOf(0f) }
    var feedback by remember(savedTarget) {
        mutableStateOf(
            if (savedTarget != null && savedTarget.photoFingerprint.isNotBlank()) {
                "Stand at \"${savedTarget.label}\" and snap a matching photo."
            } else {
                "Walk to another room, turn on a light, and snap a clear morning photo."
            }
        )
    }

    val animatedScore by animateFloatAsState(
        targetValue = lastScore,
        animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "photo_match_score"
    )

    val evaluateBitmap: (android.graphics.Bitmap) -> Unit = { captured ->
        val candidateFp = PhotoSpotMatcher.extractFingerprint(captured)
        val savedFp = savedTarget?.photoFingerprint.orEmpty()
        if (savedFp.isBlank()) {
            if (PhotoSpotMatcher.isClearScene(candidateFp)) {
                lastScore = 1f
                feedback = "Morning spot confirmed!"
                onComplete()
            } else {
                lastScore = 0.2f
                feedback = "Too dark to verify — turn on a room light and try again."
            }
        } else {
            val score = PhotoSpotMatcher.compareFingerprints(savedFp, candidateFp)
            lastScore = score
            val pct = (score * 100).roundToInt()
            val reqPct = (requiredThreshold * 100).roundToInt()
            if (score >= requiredThreshold) {
                feedback = "Matched ($pct%)!"
                onComplete()
            } else {
                feedback = "Match at $pct% (need $reqPct%). Line up the framing or turn on the light."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = PhotoSpotMatcher.loadBitmapFromUri(context, uri)
            if (bmp != null) evaluateBitmap(bmp)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (savedTarget != null && savedTarget.photoFingerprint.isNotBlank()) {
                "Match ${savedTarget.label}"
            } else {
                "Photo Spot Check"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = feedback,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )

        if (savedTarget != null && savedTarget.photoFingerprint.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Similarity",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(animatedScore * 100).roundToInt()}% / ${(requiredThreshold * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (animatedScore / requiredThreshold).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }

        Spacer(Modifier.height(14.dp))

        if (useAccessibleMode) {
            AccessibleCameraFallbackCard(
                title = "Accessible Spot Check",
                subtitle = "Tap the button below once you are standing up in your target room to complete this mission.",
                expectedCodeSuffix = "",
                difficulty = difficulty,
                onComplete = onComplete
            )
        } else if (!hasCameraPermission) {
            CameraPermissionPromptCard(
                icon = Icons.Default.CameraAlt,
                title = "Camera access needed",
                body = "Morrow compares your live morning photo against your saved spot on this device only.",
                onGrant = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onUseAccessible = { useAccessibleMode = true }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .testTag("photo_camera_preview")
            ) {
                LiveCameraPreviewOnly(
                    torchEnabled = torchOn,
                    onPreviewReady = { previewViewRef = it }
                )

                // Reference thumbnail overlay when a spot is saved
                if (referenceBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.9f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .size(width = 76.dp, height = 96.dp)
                    ) {
                        Image(
                            bitmap = referenceBitmap.asImageBitmap(),
                            contentDescription = "Reference photo for ${savedTarget?.label}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Torch button
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = { torchOn = !torchOn },
                        modifier = Modifier.testTag("photo_torch_toggle")
                    ) {
                        Icon(
                            imageVector = if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = if (torchOn) "Turn off flashlight" else "Turn on flashlight",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val bmp = previewViewRef?.bitmap
                        if (bmp != null) {
                            evaluateBitmap(bmp)
                        } else {
                            feedback = "Camera is warming up — tap again in a moment."
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("photo_capture_match_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Capture & Match")
                }
                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("photo_pick_match_button")
                ) {
                    Icon(
                        Icons.Default.PhotoLibrary,
                        contentDescription = "Pick photo to verify",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { useAccessibleMode = !useAccessibleMode },
            modifier = Modifier
                .height(48.dp)
                .testTag("photo_accessible_toggle")
        ) {
            Text(
                if (useAccessibleMode) "Back to camera"
                else "Camera unavailable? Use accessible check"
            )
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
internal fun BarcodeCameraPreview(
    torchEnabled: Boolean,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(torchEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(torchEnabled)
        onDispose {}
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { scanner.close() }
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener(
                {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val input = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )
                                scanner.process(input)
                                    .addOnSuccessListener { barcodes ->
                                        val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                        if (!raw.isNullOrBlank()) {
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                onBarcodeDetected(raw)
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                        cameraProvider.unbindAll()
                        boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                        boundCamera?.cameraControl?.enableTorch(torchEnabled)
                    } catch (e: Exception) {
                        Log.w(CAMERA_MISSION_TAG, "Unable to bind barcode camera", e)
                    }
                },
                ContextCompat.getMainExecutor(ctx)
            )
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
internal fun LiveCameraPreviewOnly(
    torchEnabled: Boolean,
    onPreviewReady: (PreviewView) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(torchEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(torchEnabled)
        onDispose {}
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            onPreviewReady(previewView)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener(
                {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        cameraProvider.unbindAll()
                        boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview
                        )
                        boundCamera?.cameraControl?.enableTorch(torchEnabled)
                    } catch (e: Exception) {
                        Log.w(CAMERA_MISSION_TAG, "Unable to bind photo preview camera", e)
                    }
                },
                ContextCompat.getMainExecutor(ctx)
            )
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun CameraPermissionPromptCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    onGrant: () -> Unit,
    onUseAccessible: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onGrant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("camera_grant_permission_button")
            ) {
                Text("Allow Camera")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onUseAccessible,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Use Accessible Verification")
            }
        }
    }
}

@Composable
private fun AccessibleCameraFallbackCard(
    title: String,
    subtitle: String,
    expectedCodeSuffix: String,
    difficulty: MissionDifficulty,
    onComplete: () -> Unit
) {
    val targetTaps = when (difficulty) {
        MissionDifficulty.EASY -> 6
        MissionDifficulty.MEDIUM -> 8
        MissionDifficulty.HARD -> 10
    }
    var taps by remember { mutableIntStateOf(0) }
    var codeInput by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (expectedCodeSuffix.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { next ->
                        codeInput = next
                        if (next.trim().equals(expectedCodeSuffix, ignoreCase = true)) {
                            onComplete()
                        }
                    },
                    label = { Text("Last 4 characters of saved code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    taps++
                    if (taps >= targetTaps) onComplete()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("camera_accessible_tap_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("I'm Up & Out of Bed ($taps / $targetTaps)")
            }
        }
    }
}
