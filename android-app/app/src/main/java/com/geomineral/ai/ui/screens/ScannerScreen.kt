package com.geomineral.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.geomineral.ai.data.AppSettings
import com.geomineral.ai.ui.theme.GeoEmeraldDark
import com.geomineral.ai.ui.theme.GeoMintLight
import com.geomineral.ai.util.GpsCoordinate
import com.geomineral.ai.util.ImageStorageHelper
import com.geomineral.ai.util.LocationHelper

/**
 * Modul 01 – Rock Scanner:
 * - Kamera HP (CameraX) + unggah foto dari galeri
 * - Pemotretan makro (zoom 1x–4x)
 * - Pengaturan pencahayaan (Flash/Torch)
 * - Penanda skala (cm) dan kartu warna (Color Card)
 * - GPS & Formulir Sampel Lapangan
 */
@Composable
fun ScannerScreen(
    settings: AppSettings,
    isAnalyzing: Boolean,
    onImageReady: (
        imagePath: String,
        sampleCode: String,
        lat: Double?,
        lon: Double?,
        locationName: String,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var gpsCoord by remember { mutableStateOf<GpsCoordinate?>(LocationHelper.getLastKnownCoordinate(context)) }
    var torchEnabled by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var maxZoomRatio by remember { mutableFloatStateOf(4.0f) }
    var showScale by remember { mutableStateOf(settings.showScaleOverlay) }
    var showColorCard by remember { mutableStateOf(settings.showColorCardOverlay) }
    var showSampleForm by remember { mutableStateOf(false) }

    var sampleCode by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var fieldNotes by remember { mutableStateOf("") }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        gpsCoord = LocationHelper.getLastKnownCoordinate(context)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val file = ImageStorageHelper.copyUriToSampleFile(context, uri)
            if (file != null) {
                onImageReady(
                    file.absolutePath,
                    sampleCode,
                    gpsCoord?.latitude,
                    gpsCoord?.longitude,
                    locationName,
                    fieldNotes
                )
            } else {
                captureError = "Gagal memuat gambar dari galeri."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(torchEnabled, cameraRef) {
        cameraRef?.cameraControl?.enableTorch(torchEnabled)
    }

    LaunchedEffect(zoomRatio, maxZoomRatio, cameraRef) {
        val clamped = zoomRatio.coerceIn(1f, maxZoomRatio)
        cameraRef?.cameraControl?.setZoomRatio(clamped)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Camera Viewport Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                    .build()
                                provider.unbindAll()
                                val cam = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                                cameraRef = cam
                                imageCaptureRef = capture
                                val hwMax = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
                                maxZoomRatio = hwMax.coerceIn(1.5f, 6f)
                                if (zoomRatio > maxZoomRatio) zoomRatio = maxZoomRatio
                            } catch (e: Exception) {
                                captureError = "Kamera tidak tersedia: ${e.localizedMessage}"
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Izin kamera diperlukan untuk Rock Scanner.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Berikan Izin Kamera")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark)
                    ) {
                        Text("Atau Pilih Foto dari Galeri")
                    }
                }
            }

            // Specimen Framing Guide Box
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(240.dp)
                    .border(
                        BorderStroke(2.dp, GeoMintLight.copy(alpha = 0.85f)),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Text(
                    text = "Posisikan Hand Specimen di Tengah",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            // Penanda Skala (Scale Ruler Overlay in cm)
            if (showScale) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Skala Referensi (estimasi ${String.format("%.1f", 5f / zoomRatio)} cm)",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Canvas(
                        modifier = Modifier
                            .width(120.dp)
                            .height(14.dp)
                    ) {
                        drawLine(Color.White, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 3f)
                        for (i in 0..5) {
                            val x = (size.width / 5f) * i
                            val tickH = if (i % 5 == 0) size.height else size.height * 0.6f
                            drawLine(Color.White, Offset(x, size.height - tickH), Offset(x, size.height), strokeWidth = 2f)
                        }
                    }
                }
            }

            // Kartu Warna Referensi (Color Calibration Card Overlay)
            if (showColorCard) {
                val swatches = listOf(
                    Color.White,
                    Color(0xFF94A3B8),
                    Color(0xFF1E293B),
                    Color(0xFFDC2626),
                    Color(0xFFEAB308),
                    Color(0xFF16A34A),
                    Color(0xFF2563EB)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Kartu Warna", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        swatches.forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(swatch)
                                    .border(0.5f.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }

            // Top Toolbar Controls (Flash, Scale, Color Card, GPS, Sample Form)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { torchEnabled = !torchEnabled }) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash",
                            tint = if (torchEnabled) Color.Yellow else Color.White
                        )
                    }
                    IconButton(onClick = { showScale = !showScale }) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = "Skala",
                            tint = if (showScale) GeoMintLight else Color.White.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(onClick = { showColorCard = !showColorCard }) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Kartu Warna",
                            tint = if (showColorCard) GeoMintLight else Color.White.copy(alpha = 0.6f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "GPS",
                            tint = if (gpsCoord != null) GeoMintLight else Color.White
                        )
                    }
                    IconButton(onClick = { showSampleForm = !showSampleForm }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Formulir Sampel",
                            tint = if (showSampleForm) GeoMintLight else Color.White
                        )
                    }
                }
            }

            if (isAnalyzing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = GeoMintLight)
                        Text(
                            text = "Menjalankan Pipeline Pengenalan AI...",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Quality Control → Segmentasi → Ekstraksi Fitur → Klasifikasi",
                            color = GeoMintLight,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Bottom Controls Panel (Macro Zoom + Optional Sample Form + Shutter/Gallery)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                captureError?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                // Macro zoom row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Makro ${String.format("%.1fx", zoomRatio)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = zoomRatio.coerceIn(1f, maxZoomRatio),
                        onValueChange = { zoomRatio = it },
                        valueRange = 1f..maxZoomRatio,
                        modifier = Modifier.weight(1f)
                    )
                    val macroTarget = minOf(2.5f, maxZoomRatio)
                    FilterChip(
                        selected = zoomRatio >= minOf(2f, maxZoomRatio),
                        onClick = { zoomRatio = if (zoomRatio < minOf(2f, maxZoomRatio)) macroTarget else 1.0f },
                        label = { Text("Makro ${String.format("%.1fx", macroTarget)}", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                if (showSampleForm) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Formulir Sampel Lapangan • GPS: ${gpsCoord?.format() ?: "Belum direkam"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GeoEmeraldDark
                        )
                        OutlinedTextField(
                            value = sampleCode,
                            onValueChange = { sampleCode = it },
                            label = { Text("Kode Sampel (opsional, otomatis jika kosong)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = locationName,
                            onValueChange = { locationName = it },
                            label = { Text("Lokasi Singkapan / Stasiun") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = fieldNotes,
                            onValueChange = { fieldNotes = it },
                            label = { Text("Catatan Lapangan") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Shutter & Gallery Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        enabled = !isAnalyzing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Galeri")
                    }

                    Button(
                        onClick = {
                            val capture = imageCaptureRef
                            if (capture == null) {
                                captureError = "Kamera belum siap. Gunakan tombol Galeri untuk mengunggah foto."
                                return@Button
                            }
                            val photoFile = ImageStorageHelper.createSampleFile(context)
                            val outputOpts = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                            capture.takePicture(
                                outputOpts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                        onImageReady(
                                            photoFile.absolutePath,
                                            sampleCode,
                                            gpsCoord?.latitude,
                                            gpsCoord?.longitude,
                                            locationName,
                                            fieldNotes
                                        )
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        captureError = "Gagal memotret: ${exception.localizedMessage}"
                                    }
                                }
                            )
                        },
                        enabled = !isAnalyzing && hasCameraPermission,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Ambil Foto",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Button(
                        onClick = { showSampleForm = !showSampleForm },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showSampleForm) GeoMintLight else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = GeoEmeraldDark
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (showSampleForm) "Tutup Form" else "Form Sampel")
                    }
                }
            }
        }
    }
}
