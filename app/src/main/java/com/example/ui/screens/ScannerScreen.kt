package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.model.DeviceCategory
import com.example.data.model.DeviceSpec
import com.example.ui.strings.AppStrings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconBadge
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.GlassPillButton
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.LaserScanOverlay
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ScannerUiState
import java.io.File

private const val TAG = "ScannerScreen"

@Composable
fun ScannerScreen(
    strings: AppStrings,
    scannerState: ScannerUiState,
    recentDevices: List<DeviceSpec>,
    onToggleLanguage: () -> Unit,
    onPickPhoto: (android.net.Uri) -> Unit,
    onCaptureFile: (File) -> Unit,
    onSearchModel: (String) -> Unit,
    onSelectRecentDevice: (DeviceSpec) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri)
        }
    }

    val isBusy = scannerState is ScannerUiState.Compressing || scannerState is ScannerUiState.Analyzing

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: Live CameraX Viewfinder or Obsidian Cyber Fallback
        if (hasCameraPermission && !cameraUnavailable) {
            val previewView = remember { PreviewView(context) }
            DisposableEffect(lifecycleOwner, hasCameraPermission) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val executor = ContextCompat.getMainExecutor(context)
                val listener = Runnable {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        val selector = CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.unbindAll()
                        val cam = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            capture
                        )
                        imageCapture = capture
                        boundCamera = cam
                    } catch (e: Exception) {
                        Log.w(TAG, "CameraX unavailable or failed to bind", e)
                        cameraUnavailable = true
                    }
                }
                cameraProviderFuture.addListener(listener, executor)
                onDispose {
                    runCatching {
                        cameraProviderFuture.get().unbindAll()
                    }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Transparent,
                                ObsidianBg.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
        } else {
            CyberBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassCard(
                        modifier = Modifier.widthIn(max = 460.dp),
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            GlassIconBadge(
                                icon = Icons.Default.CameraAlt,
                                contentDescription = null,
                                size = 68.dp,
                                iconSize = 32.dp,
                                tint = OrchidGlow,
                                accentColor = CyberCyan,
                                shape = CircleShape
                            )
                            Text(
                                text = strings.cameraPermissionRationale,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            if (!hasCameraPermission) {
                                GlassPillButton(
                                    text = strings.grantCameraPermission,
                                    icon = Icons.Default.CameraAlt,
                                    highlighted = true,
                                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                    testTagName = "grant_camera_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Layer 2: 60 FPS Canvas Laser Scanner Reticle
        LaserScanOverlay(
            isScanning = isBusy,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 3: Foreground Glassmorphic HUD
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.scannerSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasCameraPermission && !cameraUnavailable) {
                        GlassIconButton(
                            icon = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash",
                            active = flashEnabled,
                            onClick = {
                                val next = !flashEnabled
                                flashEnabled = next
                                boundCamera?.cameraControl?.enableTorch(next)
                            },
                            testTagName = "flash_toggle_button"
                        )
                    }
                    GlassPillButton(
                        text = strings.languageToggleLabel,
                        icon = Icons.Default.Translate,
                        onClick = onToggleLanguage,
                        testTagName = "language_toggle_button"
                    )
                }
            }

            // Bottom HUD: Recent scans + Error / Progress + Action Dock
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = scannerState is ScannerUiState.Error,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val errorMsg = (scannerState as? ScannerUiState.Error)?.message.orEmpty()
                    GlassCard(
                        modifier = Modifier.widthIn(max = 560.dp),
                        borderColor = CoralError.copy(alpha = 0.7f),
                        containerBrush = Brush.linearGradient(
                            colors = listOf(CoralErrorContainer.copy(alpha = 0.92f), GlassSurfaceDark)
                        )
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = onDismissError) {
                                Text(strings.dismiss, color = CyberCyan)
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isBusy,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    GlassCard(
                        modifier = Modifier.widthIn(max = 520.dp),
                        borderColor = CyberCyan.copy(alpha = 0.85f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CyberCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (scannerState is ScannerUiState.Compressing) {
                                    strings.compressingImage
                                } else {
                                    strings.analyzingHardware
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (recentDevices.isNotEmpty() && !isBusy) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.recentScansTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(recentDevices, key = { it.id }) { device ->
                                RecentDeviceChip(
                                    device = device,
                                    onClick = { onSelectRecentDevice(device) }
                                )
                            }
                        }
                    }
                }

                // Main Frosted Glass Control Dock
                GlassCard(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassPillButton(
                            text = strings.pickFromGallery,
                            icon = Icons.Default.PhotoLibrary,
                            enabled = !isBusy,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTagName = "pick_gallery_button"
                        )

                        // Glowing Cyber Purple Glass Shutter Button with rotating orbital halo
                        val shutterInteraction = remember { MutableInteractionSource() }
                        val shutterPressed by shutterInteraction.collectIsPressedAsState()
                        val shutterScale by animateFloatAsState(
                            targetValue = if (shutterPressed && !isBusy) 0.90f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "shutterScale"
                        )
                        val haloTransition = rememberInfiniteTransition(label = "shutterHalo")
                        val haloRotation by haloTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = if (isBusy) 1400 else 5000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "haloAngle"
                        )

                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .graphicsLayer {
                                    scaleX = shutterScale
                                    scaleY = shutterScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .graphicsLayer { rotationZ = haloRotation }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            colors = listOf(
                                                OrchidGlow,
                                                CyberCyan,
                                                ElectricBlue,
                                                Color.Transparent,
                                                OrchidGlow,
                                            )
                                        )
                                    )
                            )
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(64.dp)
                                    .testTag("camera_shutter_button")
                                    .clip(CircleShape)
                                    .clickable(
                                        enabled = !isBusy,
                                        interactionSource = shutterInteraction,
                                        indication = androidx.compose.material3.ripple(color = OrchidGlow)
                                    ) {
                                        if (!hasCameraPermission) {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        } else if (cameraUnavailable || imageCapture == null) {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        } else {
                                            val tmpFile = File(
                                                context.cacheDir,
                                                "capture_${System.currentTimeMillis()}.jpg"
                                            )
                                            val outputOptions = ImageCapture.OutputFileOptions.Builder(tmpFile).build()
                                            imageCapture?.takePicture(
                                                outputOptions,
                                                ContextCompat.getMainExecutor(context),
                                                object : ImageCapture.OnImageSavedCallback {
                                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                        onCaptureFile(tmpFile)
                                                    }

                                                    override fun onError(exception: ImageCaptureException) {
                                                        Log.e(TAG, "Capture failed", exception)
                                                    }
                                                }
                                            )
                                        }
                                    },
                                shape = CircleShape,
                                color = ObsidianBg,
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.45f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(OrchidGlow, CyberCyan, ElectricBlue)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = strings.captureHint,
                                        tint = ObsidianBg,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        GlassPillButton(
                            text = strings.searchByModel,
                            icon = Icons.Default.Search,
                            enabled = !isBusy,
                            onClick = { showSearchDialog = true },
                            testTagName = "search_model_button"
                        )
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            containerColor = GlassSurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = strings.searchDialogTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchDialogPlaceholder, color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = GlassBorderCyan,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CyberCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_model_input")
                )
            },
            confirmButton = {
                GlassPillButton(
                    text = strings.searchConfirm,
                    highlighted = true,
                    enabled = searchQuery.isNotBlank(),
                    onClick = {
                        val query = searchQuery
                        showSearchDialog = false
                        searchQuery = ""
                        onSearchModel(query)
                    },
                    testTagName = "confirm_model_search_button"
                )
            },
            dismissButton = {
                TextButton(onClick = { showSearchDialog = false }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RecentDeviceChip(
    device: DeviceSpec,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("recent_device_chip_${device.id}"),
        shape = RoundedCornerShape(16.dp),
        color = GlassSurfaceDark.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GlassBorderCyan)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!device.imagePath.isNullOrBlank()) {
                AsyncImage(
                    model = File(device.imagePath),
                    contentDescription = device.modelName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                GlassIconBadge(
                    icon = when (device.category) {
                        DeviceCategory.LAPTOP -> Icons.Default.Laptop
                        DeviceCategory.DESKTOP_PC -> Icons.Default.Memory
                        else -> Icons.Default.Smartphone
                    },
                    contentDescription = null,
                    size = 34.dp,
                    iconSize = 18.dp,
                    tint = OrchidGlow,
                    accentColor = CyberCyan,
                    shape = RoundedCornerShape(10.dp)
                )
            }
            Column(modifier = Modifier.widthIn(max = 150.dp)) {
                Text(
                    text = device.modelName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.estimatedPrice,
                    style = MaterialTheme.typography.labelSmall,
                    color = OrchidGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
