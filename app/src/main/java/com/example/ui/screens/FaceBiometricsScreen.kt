package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FaceDetectionResult
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RedAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.FaceAnalyzeState
import com.example.ui.viewmodel.FaceCompareState

private data class SamplePortrait(val label: String, val resId: Int)

private val SamplePortraits = listOf(
    SamplePortrait("Elena", R.drawable.img_portrait_alpha),
    SamplePortrait("Marcus", R.drawable.img_portrait_beta),
    SamplePortrait("Mei-Ling", R.drawable.img_portrait_gamma)
)

@Composable
fun FaceBiometricsScreen(
    aiViewModel: AiStudioViewModel,
    onCreditUsed: () -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    val analyzeState by aiViewModel.faceAnalyzeState.collectAsState()
    val compareState by aiViewModel.faceCompareState.collectAsState()

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(BitmapFactory.decodeResource(context.resources, SamplePortraits[0].resId)) }
    var portraitA by remember { mutableStateOf<Bitmap?>(BitmapFactory.decodeResource(context.resources, SamplePortraits[0].resId)) }
    var portraitB by remember { mutableStateOf<Bitmap?>(BitmapFactory.decodeResource(context.resources, SamplePortraits[1].resId)) }

    val pickSingle = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) decodeUriToBitmap(context, uri)?.let { selectedBitmap = it }
    }
    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) decodeUriToBitmap(context, uri)?.let { portraitA = it }
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) decodeUriToBitmap(context, uri)?.let { portraitB = it }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("Face Biometrics", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("LANDMARKS • 64-D EMBEDDING • VERIFICATION", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
        }

        TabRow(selectedTabIndex = tabIndex, containerColor = Color.Transparent, contentColor = BrightCyan) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Detect & Analyze") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Compare & Verify") })
        }

        if (tabIndex == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("SAMPLE PORTRAITS OR UPLOAD", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SamplePortraits.forEach { sample ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    selectedBitmap = BitmapFactory.decodeResource(context.resources, sample.resId)
                                }
                            ) {
                                Image(
                                    painter = painterResource(sample.resId),
                                    contentDescription = sample.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                )
                                Text(sample.label, fontSize = 10.sp, color = TextSecondary)
                            }
                        }
                        OutlinedButton(
                            onClick = { pickSingle.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.height(58.dp)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, null, tint = BrightCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload", color = BrightCyan)
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, BorderWhiteSubtle, RoundedCornerShape(22.dp))
                    ) {
                        selectedBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Biometric portrait",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        val face = (analyzeState as? FaceAnalyzeState.Success)?.result
                        if (face != null) {
                            FaceOverlayCanvas(face = face, modifier = Modifier.fillMaxSize())
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ElectricCyan)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(face.label, fontFamily = JetBrainsMonoFontFamily, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { selectedBitmap?.let { aiViewModel.analyzeFace(it, onCreditUsed) } },
                        enabled = selectedBitmap != null && analyzeState !is FaceAnalyzeState.Loading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) {
                        if (analyzeState is FaceAnalyzeState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                        else Icon(Icons.Filled.FaceRetouchingNatural, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Biometric Detection", fontWeight = FontWeight.Bold)
                    }
                }

                when (val s = analyzeState) {
                    is FaceAnalyzeState.Success -> {
                        val f = s.result
                        item {
                            Surface(color = SurfaceElevated, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("FACIAL ATTRIBUTES", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        KpiTile("GENDER", f.gender, BrightCyan, Modifier.weight(1f))
                                        KpiTile("AGE", f.ageRange, EmeraldAccent, Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        KpiTile("EXPRESSION", f.expression, Color(0xFFFBBF24), Modifier.weight(1f))
                                        KpiTile("GLASSES", if (f.glasses) "YES" else "NO", ElectricCyan, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        item {
                            Surface(color = SurfaceElevated, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("64-FLOAT BIOMETRIC EMBEDDING HEATMAP (8×8)", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                                    EmbeddingHeatmap8x8(f.embedding64)
                                }
                            }
                        }
                    }
                    is FaceAnalyzeState.Error -> item { Text(s.message, color = RedAccent) }
                    else -> {}
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        PortraitPickerSlot("Face Portrait A", portraitA, Modifier.weight(1f)) {
                            pickA.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        PortraitPickerSlot("Face Portrait B", portraitB, Modifier.weight(1f)) {
                            pickB.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            val a = portraitA
                            val b = portraitB
                            if (a != null && b != null) aiViewModel.compareFaces(a, b, onCreditUsed)
                        },
                        enabled = portraitA != null && portraitB != null && compareState !is FaceCompareState.Loading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) {
                        if (compareState is FaceCompareState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                        else Icon(Icons.Filled.CompareArrows, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verify Identity Alignment", fontWeight = FontWeight.Bold)
                    }
                }
                when (val s = compareState) {
                    is FaceCompareState.Success -> {
                        val r = s.result
                        val badgeColor = if (r.matched) EmeraldAccent else RedAccent
                        item {
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "%.1f%%".format(r.scorePercent),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(badgeColor.copy(alpha = 0.16f))
                                                .border(1.dp, badgeColor, RoundedCornerShape(50))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (r.matched) "MATCHES VERIFIED" else "NO MATCH",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor
                                            )
                                        }
                                    }
                                    // Threshold bar with 75% marker
                                    Box(modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f))) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((r.scorePercent / 100f).coerceIn(0f, 1f))
                                                .height(14.dp)
                                                .background(badgeColor)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.75f)
                                                .height(14.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Box(modifier = Modifier.width(2.5.dp).height(14.dp).background(Color.White))
                                        }
                                    }
                                    Text("Threshold Marker: 75.0% (75% Cosine + 25% Geometric Ratio)", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KpiTile("COSINE (75%)", "%.1f%%".format(r.cosinePercent), BrightCyan, Modifier.weight(1f))
                                        KpiTile("GEOMETRY (25%)", "%.1f%%".format(r.geometricPercent), EmeraldAccent, Modifier.weight(1f))
                                    }
                                    Text(r.summary, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    is FaceCompareState.Error -> item { Text(s.message, color = RedAccent) }
                    else -> {}
                }
            }
        }
    }
}

@Composable
private fun FaceOverlayCanvas(face: FaceDetectionResult, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val left = face.boxLeft * size.width
        val top = face.boxTop * size.height
        val right = face.boxRight * size.width
        val bottom = face.boxBottom * size.height
        val w = right - left
        val h = bottom - top
        val corner = minOf(w, h) * 0.18f

        // Subtle bounding frame
        drawRect(
            color = BrightCyan.copy(alpha = 0.45f),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(w, h),
            style = Stroke(width = 2f)
        )
        // Cyan corner brackets
        val stroke = 6f
        drawLine(BrightCyan, Offset(left, top), Offset(left + corner, top), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(left, top), Offset(left, top + corner), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(right, top), Offset(right - corner, top), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(right, top), Offset(right, top + corner), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(left, bottom), Offset(left, bottom - corner), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(right, bottom), Offset(right - corner, bottom), strokeWidth = stroke)
        drawLine(BrightCyan, Offset(right, bottom), Offset(right, bottom - corner), strokeWidth = stroke)

        // Green facial landmark dots
        face.landmarks.values.forEach { pt ->
            val p = Offset(pt.x * size.width, pt.y * size.height)
            drawCircle(EmeraldAccent.copy(alpha = 0.35f), radius = 10f, center = p)
            drawCircle(EmeraldAccent, radius = 4.5f, center = p)
        }
    }
}

@Composable
private fun EmbeddingHeatmap8x8(embedding: List<Float>) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        for (row in 0 until 8) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 8) {
                    val v = embedding.getOrNull(row * 8 + col) ?: 0f
                    val t = ((v + 1f) / 2f).coerceIn(0f, 1f)
                    val color = lerp(Color(0xFF064E3B), BrightCyan, t)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitPickerSlot(label: String, bitmap: Bitmap?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(bitmap = bitmap.asImageBitmap(), contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Filled.PhotoLibrary, null, tint = BrightCyan)
                }
            }
            Text(label, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}
