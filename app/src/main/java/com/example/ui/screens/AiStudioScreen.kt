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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.LocationHelper
import com.example.core.QrAndPdfUtils
import com.example.data.model.CardComment
import com.example.data.model.UserProfile
import com.example.ui.components.CardPreview
import com.example.ui.theme.AmberAccent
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
import com.example.ui.viewmodel.ConceptState
import com.example.ui.viewmodel.ImageGenState
import com.example.ui.viewmodel.SyncBannerState
import kotlinx.coroutines.launch

@Composable
fun AiStudioScreen(
    profile: UserProfile,
    syncState: SyncBannerState,
    comments: List<CardComment>,
    aiViewModel: AiStudioViewModel,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {},
    onSaveProfile: (UserProfile) -> Unit,
    onAddComment: (String, String) -> Unit,
    onCreditUsed: () -> Unit,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var topTab by remember { mutableIntStateOf(initialTab) } // 0 = AI Labs, 1 = Card Builder, 2 = Concepts
    var labModule by remember { mutableIntStateOf(0) } // 0 = Chat, 1 = Image, 2 = Mic STT

    LaunchedEffect(initialTab) {
        topTab = initialTab
    }

    val pulse = rememberInfiniteTransition(label = "brain_pulse")
    val pulseAlpha by pulse.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Persistent Sync Status Banner
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Psychology, null, tint = BrightCyan, modifier = Modifier.size(30.dp).alpha(pulseAlpha))
                Column {
                    Text(stringResource(R.string.studio_title), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(stringResource(R.string.studio_subtitle), style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                }
            }

            // Sync Status Banner
            val (bannerText, bannerColor) = when (syncState) {
                SyncBannerState.LoadingIdentity -> "Loading Secure Wallet Identity..." to ElectricCyan
                SyncBannerState.Persisting -> "Persisting cryptographic changes..." to ElectricCyan
                SyncBannerState.Synced -> "Database Sync State: Securely Synced" to EmeraldAccent
                is SyncBannerState.Error -> syncState.message to AmberAccent
            }
            Surface(
                color = bannerColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = bannerColor,
                        modifier = Modifier.size(14.dp).alpha(if (syncState is SyncBannerState.Synced) 1f else pulseAlpha)
                    )
                    Text(bannerText, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = bannerColor)
                }
            }
        }

        TabRow(selectedTabIndex = topTab, containerColor = Color.Transparent, contentColor = BrightCyan) {
            Tab(
                selected = topTab == 0,
                onClick = {
                    topTab = 0
                    onTabChanged(0)
                },
                text = { Text(stringResource(R.string.studio_tab_labs), maxLines = 1) }
            )
            Tab(
                selected = topTab == 1,
                onClick = {
                    topTab = 1
                    onTabChanged(1)
                },
                text = { Text(stringResource(R.string.studio_tab_builder), maxLines = 1) }
            )
            Tab(
                selected = topTab == 2,
                onClick = {
                    topTab = 2
                    onTabChanged(2)
                },
                text = { Text(stringResource(R.string.studio_tab_concepts), maxLines = 1) }
            )
        }

        when (topTab) {
            0 -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modules = listOf("Gemini Chatbot", "AI Studio Image", "Microphone STT")
                    items(modules.size) { idx ->
                        FilterChip(
                            selected = labModule == idx,
                            onClick = { labModule = idx },
                            label = { Text(modules[idx]) }
                        )
                    }
                }

                when (labModule) {
                    0 -> GeminiChatbotModule(aiViewModel, onCreditUsed)
                    1 -> AiImageStudioModule(aiViewModel, onCreditUsed)
                    2 -> MicrophoneSttModule(onToast)
                }
            }
            1 -> CardBuilderScreen(
                profile = profile,
                onSaveProfile = onSaveProfile,
                onNavigate = onNavigate,
                embedded = true
            )
            else -> DesignConceptsTab(profile, comments, aiViewModel, onSaveProfile, onAddComment, onCreditUsed, onToast)
        }
    }
}

