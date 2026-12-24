package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.HapticsHelper
import com.example.core.ensureUUID
import com.example.data.model.Contact
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RedAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.ScannerState
import java.io.File

@Composable
fun ScannerScreen(
    userId: String,
    aiViewModel: AiStudioViewModel,
    onSaveContact: (Contact) -> Unit,
    onCreditUsed: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by aiViewModel.scannerState.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permLauncher.launch(Manifest.permission.CAMERA)
    }

    val imageCapture = remember { ImageCapture.Builder().build() }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bmp = decodeUriToBitmap(context, uri)
                if (bmp != null) aiViewModel.scanCard(bmp, onCreditUsed)
            } catch (e: Exception) {
                onToast("Unable to load selected image")
            }
        }
    }

    val laserAnim = rememberInfiniteTransition(label = "laser_sweep")
    val laserProgress by laserAnim.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Reverse),
        label = "laser_y"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("AI Card Scanner", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("CAMERAX + GEMINI STRUCTURED OCR", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
        }

        // Camera / Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceElevated)
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val future = ProcessCameraProvider.getInstance(ctx)
                        future.addListener({
                            try {
                                val provider = future.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture
                                )
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, null, tint = ElectricCyan, modifier = Modifier.size(48.dp))
                    Text("Camera permission needed for live scan", color = Color.White, textAlign = TextAlign.Center)
                    Button(
                        onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) { Text("Grant Camera Access") }
                }
            }

            // Card alignment guide frame
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(210.dp)
                    .border(2.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            )

            // Processing dark blurred overlay + animated horizontal cyan laser bar
            if (state is ScannerState.Processing) {
                val density = LocalDensity.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(3.dp)
                            .offset { IntOffset(0, with(density) { ((laserProgress - 0.5f) * 260.dp.toPx()).toInt() }) }
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, BrightCyan, ElectricCyan, Color.Transparent)
                                )
                            )
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = BrightCyan)
                        Text("Extracting structured JSON...", fontFamily = JetBrainsMonoFontFamily, color = BrightCyan)
                    }
                }
            }
        }

        // Result / Error / Controls
        when (val s = state) {
            is ScannerState.ResultReady -> {
                val c = s.card
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("OCR EXTRACTION VERIFIED", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                        Text(c.fullName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(listOf(c.jobTitle, c.company).filter { it.isNotBlank() }.joinToString(" @ "), color = TextSecondary)
                        if (c.email.isNotBlank()) Text(c.email, fontFamily = JetBrainsMonoFontFamily, color = BrightCyan)
                        if (c.phone.isNotBlank()) Text(c.phone, fontFamily = JetBrainsMonoFontFamily, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { aiViewModel.resetScanner() }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rescan", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    HapticsHelper.triggerSuccess(context)
                                    val parts = c.fullName.split(" ")
                                    onSaveContact(
                                        Contact(
                                            userId = userId,
                                            uuid = ensureUUID(null),
                                            firstName = parts.firstOrNull().orEmpty(),
                                            lastName = parts.drop(1).joinToString(" "),
                                            fullName = c.fullName,
                                            jobTitle = c.jobTitle,
                                            company = c.company,
                                            email = c.email,
                                            phone = c.phone,
                                            industry = c.industry,
                                            opportunityType = "client",
                                            contactScore = 89,
                                            aiTags = listOf("OCR Scanned", c.industry.ifBlank { "Executive" }),
                                            aiSummary = "Extracted via Gemini AI Card Scanner."
                                        )
                                    )
                                    aiViewModel.resetScanner()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Filled.Save, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Contact", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            is ScannerState.Error -> {
                Surface(color = RedAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.message, color = RedAccent, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { aiViewModel.resetScanner() }) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            }

            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(18.dp), tint = BrightCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery", color = BrightCyan)
                    }
                    Button(
                        onClick = {
                            if (!hasCameraPermission) {
                                permLauncher.launch(Manifest.permission.CAMERA)
                                return@Button
                            }
                            val tempFile = File(context.cacheDir, "card_scan_${System.currentTimeMillis()}.jpg")
                            val outputOpts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                            imageCapture.takePicture(
                                outputOpts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        val bmp = decodeUriToBitmap(context, Uri.fromFile(tempFile))
                                        if (bmp != null) aiViewModel.scanCard(bmp, onCreditUsed)
                                        else onToast("Capture decode failed")
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        onToast("Camera capture failed: ${exception.message}")
                                    }
                                }
                            )
                        },
                        enabled = state !is ScannerState.Processing,
                        modifier = Modifier.weight(1.4f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Capture & Scan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
fun decodeUriToBitmap(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
