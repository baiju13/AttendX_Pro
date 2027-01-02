package com.baiju13.attendx.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip

fun deviceId(context: Context): String =
    Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown-device"

@Composable
fun MarkAttendanceDialog(
    marking: Boolean,
    onDismiss: () -> Unit,
    onMark: (String, Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    var token by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf(false) }
    var manualEntry by remember { mutableStateOf(false) }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    @SuppressLint("MissingPermission")
    fun tryMark(tokenValue: String) {
        if (tokenValue.isBlank()) return
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            localError = "Location permission needed"
            return
        }
        locating = true
        localError = null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var done = false
        lateinit var listener: LocationListener
        var best: Location? = null
        fun finish(location: Location?) {
            if (done) return
            done = true
            locating = false
            try { manager.removeUpdates(listener) } catch (e: Exception) { }
            if (location == null) {
                localError = "No location yet. Set emulator location, wait a few seconds, retry."
                scanned = false
            } else if (tokenValue != token) {
                localError = "Token changed. Press Mark to submit the pasted token."
            } else {
                onMark(tokenValue, location.latitude, location.longitude, deviceId(context))
            }
        }
        listener = LocationListener { location -> if (System.currentTimeMillis() - location.time < 30000) { if (best == null || (location.hasAccuracy() && (!best!!.hasAccuracy() || location.accuracy < best!!.accuracy))) best = location; if (location.hasAccuracy() && location.accuracy <= 50f) finish(location) } }
        try {
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper()
            )
        } catch (e: Exception) { }
        try {
            manager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER, 0L, 0f, listener, Looper.getMainLooper()
            )
        } catch (e: Exception) { }
        Handler(Looper.getMainLooper()).postDelayed({
            val fallback = try {
                manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            } catch (e: Exception) { null }
            finish(best ?: fallback?.takeIf { System.currentTimeMillis() - it.time < 120000 })
        }, 8000)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (token.isNotBlank() &&
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        ) tryMark(token)
    }

    LaunchedEffect(Unit) {
        val locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!cameraGranted || !locationGranted) permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark Attendance") },
        text = {
            Column {
                if (cameraGranted) {
                    Text("Point camera at teacher QR code.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val scanner = BarcodeScanning.getClient()
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(ContextCompat.getMainExecutor(ctx)) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage == null || scanned || manualEntry) {
                                            imageProxy.close()
                                        } else {
                                            val image = InputImage.fromMediaImage(
                                                mediaImage, imageProxy.imageInfo.rotationDegrees
                                            )
                                            scanner.process(image)
                                                .addOnSuccessListener { barcodes ->
                                                    val value = barcodes.firstOrNull {
                                                        it.format == Barcode.FORMAT_QR_CODE
                                                    }?.rawValue
                                                    if (!value.isNullOrBlank() && !scanned && !manualEntry) {
                                                        scanned = true
                                                        token = value
                                                        tryMark(value)
                                                    }
                                                }
                                                .addOnCompleteListener { imageProxy.close() }
                                        }
                                    }
                                    try {
                                        cameraProvider.unbindAll()
                                        var ownerCtx: Context = ctx
                                        while (ownerCtx is ContextWrapper && ownerCtx !is ComponentActivity) {
                                            ownerCtx = ownerCtx.baseContext
                                        }
                                        val owner = ownerCtx as ComponentActivity
                                        cameraProvider.bindToLifecycle(
                                            owner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analysis
                                        )
                                    } catch (e: Exception) {
                                        localError = "Camera failed: ${e.message}"
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                } else {
                    Text("Camera permission needed for QR scan. Paste token below instead.",
                        style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it; manualEntry = it.isNotBlank() },
                    label = { Text("QR token (or paste)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                if (locating) {
                    Spacer(Modifier.height(8.dp))
                    Text("QR scanned. Getting location...", style = MaterialTheme.typography.bodySmall)
                }
                if (localError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(localError!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = token.isNotBlank() && !marking && !locating,
                onClick = { tryMark(token) }
            ) { Text(if (marking) "Marking..." else if (locating) "Locating..." else "Mark") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}