@Composable
private fun GeminiChatbotModule(aiViewModel: AiStudioViewModel, onCreditUsed: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages by aiViewModel.chatMessages.collectAsState()
    val streaming by aiViewModel.isChatStreaming.collectAsState()
    val chatError by aiViewModel.chatError.collectAsState()

    var persona by remember { mutableStateOf("Brand Consultant") }
    var webGrounding by remember { mutableStateOf(true) }
    var mapsGrounding by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Brand Consultant", "Tech Expert", "Geo Navigator")) { p ->
                FilterChip(selected = persona == p, onClick = { persona = p }, label = { Text(p, fontSize = 11.sp) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Web Search", fontSize = 11.sp, color = TextSecondary)
                Switch(checked = webGrounding, onCheckedChange = { webGrounding = it }, modifier = Modifier.padding(start = 4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Maps GPS", fontSize = 11.sp, color = TextSecondary)
                Switch(checked = mapsGrounding, onCheckedChange = { mapsGrounding = it }, modifier = Modifier.padding(start = 4.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isUser) ElectricCyan.copy(alpha = 0.22f) else SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isUser) ElectricCyan.copy(alpha = 0.5f) else BorderWhiteSubtle),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isUser && msg.persona.isNotBlank()) {
                                Text(msg.persona.uppercase(), fontSize = 9.sp, fontFamily = JetBrainsMonoFontFamily, color = BrightCyan)
                            }
                            Text(msg.text.ifBlank { "..." }, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            if (msg.citations.isNotEmpty()) {
                                Text(msg.citations.joinToString(" • "), fontSize = 9.sp, color = EmeraldAccent, fontFamily = JetBrainsMonoFontFamily)
                            }
                        }
                    }
                }
            }
            if (!chatError.isNullOrBlank()) {
                item {
                    Text(chatError.orEmpty(), color = RedAccent, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Ask $persona...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            )
            IconButton(
                onClick = {
                    val text = prompt
                    prompt = ""
                    scope.launch {
                        val coords = if (mapsGrounding) LocationHelper.getLastKnownLocation(context)?.formatted() else null
                        aiViewModel.sendChatMessage(text, persona, webGrounding, mapsGrounding, coords, onCreditUsed)
                    }
                },
                enabled = !streaming && prompt.isNotBlank(),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElectricCyan)
            ) {
                if (streaming) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = Color.Black)
            }
        }
    }
}

