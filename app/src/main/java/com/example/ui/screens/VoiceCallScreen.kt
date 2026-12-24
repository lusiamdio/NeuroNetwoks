package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.HapticsHelper
import com.example.core.QrAndPdfUtils
import com.example.data.model.Contact
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RedAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun VoiceCallScreen(
    contact: Contact?,
    onSaveTranscriptNote: (title: String, content: String) -> Unit,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    val callerName = contact?.fullName?.ifBlank { "Executive Call" } ?: "Alex Rivera"
    val callerRole = listOf(contact?.jobTitle.orEmpty(), contact?.company.orEmpty())
        .filter { it.isNotBlank() }.joinToString(" @ ").ifBlank { "Partner @ Quantum Capital" }

    var seconds by remember { mutableIntStateOf(0) }
    var speakerOn by remember { mutableStateOf(false) }
    var videoOn by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }

    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { recording = false }
            override fun onError(error: Int) { recording = false }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    notesText = (notesText + "\n" + text).trim()
                }
                recording = false
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose { recognizer?.destroy() }
    }

    LaunchedEffect(Unit) {
        HapticsHelper.triggerSuccess(context)
        while (true) {
            delay(1000L)
            seconds++
        }
    }

    val timerText = "%02d:%02d".format(seconds / 60, seconds % 60)
    val recPulse by rememberInfiniteTransition(label = "rec").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "ra"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF061018), ObsidianBg, Color(0xFF090910)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle ambient dot pattern
        Canvas(modifier = Modifier.fillMaxSize().alpha(0.18f)) {
            val step = 76f
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    drawCircle(ElectricCyan.copy(alpha = 0.25f), radius = 2f, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Signal Indicator
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ENCRYPTED VOICE", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                Surface(color = EmeraldAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.SignalCellularAlt, null, tint = EmeraldAccent, modifier = Modifier.size(14.dp))
                        Text("GOOD", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = EmeraldAccent)
                    }
                }
            }

            // Caller Avatar + Info + Timer
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(ElectricCyan.copy(alpha = 0.35f), SurfaceElevated)))
                        .border(2.dp, BrightCyan.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = callerName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() },
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(callerName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    IconButton(onClick = { showInfo = !showInfo }) {
                        Icon(Icons.Filled.Info, contentDescription = "Caller info", tint = BrightCyan, modifier = Modifier.size(20.dp))
                    }
                }
                AnimatedVisibility(visible = showInfo) {
                    Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                        Text(callerRole, color = TextSecondary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), fontSize = 12.sp)
                    }
                }
                Text(timerText, fontFamily = JetBrainsMonoFontFamily, fontSize = 22.sp, color = BrightCyan, fontWeight = FontWeight.Medium)
            }

            // Floating Meeting Notes Canvas
            AnimatedVisibility(visible = showNotes) {
                Surface(
                    color = SurfaceElevated.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MEETING NOTES & TRANSCRIPT", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            placeholder = { Text("Tap Record to transcribe speech or type notes...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (notesText.isNotBlank()) {
                                    onSaveTranscriptNote("Call: $callerName", notesText)
                                    notesText = ""
                                    showNotes = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
                        ) { Text("Save to Vault", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            // 3x2 Glassmorphic Control Panel + End Call
            Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = SurfaceElevated.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, BorderWhiteSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            CallControlTile(Icons.Filled.VolumeUp, "Speaker", speakerOn, ElectricCyan) { speakerOn = !speakerOn }
                            CallControlTile(Icons.Filled.Videocam, "Video", videoOn, ElectricCyan) { videoOn = !videoOn }
                            CallControlTile(if (muted) Icons.Filled.MicOff else Icons.Filled.Mic, "Mute", muted, RedAccent) { muted = !muted }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            CallControlTile(
                                icon = Icons.Filled.FiberManualRecord,
                                label = if (recording) "Rec..." else "Record",
                                active = recording,
                                activeColor = RedAccent,
                                iconAlpha = if (recording) recPulse else 1f
                            ) {
                                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (!hasMic) {
                                    micPerm.launch(Manifest.permission.RECORD_AUDIO)
                                } else if (recording) {
                                    recognizer?.stopListening()
                                    recording = false
                                } else {
                                    showNotes = true
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    }
                                    recognizer?.startListening(intent)
                                    recording = true
                                }
                            }
                            CallControlTile(Icons.Filled.EditNote, "Notes", showNotes, BrightCyan) { showNotes = !showNotes }
                            CallControlTile(Icons.Filled.Share, "Share", false, EmeraldAccent) {
                                QrAndPdfUtils.shareText(context, "Call with $callerName", "Notes:\n$notesText")
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        HapticsHelper.triggerAlert(context)
                        if (notesText.isNotBlank()) {
                            onSaveTranscriptNote("Call: $callerName", notesText)
                        }
                        onEndCall()
                    },
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = RedAccent, contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.CallEnd, null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("End Call", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CallControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    iconAlpha: Float = 1f,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) activeColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, if (active) activeColor else BorderWhiteSubtle),
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = if (active) activeColor else Color.White, modifier = Modifier.size(24.dp).alpha(iconAlpha))
            }
        }
        Text(label, fontSize = 11.sp, color = if (active) activeColor else TextMuted)
    }
}
