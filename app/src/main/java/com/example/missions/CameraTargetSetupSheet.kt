package com.example.missions

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.MissionTargetEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraTargetSetupSheet(
    targetType: String,
    existingTarget: MissionTargetEntity?,
    onSaveQrTarget: (label: String, barcodeValue: String) -> Unit,
    onSavePhotoTarget: (label: String, photoPath: String, fingerprint: String) -> Unit,
    onClearTarget: (targetType: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isQr = targetType == MissionTargetEntity.TYPE_QR_BARCODE
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var label by remember(existingTarget, targetType) {
        mutableStateOf(
            existingTarget?.label?.ifBlank { null }
                ?: if (isQr) "Bathroom Mirror QR" else "Kitchen Coffee Maker"
        )
    }
    var barcodeValue by remember(existingTarget) {
        mutableStateOf(existingTarget?.barcodeValue.orEmpty())
    }
    var photoPath by remember(existingTarget) {
        mutableStateOf(existingTarget?.photoPath.orEmpty())
    }
    var photoFingerprint by remember(existingTarget) {
        mutableStateOf(existingTarget?.photoFingerprint.orEmpty())
    }
    var statusNote by remember { mutableStateOf("") }
    var showLiveCamera by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) showLiveCamera = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = PhotoSpotMatcher.loadBitmapFromUri(context, uri)
            if (bmp != null) {
                photoPath = PhotoSpotMatcher.saveReferenceBitmap(context, bmp)
                photoFingerprint = PhotoSpotMatcher.extractFingerprint(bmp)
                statusNote = "Reference photo saved."
                showLiveCamera = false
            }
        }
    }

    val savedBitmap = remember(photoPath) {
        PhotoSpotMatcher.loadReferenceBitmap(photoPath)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isQr) "Set Wake-Up QR / Barcode" else "Set Wake-Up Photo Spot",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existingTarget != null) {
                    TextButton(
                        onClick = {
                            onClearTarget(targetType)
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }

            Text(
                text = if (isQr) {
                    "Pick any barcode or QR code in another room (toothpaste box, coffee bag, or printed QR) so you have to leave bed to dismiss the alarm."
                } else {
                    "Take or pick a reference photo of a well-lit spot outside your bedroom (like your sink or desk). Stored privately on this phone."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(if (isQr) "Target name" else "Spot name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (isQr) {
                OutlinedTextField(
                    value = barcodeValue,
                    onValueChange = { barcodeValue = it },
                    label = { Text("Scanned QR / Barcode value") },
                    placeholder = { Text("Scan below or type a code value") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_qr_value_input")
                )

                if (showLiveCamera && hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        BarcodeCameraPreview(
                            torchEnabled = false,
                            onBarcodeDetected = { value ->
                                barcodeValue = value
                                statusNote = "Captured code: $value"
                                showLiveCamera = false
                            }
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            if (hasCameraPermission) showLiveCamera = true
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("setup_qr_scan_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Scan with Camera")
                    }
                }
            } else {
                if (showLiveCamera && hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        LiveCameraPreviewOnly(
                            torchEnabled = false,
                            onPreviewReady = { previewViewRef = it }
                        )
                    }
                    Button(
                        onClick = {
                            val bmp = previewViewRef?.bitmap
                            if (bmp != null) {
                                photoPath = PhotoSpotMatcher.saveReferenceBitmap(context, bmp)
                                photoFingerprint = PhotoSpotMatcher.extractFingerprint(bmp)
                                statusNote = "Captured reference spot photo."
                                showLiveCamera = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("setup_photo_capture_now")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Capture Reference Photo")
                    }
                } else {
                    if (savedBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            Image(
                                bitmap = savedBitmap.asImageBitmap(),
                                contentDescription = "Saved photo spot preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (hasCameraPermission) showLiveCamera = true
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("setup_photo_camera_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Take Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("setup_photo_picker_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Photo")
                        }
                    }
                }
            }

            if (statusNote.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                enabled = label.isNotBlank() && if (isQr) barcodeValue.isNotBlank() else photoFingerprint.isNotBlank(),
                onClick = {
                    if (isQr) {
                        onSaveQrTarget(label.trim(), barcodeValue.trim())
                    } else {
                        onSavePhotoTarget(label.trim(), photoPath, photoFingerprint)
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setup_target_save_button")
            ) {
                Text(if (isQr) "Save QR / Barcode Target" else "Save Photo Spot")
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