@Composable
private fun AiImageStudioModule(aiViewModel: AiStudioViewModel, onCreditUsed: () -> Unit) {
    val context = LocalContext.current
    val state by aiViewModel.imageGenState.collectAsState()
    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("1:1") }
    val ratios = listOf("1:1", "3:4", "4:3", "9:16", "16:9")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe visual asset or card background") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ratios) { r ->
                    FilterChip(selected = aspectRatio == r, onClick = { aspectRatio = r }, label = { Text(r) })
                }
            }
        }
        item {
            Button(
                onClick = { aiViewModel.generateImage(prompt, aspectRatio, onCreditUsed) },
                enabled = prompt.isNotBlank() && state !is ImageGenState.Loading,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
            ) {
                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate with Nano Banana 2.1", fontWeight = FontWeight.Bold)
            }
        }
        item {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BorderWhiteSubtle),
                modifier = Modifier.fillMaxWidth().height(320.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    when (val s = state) {
                        ImageGenState.Idle -> Text("Enter a prompt to synthesize studio artwork.", color = TextMuted)
                        ImageGenState.Loading -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = BrightCyan)
                            Text("Generating image (30-60s)...", fontFamily = JetBrainsMonoFontFamily, color = BrightCyan, fontSize = 11.sp)
                        }
                        is ImageGenState.Error -> Text("Error: ${s.message}", color = RedAccent)
                        is ImageGenState.Success -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = s.bitmap.asImageBitmap(),
                                contentDescription = "AI generated artwork",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = { QrAndPdfUtils.saveBitmapAndShare(context, s.bitmap) }) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp), tint = BrightCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save / Share PNG", color = BrightCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MicrophoneSttModule(onToast: (String) -> Unit) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
    }

    var isListening by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    val waveAnim = rememberInfiniteTransition(label = "wave")
    val waveFactor by waveAnim.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "wf")

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcript = (transcript + " " + matches.first()).trim()
                }
                isListening = false
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcript = matches.first()
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose { recognizer?.destroy() }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, if (isListening) RedAccent else BorderWhiteSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Animated audio waveform bars
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(54.dp)) {
                    listOf(0.5f, 0.9f, 0.6f, 1f, 0.7f, 0.85f, 0.45f).forEach { mult ->
                        val h = if (isListening) (14f + 38f * mult * waveFactor).dp else 8.dp
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(h)
                                .clip(RoundedCornerShape(50))
                                .background(if (isListening) BrightCyan else TextMuted)
                        )
                    }
                }
                Button(
                    onClick = {
                        if (!hasMicPermission) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            return@Button
                        }
                        if (isListening) {
                            recognizer?.stopListening()
                            isListening = false
                        } else if (recognizer != null) {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                            }
                            recognizer.startListening(intent)
                            isListening = true
                        } else {
                            onToast("Speech recognition unavailable on this device")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) RedAccent else ElectricCyan,
                        contentColor = if (isListening) Color.White else Color.Black
                    )
                ) {
                    Icon(if (isListening) Icons.Filled.Stop else Icons.Filled.Mic, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isListening) "Stop Recording" else "Start Live STT", fontWeight = FontWeight.Bold)
                }
            }
        }

        OutlinedTextField(
            value = transcript,
            onValueChange = { transcript = it },
            label = { Text("Live Transcription Buffer") },
            minLines = 5,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { transcript = "" }, modifier = Modifier.weight(1f)) {
                Text("Clear Buffer", color = Color.White)
            }
            Button(
                onClick = { QrAndPdfUtils.copyToClipboard(context, "Transcript", transcript) },
                enabled = transcript.isNotBlank(),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
            ) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DesignConceptsTab(
    profile: UserProfile,
    comments: List<CardComment>,
    aiViewModel: AiStudioViewModel,
    onSaveProfile: (UserProfile) -> Unit,
    onAddComment: (String, String) -> Unit,
    onCreditUsed: () -> Unit,
    onToast: (String) -> Unit
) {
    val conceptState by aiViewModel.conceptState.collectAsState()
    var direction by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { CardPreview(profile = profile, showActiveBadge = true) }
        item {
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI CARD GENERATOR", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    OutlinedTextField(
                        value = direction,
                        onValueChange = { direction = it },
                        placeholder = { Text("e.g. Sovereign wealth luxury gold executive...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { aiViewModel.generateConcept(profile, direction, onCreditUsed) },
                        enabled = conceptState !is ConceptState.Loading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) {
                        if (conceptState is ConceptState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                        else Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Brand Concept", fontWeight = FontWeight.Bold)
                    }
                    when (val c = conceptState) {
                        is ConceptState.Success -> {
                            Surface(color = EmeraldAccent.copy(alpha = 0.1f), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Suggested: ${c.concept.suggestedTemplate} • ${c.concept.suggestedColorHex}", color = EmeraldAccent, fontWeight = FontWeight.Bold)
                                    Text(c.concept.headlineTagline, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(c.concept.bioSuggestion, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                    Text(c.concept.rationale, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                                    Button(
                                        onClick = {
                                            onSaveProfile(
                                                profile.copy(
                                                    template = c.concept.suggestedTemplate,
                                                    themeColor = c.concept.suggestedColorHex,
                                                    industry = c.concept.suggestedIndustry,
                                                    bio = c.concept.bioSuggestion
                                                )
                                            )
                                            onToast("Concept persisted to Room & Cloud")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
                                    ) { Text("Accept & Persist", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                        is ConceptState.Error -> Text(c.message, color = RedAccent)
                        else -> {}
                    }
                }
            }
        }
        item {
            Text("CARD COMMENTS", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Add design feedback...") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                IconButton(
                    onClick = {
                        onAddComment(profile.uuid, commentText)
                        commentText = ""
                    },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(ElectricCyan)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post comment", tint = Color.Black)
                }
            }
        }
        items(comments, key = { it.id.ifBlank { "${it.cardId}_${it.text.hashCode()}" } }) { cm ->
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, BorderWhiteSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(cm.authorName, fontWeight = FontWeight.Bold, color = BrightCyan, fontSize = 12.sp)
                    Text(cm.text, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
